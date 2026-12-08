package com.castrolabs.kbmusiquero.audio

/** Veinte presets. Valores en dB para 31,62,125,250,500,1k,2k,4k,8k,16k. "Custom" conserva el ajuste manual. */
data class EqPreset(val id: String, val name: String, val gains: FloatArray)

object EqPresets {
    const val CUSTOM_ID = "custom"
    private fun p(id: String, name: String, vararg g: Int) = EqPreset(id, name, FloatArray(10) { g[it].toFloat() })

    val ALL: List<EqPreset> = listOf(
        p("flat", "Flat", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        p("pop", "Pop", -1, 1, 3, 4, 3, 0, -1, -1, 1, 2),
        p("rock", "Rock", 5, 4, 2, -1, -2, -1, 2, 4, 5, 5),
        p("jazz", "Jazz", 3, 2, 1, 2, -2, -2, 0, 1, 3, 4),
        p("classical", "Classical", 4, 3, 2, 1, -1, -1, 0, 2, 3, 4),
        p("electronic", "Electronic", 6, 5, 1, 0, -2, 2, 1, 2, 5, 6),
        p("dance", "Dance", 7, 6, 3, 0, 0, -2, -3, -3, 0, 2),
        p("hiphop", "Hip Hop", 6, 5, 2, 3, -1, -1, 1, 0, 2, 3),
        p("reggaeton", "Reggaetón", 7, 6, 3, 0, -1, 0, 2, 2, 3, 3),
        p("cumbia", "Cumbia", 3, 3, 1, 0, 1, 3, 4, 3, 2, 2),
        p("cuarteto", "Cuarteto", 4, 3, 1, -1, 1, 3, 4, 4, 3, 2),
        p("folklore", "Folklore", 2, 1, 0, 1, 2, 3, 2, 2, 1, 1),
        p("acoustic", "Acoustic", 3, 3, 2, 1, 2, 2, 3, 3, 2, 1),
        p("vocal", "Vocal", -3, -3, -1, 2, 4, 5, 4, 2, 0, -2),
        p("bassboost", "Bass Boost", 8, 7, 5, 2, 0, 0, 0, 0, 0, 0),
        p("trebleboost", "Treble Boost", 0, 0, 0, 0, 0, 1, 3, 5, 7, 8),
        p("lounge", "Lounge", -2, -1, 0, 2, 3, 1, 0, -1, 1, 1),
        p("metal", "Metal", 5, 4, 0, -2, -3, 0, 3, 5, 5, 4),
        p("podcast", "Podcast", -6, -4, -1, 1, 3, 4, 4, 2, 0, -3),
        EqPreset(CUSTOM_ID, "Custom", FloatArray(10)),
    )

    fun byId(id: String) = ALL.firstOrNull { it.id == id }
}
