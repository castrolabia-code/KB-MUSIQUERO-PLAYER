package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/** Catálogo de 20 temas originales de Castro Labs. Cada uno define carcasa, material, botones, display, sliders, EQ y playlist. */
object Themes {
    private fun c(v: Long) = Color(v)
    private val rainbow = listOf(c(0xFFE53935), c(0xFFFF9800), c(0xFFFDD835), c(0xFF43A047), c(0xFF1E88E5), c(0xFF8E24AA))
    private val classicButtons = listOf(c(0xFFE53935), c(0xFF43A047), c(0xFFFDD835), c(0xFFFB8C00), c(0xFF1E88E5),
        c(0xFF8E24AA), c(0xFF00ACC1), c(0xFFEC407A), c(0xFFD84315), c(0xFF3949AB))

    private fun lcd(bg: Long, text: Long, glow: Long, font: FontFamily = KbFonts.Lcd, frame: Long = 0xFF2A2340, scan: Boolean = true) =
        DisplaySpec(c(bg), c(text), c(text).copy(alpha = 0.45f), c(glow), font, c(frame), scan)

    private fun mono(col: Long, n: Int = 10) = List(n) { c(col) }

    val YELLOW_URBAN = ThemeSpec(
        "yellow_urban", "Yellow Urban",
        ShellSpec(c(0xFFFFD21F), c(0xFFFFE97A), c(0xFFC79A00), Texture.GRAFFITI, c(0xFF2B2118), c(0xFF8E24AA)),
        ButtonSpec(ButtonStyle.GLOSSY, classicButtons, Color.White, c(0xFF2B2118)),
        lcd(0xFF15121F, 0xFFFFF59D, 0xFFFFEB3B),
        SliderSpec(c(0xFF2B2440), rainbow, c(0xFFFDD835), c(0xFF1E88E5)),
        EqSpec(c(0x33FFFFFF), c(0xFF231C33), classicButtons, c(0xFF2B2118), c(0x662B2118)),
        PlaylistSpec(c(0xFF1C1830), c(0xFFFFF8E1), c(0x99FFF8E1), c(0xFFFDD835), KbFonts.Marker),
        rainbow, rainbow, KbFonts.Bungee, false,
    )

    val CYBER_NIGHT = ThemeSpec(
        "cyber_night", "Cyber Night",
        ShellSpec(c(0xFF111318), c(0xFF2A2F3A), c(0xFF050608), Texture.CARBON, c(0xFFB2F5FF), c(0xFFB14CFF)),
        ButtonSpec(ButtonStyle.NEON, listOf(c(0xFF00E5FF), c(0xFFB14CFF), c(0xFF00E5FF), c(0xFFB14CFF), c(0xFF00E5FF),
            c(0xFFFF4DD8), c(0xFF4DFFDB), c(0xFF00E5FF), c(0xFFB14CFF), c(0xFF00E5FF)), c(0xFFE0FBFF), c(0xFF00E5FF)),
        lcd(0xFF05070D, 0xFF00E5FF, 0xFF00E5FF, KbFonts.Orbitron, 0xFF1B1F2B),
        SliderSpec(c(0xFF1B1F2B), listOf(c(0xFF00E5FF), c(0xFFB14CFF)), c(0xFF00E5FF), c(0xFFB14CFF)),
        EqSpec(c(0x2200E5FF), c(0xFF07090F), listOf(c(0xFF00E5FF), c(0xFFB14CFF)).let { l -> List(10) { l[it % 2] } }, c(0xFFB2F5FF), c(0x5500E5FF)),
        PlaylistSpec(c(0xFF07090F), c(0xFFB2F5FF), c(0x88B2F5FF), c(0xFFB14CFF), KbFonts.Orbitron),
        listOf(c(0xFF00E5FF), c(0xFFB14CFF), c(0xFFFF4DD8)), listOf(c(0xFF00E5FF), c(0xFF6C63FF), c(0xFFB14CFF), c(0xFFFF4DD8)),
        KbFonts.Orbitron, true,
    )

    val RED_MACHINE = ThemeSpec(
        "red_machine", "Red Machine",
        ShellSpec(c(0xFFC4161C), c(0xFFFF5A5F), c(0xFF6E0A0E), Texture.BRUSHED, c(0xFFFFF1F1), c(0xFF222222)),
        ButtonSpec(ButtonStyle.METAL, mono(0xFF3A3A3E), c(0xFFFF3B3B), c(0xFF111111)),
        lcd(0xFF1A0505, 0xFFFF5252, 0xFFFF1744),
        SliderSpec(c(0xFF2B0B0B), listOf(c(0xFFFF8A80), c(0xFFFF1744)), c(0xFFBDBDBD), c(0xFFFF1744)),
        EqSpec(c(0x33000000), c(0xFF1C1C1C), mono(0xFFBDBDBD), c(0xFFFFF1F1), c(0x55FFFFFF)),
        PlaylistSpec(c(0xFF1A0A0A), c(0xFFFFEBEE), c(0x99FFEBEE), c(0xFFFF5252), FontFamily.SansSerif),
        listOf(c(0xFFFFFFFF), c(0xFFDDDDDD), c(0xFF222222)), listOf(c(0xFF4A0000), c(0xFFFF1744), c(0xFFFF8A80), c(0xFFFFFFFF)),
        KbFonts.Bungee, true,
    )

    val ARCTIC_SOUND = ThemeSpec(
        "arctic_sound", "Arctic Sound",
        ShellSpec(c(0xFFF4F7FB), c(0xFFFFFFFF), c(0xFFB8C6D6), Texture.PEARL, c(0xFF1F3A57), c(0xFF4FC3F7)),
        ButtonSpec(ButtonStyle.SOFT, mono(0xFFE3EEF8), c(0xFF2D6C9C), c(0xFF9FB4C8)),
        lcd(0xFFDDF3FF, 0xFF0D47A1, 0xFF4FC3F7, KbFonts.Lcd, 0xFFB8C6D6, false),
        SliderSpec(c(0xFFC9D6E3), listOf(c(0xFF81D4FA), c(0xFF0288D1)), c(0xFFFFFFFF), c(0xFF4FC3F7)),
        EqSpec(c(0x66FFFFFF), c(0xFFC9D6E3), mono(0xFFFFFFFF), c(0xFF1F3A57), c(0x551F3A57)),
        PlaylistSpec(c(0xFFEAF4FC), c(0xFF1F3A57), c(0x991F3A57), c(0xFF4FC3F7), FontFamily.SansSerif),
        listOf(c(0xFF4FC3F7), c(0xFF90A4AE), c(0xFF0288D1)), listOf(c(0xFFB3E5FC), c(0xFF4FC3F7), c(0xFF0288D1), c(0xFF01579B)),
        KbFonts.Orbitron, false,
    )

    val ELECTRIC_RETRO = ThemeSpec(
        "electric_retro", "Electric Retro",
        ShellSpec(c(0xFF2A0E4A), c(0xFF5B2A8C), c(0xFF12052A), Texture.RETRO_GRID, c(0xFFFFE3FA), c(0xFF19F5D0)),
        ButtonSpec(ButtonStyle.GLOSSY, listOf(c(0xFFFF3EA5), c(0xFF19F5D0), c(0xFFFFD319), c(0xFFFF6B3E), c(0xFF3E8BFF),
            c(0xFFB13EFF), c(0xFF19F5D0), c(0xFFFF3EA5), c(0xFFFF6B3E), c(0xFF3E8BFF)), Color.White, c(0xFF12052A)),
        lcd(0xFF12052A, 0xFFFF77E9, 0xFFFF3EA5, KbFonts.Orbitron, 0xFF5B2A8C),
        SliderSpec(c(0xFF12052A), listOf(c(0xFFFF3EA5), c(0xFF19F5D0)), c(0xFF19F5D0), c(0xFFFF3EA5)),
        EqSpec(c(0x22FF3EA5), c(0xFF12052A), listOf(c(0xFFFF3EA5), c(0xFF19F5D0)).let { l -> List(10) { l[it % 2] } }, c(0xFFFFE3FA), c(0x55FF77E9)),
        PlaylistSpec(c(0xFF12052A), c(0xFFFFE3FA), c(0x99FFE3FA), c(0xFF19F5D0), KbFonts.Orbitron),
        listOf(c(0xFFFF3EA5), c(0xFFFFD319), c(0xFF19F5D0)), listOf(c(0xFF3E8BFF), c(0xFFB13EFF), c(0xFFFF3EA5), c(0xFFFFD319)),
        KbFonts.Bungee, true,
    )

    val BLACK_GOLD = ThemeSpec(
        "black_gold", "Black Gold",
        ShellSpec(c(0xFF141414), c(0xFF2C2C2C), c(0xFF050505), Texture.BLACK_GOLD, c(0xFFE8C872), c(0xFFD4AF37)),
        ButtonSpec(ButtonStyle.METAL, mono(0xFF1E1E1E), c(0xFFE8C872), c(0xFFD4AF37)),
        lcd(0xFF0A0906, 0xFFF3D98B, 0xFFD4AF37, KbFonts.Lcd, 0xFF3A3220),
        SliderSpec(c(0xFF262218), listOf(c(0xFF8C6D1F), c(0xFFF3D98B)), c(0xFFD4AF37), c(0xFF141414)),
        EqSpec(c(0x22D4AF37), c(0xFF0A0A0A), mono(0xFFD4AF37), c(0xFFE8C872), c(0x55D4AF37)),
        PlaylistSpec(c(0xFF0C0C0C), c(0xFFF3E4B5), c(0x99F3E4B5), c(0xFFD4AF37), FontFamily.Serif),
        listOf(c(0xFFF3D98B), c(0xFFD4AF37), c(0xFF8C6D1F)), listOf(c(0xFF5C4712), c(0xFFD4AF37), c(0xFFF3D98B), c(0xFFFFF6D5)),
        FontFamily.Serif, true,
    )

    val STREET_JUNGLE = ThemeSpec(
        "street_jungle", "Street Jungle",
        ShellSpec(c(0xFF1E7A34), c(0xFF4CC264), c(0xFF0B3517), Texture.JUNGLE, c(0xFFF1FFE8), c(0xFFFFEB3B)),
        ButtonSpec(ButtonStyle.GLOSSY, listOf(c(0xFF111111), c(0xFF76FF03), c(0xFFFFEB3B), c(0xFFFF6D00), c(0xFF00B0FF),
            c(0xFFAA00FF), c(0xFF1DE9B6), c(0xFF76FF03), c(0xFF111111), c(0xFF111111)), Color.White, c(0xFF0B3517)),
        lcd(0xFF07160B, 0xFFB2FF59, 0xFF76FF03),
        SliderSpec(c(0xFF0B3517), listOf(c(0xFFFFEB3B), c(0xFF76FF03)), c(0xFF111111), c(0xFF76FF03)),
        EqSpec(c(0x33000000), c(0xFF07160B), mono(0xFF76FF03), c(0xFFF1FFE8), c(0x55F1FFE8)),
        PlaylistSpec(c(0xFF0A1F10), c(0xFFF1FFE8), c(0x99F1FFE8), c(0xFFFFEB3B), KbFonts.Marker),
        listOf(c(0xFFFFEB3B), c(0xFF76FF03), c(0xFF111111)), listOf(c(0xFF1B5E20), c(0xFF76FF03), c(0xFFFFEB3B), c(0xFFFF6D00)),
        KbFonts.Marker, true,
    )

    val ORANGE_ENERGY = ThemeSpec(
        "orange_energy", "Orange Energy",
        ShellSpec(c(0xFFFF7A00), c(0xFFFFB25C), c(0xFFB34700), Texture.CIRCUITS, c(0xFF2A1200), c(0xFF00E5FF), textureAlpha = 0.85f),
        ButtonSpec(ButtonStyle.CRYSTAL, mono(0xFFFF9E40), c(0xFF2A1200), c(0xFF7A2E00)),
        lcd(0xFF1F0E00, 0xFFFFB74D, 0xFFFF9100),
        SliderSpec(c(0xFF5A2300), listOf(c(0xFFFFE0B2), c(0xFFFFFFFF)), c(0xFF00E5FF), c(0xFF2A1200)),
        EqSpec(c(0x33FFFFFF), c(0xFF5A2300), mono(0xFF00E5FF), c(0xFF2A1200), c(0x552A1200)),
        PlaylistSpec(c(0xFF2A1200), c(0xFFFFE0B2), c(0x99FFE0B2), c(0xFF00E5FF), FontFamily.Monospace),
        listOf(c(0xFFFFFFFF), c(0xFF2A1200), c(0xFF00E5FF)), listOf(c(0xFFFF3D00), c(0xFFFF9100), c(0xFFFFD180), c(0xFF00E5FF)),
        KbFonts.Orbitron, false,
    )

    val BLUE_FUSION = ThemeSpec(
        "blue_fusion", "Blue Fusion",
        ShellSpec(c(0xFF0D47FF), c(0xFF5C8DFF), c(0xFF06228A), Texture.ALUMINUM, c(0xFFEAF0FF), c(0xFFC0C8D4)),
        ButtonSpec(ButtonStyle.METAL, mono(0xFFB0BAC6), c(0xFF0D47FF), c(0xFF06228A)),
        lcd(0xFF020B2A, 0xFF82B1FF, 0xFF2979FF, KbFonts.Orbitron, 0xFF06228A),
        SliderSpec(c(0xFF06228A), listOf(c(0xFF82B1FF), c(0xFFFFFFFF)), c(0xFFC0C8D4), c(0xFF0D47FF)),
        EqSpec(c(0x33FFFFFF), c(0xFF06228A), mono(0xFFC0C8D4), c(0xFFEAF0FF), c(0x55EAF0FF)),
        PlaylistSpec(c(0xFF020B2A), c(0xFFEAF0FF), c(0x99EAF0FF), c(0xFF82B1FF), FontFamily.SansSerif),
        listOf(c(0xFFFFFFFF), c(0xFF82B1FF), c(0xFFC0C8D4)), listOf(c(0xFF0D47FF), c(0xFF2979FF), c(0xFF82B1FF), c(0xFFFFFFFF)),
        KbFonts.Orbitron, true,
    )

    val CRAZY_ART = ThemeSpec(
        "crazy_art", "Crazy Art",
        ShellSpec(c(0xFFFFF6E5), c(0xFFFFFFFF), c(0xFFD9C7A6), Texture.SPLATTER, c(0xFF1A1A1A), c(0xFFFF1744)),
        ButtonSpec(ButtonStyle.COMIC, listOf(c(0xFFFF1744), c(0xFF00E676), c(0xFFFFEA00), c(0xFFFF9100), c(0xFF2979FF),
            c(0xFFD500F9), c(0xFF1DE9B6), c(0xFFFF4081), c(0xFFFF6E40), c(0xFF651FFF)), c(0xFF1A1A1A), c(0xFF1A1A1A)),
        lcd(0xFF1A1A1A, 0xFFFFEA00, 0xFFFF1744, KbFonts.Bangers, 0xFF1A1A1A, false),
        SliderSpec(c(0xFF1A1A1A), rainbow, c(0xFFFF4081), c(0xFF1A1A1A)),
        EqSpec(c(0x22000000), c(0xFF1A1A1A), classicButtons, c(0xFF1A1A1A), c(0x661A1A1A)),
        PlaylistSpec(c(0xFF1A1A1A), c(0xFFFFFFFF), c(0x99FFFFFF), c(0xFFFFEA00), KbFonts.Marker),
        listOf(c(0xFFFF1744), c(0xFF2979FF), c(0xFFFFEA00), c(0xFF00E676), c(0xFFD500F9)), rainbow,
        KbFonts.Marker, false,
    )

    val VINTAGE_WOOD = ThemeSpec(
        "vintage_wood", "Vintage Wood",
        ShellSpec(c(0xFF7B4A24), c(0xFFA86F3D), c(0xFF3E220E), Texture.WOOD, c(0xFFF6E6C8), c(0xFFCD7F32)),
        ButtonSpec(ButtonStyle.WOOD, mono(0xFF3A2414), c(0xFFF0C27B), c(0xFFCD7F32)),
        lcd(0xFF2A1A08, 0xFFFFC46B, 0xFFFF9F1C, KbFonts.Lcd, 0xFFCD7F32, false),
        SliderSpec(c(0xFF3E220E), listOf(c(0xFFCD7F32), c(0xFFF0C27B)), c(0xFFCD7F32), c(0xFF3E220E)),
        EqSpec(c(0x33000000), c(0xFF2A1A08), mono(0xFFCD7F32), c(0xFFF6E6C8), c(0x55F6E6C8)),
        PlaylistSpec(c(0xFF2A1A08), c(0xFFF6E6C8), c(0x99F6E6C8), c(0xFFFFC46B), FontFamily.Serif),
        listOf(c(0xFFF0C27B), c(0xFFCD7F32), c(0xFF3E220E)), listOf(c(0xFF6D3B12), c(0xFFCD7F32), c(0xFFFFC46B), c(0xFFFFF0D0)),
        FontFamily.Serif, true,
    )

    val CRYSTAL_SOUND = ThemeSpec(
        "crystal_sound", "Crystal Sound",
        ShellSpec(c(0xCCB9E8F5), c(0xEEFFFFFF), c(0xAA6FA8C0), Texture.CRYSTAL, c(0xFF0E3445), c(0xFF00BCD4)),
        ButtonSpec(ButtonStyle.CRYSTAL, listOf(c(0xFFFF8A80), c(0xFFA5D6A7), c(0xFFFFF59D), c(0xFFFFCC80), c(0xFF90CAF9),
            c(0xFFCE93D8), c(0xFF80DEEA), c(0xFFF8BBD0), c(0xFFFFAB91), c(0xFF9FA8DA)), c(0xFF0E3445), c(0x880E3445)),
        lcd(0xCC0E3445, 0xFFE0F7FA, 0xFF80DEEA, KbFonts.Lcd, 0x880E3445, false),
        SliderSpec(c(0x660E3445), listOf(c(0xFF80DEEA), c(0xFFFFFFFF)), c(0xEEFFFFFF), c(0xFF00BCD4)),
        EqSpec(c(0x55FFFFFF), c(0x660E3445), mono(0xEEFFFFFF), c(0xFF0E3445), c(0x550E3445)),
        PlaylistSpec(c(0xCC0E3445), c(0xFFE0F7FA), c(0x99E0F7FA), c(0xFF80DEEA), FontFamily.SansSerif),
        listOf(c(0xFF00BCD4), c(0xFF80DEEA), c(0xFFFFFFFF)), listOf(c(0xFF80DEEA), c(0xFFB2EBF2), c(0xFFFFFFFF), c(0xFFCE93D8)),
        KbFonts.Orbitron, false,
    )

    val INDUSTRIAL_X = ThemeSpec(
        "industrial_x", "Industrial X",
        ShellSpec(c(0xFF2E3136), c(0xFF4A4F57), c(0xFF15171A), Texture.INDUSTRIAL, c(0xFFE6E6E6), c(0xFFFF6D00)),
        ButtonSpec(ButtonStyle.METAL, mono(0xFF3C4148), c(0xFFFF6D00), c(0xFF0E0F11)),
        lcd(0xFF0E0F11, 0xFFFF9E40, 0xFFFF6D00),
        SliderSpec(c(0xFF0E0F11), listOf(c(0xFFFF6D00), c(0xFFFFAB40)), c(0xFF9E9E9E), c(0xFFFF6D00)),
        EqSpec(c(0x33000000), c(0xFF0E0F11), mono(0xFFFF6D00), c(0xFFE6E6E6), c(0x55E6E6E6)),
        PlaylistSpec(c(0xFF15171A), c(0xFFE6E6E6), c(0x99E6E6E6), c(0xFFFF6D00), FontFamily.Monospace),
        listOf(c(0xFFFF6D00), c(0xFFBDBDBD), c(0xFF616161)), listOf(c(0xFF424242), c(0xFFFF6D00), c(0xFFFFAB40), c(0xFFFFFFFF)),
        KbFonts.Bungee, true,
    )

    val COMIC_BEATS = ThemeSpec(
        "comic_beats", "Comic Beats",
        ShellSpec(c(0xFF4FC3F7), c(0xFFB3E5FC), c(0xFF0277BD), Texture.HALFTONE, c(0xFF111111), c(0xFFFF1744)),
        ButtonSpec(ButtonStyle.COMIC, listOf(c(0xFFFF1744), c(0xFF00E676), c(0xFFFFEA00), c(0xFFFF9100), c(0xFFFFFFFF),
            c(0xFFE040FB), c(0xFF1DE9B6), c(0xFFFFEA00), c(0xFFFF9100), c(0xFFFFFFFF)), c(0xFF111111), c(0xFF111111)),
        lcd(0xFFFFFDE7, 0xFF111111, 0xFFFF1744, KbFonts.Bangers, 0xFF111111, false),
        SliderSpec(c(0xFF111111), listOf(c(0xFFFF1744), c(0xFFFFEA00)), c(0xFFFFEA00), c(0xFF111111)),
        EqSpec(c(0x88FFFFFF), c(0xFF111111), listOf(c(0xFFFF1744), c(0xFFFFEA00), c(0xFF00E676)).let { l -> List(10) { l[it % 3] } }, c(0xFF111111), c(0x99111111)),
        PlaylistSpec(c(0xFFFFFDE7), c(0xFF111111), c(0x99111111), c(0xFFFF1744), KbFonts.Bangers),
        listOf(c(0xFFFF1744), c(0xFFFFEA00), c(0xFFFFFFFF)), listOf(c(0xFFFF1744), c(0xFFFFEA00), c(0xFF00E676), c(0xFF2979FF)),
        KbFonts.Bangers, false,
    )

    val GALAXY_PULSE = ThemeSpec(
        "galaxy_pulse", "Galaxy Pulse",
        ShellSpec(c(0xFF0B0623), c(0xFF2A1B5C), c(0xFF020108), Texture.GALAXY, c(0xFFE8E2FF), c(0xFF7C4DFF)),
        ButtonSpec(ButtonStyle.GLOSSY, listOf(c(0xFF7C4DFF), c(0xFF448AFF), c(0xFFE040FB), c(0xFF536DFE), c(0xFF18FFFF),
            c(0xFFB388FF), c(0xFF84FFFF), c(0xFF7C4DFF), c(0xFF536DFE), c(0xFF448AFF)), Color.White, c(0xFF020108)),
        lcd(0xFF05031A, 0xFFB388FF, 0xFF7C4DFF, KbFonts.Orbitron, 0xFF2A1B5C),
        SliderSpec(c(0xFF1A1040), listOf(c(0xFF18FFFF), c(0xFF7C4DFF), c(0xFFE040FB)), c(0xFFFFFFFF), c(0xFF7C4DFF)),
        EqSpec(c(0x227C4DFF), c(0xFF05031A), mono(0xFFB388FF), c(0xFFE8E2FF), c(0x55E8E2FF)),
        PlaylistSpec(c(0xFF05031A), c(0xFFE8E2FF), c(0x99E8E2FF), c(0xFF18FFFF), FontFamily.SansSerif),
        listOf(c(0xFF18FFFF), c(0xFF7C4DFF), c(0xFFE040FB)), listOf(c(0xFF311B92), c(0xFF7C4DFF), c(0xFF18FFFF), c(0xFFFFFFFF)),
        KbFonts.Orbitron, true,
    )

    val CANDY_POP = ThemeSpec(
        "candy_pop", "Candy Pop",
        ShellSpec(c(0xFFFFC1E3), c(0xFFFFE4F2), c(0xFFE08AB8), Texture.CANDY, c(0xFF6A1B4D), c(0xFF80DEEA)),
        ButtonSpec(ButtonStyle.GLOSSY, listOf(c(0xFFFF8FAB), c(0xFF9BE7C4), c(0xFFFFF3A3), c(0xFFFFC48C), c(0xFFA0C4FF),
            c(0xFFCDB4DB), c(0xFF8EECF5), c(0xFFFFADAD), c(0xFFFFD6A5), c(0xFFBDB2FF)), c(0xFF6A1B4D), c(0xFFE08AB8)),
        lcd(0xFFFFF0F7, 0xFFC2185B, 0xFFFF80AB, KbFonts.Pacifico, 0xFFE08AB8, false),
        SliderSpec(c(0xFFF8BBD0), listOf(c(0xFFFF8FAB), c(0xFFA0C4FF), c(0xFF9BE7C4)), c(0xFFFFFFFF), c(0xFFFF8FAB)),
        EqSpec(c(0x66FFFFFF), c(0xFFF8BBD0), listOf(c(0xFFFF8FAB), c(0xFFA0C4FF), c(0xFF9BE7C4), c(0xFFFFF3A3)).let { l -> List(10) { l[it % 4] } }, c(0xFF6A1B4D), c(0x556A1B4D)),
        PlaylistSpec(c(0xFFFFF0F7), c(0xFF6A1B4D), c(0x996A1B4D), c(0xFFFF8FAB), KbFonts.Pacifico),
        listOf(c(0xFFFF8FAB), c(0xFFA0C4FF), c(0xFF9BE7C4), c(0xFFFFD6A5)), listOf(c(0xFFFF8FAB), c(0xFFFFD6A5), c(0xFF9BE7C4), c(0xFFA0C4FF)),
        KbFonts.Pacifico, false,
    )

    val LIQUID_CHROME = ThemeSpec(
        "liquid_chrome", "Liquid Chrome",
        ShellSpec(c(0xFFB8BEC6), c(0xFFF5F7FA), c(0xFF5D646E), Texture.CHROME, c(0xFF1C2026), c(0xFF29B6F6)),
        ButtonSpec(ButtonStyle.CHROME, mono(0xFFD5DAE0), c(0xFF1C2026), c(0xFF5D646E)),
        lcd(0xFF101418, 0xFFE3F2FD, 0xFF29B6F6, KbFonts.Orbitron, 0xFF5D646E),
        SliderSpec(c(0xFF5D646E), listOf(c(0xFFFFFFFF), c(0xFF29B6F6)), c(0xFFF5F7FA), c(0xFF29B6F6)),
        EqSpec(c(0x33FFFFFF), c(0xFF3A4048), mono(0xFFE8ECF0), c(0xFF1C2026), c(0x551C2026)),
        PlaylistSpec(c(0xFF1C2026), c(0xFFE3F2FD), c(0x99E3F2FD), c(0xFF29B6F6), FontFamily.SansSerif),
        listOf(c(0xFFFFFFFF), c(0xFF9AA3AE), c(0xFF29B6F6)), listOf(c(0xFF5D646E), c(0xFFB8BEC6), c(0xFFFFFFFF), c(0xFF29B6F6)),
        KbFonts.Orbitron, false,
    )

    val DIGITAL_MATRIX = ThemeSpec(
        "digital_matrix", "Digital Matrix",
        ShellSpec(c(0xFF020A04), c(0xFF0B2A12), c(0xFF000000), Texture.MATRIX, c(0xFF00FF41), c(0xFF00FF41)),
        ButtonSpec(ButtonStyle.NEON, mono(0xFF00FF41), c(0xFF00FF41), c(0xFF00FF41)),
        lcd(0xFF000000, 0xFF00FF41, 0xFF00FF41),
        SliderSpec(c(0xFF0B2A12), listOf(c(0xFF008F11), c(0xFF00FF41)), c(0xFF00FF41), c(0xFF000000)),
        EqSpec(c(0x2200FF41), c(0xFF000000), mono(0xFF00FF41), c(0xFF00FF41), c(0x5500FF41)),
        PlaylistSpec(c(0xFF000000), c(0xFF00FF41), c(0x9900FF41), c(0xFFB9FFC8), FontFamily.Monospace),
        listOf(c(0xFF00FF41), c(0xFF008F11), c(0xFFB9FFC8)), listOf(c(0xFF003B00), c(0xFF008F11), c(0xFF00FF41), c(0xFFB9FFC8)),
        KbFonts.Lcd, true,
    )

    val SUNSET_GROOVE = ThemeSpec(
        "sunset_groove", "Sunset Groove",
        ShellSpec(c(0xFFFF6F61), c(0xFFFFB88C), c(0xFF6A1B6E), Texture.SUNSET, c(0xFFFFF3E0), c(0xFF2D1B69)),
        ButtonSpec(ButtonStyle.GLOSSY, listOf(c(0xFFFF4E50), c(0xFFF9D423), c(0xFFFC913A), c(0xFFFF6F61), c(0xFF8E44AD),
            c(0xFFC0392B), c(0xFF16A085), c(0xFFFF4E50), c(0xFFFC913A), c(0xFF8E44AD)), Color.White, c(0xFF2D1B69)),
        lcd(0xFF1B0B2E, 0xFFFFB88C, 0xFFFF6F61, KbFonts.Orbitron, 0xFF6A1B6E),
        SliderSpec(c(0xFF2D1B69), listOf(c(0xFFF9D423), c(0xFFFF4E50), c(0xFF8E44AD)), c(0xFFF9D423), c(0xFF2D1B69)),
        EqSpec(c(0x33000000), c(0xFF2D1B69), listOf(c(0xFFF9D423), c(0xFFFC913A), c(0xFFFF4E50), c(0xFF8E44AD)).let { l -> List(10) { l[it * 4 / 10] } }, c(0xFFFFF3E0), c(0x55FFF3E0)),
        PlaylistSpec(c(0xFF1B0B2E), c(0xFFFFF3E0), c(0x99FFF3E0), c(0xFFF9D423), FontFamily.SansSerif),
        listOf(c(0xFFF9D423), c(0xFFFF4E50), c(0xFF8E44AD)), listOf(c(0xFF2D1B69), c(0xFF8E44AD), c(0xFFFF4E50), c(0xFFF9D423)),
        KbFonts.Bungee, false,
    )

    val HOLOGRAPHIC = ThemeSpec(
        "holographic", "Holographic",
        ShellSpec(c(0xFFD7D2F5), c(0xFFF5F0FF), c(0xFF8C86B8), Texture.HOLO, c(0xFF231F45), c(0xFF00E5FF)),
        ButtonSpec(ButtonStyle.CRYSTAL, listOf(c(0xFFFFB3E6), c(0xFFB3FFE0), c(0xFFFFF3B3), c(0xFFFFD1B3), c(0xFFB3D9FF),
            c(0xFFD9B3FF), c(0xFFB3FFF6), c(0xFFFFB3C6), c(0xFFFFE0B3), c(0xFFC6B3FF)), c(0xFF231F45), c(0xFF8C86B8)),
        lcd(0xEE1A1638, 0xFFE0D9FF, 0xFF00E5FF, KbFonts.Orbitron, 0xFF8C86B8),
        SliderSpec(c(0x88231F45), listOf(c(0xFFFF77E9), c(0xFF77FFE4), c(0xFF77B5FF), c(0xFFFFF177)), c(0xFFFFFFFF), c(0xFF00E5FF)),
        EqSpec(c(0x55FFFFFF), c(0x88231F45), listOf(c(0xFFFF77E9), c(0xFF77FFE4), c(0xFF77B5FF), c(0xFFFFF177)).let { l -> List(10) { l[it % 4] } }, c(0xFF231F45), c(0x55231F45)),
        PlaylistSpec(c(0xEE1A1638), c(0xFFF5F0FF), c(0x99F5F0FF), c(0xFF77FFE4), FontFamily.SansSerif),
        listOf(c(0xFFFF77E9), c(0xFF77FFE4), c(0xFF77B5FF), c(0xFFFFF177)), listOf(c(0xFFFF77E9), c(0xFF77B5FF), c(0xFF77FFE4), c(0xFFFFF177)),
        KbFonts.Orbitron, false,
    )

    val ALL: List<ThemeSpec> = listOf(
        YELLOW_URBAN, CYBER_NIGHT, RED_MACHINE, ARCTIC_SOUND, ELECTRIC_RETRO, BLACK_GOLD, STREET_JUNGLE, ORANGE_ENERGY,
        BLUE_FUSION, CRAZY_ART, VINTAGE_WOOD, CRYSTAL_SOUND, INDUSTRIAL_X, COMIC_BEATS, GALAXY_PULSE, CANDY_POP,
        LIQUID_CHROME, DIGITAL_MATRIX, SUNSET_GROOVE, HOLOGRAPHIC,
    )

    fun byId(id: String): ThemeSpec? = ALL.firstOrNull { it.id == id }
}
