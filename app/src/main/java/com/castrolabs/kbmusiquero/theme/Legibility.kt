package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow

/**
 * Contraste WCAG 2.x calculado sobre ARGB (función pura, probada en JVM).
 * Se usa para que el logotipo y los títulos sean siempre legibles en cualquier tema.
 */
object Legibility {
    val INK_DARK = Color(0xFF141218)
    val INK_LIGHT = Color(0xFFFFFFFF)

    private fun channel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    fun luminance(argb: Int): Double =
        0.2126 * channel((argb shr 16) and 0xFF) + 0.7152 * channel((argb shr 8) and 0xFF) + 0.0722 * channel(argb and 0xFF)

    fun contrast(a: Color, b: Color): Double {
        val la = luminance(a.toArgb()); val lb = luminance(b.toArgb())
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /** Blanco o casi negro, el que más contraste tenga contra [bg]. */
    fun inkOn(bg: Color): Color = if (contrast(INK_LIGHT, bg) >= contrast(INK_DARK, bg)) INK_LIGHT else INK_DARK

    /** [preferred] si alcanza [minRatio] contra [bg]; si no, la tinta de mayor contraste. */
    fun readable(preferred: Color, bg: Color, minRatio: Double = 4.5): Color =
        if (contrast(preferred.copy(alpha = 1f), bg) >= minRatio) preferred.copy(alpha = 1f) else inkOn(bg)

    /** Colores del logotipo para un tema: relleno, contorno y extrusión. */
    data class LogoInk(val fill: Color, val outline: Color, val depth: Color)

    /** Peor contraste de [c] contra los tres tonos de la carcasa (base, claro, oscuro). */
    fun worstOnShell(c: Color, shell: ShellSpec): Double =
        listOf(shell.base, shell.light, shell.dark).minOf { contrast(c, it.copy(alpha = 1f)) }

    fun logoInk(theme: ThemeSpec): LogoInk {
        val bg = theme.shell.base.copy(alpha = 1f)
        val ink = theme.shell.ink.copy(alpha = 1f)
        val fill = if (contrast(ink, bg) >= 4.5 && worstOnShell(ink, theme.shell) >= 3.0) ink
                   else listOf(INK_LIGHT, INK_DARK).maxBy { worstOnShell(it, theme.shell) }
        val outline = if (fill == INK_LIGHT || luminance(fill.toArgb()) > 0.5) INK_DARK else INK_LIGHT
        val depth = if (outline == INK_DARK) Color(0xFF000000) else bg.darkenBy(0.55f)
        return LogoInk(fill, outline, depth)
    }

    private fun Color.darkenBy(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), 1f)
}
