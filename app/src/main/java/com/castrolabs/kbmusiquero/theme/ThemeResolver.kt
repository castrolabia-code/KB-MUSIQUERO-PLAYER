package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.graphics.Color
import com.castrolabs.kbmusiquero.skin.CustomTheme

/** Resuelve un id (base o personalizado "custom:<id>") a un ThemeSpec completo. */
object ThemeResolver {
    const val CUSTOM_PREFIX = "custom:"

    fun resolve(themeId: String, customs: List<CustomTheme>): ThemeSpec {
        Themes.byId(themeId)?.let { return it }
        val ct = customs.firstOrNull { CUSTOM_PREFIX + it.id == themeId } ?: return Themes.YELLOW_URBAN
        return compose(ct)
    }

    fun compose(ct: CustomTheme): ThemeSpec {
        fun t(id: String) = Themes.byId(id) ?: Themes.YELLOW_URBAN
        val shellBase = t(ct.shellFrom)
        var shell = shellBase.shell.copy(textureAlpha = ct.textureAlpha)
        ct.primary?.let { p ->
            val col = Color(p)
            shell = shell.copy(base = col, light = lerp(col, Color.White, 0.35f), dark = lerp(col, Color.Black, 0.45f))
        }
        ct.secondary?.let { shell = shell.copy(accent = Color(it)) }
        return ThemeSpec(
            id = CUSTOM_PREFIX + ct.id, name = ct.name, shell = shell,
            buttons = t(ct.buttonsFrom).buttons, display = t(ct.displayFrom).display, slider = t(ct.sliderFrom).slider,
            eq = t(ct.eqFrom).eq, playlist = t(ct.playlistFrom).playlist, logoColors = t(ct.logoFrom).logoColors,
            vizPalette = t(ct.displayFrom).vizPalette, titleFont = t(ct.logoFrom).titleFont, dark = shellBase.dark,
        )
    }

    private fun lerp(a: Color, b: Color, f: Float) = Color(
        a.red + (b.red - a.red) * f, a.green + (b.green - a.green) * f, a.blue + (b.blue - a.blue) * f, a.alpha,
    )
}
