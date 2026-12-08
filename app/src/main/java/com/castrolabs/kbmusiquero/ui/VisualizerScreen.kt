package com.castrolabs.kbmusiquero.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.VisualizerView

/** Modo visualizador a pantalla completa. Toque: mostrar/ocultar controles. Deslizar: cambiar visualizador. */
@Composable
fun VisualizerScreen(vm: MainViewModel, s: AppSettings, ui: PlayerUi, onBack: () -> Unit, onSelect: ((Int) -> Unit)? = null) {
    val select: (Int) -> Unit = onSelect ?: { vm.setViz(s.viz.copy(index = it)) }
    var controls by rememberSaveable { mutableStateOf(true) }
    val b = LocalKbTheme.current.buttons.colors
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VisualizerView(s.viz, ui.isPlaying, Modifier.fillMaxSize(), onSelect = select, onLongPress = onBack, showName = controls, framed = false, onTap = { controls = !controls })
        if (controls) Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KbButton3D(Icons.AutoMirrored.Filled.ArrowBack, b[4], stringResource(R.string.back), onBack, size = 48.dp)
                Text("  " + listOfNotNull(ui.stationTitle?.takeIf { it != ui.title }, ui.title).joinToString(" — "), color = Color.White, fontSize = 16.sp, maxLines = 1)
            }
            Column {
                Text(stringResource(R.string.tap_to_show_controls), color = Color.White.copy(alpha = .6f), fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    KbButton3D(Icons.Filled.SkipPrevious, b[0], stringResource(R.string.cd_previous), vm.player::previous)
                    if (ui.isPlaying) KbButton3D(Icons.Filled.Pause, b[2], stringResource(R.string.cd_pause), vm.player::pause)
                    else KbButton3D(Icons.Filled.PlayArrow, b[1], stringResource(R.string.cd_play), vm.player::play)
                    KbButton3D(Icons.Filled.SkipNext, b[4], stringResource(R.string.cd_next), vm.player::next)
                    KbButton3D(null, b[5], "Next visualizer", { select((s.viz.index + 1) % com.castrolabs.kbmusiquero.viz.Visualizers.COUNT) }) {
                        Text("${s.viz.index + 1}", color = Color.White, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
