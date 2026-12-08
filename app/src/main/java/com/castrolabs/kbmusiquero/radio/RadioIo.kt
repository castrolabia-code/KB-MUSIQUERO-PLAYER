package com.castrolabs.kbmusiquero.radio

import org.json.JSONObject

/**
 * Importación / exportación de emisoras (vía SAF; este objeto solo trabaja con texto).
 *  - Copia de seguridad JSON completa (emisoras, memorias, favoritas, grupos, recientes).
 *  - Listas M3U / M3U8 (no HLS) y PLS.
 * Todo lo importado pasa por [UrlSafety]; nada se aplica sin la vista previa y la confirmación del usuario.
 */
object RadioIo {
    const val FORMAT = "kb-musiquero-radio"
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024

    fun backupJson(lib: RadioLibrary, appVersion: String): String = JSONObject().apply {
        put("format", FORMAT); put("formatVersion", 1); put("app", "KB MUSIQUERO PLAYER $appVersion")
        put("library", JSONObject(lib.toJson()))
    }.toString(2)

    fun m3u(stations: List<Station>): String = buildString {
        append("#EXTM3U\n")
        for (s in stations) {
            val name = s.name.replace(',', ' ').replace('\n', ' ')
            append("#EXTINF:-1 group-title=\"${s.band.name}\",${name}${s.frequency?.let { " ($it)" } ?: ""}\n")
            append(s.url).append('\n')
        }
    }

    data class Preview(
        val kind: String,
        /** Emisoras nuevas que se agregarían. */
        val toAdd: List<Station>,
        val duplicates: Int,
        /** URLs rechazadas por seguridad (http, esquemas peligrosos, credenciales…). */
        val rejected: Int,
        /** Solo para copias de seguridad: biblioteca completa para "restaurar". */
        val backup: RadioLibrary? = null,
    )

    fun preview(text: String, current: RadioLibrary, now: Long): Preview? {
        if (text.length > MAX_IMPORT_BYTES) return null
        val t = text.trimStart('\uFEFF').trim()
        if (t.startsWith("{")) {
            val o = runCatching { JSONObject(t) }.getOrNull() ?: return null
            if (o.optString("format") != FORMAT) return null
            val lib = RadioLibrary.fromJson(o.optJSONObject("library")?.toString() ?: return null) ?: return null
            val safe = lib.stations.filter { UrlSafety.isPlayable(it.url) }
            val (dups, fresh) = safe.partition { current.findDuplicate(it) != null }
            return Preview("JSON", fresh.map { it.copy(customized = true) }, dups.size, lib.stations.size - safe.size,
                lib.copy(stations = safe))
        }
        val kind = when (StreamSniffer.sniff(null, t.toByteArray())) {
            StreamKind.PLS_LIST -> StreamKind.PLS_LIST
            StreamKind.M3U_LIST -> StreamKind.M3U_LIST
            StreamKind.HLS -> return null // es un manifiesto HLS (un solo stream), no una lista de emisoras
            else -> return null
        }
        val entries = if (kind == StreamKind.PLS_LIST) parsePls(t) else parseM3u(t)
        var rejected = 0; var dups = 0
        val out = ArrayList<Station>()
        var lib = current
        for ((name, url) in entries) {
            if (!UrlSafety.isPlayable(url)) { rejected++; continue }
            val st = Station(id = "u_" + stableId(url), name = name.ifBlank { hostOf(url) }.take(Station.MAX_NAME), url = url,
                shortName = name.ifBlank { hostOf(url) }.take(Station.MAX_SHORT), source = StationSource.USER, createdAt = now)
            if (lib.findDuplicate(st) != null) { dups++; continue }
            out += st; lib = lib.copy(stations = lib.stations + st)
        }
        return Preview(if (kind == StreamKind.PLS_LIST) "PLS" else "M3U", out, dups, rejected)
    }

    fun parseM3u(t: String): List<Pair<String, String>> {
        val res = ArrayList<Pair<String, String>>()
        var pending: String? = null
        for (raw in t.lineSequence()) {
            val l = raw.trim()
            when {
                l.startsWith("#EXTINF", true) -> pending = l.substringAfter(',', "").trim()
                l.isEmpty() || l.startsWith("#") -> Unit
                else -> { res += (pending ?: "") to l; pending = null }
            }
            if (res.size >= 500) break
        }
        return res
    }

    fun parsePls(t: String): List<Pair<String, String>> {
        val files = HashMap<Int, String>(); val titles = HashMap<Int, String>()
        for (raw in t.lineSequence()) {
            val l = raw.trim()
            Regex("^File(\\d+)=(.+)$", RegexOption.IGNORE_CASE).find(l)?.let { files[it.groupValues[1].toInt()] = it.groupValues[2].trim() }
            Regex("^Title(\\d+)=(.*)$", RegexOption.IGNORE_CASE).find(l)?.let { titles[it.groupValues[1].toInt()] = it.groupValues[2].trim() }
        }
        return files.keys.sorted().take(500).map { (titles[it] ?: "") to files.getValue(it) }
    }

    fun stableId(url: String): String {
        val key = UrlSafety.dedupKey(url)
        var h = 1125899906842597L
        for (c in key) h = 31 * h + c.code
        return java.lang.Long.toHexString(h).take(16)
    }

    private fun hostOf(url: String) = runCatching { java.net.URI(url).host }.getOrNull() ?: "Radio"
}
