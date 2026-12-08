package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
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
    /** Titular del logotipo: condensada, de alto impacto y muy legible. */
    val Anton = FontFamily(Font(R.font.anton))
    /** Titular "MUSIQUERO" (Passion One Black, OFL): pesada y condensada, estilo cartel. */
    val Title = FontFamily(Font(R.font.passion_one_black))
    /** Grafiti (handstyle): disponible como tipografía del nombre de edición. */
    val Graffiti = FontFamily(Font(R.font.sedgwick_display))
    /** Sans profesional (fuente variable) para títulos de sección y textos de interfaz. */
    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    val Montserrat = FontFamily(
        Font(R.font.montserrat, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.montserrat, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.montserrat, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
        Font(R.font.montserrat, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
    )

    /** Opciones para el nombre de edición. */
    val EDITION: List<Pair<String, FontFamily>> = listOf(
        "Bungee" to Bungee, "Marker" to Marker, "Bangers" to Bangers, "Pacifico" to Pacifico,
        "Orbitron" to Orbitron, "Mono" to Lcd, "Sans" to FontFamily.SansSerif, "Serif" to FontFamily.Serif,
        "Montserrat" to Montserrat, "Anton" to Anton, "Grafiti" to Graffiti,
    )
}
