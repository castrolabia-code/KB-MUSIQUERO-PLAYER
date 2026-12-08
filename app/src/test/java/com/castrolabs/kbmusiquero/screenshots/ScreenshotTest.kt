package com.castrolabs.kbmusiquero.screenshots

import com.castrolabs.kbmusiquero.data.EditionStyle
import com.castrolabs.kbmusiquero.ui.components.kbShell
import com.castrolabs.kbmusiquero.ui.components.EditionLabel
import com.castrolabs.kbmusiquero.ui.components.GraffitiLogo
import com.castrolabs.kbmusiquero.ui.components.PhotoVeil
import com.castrolabs.kbmusiquero.ui.components.LocalLogoImage
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.castrolabs.kbmusiquero.audio.EqPresets
import com.castrolabs.kbmusiquero.audio.SpectrumAnalyzer
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.data.EqState
import com.castrolabs.kbmusiquero.data.PhotoMode
import com.castrolabs.kbmusiquero.data.PhotoSettings
import com.castrolabs.kbmusiquero.data.UiMode
import com.castrolabs.kbmusiquero.data.VizSettings
import com.castrolabs.kbmusiquero.playback.AudioFormatInfo
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.playback.QueueEntry
import com.castrolabs.kbmusiquero.theme.ThemeSpec
import com.castrolabs.kbmusiquero.theme.Themes
import com.castrolabs.kbmusiquero.ui.LandscapeLayout
import com.castrolabs.kbmusiquero.ui.PlayerActions
import com.castrolabs.kbmusiquero.ui.PlayerCallbacks
import com.castrolabs.kbmusiquero.ui.PortraitLayout
import com.castrolabs.kbmusiquero.ui.ThemeCard
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.viz.VizConfig
import com.castrolabs.kbmusiquero.viz.VizState
import com.castrolabs.kbmusiquero.viz.Visualizers
import org.junit.Rule
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Capturas reales renderizadas con layoutlib (Paparazzi) de los composables de producción.
 * Los datos de reproducción son de ejemplo (no hay audio en la JVM); los visualizadores se alimentan
 * con el SpectrumAnalyzer real procesando una señal sintética.
 */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = 3900, softButtons = false),
        theme = "android:Theme.Material.Light.NoActionBar",
        renderingMode = SessionParams.RenderingMode.NORMAL,
        maxPercentDifference = 1.0,
    )

    private val ui = PlayerUi(
        connected = true, isPlaying = true, state = Player.STATE_READY, title = "Ritmo de Pedro", artist = "KB Crew", album = "Yellow Urban Sessions",
        durationMs = 214_000, positionMs = 165_000, seekable = true, shuffle = true, repeatMode = Player.REPEAT_MODE_ALL,
        format = AudioFormatInfo("audio/mpeg", 44100, 2, 320_000), currentIndex = 0,
        queue = listOf("Ritmo de Pedro", "Melodía Libre", "Fiesta de Crayón", "Legado del Barrio", "Eco Berraco", "Tarde de Grafiti", "Sol de Sábado")
            .mapIndexed { i, t -> QueueEntry(i, "content://demo/$i", t, if (i % 2 == 0) "KB Crew" else "Castro Labs Band") },
    )
    private val eq = EqState(gains = EqPresets.byId("reggaeton")!!.gains, presetId = "reggaeton")
    private val nav = PlayerActions({}, {}, {}, {}, {})

    private fun settings(photo: Boolean) = AppSettings(loaded = true, viz = VizSettings(index = 0),
        photo = PhotoSettings(mode = PhotoMode.FRAME, hasPhoto = photo))

    private fun privatePhoto() = System.getProperty("kbPrivatePhoto")?.let { BitmapFactory.decodeFile(it) }

    @Composable private fun Player(theme: ThemeSpec, s: AppSettings = settings(false)) {
        CompositionLocalProvider(LocalKbTheme provides theme) {
            Box(Modifier.fillMaxSize().background(theme.shell.dark)) {
                PortraitLayout(PlayerCallbacks(), eq, s, ui, null, nav, false, compact = false) {}
            }
        }
    }

    @Test fun player_yellowUrban() = paparazzi.snapshot { Player(Themes.YELLOW_URBAN) }
    @Test fun player_cyberNight() = paparazzi.snapshot { Player(Themes.CYBER_NIGHT) }
    @Test fun player_comicBeats() = paparazzi.snapshot { Player(Themes.COMIC_BEATS) }
    @Test fun player_vintageWood() = paparazzi.snapshot { Player(Themes.VINTAGE_WOOD) }
    @Test fun player_holographic() = paparazzi.snapshot { Player(Themes.HOLOGRAPHIC) }
    @Test fun player_digitalMatrix() = paparazzi.snapshot { Player(Themes.DIGITAL_MATRIX) }

    /** Solo se ejecuta con -PkbPrivatePhoto (y opcionalmente -PkbPrivateLogo): la imagen queda en build/ y NO se versiona. */
    @Test fun player_private_pedro() {
        val bmp = privatePhoto() ?: return
        val logo = System.getProperty("kbPrivateLogo")?.let { BitmapFactory.decodeFile(it) }?.asImageBitmap()
        val s = settings(true).let { it.copy(photo = it.photo.copy(overlay = true)) }
        paparazzi.snapshot {
            CompositionLocalProvider(LocalKbTheme provides Themes.YELLOW_URBAN, LocalLogoImage provides logo) {
                Box(Modifier.fillMaxSize().background(Themes.YELLOW_URBAN.shell.dark)) {
                    PortraitLayout(PlayerCallbacks(), eq, s, ui, bmp, nav, false, compact = false) {}
                    PhotoVeil(bmp, s.photo)
                }
            }
        }
    }

    /** Logotipo "MUSIQUERO" en los 20 temas (emblema vectorial por defecto): verificación visual de legibilidad. */
    @Test fun logos_all20() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenHeight = 3100, softButtons = false))
        paparazzi.snapshot {
            Column(Modifier.fillMaxSize().background(Color(0xFF202020)).padding(6.dp)) {
                Themes.ALL.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { t ->
                            CompositionLocalProvider(LocalKbTheme provides t) {
                                Column(Modifier.weight(1f).padding(4.dp).kbShell(t, 1).padding(10.dp)) {
                                    GraffitiLogo()
                                    EditionLabel(EditionStyle())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun player_landscape() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_C.copy(softButtons = false))
        paparazzi.snapshot {
            CompositionLocalProvider(LocalKbTheme provides Themes.YELLOW_URBAN) {
                Box(Modifier.fillMaxSize().background(Themes.YELLOW_URBAN.shell.dark)) {
                    LandscapeLayout(PlayerCallbacks(), eq, settings(false), ui, null, nav, false) {}
                }
            }
        }
    }

    @Test fun player_compactAndCar() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(softButtons = false))
        paparazzi.snapshot {
            CompositionLocalProvider(LocalKbTheme provides Themes.SUNSET_GROOVE) {
                Box(Modifier.fillMaxSize().background(Themes.SUNSET_GROOVE.shell.dark)) {
                    PortraitLayout(PlayerCallbacks(), eq, settings(false).copy(uiMode = UiMode.COMPACT), ui, null, nav, false, compact = true) {}
                }
            }
        }
    }

    @Test fun themes_all20() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenHeight = 3900, softButtons = false))
        paparazzi.snapshot {
            Column(Modifier.fillMaxSize().background(Color(0xFF1A1A1A)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Themes.ALL.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { t -> Box(Modifier.weight(1f)) { ThemeCard(t, t.id == "yellow_urban") {} } }
                        repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    @Test fun visualizers_all20() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(screenHeight = 3400, softButtons = false))
        // Señal sintética: graves + 1 kHz + 5 kHz + ruido, analizada por el SpectrumAnalyzer real
        val sr = 44100; val a = SpectrumAnalyzer(); val rnd = Random(3)
        repeat(30) { f ->
            val l = FloatArray(a.fftSize) { i -> val t = (f * 735 + i).toDouble() / sr
                (0.45 * sin(2 * PI * 60 * t) + 0.25 * sin(2 * PI * 1000 * t) + 0.12 * sin(2 * PI * 5000 * t) + (rnd.nextFloat() - .5f) * 0.08).toFloat() }
            val r = FloatArray(a.fftSize) { i -> l[i] * 0.7f + 0.2f * sin(2 * PI * 440 * (f * 735 + i) / sr).toFloat() }
            a.analyze(l, r, sr, 1 / 60f)
        }
        a.frame.beat = true
        val pal = Themes.YELLOW_URBAN.vizPalette
        paparazzi.snapshot {
            Column(Modifier.fillMaxSize().background(Color(0xFF111111)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until Visualizers.COUNT).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { idx ->
                            Box(Modifier.width(196.dp).height(118.dp).background(Color(0xFF0B0A12))) {
                                val st = VizState()
                                Canvas(Modifier.fillMaxSize().clipToBounds()) { repeat(20) { Visualizers.draw(idx, this, a.frame, pal, VizConfig(quality = 2), st, 1 / 60f) } }
                                Text("${idx + 1}. ${Visualizers.NAMES[idx]}", Modifier.padding(4.dp), color = Color.White, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
