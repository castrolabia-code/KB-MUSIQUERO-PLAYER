#!/usr/bin/env python3
"""
Validador reproducible del catálogo de radios de KB MUSIQUERO PLAYER.

Para cada emisora de app/src/main/assets/radio/default_stations.json:
  1. Sigue redirecciones HTTP (máx. 8) y registra la URL efectiva y el Content-Type.
  2. Distingue manifiesto HLS (#EXT-X-...) de lista M3U/PLS de emisoras (por CONTENIDO, no por extensión).
  3. Descarga unos segundos reales de audio (stream progresivo o segmentos HLS), con tiempos máximos.
  4. Ejecuta ffprobe (códec, bitrate, frecuencia, canales) y ffmpeg (decodifica todo lo descargado a PCM)
     y mide la duración realmente decodificada. "OK" exige >= MIN_SECONDS de audio decodificado.
  5. Lee metadatos ICY (StreamTitle / icy-name) cuando el servidor los envía.

No basta un HTTP 200: una emisora solo es "OK" si se decodificó audio real.
Uso:  python3 tools/validate_radios.py [--seconds 8] [--out RADIO_VALIDATION_REPORT.md] [--json out.json]
Requiere: python3 >= 3.8, ffmpeg y ffprobe en el PATH. Respeta HTTPS_PROXY y SSL_CERT_FILE del entorno.
"""
import argparse, datetime, json, os, re, shutil, subprocess, sys, tempfile, time, urllib.parse

UA = "KBMusiqueroPlayer-validator/1.0 (+https://github.com/castrolabia-code/KB-MUSIQUERO-PLAYER)"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOG = os.path.join(ROOT, "app/src/main/assets/radio/default_stations.json")
CONNECT_TIMEOUT = 12
MIN_SECONDS = 4.0


try:
    import requests  # conexiones persistentes: algunos servidores HLS (Nimble) atan la sesión a la conexión
except ImportError:  # pragma: no cover
    sys.exit("Falta el módulo 'requests' (pip install requests)")

SESSION = requests.Session()
SESSION.headers.update({"User-Agent": UA})


def http_get(url, headers=None, max_bytes=None, deadline=None):
    """GET sin seguir redirecciones. Devuelve (status, headers, body, url)."""
    h = {"Icy-MetaData": "1"}
    h.update(headers or {})
    with SESSION.get(url, headers=h, stream=True, allow_redirects=False,
                     timeout=(CONNECT_TIMEOUT, CONNECT_TIMEOUT)) as resp:
        hdrs = {k.lower(): v for k, v in resp.headers.items()}
        chunks, total = [], 0
        if resp.status_code == 200:
            for b in resp.raw.stream(16384, decode_content=False):
                chunks.append(b); total += len(b)
                if max_bytes is not None and total >= max_bytes: break
                if max_bytes is None and total > 512 * 1024: break
                if deadline and time.time() > deadline: break
        return resp.status_code, hdrs, b"".join(chunks)[: max_bytes or None], url


def resolve(url):
    """Sigue redirecciones manualmente (máx. 8) para registrar la cadena completa."""
    chain = []
    for _ in range(8):
        status, hdrs, head, _ = http_get(url, max_bytes=4096)
        if status in (301, 302, 303, 307, 308) and hdrs.get("location"):
            nxt = urllib.parse.urljoin(url, hdrs["location"])
            if not nxt.lower().startswith(("http://", "https://")):
                raise RuntimeError(f"redirección a esquema no permitido: {nxt}")
            chain.append(f"{status} → {nxt}")
            url = nxt
            continue
        return url, status, hdrs, head, chain
    raise RuntimeError("demasiadas redirecciones")


def kind_of(content_type, head):
    text = head[:4096].decode("utf-8", "ignore")
    ct = (content_type or "").lower()
    if "#EXT-X-" in text:
        return "HLS"
    if text.lstrip().startswith("#EXTM3U") or "mpegurl" in ct:
        return "M3U"
    if text.lstrip().lower().startswith("[playlist]") or "scpls" in ct:
        return "PLS"
    return "PROGRESSIVE"


def hls_download(url, seconds, deadline):
    """Descarga segmentos de un manifiesto HLS (maestro o de medios) hasta cubrir ~seconds."""
    status, _, body, _ = http_get(url, max_bytes=256 * 1024, deadline=deadline)
    text = body.decode("utf-8", "ignore")
    lines = [l.strip() for l in text.splitlines() if l.strip()]
    if any(l.startswith("#EXT-X-STREAM-INF") for l in lines):
        variants = [urllib.parse.urljoin(url, lines[i + 1]) for i, l in enumerate(lines)
                    if l.startswith("#EXT-X-STREAM-INF") and i + 1 < len(lines)]
        return hls_download(variants[0], seconds, deadline) if variants else (b"", url, "sin variantes")
    segs, dur, acc = [], 0.0, []
    init = None
    for i, l in enumerate(lines):
        if l.startswith("#EXT-X-MAP:"):
            m = re.search(r'URI="([^"]+)"', l)
            if m: init = urllib.parse.urljoin(url, m.group(1))
        if l.startswith("#EXTINF:"):
            try: d = float(l[8:].split(",")[0])
            except ValueError: d = 2.0
            if i + 1 < len(lines) and not lines[i + 1].startswith("#"):
                segs.append((urllib.parse.urljoin(url, lines[i + 1]), d))
    if not segs:
        return b"", url, "manifiesto sin segmentos"
    # tomar los últimos segmentos (en vivo) hasta cubrir los segundos pedidos
    pick, tot = [], 0.0
    for s, d in reversed(segs):
        pick.insert(0, s); tot += d
        if tot >= seconds: break
    if init:
        acc.append(http_get(init, max_bytes=2 * 1024 * 1024, deadline=deadline)[2])
    for s in pick:
        if time.time() > deadline: break
        acc.append(http_get(s, max_bytes=4 * 1024 * 1024, deadline=deadline)[2])
    return b"".join(acc), url, None


def parse_icy(data, metaint):
    """Extrae el primer StreamTitle de un flujo con metadatos ICY intercalados."""
    try:
        metaint = int(metaint)
    except (TypeError, ValueError):
        return None, data
    audio, pos, title = bytearray(), 0, None
    while pos + metaint < len(data):
        audio += data[pos:pos + metaint]; pos += metaint
        ln = data[pos] * 16; pos += 1
        meta = data[pos:pos + ln].rstrip(b"\0").decode("utf-8", "ignore"); pos += ln
        m = re.search(r"StreamTitle='(.*?)';", meta)
        if m and m.group(1).strip() and title is None:
            title = m.group(1).strip()
    audio += data[pos:]
    return title, bytes(audio)


def probe(path, timeout=30):
    out = {}
    try:
        p = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                            "stream=codec_name,sample_rate,channels,bit_rate:format=format_name,bit_rate",
                            "-of", "json", path], capture_output=True, text=True, timeout=timeout)
        j = json.loads(p.stdout or "{}")
        st = next((s for s in j.get("streams", []) if s.get("codec_name")), {})
        out.update(codec=st.get("codec_name"), sample_rate=st.get("sample_rate"), channels=st.get("channels"),
                   bitrate=st.get("bit_rate") or j.get("format", {}).get("bit_rate"), container=j.get("format", {}).get("format_name"))
    except Exception as e:  # noqa
        out["probe_error"] = str(e)
    try:
        p = subprocess.run(["ffmpeg", "-v", "error", "-nostdin", "-i", path, "-vn", "-f", "s16le", "-ac", "2", "-ar", "44100", "-"],
                           capture_output=True, timeout=timeout)
        out["decoded_seconds"] = round(len(p.stdout) / (44100 * 4), 2)
        if p.returncode != 0 and not p.stdout:
            out["decode_error"] = p.stderr.decode("utf-8", "ignore")[-300:]
    except Exception as e:  # noqa
        out["decode_error"] = str(e)
    return out


def check(st, seconds):
    r = {"id": st["id"], "name": st["name"], "url": st["url"], "checked_at": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")}
    deadline = time.time() + seconds + 40
    t0 = time.time()
    try:
        final, status, hdrs, head, chain = resolve(st["url"])
        r.update(final_url=final, http_status=status, content_type=hdrs.get("content-type"), redirects=chain,
                 connect_ms=int((time.time() - t0) * 1000), icy_name=hdrs.get("icy-name"), icy_br=hdrs.get("icy-br"))
        if status != 200:
            r["result"] = "FALLA"; r["detail"] = f"HTTP {status}"; return r
        kind = kind_of(hdrs.get("content-type"), head)
        r["kind"] = kind
        if kind in ("M3U", "PLS"):
            text = head.decode("utf-8", "ignore")
            urls = re.findall(r"(https?://\S+)", text)
            if not urls:
                r["result"] = "FALLA"; r["detail"] = "lista sin URLs"; return r
            r["playlist_target"] = urls[0]
            final, status, hdrs, head, chain2 = resolve(urls[0]); r["redirects"] += chain2; r["final_url"] = final
            kind = kind_of(hdrs.get("content-type"), head); r["kind"] += "→" + kind
        if kind == "HLS":
            data, _, err = hls_download(final, seconds, deadline)
            if err: r["detail"] = err
        else:
            # bitrate desconocido a priori: leer por tiempo
            byte_budget = 1024 * 1024
            status, hdrs2, data, _ = http_get(final, max_bytes=byte_budget, deadline=time.time() + seconds + 4)
            title, data = parse_icy(data, hdrs2.get("icy-metaint"))
            r["icy_title"] = title
            r["icy_name"] = r.get("icy_name") or hdrs2.get("icy-name")
        r["bytes"] = len(data)
        with tempfile.NamedTemporaryFile(suffix=".bin", delete=False) as f:
            f.write(data); path = f.name
        try:
            r.update(probe(path))
        finally:
            os.unlink(path)
        ok = (r.get("decoded_seconds") or 0) >= MIN_SECONDS
        r["result"] = "OK" if ok else "FALLA"
        if not ok and "detail" not in r:
            r["detail"] = f"audio decodificado insuficiente ({r.get('decoded_seconds')} s)"
    except Exception as e:  # noqa
        msg = str(e)
        r["result"] = "BLOQUEADA" if ("Tunnel connection failed" in msg or "ProxyError" in type(e).__name__
                                      or "ProxyError" in msg) else "FALLA"
        r["detail"] = f"{type(e).__name__}: {e}"[:300]
    return r


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--seconds", type=float, default=8)
    ap.add_argument("--out", default=None)
    ap.add_argument("--json", default=None)
    ap.add_argument("--only", default=None, help="ids separados por coma")
    a = ap.parse_args()
    for tool in ("ffmpeg", "ffprobe"):
        if not shutil.which(tool):
            sys.exit(f"Falta {tool} en el PATH")
    cat = json.load(open(CATALOG, encoding="utf-8"))
    sts = cat["stations"]
    if a.only:
        ids = set(a.only.split(",")); sts = [s for s in sts if s["id"] in ids]
    results = []
    for s in sts:
        r = check(s, a.seconds)
        results.append(r)
        print(f"[{r['result']:9}] {s['name']:22} {r.get('kind','?'):14} {r.get('codec') or '-':6} "
              f"{r.get('decoded_seconds','-')} s  {r.get('detail','')}", flush=True)
    if a.json:
        json.dump(results, open(a.json, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    if a.out:
        with open(a.out, "w", encoding="utf-8") as f:
            f.write(report_md(results))
    bad = [r for r in results if r["result"] != "OK"]
    print(f"\n{len(results) - len(bad)}/{len(results)} OK")


def report_md(results):
    lines = ["| # | Emisora | Resultado | Tipo | Códec | Bitrate | Audio decodificado | ICY / título | Redirecciones | Detalle | Fecha |",
             "|---|---|---|---|---|---|---|---|---|---|---|"]
    for i, r in enumerate(results, 1):
        br = r.get("bitrate") or (r.get("icy_br") and f"{r['icy_br']} kbps (ICY)") or "—"
        lines.append(f"| {i} | {r['name']} | **{r['result']}** | {r.get('kind','—')} | {r.get('codec') or '—'} | {br} | "
                     f"{r.get('decoded_seconds','—')} s | {(r.get('icy_name') or '—')} / {(r.get('icy_title') or '—')} | "
                     f"{len(r.get('redirects') or [])} | {(r.get('detail') or '').replace('|','/')} | {r['checked_at']} |")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    main()
