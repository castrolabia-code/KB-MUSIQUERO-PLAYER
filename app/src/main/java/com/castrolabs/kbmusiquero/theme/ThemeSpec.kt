package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

enum class Texture { GRAFFITI, CARBON, BRUSHED, PEARL, RETRO_GRID, BLACK_GOLD, JUNGLE, CIRCUITS, ALUMINUM, SPLATTER,
    WOOD, CRYSTAL, INDUSTRIAL, HALFTONE, GALAXY, CANDY, CHROME, MATRIX, SUNSET, HOLO }

enum class ButtonStyle { GLOSSY, METAL, CHROME, COMIC, NEON, CRYSTAL, WOOD, SOFT }

data class ShellSpec(
    val base: Color, val light: Color, val dark: Color, val texture: Texture,
    val ink: Color, val accent: Color, val corner: Float = 28f, val textureAlpha: Float = 1f,
)

/** colores: anterior, play, pausa, stop, siguiente, shuffle, repeat, abrir, rew, ff */
data class ButtonSpec(val style: ButtonStyle, val colors: List<Color>, val icon: Color, val rim: Color)

data class DisplaySpec(val bg: Color, val text: Color, val dim: Color, val glow: Color, val font: FontFamily, val frame: Color, val scanlines: Boolean)

data class SliderSpec(val track: Color, val fill: List<Color>, val knob: Color, val knobAccent: Color)

data class EqSpec(val panel: Color, val track: Color, val caps: List<Color>, val text: Color, val tick: Color)

data class PlaylistSpec(val bg: Color, val text: Color, val dim: Color, val highlight: Color, val font: FontFamily)

data class ThemeSpec(
    val id: String,
    val name: String,
    val shell: ShellSpec,
    val buttons: ButtonSpec,
    val display: DisplaySpec,
    val slider: SliderSpec,
    val eq: EqSpec,
    val playlist: PlaylistSpec,
    val logoColors: List<Color>,
    val vizPalette: List<Color>,
    val titleFont: FontFamily,
    val dark: Boolean,
)
