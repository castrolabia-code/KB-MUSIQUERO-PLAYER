package com.castrolabs.kbmusiquero.playlist

import org.json.JSONArray
import org.json.JSONObject

/** Entrada de playlist: solo URI y metadatos de texto (nunca el audio). */
data class PlEntry(val uri: String, val title: String, val artist: String? = null, val album: String? = null, val durationMs: Long = -1)

data class SavedPlaylist(val id: String, val name: String, val entries: List<PlEntry>, val updated: Long)

/** Serialización JSON de las playlists guardadas, con límites defensivos. */
object PlaylistCodec {
    const val MAX_PLAYLISTS = 500
    const val MAX_ENTRIES = 10_000
    const val MAX_NAME = 60

    fun cleanName(n: String): String = n.replace(Regex("[\\p{Cntrl}]"), "").trim().take(MAX_NAME).ifBlank { "Playlist" }

    fun toJson(list: List<SavedPlaylist>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id); put("n", p.name); put("t", p.updated)
                put("e", JSONArray().apply {
                    p.entries.forEach { e ->
                        put(JSONObject().apply {
                            put("u", e.uri); put("t", e.title)
                            e.artist?.let { put("a", it) }; e.album?.let { put("l", it) }
                            if (e.durationMs >= 0) put("d", e.durationMs)
                        })
                    }
                })
            })
        }
    }.toString()

    fun fromJson(text: String?): List<SavedPlaylist> {
        if (text.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(text) }.getOrNull() ?: return emptyList()
        val out = ArrayList<SavedPlaylist>()
        for (i in 0 until minOf(arr.length(), MAX_PLAYLISTS)) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").takeIf { it.matches(Regex("^[a-z0-9]{1,32}$")) } ?: continue
            val es = o.optJSONArray("e") ?: JSONArray()
            val entries = ArrayList<PlEntry>()
            for (j in 0 until minOf(es.length(), MAX_ENTRIES)) {
                val e = es.optJSONObject(j) ?: continue
                val u = e.optString("u").takeIf { it.isNotBlank() && it.length < 4096 } ?: continue
                entries += PlEntry(u, e.optString("t", u.substringAfterLast('/')), e.optString("a").ifBlank { null },
                    e.optString("l").ifBlank { null }, e.optLong("d", -1))
            }
            out += SavedPlaylist(id, cleanName(o.optString("n")), entries, o.optLong("t"))
        }
        return out
    }
}

/**
 * M3U / M3U8 (texto UTF-8). Escritura con #EXTINF; lectura tolerante:
 * - URIs absolutas content:// y https:// se usan tal cual;
 * - http:// se rechaza (la app no permite tráfico sin cifrar);
 * - rutas de archivo (absolutas o relativas, con / o \) se buscan en la biblioteca local por ruta y nombre
 *   mediante [resolver]. Lo que no se encuentra se informa, no se inventa.
 */
object M3u {
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val BOM = '\uFEFF'

    fun write(name: String, entries: List<PlEntry>): String = buildString {
        append("#EXTM3U\n")
        append("#PLAYLIST:").append(oneLine(name)).append('\n')
        for (e in entries) {
            val secs = if (e.durationMs >= 0) e.durationMs / 1000 else -1
            val label = listOfNotNull(e.artist?.takeIf { it.isNotBlank() }, e.title).joinToString(" - ")
            append("#EXTINF:").append(secs).append(',').append(oneLine(label)).append('\n')
            append(oneLine(e.uri)).append('\n')
        }
    }

    data class Parsed(val name: String?, val entries: List<PlEntry>, val unresolved: List<String>)

    /** [resolver] recibe la ruta normalizada con "/" y devuelve una entrada de la biblioteca, o null. */
    fun parse(text: String, resolver: (String) -> PlEntry?): Parsed {
        var name: String? = null
        var pendingTitle: String? = null
        var pendingArtist: String? = null
        var pendingDur = -1L
        val entries = ArrayList<PlEntry>()
        val unresolved = ArrayList<String>()
        text.removePrefix(BOM.toString()).lineSequence().take(PlaylistCodec.MAX_ENTRIES * 3).forEach { raw ->
            val line = raw.trim()
            when {
                line.isEmpty() -> Unit
                line.startsWith("#PLAYLIST:", true) -> name = line.substringAfter(':').trim().ifBlank { null }
                line.startsWith("#EXTINF:", true) -> {
                    val body = line.substringAfter(':')
                    pendingDur = body.substringBefore(',').trim().substringBefore(' ').toLongOrNull()?.takeIf { it >= 0 }?.times(1000) ?: -1
                    val label = body.substringAfter(',', "").trim()
                    if (" - " in label) { pendingArtist = label.substringBefore(" - ").trim(); pendingTitle = label.substringAfter(" - ").trim() }
                    else { pendingArtist = null; pendingTitle = label.ifBlank { null } }
                }
                line.startsWith("#") -> Unit
                else -> {
                    if (entries.size < PlaylistCodec.MAX_ENTRIES) {
                        val e = resolveLine(line, resolver)
                        if (e == null) unresolved += line
                        else entries += e.copy(
                            title = pendingTitle ?: e.title,
                            artist = pendingArtist ?: e.artist,
                            durationMs = if (pendingDur >= 0) pendingDur else e.durationMs,
                        )
                    }
                    pendingTitle = null; pendingArtist = null; pendingDur = -1
                }
            }
        }
        return Parsed(name, entries, unresolved)
    }

    private fun resolveLine(line: String, resolver: (String) -> PlEntry?): PlEntry? {
        val scheme = line.substringBefore("://", "").lowercase()
        return when (scheme) {
            "content", "https" -> PlEntry(line, line.substringAfterLast('/').substringBefore('?').ifBlank { line })
            "http", "smb", "ftp" -> null
            "file" -> resolver(normalize(line.removePrefix("file://")))
            else -> resolver(normalize(line))
        }
    }

    /** Normaliza separadores y quita "./" iniciales y letras de unidad de Windows. */
    fun normalize(path: String): String =
        path.replace('\\', '/').replace(Regex("^[A-Za-z]:/"), "/").replace(Regex("^(\\./)+"), "").replace(Regex("/{2,}"), "/")

    private fun oneLine(s: String) = s.replace('\n', ' ').replace('\r', ' ')
}

/**
 * Busca una ruta de M3U en la biblioteca: primero por "carpeta/archivo" (sufijo más largo que coincida),
 * luego solo por nombre de archivo (si es único). Función pura para poder probarla.
 */
class LibraryPathIndex(songs: List<Triple<String, String, PlEntry>>) { // (carpeta relativa, nombre de archivo, entrada)
    private val byFull = HashMap<String, PlEntry>()
    private val byName = HashMap<String, MutableList<PlEntry>>()

    init {
        for ((folder, file, e) in songs) {
            byFull[(folder.trim('/') + "/" + file).lowercase()] = e
            byName.getOrPut(file.lowercase()) { ArrayList() } += e
        }
    }

    fun find(path: String): PlEntry? {
        val p = M3u.normalize(path).trim('/').lowercase()
        if (p.isEmpty()) return null
        // probar sufijos: "a/b/c/x.mp3", "b/c/x.mp3", "c/x.mp3"
        val parts = p.split('/')
        for (i in 0 until parts.size - 1) byFull[parts.drop(i).joinToString("/")]?.let { return it }
        return byName[parts.last()]?.singleOrNull()
    }
}
