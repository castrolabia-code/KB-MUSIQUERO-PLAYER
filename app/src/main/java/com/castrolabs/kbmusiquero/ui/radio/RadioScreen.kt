package com.castrolabs.kbmusiquero.ui.radio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.withFrameNanos
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.audio.AudioTap
import com.castrolabs.kbmusiquero.audio.SpectrumAnalyzer
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.data.EqState
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.data.RadioLook
import com.castrolabs.kbmusiquero.data.RadioStyle
import com.castrolabs.kbmusiquero.playback.EngineState
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.playback.RadioErrorKind
import com.castrolabs.kbmusiquero.playback.StationBadge
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.DataUsage
import com.castrolabs.kbmusiquero.radio.RadioLibrary
import com.castrolabs.kbmusiquero.radio.RadioStatus
import com.castrolabs.kbmusiquero.radio.Station
import com.castrolabs.kbmusiquero.theme.ThemeSpec
import com.castrolabs.kbmusiquero.ui.EqPanel
import com.castrolabs.kbmusiquero.ui.PlayerCallbacks
import com.castrolabs.kbmusiquero.ui.components.EditionLabel
import com.castrolabs.kbmusiquero.ui.components.GraffitiLogo
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.LocalQuality
import com.castrolabs.kbmusiquero.ui.components.ModeSelector
import com.castrolabs.kbmusiquero.ui.components.PanelHeader
import com.castrolabs.kbmusiquero.ui.components.Signature
import com.castrolabs.kbmusiquero.ui.components.VisualizerView
import com.castrolabs.kbmusiquero.ui.components.darken
import com.castrolabs.kbmusiquero.ui.components.kbInset
import com.castrolabs.kbmusiquero.ui.components.kbShell
import com.castrolabs.kbmusiquero.ui.components.lighten
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

/** Todo lo que la pantalla de radio necesita para dibujarse (sin estado propio: testeable con Paparazzi). */
data class RadioView(
    val s: AppSettings,
    val engine: EngineState,
    val lib: RadioLibrary,
    val ui: PlayerUi,
    val eq: EqState,
    val band: Band,
    val bankB: Boolean = false,
    val eqOpen: Boolean = false,
    /** Monótono (elapsedRealtime) para el contador del temporizador; en capturas se fija. */
    val nowElapsed: Long = 0,
    val reducedMotion: Boolean = false,
)

data class RadioCallbacks(
    val toggleMode: () -> Unit = {},
    val modeSettings: () -> Unit = {},
    val play: (String) -> Unit = {},
    val playCurrent: () -> Unit = {},
    val stop: () -> Unit = {},
    val retry: () -> Unit = {},
    val step: (Int) -> Unit = {},
    val setBand: (Band) -> Unit = {},
    val setBank: (Boolean) -> Unit = {},
    val toggleFavorite: (String) -> Unit = {},
    val assignMemory: (Int, String) -> Unit = { _, _ -> },
    val openLibrary: () -> Unit = {},
    val openSearch: () -> Unit = {},
    val openAdd: () -> Unit = {},
    val openSettings: () -> Unit = {},
    val openDiagnostics: () -> Unit = {},
    val openViz: () -> Unit = {},
    val toggleEq: () -> Unit = {},
    val setVolume: (Float) -> Unit = {},
    val sleep: (Int) -> Unit = {},
    val setVizIndex: (Int) -> Unit = {},
    val player: PlayerCallbacks = PlayerCallbacks(),
)

/** Paleta del receptor: hereda el tema o usa un acabado propio (nogal / acero). */
data class ReceiverLook(val body: List<Color>, val dialBg: Color, val dialInk: Color, val dialDim: Color, val needle: Color, val frame: Color, val label: Color)

fun receiverLook(theme: ThemeSpec, look: RadioLook): ReceiverLook = when (look) {
    RadioLook.WALNUT -> ReceiverLook(listOf(Color(0xFF6D4524), Color(0xFF4A2C14), Color(0xFF2F1A0B)), Color(0xFFF3E5C0), Color(0xFF3B2A1A),
        Color(0xFF8D7A5E), Color(0xFFD32F2F), Color(0xFFC9A04A), Color(0xFFF3E5C0))
    RadioLook.BRUSHED_STEEL -> ReceiverLook(listOf(Color(0xFFCFD5DB), Color(0xFF9EA6AE), Color(0xFF707880)), Color(0xFF0E1216), Color(0xFFE0F2F1),
        Color(0xFF7F9A98), Color(0xFFFF6E40), Color(0xFF2B3036), Color(0xFF101418))
    RadioLook.FOLLOW_THEME -> ReceiverLook(listOf(theme.shell.light, theme.shell.base, theme.shell.dark), theme.display.bg, theme.display.text,
        theme.display.dim, Color(0xFFFF3D00), theme.display.frame, theme.shell.ink)
}

@Composable
fun RadioScreenContent(v: RadioView, cb: RadioCallbacks) {
    val theme = LocalKbTheme.current
    Box(Modifier.fillMaxSize().background(theme.shell.dark)) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val landscape = maxWidth > maxHeight && maxWidth >= 560.dp
            val wide = maxWidth >= 720.dp
            if (landscape) RadioLandscape(v, cb, wide) else RadioPortrait(v, cb, wide)
        }
    }
}

@Composable
private fun RadioPortrait(v: RadioView, cb: RadioCallbacks, wide: Boolean) {
    val theme = LocalKbTheme.current
    val q = LocalQuality.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp)) {
        Column(Modifier.fillMaxWidth().kbShell(theme, q).padding(14.dp)) {
            RadioHeader(v, cb)
            Spacer(Modifier.height(8.dp))
            Receiver(v, cb, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            StationInfo(v, cb)
            Spacer(Modifier.height(8.dp))
            BandRow(v, cb)
            Spacer(Modifier.height(6.dp))
            RadioTransport(v, cb)
            Spacer(Modifier.height(8.dp))
            MemoryBanks(v, cb, columns = if (wide) 10 else 5)
            Spacer(Modifier.height(8.dp))
            FunctionRow(v, cb)
            if (v.eqOpen) { Spacer(Modifier.height(6.dp)); EqPanel(cb.player, v.eq, v.s) }
            Signature()
        }
    }
}

@Composable
private fun RadioLandscape(v: RadioView, cb: RadioCallbacks, wide: Boolean) {
    val theme = LocalKbTheme.current
    val q = LocalQuality.current
    Column(Modifier.fillMaxSize().padding(8.dp).kbShell(theme, q).padding(12.dp)) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1.3f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                RadioHeader(v, cb, compactLogo = true)
                Spacer(Modifier.height(6.dp))
                Receiver(v, cb, Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                StationInfo(v, cb)
            }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                BandRow(v, cb)
                Spacer(Modifier.height(6.dp))
                RadioTransport(v, cb)
                Spacer(Modifier.height(6.dp))
                MemoryBanks(v, cb, columns = 5)
                Spacer(Modifier.height(6.dp))
                FunctionRow(v, cb)
                if (v.eqOpen) EqPanel(cb.player, v.eq, v.s)
            }
        }
        Signature()
    }
    @Suppress("UNUSED_EXPRESSION") wide
}

@Composable
private fun RadioHeader(v: RadioView, cb: RadioCallbacks, compactLogo: Boolean = false) {
    val theme = LocalKbTheme.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        KbButton3D(Icons.AutoMirrored.Filled.List, theme.buttons.colors[4], stringResource(R.string.r_library), cb.openLibrary, size = 44.dp)
        Spacer(Modifier.width(6.dp))
        KbButton3D(Icons.Filled.Search, theme.buttons.colors[5], stringResource(R.string.r_search), cb.openSearch, size = 44.dp)
        Spacer(Modifier.weight(1f))
        ModeSelector(PlayMode.RADIO, cb.toggleMode, cb.modeSettings, clickSound = v.s.radio.clickSound,
            animate = v.s.radio.modeAnimation && !v.reducedMotion, switching = v.engine.switching)
        Spacer(Modifier.weight(1f))
        KbButton3D(Icons.Filled.Settings, theme.buttons.colors[0], stringResource(R.string.r_settings), cb.openSettings, size = 44.dp)
    }
    GraffitiLogo(Modifier.padding(top = 6.dp), maxSp = if (compactLogo) 44f else 64f)
    EditionLabel(v.s.edition)
}

// --------------------------------------------------------------------------------------------- Receptor
@Composable
private fun Receiver(v: RadioView, cb: RadioCallbacks, modifier: Modifier) {
    if (v.s.radio.style == RadioStyle.VINTAGE) VintageReceiver(v, cb, modifier) else DigitalReceiver(v, cb, modifier)
}

@Composable
private fun VintageReceiver(v: RadioView, cb: RadioCallbacks, modifier: Modifier) {
    val theme = LocalKbTheme.current
    val look = receiverLook(theme, v.s.radio.look)
    val playing = v.engine.status == RadioStatus.PLAYING
    val vu = rememberLevels(playing && v.ui.isPlaying)
    Column(modifier
        .clip(RoundedCornerShape(18.dp))
        .background(Brush.verticalGradient(look.body))
        .drawBehind {
            // vetas / cepillado sutil del acabado
            val n = 26
            for (i in 0 until n) { val y = size.height * i / n
                drawLine(Color.White.copy(alpha = if (v.s.radio.look == RadioLook.BRUSHED_STEEL) .07f else .035f), Offset(0f, y), Offset(size.width, y + 6f), 2f) }
            drawRoundRect(look.frame, Offset.Zero, size, CornerRadius(18.dp.toPx()), style = Stroke(3.dp.toPx()))
        }
        .padding(10.dp)) {
        Dial(v, cb, look, Modifier.fillMaxWidth().height(112.dp))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            VuMeter(stringResource(R.string.r_vu_left), vu.first, look, Modifier.weight(1f).fillMaxHeight(), active = playing)
            Knob(look, onStep = cb.step, Modifier.size(92.dp))
            VuMeter(stringResource(R.string.r_vu_right), vu.second, look, Modifier.weight(1f).fillMaxHeight(), active = playing)
        }
    }
}

/** Escala de la banda (MHz / kHz) o posiciones para ONLINE. */
private fun scaleOf(band: Band, n: Int): ClosedFloatingPointRange<Float> = when (band) {
    Band.FM -> 87.5f..108f
    Band.AM -> 530f..1710f
    Band.ONLINE -> 0f..(maxOf(n, 2) - 1).toFloat()
}

private fun posOf(st: Station, band: Band, list: List<Station>): Float? = when (band) {
    Band.ONLINE -> list.indexOfFirst { it.id == st.id }.takeIf { it >= 0 }?.toFloat()
    else -> st.freqValue?.toFloat()
}

@Composable
private fun Dial(v: RadioView, cb: RadioCallbacks, look: ReceiverLook, modifier: Modifier) {
    val list = remember(v.lib, v.band) { v.lib.bandStations(v.band) }
    val range = scaleOf(v.band, list.size)
    val cur = v.engine.station?.takeIf { it.band == v.band }
    val curPos = cur?.let { posOf(it, v.band, list) }
    val needle by animateFloatAsState(curPos ?: range.start, tween(if (v.reducedMotion) 0 else 450), label = "needle")
    var drag by remember { mutableStateOf<Float?>(null) }
    val measurer = rememberTextMeasurer()
    val desc = stringResource(R.string.r_dial_cd, v.band.name, cur?.name ?: "—")
    val nextL = stringResource(R.string.r_next_station); val prevL = stringResource(R.string.r_prev_station)
    val currentList by rememberUpdatedState(list)
    val onPlay by rememberUpdatedState(cb.play)
    fun nearest(value: Float): Station? = currentList.mapNotNull { s -> posOf(s, v.band, currentList)?.let { s to abs(it - value) } }.minByOrNull { it.second }?.first
    Box(modifier
        .clip(RoundedCornerShape(12.dp))
        .background(look.dialBg)
        .semantics {
            contentDescription = desc
            customActions = listOf(CustomAccessibilityAction(nextL) { cb.step(1); true }, CustomAccessibilityAction(prevL) { cb.step(-1); true })
        }
        .pointerInput(v.band) {
            detectTapGestures { o -> val value = range.start + (range.endInclusive - range.start) * ((o.x - 16.dp.toPx()) / (size.width - 32.dp.toPx())).coerceIn(0f, 1f)
                nearest(value)?.let { onPlay(it.id) } }
        }
        .pointerInput(v.band) {
            detectHorizontalDragGestures(
                onDragEnd = { drag?.let { d -> nearest(d)?.let { onPlay(it.id) } }; drag = null },
                onDragCancel = { drag = null },
            ) { ch, _ ->
                val value = range.start + (range.endInclusive - range.start) * ((ch.position.x - 16.dp.toPx()) / (size.width - 32.dp.toPx())).coerceIn(0f, 1f)
                drag = value
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = 16.dp.toPx(); val w = size.width - pad * 2
            fun xOf(value: Float) = pad + w * (value - range.start) / (range.endInclusive - range.start)
            // escala
            val base = size.height * 0.62f
            drawLine(look.dialInk.copy(alpha = .6f), Offset(pad, base), Offset(pad + w, base), 1.5f)
            when (v.band) {
                Band.FM -> { var f = 88; while (f <= 108) { val x = xOf(f.toFloat()); val major = f % 2 == 0
                    drawLine(look.dialInk, Offset(x, base), Offset(x, base - if (major) 14f else 7f), 2f)
                    if (major) drawText(measurer, f.toString(), Offset(x - 9f, base + 4f), TextStyle(color = look.dialInk, fontSize = 9.sp)); f++ } }
                Band.AM -> { var f = 600; while (f <= 1700) { val x = xOf(f.toFloat()); val major = f % 200 == 0
                    drawLine(look.dialInk, Offset(x, base), Offset(x, base - if (major) 14f else 7f), 2f)
                    if (major) drawText(measurer, f.toString(), Offset(x - 12f, base + 4f), TextStyle(color = look.dialInk, fontSize = 9.sp)); f += 100 } }
                Band.ONLINE -> list.indices.forEach { i -> val x = xOf(i.toFloat()); drawLine(look.dialInk, Offset(x, base), Offset(x, base - 10f), 2f) }
            }
            // emisoras reales: marca en la escala + nombre corto en la primera fila libre (sin superponerse).
            // La sintonizada se ubica primero; si un nombre no entra en ninguna fila se omite (la marca queda).
            val rowEnds = FloatArray(3) { -1f }
            val rowH = (base - 26f) / 3f
            list.sortedByDescending { it.id == cur?.id }.forEach { s ->
                val p = posOf(s, v.band, list) ?: return@forEach
                val x = xOf(p)
                val isCur = s.id == cur?.id
                drawCircle(if (isCur) look.needle else look.dialDim, 3.5f, Offset(x, base - 20f))
                val style = TextStyle(color = if (isCur) look.needle else look.dialDim, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                val m = measurer.measure(s.shortName.take(8), style)
                val left = (x - m.size.width / 2f).coerceIn(2f, size.width - m.size.width - 2f)
                val row = rowEnds.indices.firstOrNull { rowEnds[it] < left - 4f } ?: return@forEach
                rowEnds[row] = left + m.size.width
                drawText(m, topLeft = Offset(left, 4f + row * rowH))
            }
            // aguja
            val nx = xOf(drag ?: needle)
            drawLine(look.needle.copy(alpha = .35f), Offset(nx, 2f), Offset(nx, size.height - 2f), 8f)
            drawLine(look.needle, Offset(nx, 2f), Offset(nx, size.height - 2f), 3f, cap = StrokeCap.Round)
            // cristal
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .18f), Color.Transparent, Color.Black.copy(alpha = .12f))))
        }
        if (list.isEmpty()) Text(stringResource(R.string.r_band_empty), Modifier.align(Alignment.Center), color = look.dialInk, fontSize = 12.sp)
    }
}

/** Perilla: girar (arrastrar en círculo) sintoniza la emisora real anterior/siguiente; cada 40° = un paso. */
@Composable
private fun Knob(look: ReceiverLook, onStep: (Int) -> Unit, modifier: Modifier) {
    var angle by remember { mutableFloatStateOf(0f) }
    var acc by remember { mutableFloatStateOf(0f) }
    val step by rememberUpdatedState(onStep)
    val desc = stringResource(R.string.r_knob_cd)
    val nextL = stringResource(R.string.r_next_station); val prevL = stringResource(R.string.r_prev_station)
    Canvas(modifier
        .semantics { contentDescription = desc
            customActions = listOf(CustomAccessibilityAction(nextL) { onStep(1); true }, CustomAccessibilityAction(prevL) { onStep(-1); true }) }
        .pointerInput(Unit) {
            detectDragGestures(onDragEnd = { acc = 0f }) { ch, _ ->
                val c = Offset(size.width / 2f, size.height / 2f)
                val a0 = Math.toDegrees(atan2((ch.previousPosition.y - c.y).toDouble(), (ch.previousPosition.x - c.x).toDouble())).toFloat()
                val a1 = Math.toDegrees(atan2((ch.position.y - c.y).toDouble(), (ch.position.x - c.x).toDouble())).toFloat()
                var d = a1 - a0; if (d > 180) d -= 360; if (d < -180) d += 360
                angle += d; acc += d
                while (acc >= 40f) { acc -= 40f; step(1) }
                while (acc <= -40f) { acc += 40f; step(-1) }
            }
        }
        .pointerInput(Unit) { detectTapGestures { o -> step(if (o.x > size.width / 2) 1 else -1) } }) {
        val r = size.minDimension / 2
        drawCircle(Color.Black.copy(alpha = .4f), r, center + Offset(0f, 4f))
        drawCircle(Brush.radialGradient(listOf(look.frame.lighten(.4f), look.frame, look.frame.darken(.5f)), center - Offset(r * .3f, r * .3f), r * 1.6f), r)
        for (i in 0 until 24) { val a = Math.toRadians((i * 15 + angle).toDouble())
            drawLine(Color.Black.copy(alpha = .35f), center + Offset((cos(a) * r * .82f).toFloat(), (sin(a) * r * .82f).toFloat()),
                center + Offset((cos(a) * r * .97f).toFloat(), (sin(a) * r * .97f).toFloat()), 2f) }
        drawCircle(Brush.radialGradient(listOf(look.frame.lighten(.6f), look.frame.darken(.2f)), center - Offset(r * .2f, r * .2f), r), r * .62f)
        rotate(angle) { drawLine(look.needle, center, center + Offset(0f, -r * .55f), 5f, cap = StrokeCap.Round) }
    }
}

/** Niveles L/R reales (RMS en dB del PCM que sale por el pipeline). Sin señal: agujas en reposo. */
@Composable
private fun rememberLevels(active: Boolean): Pair<Float, Float> {
    val analyzer = remember { SpectrumAnalyzer(bandCount = 16) }
    var l by remember { mutableFloatStateOf(0f) }
    var r by remember { mutableFloatStateOf(0f) }
    val act by rememberUpdatedState(active)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(Unit) { AudioTap.consumers++; onDispose { AudioTap.consumers-- } }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (true) {
                val t = withFrameNanos { it }
                if (last != 0L && t - last < 30_000_000L) continue
                val dt = if (last == 0L) 0.033f else ((t - last) / 1e9f).coerceAtMost(0.1f); last = t
                val f = analyzer.update(act, dt)
                fun db(x: Float) = ((20 * log10(x + 1e-6f) + 40f) / 40f).coerceIn(0f, 1f)
                l = l * 0.6f + db(f.rmsL) * 0.4f; r = r * 0.6f + db(f.rmsR) * 0.4f
            }
        }
    }
    return l to r
}

@Composable
private fun VuMeter(label: String, level: Float, look: ReceiverLook, modifier: Modifier, active: Boolean) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.clip(RoundedCornerShape(10.dp)).background(look.dialBg).semantics { contentDescription = "VU $label" }) {
        val c = Offset(size.width / 2, size.height * 0.95f)
        val rad = minOf(size.width * 0.46f, size.height * 0.85f)
        for (i in 0..10) {
            val a = Math.toRadians((-150 + i * 12).toDouble())
            val red = i >= 8
            drawLine(if (red) Color(0xFFD50000) else look.dialInk, c + Offset((cos(a) * rad * .82f).toFloat(), (sin(a) * rad * .82f).toFloat()),
                c + Offset((cos(a) * rad).toFloat(), (sin(a) * rad).toFloat()), if (i % 5 == 0) 3f else 1.5f)
        }
        drawText(measurer, label, Offset(6f, 4f), TextStyle(color = look.dialDim, fontSize = 9.sp, fontWeight = FontWeight.Bold))
        drawText(measurer, "VU", Offset(size.width - 22f, 4f), TextStyle(color = look.dialDim, fontSize = 9.sp))
        val a = Math.toRadians((-150 + 120 * (if (active) level else 0f)).toDouble())
        drawLine(look.needle, c, c + Offset((cos(a) * rad * .95f).toFloat(), (sin(a) * rad * .95f).toFloat()), 3f, cap = StrokeCap.Round)
        drawCircle(look.dialInk, 5f, c)
    }
}

@Composable
private fun DigitalReceiver(v: RadioView, cb: RadioCallbacks, modifier: Modifier) {
    val theme = LocalKbTheme.current
    val d = theme.display
    val st = v.engine.station
    var freqDialog by remember { mutableStateOf(false) }
    Column(modifier.kbInset(d.bg, d.frame, 14.dp).drawBehind {
        if (d.scanlines) { var y = 0f; while (y < size.height) { drawLine(Color.Black.copy(alpha = .18f), Offset(8f, y), Offset(size.width - 8f, y), 1f); y += 4f } }
    }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (st != null) StationBadgeView(st, 56.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(st?.let { if (it.band == Band.ONLINE) "ONLINE" else it.band.name } ?: "—", color = d.dim, fontSize = 12.sp, fontFamily = d.font)
                Text(st?.frequency ?: (st?.shortName ?: "---.-"), Modifier.clickable(onClickLabel = stringResource(R.string.r_freq_direct)) { freqDialog = true },
                    style = TextStyle(fontFamily = d.font, fontSize = 46.sp, color = d.text, shadow = androidx.compose.ui.graphics.Shadow(d.glow.copy(alpha = .8f), Offset.Zero, 12f)), maxLines = 1)
            }
            LiveLamp(v.engine.status == RadioStatus.PLAYING, v.reducedMotion, d.text)
        }
        Text(st?.name ?: stringResource(R.string.r_no_station), Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
            color = d.text, fontFamily = d.font, fontSize = 18.sp, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        VisualizerView(v.s.viz.copy(index = v.s.radio.vizIndex), v.ui.isPlaying, Modifier.fillMaxWidth().height(84.dp),
            onSelect = cb.setVizIndex, onLongPress = cb.openViz, showName = false)
    }
    if (freqDialog) FrequencyDialog(v, cb) { freqDialog = false }
    @Suppress("UNUSED_EXPRESSION") cb
}

@Composable
private fun LiveLamp(on: Boolean, reducedMotion: Boolean, color: Color) {
    var blink by remember { mutableStateOf(true) }
    LaunchedEffect(on, reducedMotion) { if (on && !reducedMotion) while (true) { kotlinx.coroutines.delay(800); blink = !blink } else blink = true }
    Text("● LIVE", Modifier.semantics { contentDescription = if (on) "En vivo" else "Sin transmisión" },
        color = if (on && blink) Color(0xFFFF1744) else color.copy(alpha = .25f), fontWeight = FontWeight.Black, fontSize = 13.sp)
}

/** Insignia original generada para la emisora (no se usan logos de terceros sin autorización). */
@Composable
fun StationBadgeView(st: Station, size: Dp) {
    val hue = ((st.name.hashCode() and 0x7fffffff) % 360).toFloat()
    val bg = Color.hsv(hue, 0.65f, 0.55f); val ring = Color.hsv(hue, 0.45f, 0.85f)
    Box(Modifier.size(size).clip(CircleShape).background(bg).drawBehind { drawCircle(ring, this.size.minDimension / 2 - 3.dp.toPx(), style = Stroke(3.dp.toPx())) },
        contentAlignment = Alignment.Center) {
        val t = StationBadge.initials(st)
        Text(t, color = Color.White, fontWeight = FontWeight.Black, fontSize = with(LocalDensity.current) { (size.toPx() / (if (t.length <= 2) 2.4f else 3.2f)).toSp() })
    }
}

// --------------------------------------------------------------------------------------------- Información
@Composable
fun statusText(e: EngineState): String = stringResource(when (e.status) {
    RadioStatus.IDLE -> R.string.r_st_idle
    RadioStatus.CONNECTING -> R.string.r_st_connecting
    RadioStatus.BUFFERING -> R.string.r_st_buffering
    RadioStatus.PLAYING -> R.string.r_st_playing
    RadioStatus.RECONNECTING -> R.string.r_st_reconnecting
    RadioStatus.STOPPED -> R.string.r_st_stopped
    RadioStatus.ERROR -> R.string.r_st_error
    RadioStatus.NO_CONNECTION -> R.string.r_st_no_connection
    RadioStatus.UNAVAILABLE -> R.string.r_st_unavailable
})

@Composable
fun errorText(e: EngineState): String? = when (e.error) {
    RadioErrorKind.NONE -> null
    RadioErrorKind.NO_NETWORK -> stringResource(R.string.r_err_k_network)
    RadioErrorKind.WIFI_ONLY -> stringResource(R.string.r_err_k_wifi)
    RadioErrorKind.TIMEOUT -> stringResource(R.string.r_err_k_timeout)
    RadioErrorKind.HTTP -> stringResource(R.string.r_err_k_http, e.errorDetail ?: "")
    RadioErrorKind.NOT_AUDIO -> stringResource(R.string.r_err_k_not_audio)
    RadioErrorKind.CLEARTEXT -> stringResource(R.string.r_err_http)
    RadioErrorKind.INVALID_URL -> stringResource(R.string.r_err_url)
    RadioErrorKind.TLS -> stringResource(R.string.r_err_k_tls)
    RadioErrorKind.DECODER -> stringResource(R.string.r_err_k_decoder)
    RadioErrorKind.SERVER_CLOSED -> stringResource(R.string.r_err_k_closed)
    RadioErrorKind.UNKNOWN -> stringResource(R.string.r_err_k_unknown, e.errorDetail ?: "")
}

@Composable
private fun StationInfo(v: RadioView, cb: RadioCallbacks) {
    val theme = LocalKbTheme.current
    val d = theme.display
    val e = v.engine
    val st = e.station
    var freqDialog by remember { mutableStateOf(false) }
    if (freqDialog) FrequencyDialog(v, cb) { freqDialog = false }
    Column(Modifier.fillMaxWidth().kbInset(d.bg, d.frame, 14.dp, v.s.photo.panelOpacity).padding(horizontal = 12.dp, vertical = 8.dp)
        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(st?.name ?: stringResource(R.string.r_no_station), Modifier.weight(1f).semantics { heading() }, color = d.text, fontFamily = d.font,
                fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (st != null) Text(st.bandLabel(), Modifier.clickable(onClickLabel = stringResource(R.string.r_freq_direct)) { freqDialog = true },
                color = d.text, fontFamily = d.font, fontSize = 16.sp)
        }
        val place = listOfNotNull(st?.city, st?.country, st?.genre).joinToString(" · ")
        if (place.isNotEmpty()) Text(place, color = d.dim, fontSize = 12.sp, maxLines = 1)
        if (v.engine.preview) Text(stringResource(R.string.r_preview_label), color = Color(0xFFFFB300), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        // Metadatos: solo los que envía la emisora
        val song = listOfNotNull(e.meta.artist, e.meta.title).joinToString(" — ")
        if (song.isNotBlank()) Text("♪ $song", Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
            color = d.text, fontFamily = d.font, fontSize = 15.sp, maxLines = 1)
        else Text(stringResource(R.string.r_no_meta), Modifier.fillMaxWidth(), color = d.dim, fontSize = 13.sp, maxLines = 2,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
        Spacer(Modifier.height(4.dp))
        val f = v.ui.format
        val kbps = f.bitrate?.let { it / 1000 } ?: e.meta.icyBitrate
        val tech = listOfNotNull(com.castrolabs.kbmusiquero.ui.Format.codec(f.mime), kbps?.let { "$it kbps" },
            f.sampleRate?.let { if (it % 1000 == 0) "${it / 1000} kHz" else "%.1f kHz".format(it / 1000f) }).joinToString("  ")
        Row(verticalAlignment = Alignment.CenterVertically) {
            val stColor = when (e.status) {
                RadioStatus.PLAYING -> Color(0xFF00E676)
                RadioStatus.ERROR, RadioStatus.UNAVAILABLE, RadioStatus.NO_CONNECTION -> Color(0xFFFF5252)
                RadioStatus.CONNECTING, RadioStatus.BUFFERING, RadioStatus.RECONNECTING -> Color(0xFFFFD740)
                else -> d.dim
            }
            Box(Modifier.size(9.dp).clip(CircleShape).background(stColor))
            Spacer(Modifier.width(6.dp))
            val att = if (e.status == RadioStatus.RECONNECTING) " ${e.attempt}/${e.maxAttempts}" else ""
            Text(statusText(e) + att, color = d.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Text(tech.ifEmpty { "—" }, color = d.dim, fontSize = 12.sp, maxLines = 1)
        }
        errorText(e)?.let { msg ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(msg, Modifier.weight(1f), color = Color(0xFFFF8A80), fontSize = 12.sp)
                if (e.status in setOf(RadioStatus.ERROR, RadioStatus.UNAVAILABLE, RadioStatus.NO_CONNECTION))
                    TextButton(cb.retry) { Text(stringResource(R.string.r_retry), color = d.text) }
            }
        }
        // Consumo de datos (estimado por bitrate + medido en la sesión)
        val usage = buildString {
            append(kbps?.let { stringResource(R.string.r_data_est, "%.1f".format(DataUsage.mbPerHour(it))) } ?: stringResource(R.string.r_data_est_unknown))
            append("  ·  "); append(stringResource(R.string.r_data_session, DataUsage.formatBytes(e.sessionBytes)))
            append("  ·  "); append(e.network)
        }
        Text(usage, color = if (e.metered) Color(0xFFFFD740) else d.dim, fontSize = 11.sp, maxLines = 2)
        e.sleepAtElapsed?.let { end ->
            val left = ((end - v.nowElapsed) / 1000).coerceAtLeast(0)
            Text(stringResource(R.string.r_sleep_left, "%d:%02d".format(left / 60, left % 60)), color = d.text, fontSize = 11.sp)
        }
    }
}

// --------------------------------------------------------------------------------------------- Controles
@Composable
private fun BandRow(v: RadioView, cb: RadioCallbacks) {
    val b = LocalKbTheme.current.buttons.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Band.entries.forEachIndexed { i, band ->
            val n = v.lib.bandStations(band).size
            KbButton3D(null, b[(i + 5) % b.size], stringResource(R.string.r_band_cd, band.name, n), { cb.setBand(band) }, size = 52.dp,
                active = v.band == band, label = "$n") {
                Text(band.name, fontWeight = FontWeight.Black, fontSize = if (band == Band.ONLINE) 10.sp else 14.sp, color = com.castrolabs.kbmusiquero.ui.components.buttonInk(LocalKbTheme.current.buttons, b[(i + 5) % b.size]))
            }
        }
    }
}

@Composable
private fun RadioTransport(v: RadioView, cb: RadioCallbacks) {
    val b = LocalKbTheme.current.buttons.colors
    val st = v.engine.station
    var volOpen by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    val active = v.engine.status in setOf(RadioStatus.PLAYING, RadioStatus.BUFFERING, RadioStatus.CONNECTING, RadioStatus.RECONNECTING)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sz: Dp = ((maxWidth - 6.dp * 6) / 7).coerceIn(44.dp, 68.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            KbButton3D(Icons.Filled.SkipPrevious, b[0], stringResource(R.string.r_prev_station), { cb.step(-1) }, size = sz)
            KbButton3D(Icons.Filled.PlayArrow, b[1], stringResource(R.string.cd_play), cb.playCurrent, size = sz, active = active, enabled = st != null)
            KbButton3D(Icons.Filled.Stop, b[3], stringResource(R.string.cd_stop), cb.stop, size = sz)
            KbButton3D(Icons.Filled.SkipNext, b[4], stringResource(R.string.r_next_station), { cb.step(1) }, size = sz)
            val fav = st != null && v.lib.isFavorite(st.id)
            KbButton3D(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, b[6], stringResource(R.string.r_favorite), { st?.let { cb.toggleFavorite(it.id) } },
                size = sz, active = fav, enabled = st != null && v.lib.byId(st.id) != null, label = "FAV")
            KbButton3D(Icons.AutoMirrored.Filled.VolumeUp, b[1], stringResource(R.string.volume) + " " + (v.ui.volume * 100).toInt() + "%", { volOpen = true }, size = sz, label = "VOL")
            KbButton3D(Icons.Filled.Timer, b[8 % b.size], stringResource(R.string.r_sleep), { sleepOpen = true }, size = sz, label = "TIMER",
                active = v.engine.sleepAtElapsed != null)
        }
    }
    if (volOpen) {
        val sl = LocalKbTheme.current.slider
        AlertDialog(onDismissRequest = { volOpen = false }, confirmButton = { TextButton({ volOpen = false }) { Text(stringResource(R.string.close)) } },
            title = { Text(stringResource(R.string.volume) + " ${(v.ui.volume * 100).toInt()}%") },
            text = { Slider(v.ui.volume, cb.setVolume, colors = SliderDefaults.colors(thumbColor = sl.knob, activeTrackColor = sl.fill.last(), inactiveTrackColor = sl.track)) })
    }
    if (sleepOpen) SleepDialog(v.engine.sleepAtElapsed, cb.sleep) { sleepOpen = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemoryBanks(v: RadioView, cb: RadioCallbacks, columns: Int) {
    val theme = LocalKbTheme.current
    var confirm by remember { mutableIntStateOf(0) }
    val first = if (v.bankB) 11 else 1
    Column(Modifier.fillMaxWidth().kbInset(theme.playlist.bg, theme.shell.dark, 14.dp, v.s.photo.panelOpacity).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.r_memories), color = theme.playlist.text, fontWeight = FontWeight.Black, fontSize = 13.sp, modifier = Modifier.weight(1f).semantics { heading() })
            listOf(false to "A 01–10", true to "B 11–20").forEach { (bank, label) ->
                val sel = v.bankB == bank
                Text(label, Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (sel) theme.buttons.colors[1] else theme.playlist.dim.copy(alpha = .25f))
                    .then(if (sel) Modifier.border(1.5.dp, theme.playlist.text, RoundedCornerShape(8.dp)) else Modifier)
                    .semantics { selected = sel }
                    .clickable { cb.setBank(bank) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = if (sel) inkOn(theme.buttons.colors[1]) else theme.playlist.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(6.dp))
        val slots = (first until first + 10).toList()
        slots.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { slot ->
                    val st = v.lib.byId(v.lib.memories[slot - 1])
                    val cur = st != null && st.id == v.engine.station?.id
                    val desc = stringResource(R.string.r_memory_cd, slot, st?.name ?: stringResource(R.string.r_memory_empty))
                    val assignL = stringResource(R.string.r_memory_assign_action)
                    Column(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(if (cur) listOf(theme.buttons.colors[1].lighten(.3f), theme.buttons.colors[1])
                            else listOf(theme.shell.base.lighten(.2f), theme.shell.base.darken(.15f))))
                        .drawBehind { drawRoundRect(theme.buttons.rim, cornerRadius = CornerRadius(10.dp.toPx()), style = Stroke(1.5f)) }
                        .semantics { contentDescription = desc }
                        .combinedClickable(onLongClickLabel = assignL, onLongClick = { if (v.engine.station != null) confirm = slot },
                            onClick = { st?.let { cb.play(it.id) } })
                        .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        val ink = if (cur) inkOn(theme.buttons.colors[1]) else theme.shell.ink
                        Text("%02d".format(slot), color = ink, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text(st?.shortName ?: "—", color = ink.copy(alpha = .85f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(5.dp))
        }
        Text(stringResource(R.string.r_memory_hint), color = theme.playlist.dim, fontSize = 10.sp)
    }
    if (confirm > 0) {
        val st = v.engine.station
        AlertDialog(onDismissRequest = { confirm = 0 },
            title = { Text(stringResource(R.string.r_memory_assign_title, confirm)) },
            text = { Text(stringResource(R.string.r_memory_assign_text, st?.name ?: "—", confirm,
                v.lib.byId(v.lib.memories[confirm - 1])?.name ?: stringResource(R.string.r_memory_empty))) },
            confirmButton = { TextButton({ st?.let { if (v.lib.byId(it.id) != null) cb.assignMemory(confirm, it.id) }; confirm = 0 }) { Text(stringResource(R.string.r_save)) } },
            dismissButton = { TextButton({ confirm = 0 }) { Text(stringResource(R.string.cancel)) } })
    }
}

@Composable
private fun FunctionRow(v: RadioView, cb: RadioCallbacks) {
    val b = LocalKbTheme.current.buttons.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        KbButton3D(Icons.AutoMirrored.Filled.List, b[4], stringResource(R.string.r_library), cb.openLibrary, size = 46.dp, label = stringResource(R.string.r_lib_short))
        KbButton3D(Icons.Filled.Search, b[5], stringResource(R.string.r_search), cb.openSearch, size = 46.dp, label = stringResource(R.string.r_search_short))
        KbButton3D(Icons.Filled.Add, b[7], stringResource(R.string.r_add), cb.openAdd, size = 46.dp, label = stringResource(R.string.r_add_short))
        KbButton3D(Icons.Filled.Equalizer, b[2], stringResource(R.string.eq), cb.toggleEq, size = 46.dp, label = "EQ", active = v.eqOpen)
        KbButton3D(Icons.Filled.Fullscreen, b[9 % b.size], stringResource(R.string.fullscreen), cb.openViz, size = 46.dp, label = "VIZ")
        KbButton3D(Icons.Filled.BugReport, b[0], stringResource(R.string.r_diag), cb.openDiagnostics, size = 46.dp, label = "DIAG")
        KbButton3D(Icons.Filled.Refresh, b[3], stringResource(R.string.r_retry), cb.retry, size = 46.dp, label = stringResource(R.string.r_retry_short),
            enabled = v.engine.station != null)
    }
}

// --------------------------------------------------------------------------------------------- Diálogos
/** Temporizador de apagado (15/30/45/60/90/120 min o personalizado), con tiempo restante y cancelación. */
@Composable
fun SleepDialog(sleepAt: Long?, onSleep: (Int) -> Unit, onDismiss: () -> Unit) {
    val cb = object { val sleep = onSleep }
    var custom by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(sleepAt) { while (sleepAt != null) { now = android.os.SystemClock.elapsedRealtime(); kotlinx.coroutines.delay(1000) } }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.r_sleep)) },
        text = {
            Column {
                sleepAt?.let { end -> val left = ((end - now) / 1000).coerceAtLeast(0)
                    Text(stringResource(R.string.r_sleep_left, "%d:%02d".format(left / 60, left % 60)), fontWeight = FontWeight.Bold) }
                listOf(15, 30, 45, 60, 90, 120).chunked(3).forEach { row ->
                    Row { row.forEach { m -> TextButton({ cb.sleep(m); onDismiss() }) { Text("$m min") } } }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(custom, { t -> custom = t.filter { it.isDigit() }.take(3) }, Modifier.width(110.dp), singleLine = true,
                        label = { Text(stringResource(R.string.r_sleep_custom)) })
                    TextButton({ custom.toIntOrNull()?.takeIf { it in 1..600 }?.let { cb.sleep(it); onDismiss() } }) { Text(stringResource(R.string.r_sleep_start)) }
                }
                Text(stringResource(R.string.r_sleep_note), fontSize = 11.sp, color = Color.Gray)
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = { if (sleepAt != null) TextButton({ cb.sleep(0); onDismiss() }) { Text(stringResource(R.string.r_sleep_cancel)) } })
}

/** Selección directa por frecuencia; si varias emisoras comparten la frecuencia, se elige de una lista. */
@Composable
private fun FrequencyDialog(v: RadioView, cb: RadioCallbacks, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<Station>?>(null) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.r_freq_direct)) },
        text = {
            Column {
                OutlinedTextField(text, { text = it.take(7); matches = null }, singleLine = true, label = { Text(v.band.name) })
                when (val m = matches) {
                    null -> Unit
                    emptyList<Station>() -> Text(stringResource(R.string.r_freq_none), color = Color(0xFFD50000))
                    else -> m.forEach { s -> TextButton({ cb.play(s.id); onDismiss() }) { Text("${s.bandLabel()} — ${s.name}${s.city?.let { " ($it)" } ?: ""}") } }
                }
            }
        },
        confirmButton = { TextButton({
            val m = v.lib.byFrequency(if (v.band == Band.ONLINE) Band.FM else v.band, text)
            if (m.size == 1) { cb.play(m[0].id); onDismiss() } else matches = m
        }) { Text(stringResource(R.string.r_tune)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
}


/** Tinta legible sobre un color de fondo (negro sobre claros, blanco sobre oscuros). */
internal fun inkOn(bg: Color): Color = if (bg.luminance() > 0.42f) Color(0xFF111111) else Color.White
