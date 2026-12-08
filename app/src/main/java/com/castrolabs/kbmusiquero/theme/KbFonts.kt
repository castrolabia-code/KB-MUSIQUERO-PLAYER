package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.castrolabs.kbmusiquero.R

/** Tipografías con licencia OFL / Apache 2.0 (ver THIRD_PARTY_LICENSES.md). */
object KbFonts {
    val Bungee = FontFamily(Font(R.font.bungee))
    val Marker = FontFamily(Font(R.font.permanent_marker))
    val Lcd = FontFamily(Font(R.font.share_tech_mono))
    val Bangers = FontFamily(Font(R.font.bangers))
    val Pacifico = FontFamily(Font(R.font.pacifico))
    val Orbitron = FontFamily(Font(R.font.orbitron, FontWeight.Bold))

    /** Opciones para el nombre de edición. */
    val EDITION: List<Pair<String, FontFamily>> = listOf(
        "Bungee" to Bungee, "Marker" to Marker, "Bangers" to Bangers, "Pacifico" to Pacifico,
        "Orbitron" to Orbitron, "Mono" to Lcd, "Sans" to FontFamily.SansSerif, "Serif" to FontFamily.Serif,
    )
}
