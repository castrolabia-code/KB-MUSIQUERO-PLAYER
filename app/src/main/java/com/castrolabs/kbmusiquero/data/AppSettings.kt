package com.castrolabs.kbmusiquero.data

enum class PhotoMode { FRAME, BACKGROUND, BOTH, OFF, ALBUM_ART }
enum class GraphicsQuality(val fps: Int) { LOW(30), BALANCED(60), HIGH(60) }
enum class UiMode { FULL, COMPACT, CAR }
enum class TextAlignOpt { START, CENTER, END }
/** Zona que cubre la foto en modo transparencia (velo sobre toda la app). */
enum class OverlayArea { FULL, TOP_HALF, TOP_THIRD }

data class EditionStyle(
    val text: String = "Versión Pedro",
    val fontIndex: Int = 1,            // índice en KbFonts.EDITION
    val sizeSp: Float = 22f,
    /** 0 = automático: el color más legible para el tema actual. */
    val color: Long = 0L,
    val align: TextAlignOpt = TextAlignOpt.CENTER,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val shadow: Boolean = true,
    val outline: Boolean = false,
    val rainbow: Boolean = false,
)

data class PhotoSettings(
    /** Por defecto la foto NO aparece como recuadro/ícono: se ve como velo (transparencia). El recuadro muestra portadas. */
    val mode: PhotoMode = PhotoMode.ALBUM_ART,
    val hasPhoto: Boolean = false,
    val version: Long = 0,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f,
    val brightness: Float = 0f,   // -1..1
    val contrast: Float = 1f,     // 0.5..2
    val saturation: Float = 1f,   // 0..2
    val photoOpacity: Float = 1f,
    val shellOpacity: Float = 1f,
    val panelOpacity: Float = 0.92f,
    val backgroundBlur: Float = 0f, // 0..1
    val filter: Int = 0,
    val contrastLayer: Boolean = true,
    /** Velo: la foto se dibuja ENCIMA de toda la interfaz con transparencia (no bloquea los toques). */
    val overlay: Boolean = true,
    val overlayOpacity: Float = 0.28f,
    val overlayArea: OverlayArea = OverlayArea.FULL,
    val overlayFade: Boolean = true,
    val overlayAllScreens: Boolean = true,
)

/** Logotipo "MUSIQUERO": imagen circular propia (o la foto principal) + palabra. */
data class LogoSettings(
    val hasImage: Boolean = false,
    val version: Long = 0,
    val useMainPhoto: Boolean = false,
    val showImage: Boolean = true,
    val zoom: Float = 1f,
    val offsetY: Float = -0.35f,
)

data class EqState(
    val enabled: Boolean = true,
    val gains: FloatArray = FloatArray(10),
    val bass: Float = 0f,
    val treble: Float = 0f,
    val presetId: String = "flat",
    val customGains: FloatArray = FloatArray(10),
)

data class VizSettings(
    val index: Int = 0,
    val sensitivity: Float = 1f,
    val speed: Float = 1f,
    val intensity: Float = 1f,
    val smoothing: Float = 0.6f,
    val density: Float = 1f,
    val syncMs: Int = 250,
    val customColors: Boolean = false,
    val colorA: Long = 0xFFFF3B30,
    val colorB: Long = 0xFF34C759,
)

enum class PlayMode { MUSIC, RADIO }
enum class RadioStyle { VINTAGE, DIGITAL }
/** Apariencia del receptor: hereda el tema actual o usa un acabado propio de la radio. */
enum class RadioLook { FOLLOW_THEME, WALNUT, BRUSHED_STEEL }

/** Ajustes del modo radio: independientes de los del reproductor (EQ, visualizador, estilo, red). */
data class RadioSettings(
    val mode: PlayMode = PlayMode.MUSIC,
    val style: RadioStyle = RadioStyle.VINTAGE,
    val look: RadioLook = RadioLook.FOLLOW_THEME,
    val band: String = "FM",
    /** false = el EQ es compartido con el reproductor; true = la radio tiene su propio EQ. */
    val eqIndependent: Boolean = false,
    val eq: EqState = EqState(),
    val vizIndex: Int = 3,
    val connectTimeoutS: Int = 10,
    val readTimeoutS: Int = 20,
    val maxRetries: Int = 5,
    val wifiOnly: Boolean = false,
    val mobileWarning: Boolean = true,
    /** Transición visual de ~250 ms al cambiar PLAYER ⇄ RADIO (se puede desactivar). */
    val modeAnimation: Boolean = true,
    /** Sonido de clic del sistema al pulsar el selector de modo (respeta la configuración del teléfono). */
    val clickSound: Boolean = false,
)

data class AppSettings(
    val themeId: String = "yellow_urban",
    val edition: EditionStyle = EditionStyle(),
    val photo: PhotoSettings = PhotoSettings(),
    val logo: LogoSettings = LogoSettings(),
    val eq: EqState = EqState(),
    val viz: VizSettings = VizSettings(),
    val quality: GraphicsQuality = GraphicsQuality.BALANCED,
    val haptics: Boolean = true,
    val splash: Boolean = true,
    val uiMode: UiMode = UiMode.FULL,
    val showRemaining: Boolean = false,
    val eqExpanded: Boolean = true,
    val playlistExpanded: Boolean = true,
    val favorites: Set<String> = emptySet(),
    val customThemesJson: String = "[]",
    val privateSeeded: Boolean = false,
    val radio: RadioSettings = RadioSettings(),
    val loaded: Boolean = false,
)
