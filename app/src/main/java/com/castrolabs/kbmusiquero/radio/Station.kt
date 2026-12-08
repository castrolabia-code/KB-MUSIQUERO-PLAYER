package com.castrolabs.kbmusiquero.radio

import org.json.JSONArray
import org.json.JSONObject

enum class Band { AM, FM, ONLINE }

/** Origen de la emisora: catálogo de fábrica, agregada a mano o desde Radio Browser. */
enum class StationSource { FACTORY, USER, RADIO_BROWSER }

/**
 * Emisora. El [id] es estable y nunca cambia (las de fábrica usan "f_…", las del usuario "u_…", las de Radio Browser
 * "rb_<uuid>"). [customized] = el usuario editó algún campo: una actualización del catálogo no lo sobrescribe.
 */
data class Station(
    val id: String,
    val name: String,
    val url: String,
    val shortName: String = name.take(8),
    val band: Band = Band.ONLINE,
    /** Texto tal como se muestra ("99.9", "790"). null si es solo online. */
    val frequency: String? = null,
    val city: String? = null,
    val country: String? = null,
    val countryCode: String? = null,
    val genre: String? = null,
    val altUrl: String? = null,
    /** Solo si la emisora autoriza su uso; si es null se dibuja una insignia original generada. */
    val logoUrl: String? = null,
    val source: StationSource = StationSource.USER,
    val rbUuid: String? = null,
    /** true solo si se reprodujo audio real con éxito (PROBAR RADIO o reproducción). */
    val verified: Boolean = false,
    val customized: Boolean = false,
    val lastOkAt: Long = 0,
    val createdAt: Long = 0,
) {
    /** Frecuencia numérica para ordenar y ubicar en el dial (MHz para FM, kHz para AM). */
    val freqValue: Double? get() = frequency?.replace(',', '.')?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull()

    fun bandLabel(): String = when (band) {
        Band.FM -> frequency?.let { "FM $it" } ?: "FM"
        Band.AM -> frequency?.let { "AM $it" } ?: "AM"
        Band.ONLINE -> "ONLINE"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("url", url); put("shortName", shortName); put("band", band.name)
        frequency?.let { put("frequency", it) }; city?.let { put("city", it) }; country?.let { put("country", it) }
        countryCode?.let { put("countryCode", it) }; genre?.let { put("genre", it) }; altUrl?.let { put("altUrl", it) }
        logoUrl?.let { put("logoUrl", it) }; put("source", source.name); rbUuid?.let { put("rbUuid", it) }
        put("verified", verified); put("customized", customized); put("lastOkAt", lastOkAt); put("createdAt", createdAt)
    }

    companion object {
        const val MAX_NAME = 80
        const val MAX_SHORT = 10
        const val MAX_URL = 2048

        private fun JSONObject.str(k: String): String? = if (has(k) && !isNull(k)) optString(k).trim().ifBlank { null } else null

        /** Lee una emisora con límites de longitud; devuelve null si falta lo obligatorio. */
        fun fromJson(o: JSONObject, defaultSource: StationSource = StationSource.USER): Station? {
            val id = o.str("id")?.takeIf { ID_RE.matches(it) } ?: return null
            val name = o.str("name")?.take(MAX_NAME) ?: return null
            val url = o.str("url")?.take(MAX_URL) ?: return null
            return Station(
                id = id, name = name, url = url,
                shortName = (o.str("shortName") ?: name).take(MAX_SHORT),
                band = runCatching { Band.valueOf(o.str("band") ?: "ONLINE") }.getOrDefault(Band.ONLINE),
                frequency = o.str("frequency")?.take(12), city = o.str("city")?.take(60), country = o.str("country")?.take(60),
                countryCode = o.str("countryCode")?.take(3), genre = o.str("genre")?.take(60),
                altUrl = o.str("altUrl")?.take(MAX_URL), logoUrl = o.str("logoUrl")?.take(MAX_URL),
                source = runCatching { StationSource.valueOf(o.str("source") ?: defaultSource.name) }.getOrDefault(defaultSource),
                rbUuid = o.str("rbUuid")?.take(64), verified = o.optBoolean("verified", false),
                customized = o.optBoolean("customized", false), lastOkAt = o.optLong("lastOkAt", 0),
                createdAt = o.optLong("createdAt", 0),
            )
        }

        val ID_RE = Regex("^[a-z]{1,3}_[A-Za-z0-9_-]{1,64}$")

        fun listToJson(list: List<Station>) = JSONArray().apply { list.forEach { put(it.toJson()) } }
    }
}

/** Catálogo de fábrica (assets/radio/default_stations.json). */
data class FactoryCatalog(val version: Int, val stations: List<Station>, val memories: Map<Int, String>) {
    companion object {
        fun parse(json: String): FactoryCatalog {
            val o = JSONObject(json)
            val arr = o.getJSONArray("stations")
            val stations = ArrayList<Station>()
            val mem = HashMap<Int, String>()
            for (i in 0 until arr.length()) {
                val so = arr.getJSONObject(i)
                val s = Station.fromJson(so, StationSource.FACTORY)?.copy(source = StationSource.FACTORY) ?: continue
                stations += s
                val m = so.optInt("memory", 0)
                if (m in 1..RadioLibrary.MEMORIES) mem[m] = s.id
            }
            return FactoryCatalog(o.optInt("catalogVersion", 1), stations, mem)
        }
    }
}
