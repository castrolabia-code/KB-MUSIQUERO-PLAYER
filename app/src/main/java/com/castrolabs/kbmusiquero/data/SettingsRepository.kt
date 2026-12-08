package com.castrolabs.kbmusiquero.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.kbDataStore: DataStore<Preferences> by preferencesDataStore(name = "kb_settings")

/** Persistencia local (DataStore). Nada sale del dispositivo. */
class SettingsRepository(private val context: Context) {
    companion object {
        /** Volumen inicial del reproductor: 50 % para evitar saturación en auriculares/parlantes. */
        const val DEFAULT_VOLUME = 0.5f
    }

    private val ds get() = context.kbDataStore

    private object K {
        val theme = stringPreferencesKey("theme")
        val edText = stringPreferencesKey("ed_text"); val edFont = intPreferencesKey("ed_font")
        val edSize = floatPreferencesKey("ed_size"); val edColor = longPreferencesKey("ed_color")
        val edAlign = stringPreferencesKey("ed_align"); val edX = floatPreferencesKey("ed_x"); val edY = floatPreferencesKey("ed_y")
        val edShadow = booleanPreferencesKey("ed_shadow"); val edOutline = booleanPreferencesKey("ed_outline")
        val edRainbow = booleanPreferencesKey("ed_rainbow")
        val phMode = stringPreferencesKey("v2_ph_mode"); val phHas = booleanPreferencesKey("ph_has"); val phVer = longPreferencesKey("ph_ver")
        val phZoom = floatPreferencesKey("ph_zoom"); val phX = floatPreferencesKey("ph_x"); val phY = floatPreferencesKey("ph_y")
        val phRot = floatPreferencesKey("ph_rot"); val phBri = floatPreferencesKey("ph_bri"); val phCon = floatPreferencesKey("ph_con")
        val phSat = floatPreferencesKey("ph_sat"); val phOp = floatPreferencesKey("ph_op"); val shellOp = floatPreferencesKey("shell_op")
        val panelOp = floatPreferencesKey("panel_op"); val phBlur = floatPreferencesKey("ph_blur"); val phFilter = intPreferencesKey("ph_filter")
        val phLayer = booleanPreferencesKey("ph_layer")
        val eqOn = booleanPreferencesKey("eq_on"); val eqGains = stringPreferencesKey("eq_gains"); val eqBass = floatPreferencesKey("eq_bass")
        val eqTreble = floatPreferencesKey("eq_treble"); val eqPreset = stringPreferencesKey("eq_preset"); val eqCustom = stringPreferencesKey("eq_custom")
        val vzIdx = intPreferencesKey("vz_idx"); val vzSens = floatPreferencesKey("vz_sens"); val vzSpeed = floatPreferencesKey("vz_speed")
        val vzInt = floatPreferencesKey("vz_int"); val vzSmooth = floatPreferencesKey("vz_smooth"); val vzDens = floatPreferencesKey("vz_dens")
        val vzSync = intPreferencesKey("vz_sync"); val vzCustom = booleanPreferencesKey("vz_custom")
        val vzA = longPreferencesKey("vz_a"); val vzB = longPreferencesKey("vz_b")
        val quality = stringPreferencesKey("quality"); val haptics = booleanPreferencesKey("haptics"); val splash = booleanPreferencesKey("splash")
        val uiMode = stringPreferencesKey("ui_mode"); val remaining = booleanPreferencesKey("remaining")
        val eqExp = booleanPreferencesKey("eq_exp"); val plExp = booleanPreferencesKey("pl_exp")
        val favs = stringSetPreferencesKey("favs"); val customThemes = stringPreferencesKey("custom_themes")
        val queue = stringPreferencesKey("queue"); val queueIdx = intPreferencesKey("queue_idx"); val queuePos = longPreferencesKey("queue_pos")
        val shuffle = booleanPreferencesKey("shuffle"); val repeat = intPreferencesKey("repeat"); val speed = floatPreferencesKey("speed")
        // "volume2": el volumen por defecto pasó a 50 % (v0.1.1); se ignora el valor anterior al 100 %.
        val volume = floatPreferencesKey("volume2")
        val ovOn = booleanPreferencesKey("ov_on"); val ovOp = floatPreferencesKey("ov_op"); val ovArea = stringPreferencesKey("ov_area")
        val ovFade = booleanPreferencesKey("ov_fade"); val ovAll = booleanPreferencesKey("ov_all")
        val lgHas = booleanPreferencesKey("lg_has"); val lgVer = longPreferencesKey("lg_ver"); val lgMain = booleanPreferencesKey("lg_main")
        val lgShow = booleanPreferencesKey("lg_show"); val lgZoom = floatPreferencesKey("lg_zoom"); val lgY = floatPreferencesKey("lg_y")
        val privSeeded = booleanPreferencesKey("priv_seeded")
    }

    val settings: Flow<AppSettings> = ds.data.map { p -> read(p) }

    private fun floats(s: String?): FloatArray =
        s?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 10 }?.toFloatArray() ?: FloatArray(10)
    private fun FloatArray.csv() = joinToString(",")
    private inline fun <reified E : Enum<E>> enumOf(s: String?, def: E): E = s?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: def

    private fun read(p: Preferences): AppSettings {
        val d = AppSettings(); val de = d.edition; val dp = d.photo; val dv = d.viz
        return AppSettings(
            themeId = p[K.theme] ?: d.themeId,
            edition = EditionStyle(
                text = p[K.edText] ?: de.text, fontIndex = p[K.edFont] ?: de.fontIndex, sizeSp = p[K.edSize] ?: de.sizeSp,
                color = (p[K.edColor] ?: de.color).let { if (it == 0xFF2B2118) 0L else it }, /* antiguo valor por defecto → automático */ align = enumOf(p[K.edAlign], de.align), offsetX = p[K.edX] ?: 0f,
                offsetY = p[K.edY] ?: 0f, shadow = p[K.edShadow] ?: de.shadow, outline = p[K.edOutline] ?: de.outline,
                rainbow = p[K.edRainbow] ?: de.rainbow,
            ),
            photo = PhotoSettings(
                mode = enumOf(p[K.phMode], dp.mode), hasPhoto = p[K.phHas] ?: false, version = p[K.phVer] ?: 0,
                zoom = p[K.phZoom] ?: 1f, offsetX = p[K.phX] ?: 0f, offsetY = p[K.phY] ?: 0f, rotation = p[K.phRot] ?: 0f,
                brightness = p[K.phBri] ?: 0f, contrast = p[K.phCon] ?: 1f, saturation = p[K.phSat] ?: 1f,
                photoOpacity = p[K.phOp] ?: 1f, shellOpacity = p[K.shellOp] ?: 1f, panelOpacity = p[K.panelOp] ?: dp.panelOpacity,
                backgroundBlur = p[K.phBlur] ?: 0f, filter = p[K.phFilter] ?: 0, contrastLayer = p[K.phLayer] ?: true,
                overlay = p[K.ovOn] ?: dp.overlay, overlayOpacity = p[K.ovOp] ?: dp.overlayOpacity,
                overlayArea = enumOf(p[K.ovArea], dp.overlayArea), overlayFade = p[K.ovFade] ?: dp.overlayFade,
                overlayAllScreens = p[K.ovAll] ?: dp.overlayAllScreens,
            ),
            logo = LogoSettings(
                hasImage = p[K.lgHas] ?: false, version = p[K.lgVer] ?: 0, useMainPhoto = p[K.lgMain] ?: false,
                showImage = p[K.lgShow] ?: true, zoom = p[K.lgZoom] ?: 1f, offsetY = p[K.lgY] ?: d.logo.offsetY,
            ),
            eq = EqState(
                enabled = p[K.eqOn] ?: true, gains = floats(p[K.eqGains]), bass = p[K.eqBass] ?: 0f,
                treble = p[K.eqTreble] ?: 0f, presetId = p[K.eqPreset] ?: "flat", customGains = floats(p[K.eqCustom]),
            ),
            viz = VizSettings(
                index = p[K.vzIdx] ?: 0, sensitivity = p[K.vzSens] ?: 1f, speed = p[K.vzSpeed] ?: 1f,
                intensity = p[K.vzInt] ?: 1f, smoothing = p[K.vzSmooth] ?: dv.smoothing, density = p[K.vzDens] ?: 1f,
                syncMs = p[K.vzSync] ?: dv.syncMs, customColors = p[K.vzCustom] ?: false,
                colorA = p[K.vzA] ?: dv.colorA, colorB = p[K.vzB] ?: dv.colorB,
            ),
            quality = enumOf(p[K.quality], d.quality), haptics = p[K.haptics] ?: true, splash = p[K.splash] ?: true,
            uiMode = enumOf(p[K.uiMode], d.uiMode), showRemaining = p[K.remaining] ?: false,
            eqExpanded = p[K.eqExp] ?: true, playlistExpanded = p[K.plExp] ?: true,
            favorites = p[K.favs] ?: emptySet(), customThemesJson = p[K.customThemes] ?: "[]",
            privateSeeded = p[K.privSeeded] ?: false, loaded = true,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    private suspend fun edit(block: (MutablePreferences) -> Unit) { ds.edit { block(it) } }

    suspend fun setTheme(id: String) = edit { it[K.theme] = id }
    suspend fun setCustomThemes(json: String) = edit { it[K.customThemes] = json }

    suspend fun setEdition(e: EditionStyle) = edit {
        it[K.edText] = e.text.take(40); it[K.edFont] = e.fontIndex; it[K.edSize] = e.sizeSp; it[K.edColor] = e.color
        it[K.edAlign] = e.align.name; it[K.edX] = e.offsetX; it[K.edY] = e.offsetY; it[K.edShadow] = e.shadow
        it[K.edOutline] = e.outline; it[K.edRainbow] = e.rainbow
    }

    suspend fun setPhoto(ph: PhotoSettings) = edit {
        it[K.phMode] = ph.mode.name; it[K.phHas] = ph.hasPhoto; it[K.phVer] = ph.version; it[K.phZoom] = ph.zoom
        it[K.phX] = ph.offsetX; it[K.phY] = ph.offsetY; it[K.phRot] = ph.rotation; it[K.phBri] = ph.brightness
        it[K.phCon] = ph.contrast; it[K.phSat] = ph.saturation; it[K.phOp] = ph.photoOpacity; it[K.shellOp] = ph.shellOpacity
        it[K.panelOp] = ph.panelOpacity; it[K.phBlur] = ph.backgroundBlur; it[K.phFilter] = ph.filter; it[K.phLayer] = ph.contrastLayer
        it[K.ovOn] = ph.overlay; it[K.ovOp] = ph.overlayOpacity; it[K.ovArea] = ph.overlayArea.name; it[K.ovFade] = ph.overlayFade
        it[K.ovAll] = ph.overlayAllScreens
    }

    suspend fun setLogo(l: LogoSettings) = edit {
        it[K.lgHas] = l.hasImage; it[K.lgVer] = l.version; it[K.lgMain] = l.useMainPhoto; it[K.lgShow] = l.showImage
        it[K.lgZoom] = l.zoom; it[K.lgY] = l.offsetY
    }

    suspend fun setPrivateSeeded() = edit { it[K.privSeeded] = true }

    suspend fun setEq(e: EqState) = edit {
        it[K.eqOn] = e.enabled; it[K.eqGains] = e.gains.csv(); it[K.eqBass] = e.bass; it[K.eqTreble] = e.treble
        it[K.eqPreset] = e.presetId; it[K.eqCustom] = e.customGains.csv()
    }

    suspend fun setViz(v: VizSettings) = edit {
        it[K.vzIdx] = v.index; it[K.vzSens] = v.sensitivity; it[K.vzSpeed] = v.speed; it[K.vzInt] = v.intensity
        it[K.vzSmooth] = v.smoothing; it[K.vzDens] = v.density; it[K.vzSync] = v.syncMs; it[K.vzCustom] = v.customColors
        it[K.vzA] = v.colorA; it[K.vzB] = v.colorB
    }

    suspend fun setGeneral(s: AppSettings) = edit {
        it[K.quality] = s.quality.name; it[K.haptics] = s.haptics; it[K.splash] = s.splash; it[K.uiMode] = s.uiMode.name
        it[K.remaining] = s.showRemaining; it[K.eqExp] = s.eqExpanded; it[K.plExp] = s.playlistExpanded
    }

    suspend fun toggleFavorite(uri: String) = edit {
        val cur = it[K.favs] ?: emptySet()
        it[K.favs] = if (uri in cur) cur - uri else cur + uri
    }

    suspend fun resetAll() = edit { p ->
        val q = p[K.queue]; val qi = p[K.queueIdx]; val qp = p[K.queuePos]; val seeded = p[K.privSeeded]
        p.clear()
        if (seeded != null) p[K.privSeeded] = seeded
        if (q != null) p[K.queue] = q
        if (qi != null) p[K.queueIdx] = qi
        if (qp != null) p[K.queuePos] = qp
    }

    // --- Estado de reproducción persistente ---
    data class SavedQueue(val json: String, val index: Int, val positionMs: Long, val shuffle: Boolean, val repeat: Int, val speed: Float, val volume: Float)

    suspend fun saveQueue(q: SavedQueue) = edit {
        it[K.queue] = q.json; it[K.queueIdx] = q.index; it[K.queuePos] = q.positionMs
        it[K.shuffle] = q.shuffle; it[K.repeat] = q.repeat; it[K.speed] = q.speed; it[K.volume] = q.volume
    }

    suspend fun loadQueue(): SavedQueue? {
        val p = ds.data.first()
        val json = p[K.queue] ?: return null
        return SavedQueue(json, p[K.queueIdx] ?: 0, p[K.queuePos] ?: 0, p[K.shuffle] ?: false, p[K.repeat] ?: 0,
            p[K.speed] ?: 1f, p[K.volume] ?: DEFAULT_VOLUME)
    }
}
