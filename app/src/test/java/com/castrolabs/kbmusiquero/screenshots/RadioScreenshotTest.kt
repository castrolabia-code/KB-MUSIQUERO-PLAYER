package com.castrolabs.kbmusiquero.screenshots

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.android.resources.ScreenOrientation
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.data.EqState
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.data.RadioLook
import com.castrolabs.kbmusiquero.data.RadioSettings
import com.castrolabs.kbmusiquero.data.RadioStyle
import com.castrolabs.kbmusiquero.playback.EngineState
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.playback.RadioErrorKind
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.FactoryCatalog
import com.castrolabs.kbmusiquero.radio.LiveMeta
import com.castrolabs.kbmusiquero.radio.RadioLibrary
import com.castrolabs.kbmusiquero.radio.RadioStatus
import com.castrolabs.kbmusiquero.radio.RbParser
import com.castrolabs.kbmusiquero.radio.StreamKind
import com.castrolabs.kbmusiquero.theme.ThemeSpec
import com.castrolabs.kbmusiquero.theme.Themes
import com.castrolabs.kbmusiquero.ui.SearchUi
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.ModeSelector
import com.castrolabs.kbmusiquero.ui.radio.LibTab
import com.castrolabs.kbmusiquero.ui.radio.LibraryCallbacks
import com.castrolabs.kbmusiquero.ui.radio.RadioCallbacks
import com.castrolabs.kbmusiquero.ui.radio.RadioLibraryScreen
import com.castrolabs.kbmusiquero.ui.radio.RadioScreenContent
import com.castrolabs.kbmusiquero.ui.radio.RadioSearchScreen
import com.castrolabs.kbmusiquero.ui.radio.RadioSettingsCallbacks
import com.castrolabs.kbmusiquero.ui.radio.RadioSettingsScreen
import com.castrolabs.kbmusiquero.ui.radio.RadioView
import com.castrolabs.kbmusiquero.ui.radio.SearchCallbacks
import com.castrolabs.kbmusiquero.ui.radio.StationEditorForm
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Capturas del modo RADIO renderizadas con layoutlib (Paparazzi) a partir de los composables de producción.
 * Son ESTADOS DE EJEMPLO para revisar el diseño: en la JVM no hay red ni audio, así que estado, metadatos y
 * bytes se fijan a mano. No prueban que una emisora funcione (eso está en RADIO_VALIDATION_REPORT.md).
 */
class RadioScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false),
        theme = "android:Theme.Material.Light.NoActionBar",
        renderingMode = SessionParams.RenderingMode.NORMAL,
        maxPercentDifference = 1.0,
    )

    private val catalog = FactoryCatalog.parse(listOf("src/main/assets/radio/default_stations.json", "app/src/main/assets/radio/default_stations.json")
        .map(::File).first { it.exists() }.readText())
    private val lib = RadioLibrary.mergeCatalog(null, catalog)
        .let { l -> l.stations.take(4).fold(l) { acc, s -> acc.toggleFavorite(s.id) } }
        .let { it.setGroup(it.stations[0].id, "Noticias").setGroup(it.stations[1].id, "Noticias").played(it.stations[5].id).played(it.stations[2].id) }
    private val fm = lib.bandStations(Band.FM)[3]
    private val eq = EqState()

    private fun engine(status: RadioStatus = RadioStatus.PLAYING, meta: LiveMeta = LiveMeta(), err: RadioErrorKind = RadioErrorKind.NONE) = EngineState(
        mode = PlayMode.RADIO, status = status, station = fm, meta = meta, error = err,
        errorDetail = if (err == RadioErrorKind.HTTP) "HTTP 404" else null, attempt = if (status == RadioStatus.RECONNECTING) 2 else 0, maxAttempts = 5,
        resolvedKind = StreamKind.AUDIO, contentType = "audio/mpeg", sessionBytes = 3_400_000, network = "Wi-Fi",
    )

    private fun settings(style: RadioStyle, look: RadioLook = RadioLook.FOLLOW_THEME) =
        AppSettings(loaded = true, radio = RadioSettings(mode = PlayMode.RADIO, style = style, look = look))

    @Composable private fun Radio(theme: ThemeSpec, v: RadioView) {
        CompositionLocalProvider(LocalKbTheme provides theme) { RadioScreenContent(v, RadioCallbacks()) }
    }

    private fun view(style: RadioStyle, e: EngineState = engine(), look: RadioLook = RadioLook.FOLLOW_THEME, bankB: Boolean = false) =
        RadioView(settings(style, look), e, lib, PlayerUi(), eq, Band.FM, bankB = bankB, reducedMotion = true)

    @Test fun radio_vintage() = paparazzi.snapshot { Radio(Themes.VINTAGE_WOOD, view(RadioStyle.VINTAGE, look = RadioLook.WALNUT)) }

    @Test fun radio_vintage_yellowUrban() = paparazzi.snapshot {
        Radio(Themes.YELLOW_URBAN, view(RadioStyle.VINTAGE, engine(meta = LiveMeta(icyName = fm.name, icyBitrate = 128))))
    }

    @Test fun radio_digital() = paparazzi.snapshot {
        Radio(Themes.CYBER_NIGHT, view(RadioStyle.DIGITAL, engine(meta = LiveMeta(title = "Título de ejemplo", artist = "Artista de ejemplo", icyBitrate = 128)), bankB = true))
    }

    @Test fun radio_digital_steel() = paparazzi.snapshot { Radio(Themes.DIGITAL_MATRIX, view(RadioStyle.DIGITAL, look = RadioLook.BRUSHED_STEEL)) }

    @Test fun radio_errors() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenHeight = 2340 * 2, softButtons = false))
        paparazzi.snapshot {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { Radio(Themes.YELLOW_URBAN, view(RadioStyle.DIGITAL, engine(RadioStatus.RECONNECTING, err = RadioErrorKind.TIMEOUT))) }
                Box(Modifier.weight(1f)) { Radio(Themes.COMIC_BEATS, view(RadioStyle.VINTAGE, engine(RadioStatus.ERROR, err = RadioErrorKind.HTTP))) }
            }
        }
    }

    @Test fun radio_landscape() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenWidth = 2340, screenHeight = 1080, orientation = ScreenOrientation.LANDSCAPE, softButtons = false))
        paparazzi.snapshot { Radio(Themes.VINTAGE_WOOD, view(RadioStyle.VINTAGE, look = RadioLook.WALNUT)) }
    }

    @Test fun radio_tablet() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_C.copy(softButtons = false))
        paparazzi.snapshot { Radio(Themes.HOLOGRAPHIC, view(RadioStyle.DIGITAL)) }
    }

    @Test fun radio_tablet_portrait() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_C.copy(screenWidth = 1800, screenHeight = 2560, orientation = ScreenOrientation.PORTRAIT, softButtons = false))
        paparazzi.snapshot { Radio(Themes.VINTAGE_WOOD, view(RadioStyle.VINTAGE)) }
    }

    @Composable private fun Themed(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalKbTheme provides Themes.YELLOW_URBAN) { content() }

    @Test fun library_all() = paparazzi.snapshot { Themed { RadioLibraryScreen(lib, engine(), LibraryCallbacks()) } }
    @Test fun library_memories() = paparazzi.snapshot { Themed { RadioLibraryScreen(lib, engine(), LibraryCallbacks(), LibTab.MEMORIES) } }
    @Test fun library_favorites() = paparazzi.snapshot { Themed { RadioLibraryScreen(lib, engine(), LibraryCallbacks(), LibTab.FAVORITES) } }

    @Test fun search() {
        val json = javaClass.classLoader!!.getResource("radio/rb_search.json")!!.readText()
        val ui = SearchUi(results = RbParser.stations(json), searched = true)
        paparazzi.snapshot { Themed { RadioSearchScreen(ui, lib, EngineState(mode = PlayMode.RADIO), SearchCallbacks()) } }
    }

    @Test fun add_station() = paparazzi.snapshot {
        Themed {
            Box(Modifier.fillMaxSize().background(Color(0xFF111111)).padding(8.dp)) {
                StationEditorForm(null, EngineState(), {}, {}, { _, _ -> null }, {}, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    @Test fun settings_radio() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenHeight = 4200, softButtons = false))
        // Registro de resultados vacío: en la JVM no hay Activity; los selectores de archivos (SAF) no se abren en la captura.
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) = Unit
            }
        }
        paparazzi.snapshot {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                Themed { RadioSettingsScreen(RadioSettings(mode = PlayMode.RADIO), RadioSettingsCallbacks()) }
            }
        }
    }

    @Test fun mode_selector_states() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenHeight = 1300, softButtons = false))
        paparazzi.snapshot {
            Column(Modifier.fillMaxSize().background(Color(0xFF1A1A1A)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Themes.YELLOW_URBAN, Themes.CYBER_NIGHT, Themes.VINTAGE_WOOD, Themes.COMIC_BEATS).forEach { t ->
                    CompositionLocalProvider(LocalKbTheme provides t) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.shell.base).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ModeSelector(PlayMode.MUSIC, {}, {}, animate = false)
                            ModeSelector(PlayMode.RADIO, {}, {}, animate = false)
                        }
                    }
                }
            }
        }
    }
}
