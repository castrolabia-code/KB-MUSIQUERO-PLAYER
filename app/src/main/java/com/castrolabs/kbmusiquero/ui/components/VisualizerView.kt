package com.castrolabs.kbmusiquero.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.withFrameNanos
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.audio.AudioTap
import com.castrolabs.kbmusiquero.audio.SpectrumAnalyzer
import com.castrolabs.kbmusiquero.data.VizSettings
import com.castrolabs.kbmusiquero.viz.VizConfig
import com.castrolabs.kbmusiquero.viz.VizState
import com.castrolabs.kbmusiquero.viz.Visualizers
import kotlin.math.abs

/**
 * Visualizador alimentado por el AudioTap (PCM real). El bucle de fotogramas solo corre
 * con la Activity en RESUMED (pantalla apagada / app en segundo plano = sin procesamiento).
 */
@Composable
fun VisualizerView(
    viz: VizSettings,
    playing: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
    onLongPress: () -> Unit,
    showName: Boolean = true,
    framed: Boolean = true,
    onTap: (() -> Unit)? = null,
) {
    val theme = LocalKbTheme.current
    val quality = LocalQuality.current
    val analyzer = remember { SpectrumAnalyzer() }
    val states = remember { HashMap<Int, VizState>() }
    var tick by remember { mutableLongStateOf(0L) }
    var hasSignal by remember { mutableStateOf(false) }
    val isPlaying by rememberUpdatedState(playing)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    analyzer.sensitivity = viz.sensitivity
    analyzer.smoothing = viz.smoothing
    val fps = if (quality == 0) 30 else 60

    DisposableEffect(Unit) { AudioTap.consumers++; onDispose { AudioTap.consumers-- } }
    LaunchedEffect(lifecycle, fps) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L; val minFrame = 1_000_000_000L / fps - 2_000_000L
            while (true) {
                val t = withFrameNanos { it }
                if (last != 0L && t - last < minFrame) continue
                val dt = if (last == 0L) 1f / fps else ((t - last) / 1e9f).coerceAtMost(0.1f)
                last = t
                analyzer.update(isPlaying, dt)
                hasSignal = analyzer.frame.hasSignal
                tick = t
            }
        }
    }
    val palette = if (viz.customColors) listOf(Color(viz.colorA.toInt()), Color(viz.colorB.toInt())) else theme.vizPalette
    val cfg = VizConfig(viz.intensity, viz.speed, viz.density, quality)
    val idx = viz.index.coerceIn(0, Visualizers.COUNT - 1)
    val desc = stringResource(R.string.cd_visualizer)
    val d = theme.display
    Box(modifier
        .then(if (framed) Modifier.kbInset(Color(0xFF0B0A12), d.frame, 14.dp) else Modifier)
        .semantics { contentDescription = desc + ": " + Visualizers.NAMES[idx] }
        .pointerInput(idx) { detectTapGestures(onTap = { if (onTap != null) onTap() else onSelect((idx + 1) % Visualizers.COUNT) }, onLongPress = { onLongPress() }) }
        .pointerInput(idx) {
            var acc = 0f
            detectHorizontalDragGestures(onDragEnd = {
                if (abs(acc) > 80) onSelect(((idx + if (acc < 0) 1 else -1) + Visualizers.COUNT) % Visualizers.COUNT); acc = 0f
            }) { _, dx -> acc += dx }
        }) {
        Canvas(Modifier.fillMaxSize().padding(if (framed) 6.dp else 0.dp)) {
            @Suppress("UNUSED_EXPRESSION") tick
            val st = states.getOrPut(idx) { VizState() }
            clipRectSafe { Visualizers.draw(idx, this, analyzer.frame, palette, cfg, st, if (quality == 0) 1f / 30 else 1f / 60) }
        }
        if (showName) Text(Visualizers.NAMES[idx], Modifier.align(Alignment.TopStart).padding(10.dp), color = Color.White.copy(alpha = .55f), fontSize = 10.sp)
        if (!hasSignal && playing) Text(stringResource(R.string.viz_no_signal), Modifier.align(Alignment.BottomCenter).padding(8.dp),
            color = Color.White.copy(alpha = .6f), fontSize = 10.sp)
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.clipRectSafe(block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(0f, 0f, size.width, size.height)
    block()
    drawContext.canvas.restore()
}
