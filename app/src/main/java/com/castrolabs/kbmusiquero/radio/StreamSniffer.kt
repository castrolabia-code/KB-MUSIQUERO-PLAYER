package com.castrolabs.kbmusiquero.radio

import java.io.IOException
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Tipo real del recurso, decidido por el CONTENIDO (no por la extensión). */
enum class StreamKind { HLS, M3U_LIST, PLS_LIST, AUDIO, HTML, UNKNOWN }

object StreamSniffer {
    /**
     * - HLS: el texto contiene etiquetas #EXT-X- (manifiesto de medios o maestro).
     * - M3U_LIST: lista de emisoras (#EXTM3U o líneas con URLs) sin etiquetas HLS.
     * - PLS_LIST: [playlist] con FileN=.
     * - AUDIO: Content-Type de audio o firma binaria (ID3, ADTS, MPEG, Ogg, fLaC, MPEG-TS).
     */
    fun sniff(contentType: String?, head: ByteArray): StreamKind {
        val ct = contentType?.lowercase()?.substringBefore(';')?.trim().orEmpty()
        val text = String(head, 0, minOf(head.size, 4096), Charsets.ISO_8859_1)
        val trimmed = text.trimStart('\uFEFF', ' ', '\r', '\n', '\t', 'ï', '»', '¿')
        if (text.contains("#EXT-X-")) return StreamKind.HLS
        if (trimmed.startsWith("[playlist]", ignoreCase = true)) return StreamKind.PLS_LIST
        if (trimmed.startsWith("#EXTM3U")) return StreamKind.M3U_LIST
        if (isAudioSignature(head)) return StreamKind.AUDIO
        if (ct.startsWith("audio/") && !ct.contains("mpegurl") && !ct.contains("scpls") && !ct.contains("x-scpls")) return StreamKind.AUDIO
        if (ct == "video/mp2t" || ct == "application/ogg") return StreamKind.AUDIO
        if (ct.contains("mpegurl")) return if (looksLikeUrlList(trimmed)) StreamKind.M3U_LIST else StreamKind.UNKNOWN
        if (ct.contains("scpls")) return StreamKind.PLS_LIST
        if (ct.startsWith("text/html") || trimmed.startsWith("<!doctype", true) || trimmed.startsWith("<html", true)) return StreamKind.HTML
        if (looksLikeUrlList(trimmed)) return StreamKind.M3U_LIST
        return StreamKind.UNKNOWN
    }

    private fun looksLikeUrlList(t: String) =
        t.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.take(5).toList()
            .let { l -> l.isNotEmpty() && l.all { it.startsWith("http://", true) || it.startsWith("https://", true) } }

    fun isAudioSignature(h: ByteArray): Boolean {
        if (h.size < 4) return false
        fun b(i: Int) = h[i].toInt() and 0xFF
        if (b(0) == 'I'.code && b(1) == 'D'.code && b(2) == '3'.code) return true              // ID3
        if (b(0) == 0xFF && (b(1) and 0xE0) == 0xE0) return true                               // MPEG audio / ADTS
        if (b(0) == 'O'.code && b(1) == 'g'.code && b(2) == 'g'.code && b(3) == 'S'.code) return true // Ogg
        if (b(0) == 'f'.code && b(1) == 'L'.code && b(2) == 'a'.code && b(3) == 'C'.code) return true // FLAC
        if (b(0) == 0x47 && h.size > 188 && b(188) == 0x47) return true                        // MPEG-TS
        return false
    }

    /** URLs http(s) de una lista M3U/PLS de emisoras (no HLS), en orden. */
    fun parseList(kind: StreamKind, text: String): List<String> {
        val lines = text.lineSequence().map { it.trim().trimStart('\uFEFF') }
        val urls = when (kind) {
            StreamKind.PLS_LIST -> lines.filter { Regex("^File\\d+=", RegexOption.IGNORE_CASE).containsMatchIn(it) }
                .map { it.substringAfter('=').trim() }
            else -> lines.filter { it.isNotEmpty() && !it.startsWith("#") }
        }
        return urls.filter { it.startsWith("http://", true) || it.startsWith("https://", true) }.distinct().take(50).toList()
    }
}

/** Resultado de resolver una URL de emisora hasta el stream final. */
sealed class Resolution {
    data class Ok(val url: String, val kind: StreamKind, val contentType: String?, val redirects: List<String>,
                  val icyName: String?, val icyGenre: String?, val icyBitrate: Int?) : Resolution()
    data class Fail(val reason: Reason, val detail: String? = null, val httpCode: Int? = null) : Resolution()

    enum class Reason { INVALID_URL, CLEARTEXT, NO_CONNECTION, TIMEOUT, HTTP_ERROR, NOT_AUDIO, TOO_MANY_REDIRECTS, TLS, CANCELLED, IO }
}

/**
 * Sigue redirecciones (máx. 6, sin bajar de HTTPS a HTTP), lee los primeros KB y decide el tipo.
 * Si es una lista M3U/PLS de emisoras, la desarma y resuelve la primera URL válida (profundidad máx. 3).
 * Cancelación: [cancel] corta la conexión en curso (se usa al cambiar de emisora).
 */
class StreamResolver(
    private val userAgent: String,
    private val connectTimeoutMs: Int,
    private val readTimeoutMs: Int,
    private val allowCleartextLoopback: Boolean = false,
) {
    @Volatile private var current: HttpURLConnection? = null
    @Volatile var cancelled = false; private set

    fun cancel() { cancelled = true; runCatching { current?.disconnect() } }

    fun resolve(url: String, depth: Int = 0): Resolution {
        if (depth > 3) return Resolution.Fail(Resolution.Reason.TOO_MANY_REDIRECTS, "listas anidadas")
        when (UrlSafety.check(url, allowCleartextLoopback)) {
            UrlSafety.Verdict.OK -> Unit
            UrlSafety.Verdict.CLEARTEXT_HTTP -> return Resolution.Fail(Resolution.Reason.CLEARTEXT, url)
            else -> return Resolution.Fail(Resolution.Reason.INVALID_URL, url)
        }
        var u = url
        val chain = ArrayList<String>()
        try {
            for (hop in 0..6) {
                if (cancelled) return Resolution.Fail(Resolution.Reason.CANCELLED)
                val c = (URL(u).openConnection() as HttpURLConnection).also { current = it }
                c.instanceFollowRedirects = false
                c.connectTimeout = connectTimeoutMs; c.readTimeout = readTimeoutMs
                c.setRequestProperty("User-Agent", userAgent)
                c.setRequestProperty("Icy-MetaData", "1")
                c.setRequestProperty("Accept", "*/*")
                try {
                    val code = c.responseCode
                    if (code in 300..399) {
                        val loc = c.getHeaderField("Location") ?: return Resolution.Fail(Resolution.Reason.HTTP_ERROR, "redirección sin destino", code)
                        val next = URI(u).resolve(loc.trim()).toString()
                        if (u.startsWith("https", true) && !next.startsWith("https", true) && !allowCleartextLoopback)
                            return Resolution.Fail(Resolution.Reason.CLEARTEXT, next)
                        chain += "$code → ${UrlSafety.redact(next)}"
                        u = next
                        if (hop == 6) return Resolution.Fail(Resolution.Reason.TOO_MANY_REDIRECTS)
                        continue
                    }
                    if (code !in 200..299) return Resolution.Fail(Resolution.Reason.HTTP_ERROR, "HTTP $code", code)
                    val ct = c.contentType
                    val head = readHead(c, 4096)
                    val kind = StreamSniffer.sniff(ct, head)
                    return when (kind) {
                        StreamKind.M3U_LIST, StreamKind.PLS_LIST -> {
                            val text = String(head, Charsets.UTF_8) + String(readHead(c, 60_000), Charsets.UTF_8)
                            val urls = StreamSniffer.parseList(kind, text)
                            if (urls.isEmpty()) return Resolution.Fail(Resolution.Reason.NOT_AUDIO, "lista sin URLs")
                            var last: Resolution = Resolution.Fail(Resolution.Reason.NOT_AUDIO, "lista sin streams válidos")
                            for (cand in urls.take(5)) {
                                c.disconnect()
                                val r = resolve(cand, depth + 1)
                                if (r is Resolution.Ok) return r.copy(redirects = chain + "lista → ${UrlSafety.redact(cand)}" + r.redirects)
                                last = r
                                if (cancelled) break
                            }
                            last
                        }
                        StreamKind.HTML -> Resolution.Fail(Resolution.Reason.NOT_AUDIO, "el servidor devolvió una página web")
                        StreamKind.UNKNOWN -> Resolution.Ok(u, StreamKind.AUDIO, ct, chain, c.getHeaderField("icy-name"),
                            c.getHeaderField("icy-genre"), c.getHeaderField("icy-br")?.substringBefore(',')?.trim()?.toIntOrNull())
                        else -> Resolution.Ok(u, kind, ct, chain, c.getHeaderField("icy-name"), c.getHeaderField("icy-genre"),
                            c.getHeaderField("icy-br")?.substringBefore(',')?.trim()?.toIntOrNull())
                    }
                } finally { c.disconnect() }
            }
            return Resolution.Fail(Resolution.Reason.TOO_MANY_REDIRECTS)
        } catch (e: SocketTimeoutException) {
            return Resolution.Fail(if (cancelled) Resolution.Reason.CANCELLED else Resolution.Reason.TIMEOUT)
        } catch (e: UnknownHostException) {
            return Resolution.Fail(Resolution.Reason.NO_CONNECTION, e.message)
        } catch (e: SSLException) {
            return Resolution.Fail(Resolution.Reason.TLS, e.javaClass.simpleName)
        } catch (e: InterruptedIOException) {
            return Resolution.Fail(Resolution.Reason.CANCELLED)
        } catch (e: IOException) {
            return Resolution.Fail(if (cancelled) Resolution.Reason.CANCELLED else Resolution.Reason.IO, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        } catch (e: IllegalArgumentException) {
            return Resolution.Fail(Resolution.Reason.INVALID_URL, e.message)
        } finally { current = null }
    }

    private fun readHead(c: HttpURLConnection, max: Int): ByteArray {
        val ins = c.inputStream
        val buf = ByteArray(max)
        var n = 0
        while (n < max) { val r = ins.read(buf, n, max - n); if (r < 0) break; n += r; if (n >= 512 && max <= 4096) break }
        return buf.copyOf(n)
    }
}
