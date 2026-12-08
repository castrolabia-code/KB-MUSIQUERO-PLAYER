package com.castrolabs.kbmusiquero.radio

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Emisora tal como la devuelve Radio Browser (directorio comunitario, https://www.radio-browser.info). */
data class RbStation(
    val uuid: String,
    val name: String,
    val url: String,
    val urlResolved: String?,
    val homepage: String?,
    val favicon: String?,
    val tags: List<String>,
    val country: String?,
    val countryCode: String?,
    val state: String?,
    val language: String?,
    val codec: String?,
    val bitrate: Int,
    val hls: Boolean,
    val lastCheckOk: Boolean,
    val clickCount: Int,
    val votes: Int,
) {
    /** La URL preferida para reproducir: la resuelta si es HTTPS, si no la original si es HTTPS. */
    val playableUrl: String? get() = listOfNotNull(urlResolved, url).firstOrNull { UrlSafety.isPlayable(it) }

    /** Frecuencia tomada SOLO del nombre o las etiquetas (Radio Browser no tiene un campo de frecuencia). */
    fun guessFrequency(): Pair<Band, String>? {
        val hay = (listOf(name) + tags).joinToString(" ")
        Regex("""(?i)\b(?:fm\s*)?(8[7-9]|9\d|10[0-8])[.,](\d)\b""").find(hay)?.let { return Band.FM to "${it.groupValues[1]}.${it.groupValues[2]}" }
        Regex("""(?i)\bam\s*(\d{3,4})\b""").find(hay)?.let { m -> m.groupValues[1].toInt().takeIf { it in 530..1710 }?.let { return Band.AM to it.toString() } }
        return null
    }

    fun toStation(now: Long): Station? {
        val u = playableUrl ?: return null
        val f = guessFrequency()
        return Station(
            id = "rb_" + uuid.filter { it.isLetterOrDigit() || it == '-' }.take(64), name = name.take(Station.MAX_NAME), url = u,
            shortName = name.take(Station.MAX_SHORT), band = f?.first ?: Band.ONLINE, frequency = f?.second,
            city = state, country = country, countryCode = countryCode, genre = tags.take(3).joinToString(", ").ifBlank { null },
            logoUrl = null, // el favicon no se descarga automáticamente: la UI usa una insignia generada
            source = StationSource.RADIO_BROWSER, rbUuid = uuid, verified = false, createdAt = now,
        )
    }
}

data class RbQuery(
    val name: String = "",
    val country: String = "Argentina",
    val countryCode: String = "",
    val state: String = "",
    val language: String = "",
    val tag: String = "",
    val codec: String = "",
    val bitrateMin: Int = 0,
    /** Texto de frecuencia: se filtra localmente sobre nombre/etiquetas. */
    val frequency: String = "",
    val order: String = "clickcount",
    val reverse: Boolean = true,
    val hideBroken: Boolean = true,
) {
    fun params(offset: Int, limit: Int): String {
        val p = linkedMapOf<String, String>()
        if (name.isNotBlank()) p["name"] = name.trim()
        if (country.isNotBlank()) p["country"] = country.trim()
        if (countryCode.isNotBlank()) p["countrycode"] = countryCode.trim()
        if (state.isNotBlank()) p["state"] = state.trim()
        if (language.isNotBlank()) p["language"] = language.trim()
        if (tag.isNotBlank()) p["tag"] = tag.trim()
        if (codec.isNotBlank()) p["codec"] = codec.trim()
        if (bitrateMin > 0) p["bitrateMin"] = bitrateMin.toString()
        p["order"] = order; p["reverse"] = reverse.toString(); p["hidebroken"] = hideBroken.toString()
        p["offset"] = offset.toString(); p["limit"] = limit.toString()
        return p.entries.joinToString("&") { (k, v) -> k + "=" + URLEncoder.encode(v, "UTF-8") }
    }
}

data class RbCategory(val name: String, val count: Int)

object RbParser {
    fun stations(json: String): List<RbStation> {
        val a = JSONArray(json)
        return (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let(::station) }
    }

    fun station(o: JSONObject): RbStation? {
        val uuid = o.optString("stationuuid").takeIf { it.isNotBlank() } ?: return null
        val name = o.optString("name").trim().ifBlank { return null }
        fun s(k: String) = o.optString(k).trim().ifBlank { null }
        return RbStation(uuid, name, o.optString("url").trim(), s("url_resolved"), s("homepage"), s("favicon"),
            o.optString("tags").split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(12),
            s("country"), s("countrycode"), s("state"), s("language"), s("codec"), o.optInt("bitrate", 0),
            o.optInt("hls", 0) == 1, o.optInt("lastcheckok", 0) == 1, o.optInt("clickcount", 0), o.optInt("votes", 0))
    }

    fun categories(json: String): List<RbCategory> {
        val a = JSONArray(json)
        return (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { o -> o.optString("name").trim().ifBlank { null }?.let { RbCategory(it, o.optInt("stationcount", 0)) } }
        }
    }

    fun servers(json: String): List<String> {
        val a = JSONArray(json)
        return (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.optString("name")?.trim()?.ifBlank { null } }
            .filter { Regex("^[a-z0-9.-]+\\.api\\.radio-browser\\.info$").matches(it) }.distinct()
    }
}

/**
 * Cliente de Radio Browser.
 *  - Descubre servidores con /json/servers (no depende de uno solo) y rota ante fallas.
 *  - Caché en memoria con vencimiento; paginación con offset/limit (nunca descarga el directorio completo).
 *  - User-Agent identificable (pedido por el proyecto). No envía datos personales.
 */
class RadioBrowserClient(
    private val userAgent: String,
    private val timeoutMs: Int = 10_000,
    private val bootstrap: List<String> = listOf("all.api.radio-browser.info"),
    private val fallback: List<String> = listOf("de1.api.radio-browser.info", "de2.api.radio-browser.info",
        "fi1.api.radio-browser.info", "nl1.api.radio-browser.info"),
    private val scheme: String = "https",
    private val clock: () -> Long = System::currentTimeMillis,
) {
    @Volatile var servers: List<String> = emptyList(); private set
    @Volatile var lastServer: String? = null; private set
    private val cache = object : LinkedHashMap<String, Pair<Long, String>>(64, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Pair<Long, String>>?) = size > 60
    }
    private val ttlMs = 10 * 60_000L

    @Synchronized private fun cached(k: String): String? = cache[k]?.takeIf { clock() - it.first < ttlMs }?.second
    @Synchronized private fun put(k: String, v: String) { cache[k] = clock() to v }

    fun discover(): List<String> {
        if (servers.isNotEmpty()) return servers
        for (b in bootstrap) {
            val found = runCatching { RbParser.servers(get("$scheme://$b/json/servers")) }.getOrNull()
            if (!found.isNullOrEmpty()) { servers = found.shuffled(); return servers }
        }
        servers = fallback.shuffled()
        return servers
    }

    /** GET a la ruta en el primer servidor que responda; rota en caso de error. */
    fun call(path: String): String {
        cached(path)?.let { return it }
        var last: Exception? = null
        for (s in discover()) {
            try {
                val body = get("$scheme://$s$path")
                lastServer = s
                put(path, body)
                return body
            } catch (e: IOException) { last = e }
        }
        throw last ?: IOException("sin servidores")
    }

    fun search(q: RbQuery, offset: Int, limit: Int = 30): List<RbStation> {
        val list = RbParser.stations(call("/json/stations/search?" + q.params(offset, limit)))
        val f = q.frequency.replace(',', '.').trim()
        return if (f.isEmpty()) list else list.filter { st -> st.guessFrequency()?.second == f || st.name.replace(',', '.').contains(f) }
    }

    fun byUuid(uuid: String): RbStation? =
        RbParser.stations(call("/json/stations/byuuid/" + URLEncoder.encode(uuid, "UTF-8"))).firstOrNull()

    fun countries() = RbParser.categories(call("/json/countries?order=stationcount&reverse=true&hidebroken=true"))
    fun states(country: String) = RbParser.categories(call("/json/states/" + URLEncoder.encode(country, "UTF-8").replace("+", "%20") + "/?order=stationcount&reverse=true&hidebroken=true"))
    fun languages() = RbParser.categories(call("/json/languages?order=stationcount&reverse=true&hidebroken=true&limit=120"))
    fun tags() = RbParser.categories(call("/json/tags?order=stationcount&reverse=true&hidebroken=true&limit=150"))
    fun codecs() = RbParser.categories(call("/json/codecs?order=stationcount&reverse=true&hidebroken=true"))

    /** Informa a Radio Browser que se reprodujo una emisora (contador de popularidad; solo el uuid). */
    fun countClick(uuid: String) { runCatching { get("$scheme://${discover().first()}/json/url/" + URLEncoder.encode(uuid, "UTF-8")) } }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = timeoutMs; c.readTimeout = timeoutMs
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", userAgent)
            c.setRequestProperty("Accept", "application/json")
            val code = c.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            val bytes = c.inputStream.use { ins ->
                val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(16384)
                while (true) { val n = ins.read(buf); if (n < 0) break; out.write(buf, 0, n); if (out.size() > MAX_BODY) throw IOException("respuesta demasiado grande") }
                out.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally { c.disconnect() }
    }

    companion object { const val MAX_BODY = 4 * 1024 * 1024 }
}
