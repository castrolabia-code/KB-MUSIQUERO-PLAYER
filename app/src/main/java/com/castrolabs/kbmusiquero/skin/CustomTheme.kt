package com.castrolabs.kbmusiquero.skin

import org.json.JSONArray
import org.json.JSONObject

/**
 * Tema personalizado: combina componentes de distintos temas base + colores opcionales.
 * Solo datos declarativos: nunca código ejecutable.
 */
data class CustomTheme(
    val id: String,
    val name: String,
    val shellFrom: String = "yellow_urban",
    val buttonsFrom: String = "yellow_urban",
    val displayFrom: String = "yellow_urban",
    val sliderFrom: String = "yellow_urban",
    val eqFrom: String = "yellow_urban",
    val playlistFrom: String = "yellow_urban",
    val logoFrom: String = "yellow_urban",
    val primary: Long? = null,     // reemplaza el color base de la carcasa
    val secondary: Long? = null,   // reemplaza el acento
    val textureAlpha: Float = 1f,
    val author: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name)
        put("shell", shellFrom); put("buttons", buttonsFrom); put("display", displayFrom); put("slider", sliderFrom)
        put("eq", eqFrom); put("playlist", playlistFrom); put("logo", logoFrom)
        primary?.let { put("primary", it) }; secondary?.let { put("secondary", it) }
        put("textureAlpha", textureAlpha.toDouble()); author?.let { put("author", it) }
    }

    companion object {
        private val ID_RE = Regex("^[a-z0-9_\\-]{1,48}$")
        val KNOWN_IDS = setOf("yellow_urban", "cyber_night", "red_machine", "arctic_sound", "electric_retro", "black_gold",
            "street_jungle", "orange_energy", "blue_fusion", "crazy_art", "vintage_wood", "crystal_sound", "industrial_x",
            "comic_beats", "galaxy_pulse", "candy_pop", "liquid_chrome", "digital_matrix", "sunset_groove", "holographic")

        /** Valida y sanea. Lanza IllegalArgumentException si algo es inválido. */
        fun fromJson(o: JSONObject): CustomTheme {
            fun comp(k: String): String {
                val v = o.optString(k, "yellow_urban")
                require(v in KNOWN_IDS) { "Componente '$k' desconocido" }
                return v
            }
            val id = o.optString("id")
            require(ID_RE.matches(id)) { "Identificador inválido" }
            val name = o.optString("name").trim().take(40)
            require(name.isNotEmpty()) { "Nombre vacío" }
            fun color(k: String): Long? = if (o.has(k)) o.getLong(k).also { require(it in 0..0xFFFFFFFFL) { "Color inválido" } } else null
            return CustomTheme(
                id, name, comp("shell"), comp("buttons"), comp("display"), comp("slider"), comp("eq"), comp("playlist"), comp("logo"),
                color("primary"), color("secondary"), o.optDouble("textureAlpha", 1.0).toFloat().coerceIn(0f, 1f),
                o.optString("author").takeIf { it.isNotBlank() }?.take(40),
            )
        }

        fun listFromJson(s: String): List<CustomTheme> = runCatching {
            val a = JSONArray(s)
            (0 until a.length()).mapNotNull { runCatching { fromJson(a.getJSONObject(it)) }.getOrNull() }
        }.getOrDefault(emptyList())

        fun listToJson(l: List<CustomTheme>): String = JSONArray().apply { l.forEach { put(it.toJson()) } }.toString()
    }
}
