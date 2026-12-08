package com.castrolabs.kbmusiquero.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.audio.EqPresets
import com.castrolabs.kbmusiquero.audio.EqSettings
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.data.EqState
import com.castrolabs.kbmusiquero.data.PhotoMode
import com.castrolabs.kbmusiquero.data.UiMode
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.ui.components.EditionLabel
import com.castrolabs.kbmusiquero.ui.components.EqFader
import com.castrolabs.kbmusiquero.ui.components.GraffitiLogo
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LcdPanel
import com.castrolabs.kbmusiquero.ui.components.ModeSelector
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.LocalQuality
import com.castrolabs.kbmusiquero.ui.components.PanelHeader
import com.castrolabs.kbmusiquero.ui.components.PhotoFrame
import com.castrolabs.kbmusiquero.ui.components.ProgressSlider3D
import com.castrolabs.kbmusiquero.ui.components.Signature
import com.castrolabs.kbmusiquero.ui.components.VisualizerView
import com.castrolabs.kbmusiquero.ui.components.kbInset
import com.castrolabs.kbmusiquero.ui.components.kbShell
import com.castrolabs.kbmusiquero.ui.components.photoColorFilter
import com.castrolabs.kbmusiquero.ui.components.rememberArtwork

data class PlayerActions(
    val openFiles: () -> Unit,
    val openLibrary: () -> Unit,
    val openSettings: () -> Unit,
    val openThemes: () -> Unit,
    val openVisualizer: () -> Unit,
    val openPlaylists: () -> Unit = {},
    val toggleMode: () -> Unit = {},
    val modeSettings: () -> Unit = {},
    val clickSound: Boolean = false,
    val modeAnimation: Boolean = true,
    val switching: Boolean = false,
)

/** Acciones sin estado para que la UI no dependa del ViewModel (testeable y reutilizable en capturas). */
data class PlayerCallbacks(
    val play: () -> Unit = {}, val pause: () -> Unit = {}, val stop: () -> Unit = {}, val next: () -> Unit = {},
    val previous: () -> Unit = {}, val rewind: () -> Unit = {}, val forward: () -> Unit = {}, val seekTo: (Long) -> Unit = {},
    val toggleShuffle: () -> Unit = {}, val cycleRepeat: () -> Unit = {}, val setSpeed: (Float) -> Unit = {}, val setVolume: (Float) -> Unit = {},
    val jumpTo: (Int) -> Unit = {}, val move: (Int, Int) -> Unit = { _, _ -> }, val removeAt: (Int) -> Unit = {}, val clearQueue: () -> Unit = {},
    val setGeneral: (AppSettings) -> Unit = {}, val setViz: (com.castrolabs.kbmusiquero.data.VizSettings) -> Unit = {},
    val setEq: (EqState) -> Unit = {}, val setBand: (Int, Float) -> Unit = { _, _ -> }, val applyPreset: (String) -> Unit = {},
)

fun MainViewModel.callbacks(): PlayerCallbacks {
    val p = player
    return PlayerCallbacks(p::play, p::pause, p::stop, p::next, p::previous, p::rewind, p::forward, p::seekTo, p::toggleShuffle, p::cycleRepeat,
        p::setSpeed, p::setVolume, p::jumpTo, p::move, p::removeAt, p::clearQueue,
        { setGeneral(it) }, { setViz(it) }, ::setEq, ::setBand, ::applyPreset)
}

@Composable
fun PlayerScreen(vm: MainViewModel, s: AppSettings, ui: PlayerUi, photo: Bitmap?, nav: PlayerActions) {
    val cb = remember(vm) { vm.callbacks() }
    val eq by vm.eq.collectAsState()
    val theme = LocalKbTheme.current
    val quality = LocalQuality.current
    var showUrl by remember { mutableStateOf(false) }
    val p = s.photo
    val bgPhoto = p.hasPhoto && photo != null && (p.mode == PhotoMode.BACKGROUND || p.mode == PhotoMode.BOTH)

    Box(Modifier.fillMaxSize().background(theme.shell.dark)) {
        if (bgPhoto) {
            Image(photo!!.asImageBitmap(), null, Modifier.fillMaxSize().then(if (p.backgroundBlur > 0f) Modifier.blur((p.backgroundBlur * 24).dp) else Modifier),
                contentScale = ContentScale.Crop, alpha = p.photoOpacity, colorFilter = photoColorFilter(p))
            if (p.contrastLayer) Box(Modifier.fillMaxSize().background(if (theme.dark) Color.Black.copy(alpha = .35f) else Color.White.copy(alpha = .25f)))
        }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val landscape = maxWidth > maxHeight && maxWidth >= 560.dp
            when {
                s.uiMode == UiMode.CAR -> CarMode(cb, ui, s)
                landscape -> LandscapeLayout(cb, eq, s, ui, photo, nav, bgPhoto) { showUrl = true }
                else -> PortraitLayout(cb, eq, s, ui, photo, nav, bgPhoto, compact = s.uiMode == UiMode.COMPACT) { showUrl = true }
            }
        }
    }
    if (showUrl) UrlDialog(onDismiss = { showUrl = false }) { url -> vm.openUrl(url).also { if (it) showUrl = false } }
    ui.error?.let { err ->
        LaunchedEffect(err) { vm.toast(err) ; vm.player.clearError() }
    }
    @Suppress("UNUSED_EXPRESSION") quality
}

@Composable
private fun shellAlpha(s: AppSettings, bgPhoto: Boolean) = if (bgPhoto) s.photo.shellOpacity else 1f

@Composable
fun PortraitLayout(cb: PlayerCallbacks, eq: EqState, s: AppSettings, ui: PlayerUi, photo: Bitmap?, nav: PlayerActions, bgPhoto: Boolean, compact: Boolean, onUrl: () -> Unit) {
    val q = LocalQuality.current
    val theme = LocalKbTheme.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp)) {
        Column(Modifier.fillMaxWidth().kbShell(theme, q, shellAlpha(s, bgPhoto)).padding(14.dp)) {
            Header(s, nav)
            Spacer(Modifier.height(8.dp))
            LcdPanel(ui, s.showRemaining, { cb.setGeneral(s.copy(showRemaining = !s.showRemaining)) }, Modifier.fillMaxWidth(), s.photo.panelOpacity)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().height(if (compact) 220.dp else 170.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PhotoOrArt(s, ui, photo, Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true))
                if (!compact) VisualizerView(s.viz, ui.isPlaying, Modifier.weight(1f).fillMaxHeight(), onSelect = { cb.setViz(s.viz.copy(index = it)) }, onLongPress = nav.openVisualizer)
            }
            Spacer(Modifier.height(6.dp))
            ProgressRow(cb, ui)
            Transport(cb, ui, nav, onUrl)
            if (!compact) {
                Spacer(Modifier.height(8.dp))
                PanelHeader(stringResource(R.string.eq), s.eqExpanded, { cb.setGeneral(s.copy(eqExpanded = !s.eqExpanded)) })
                if (s.eqExpanded) EqPanel(cb, eq, s)
                Spacer(Modifier.height(8.dp))
                PanelHeader(stringResource(R.string.playlist), s.playlistExpanded, { cb.setGeneral(s.copy(playlistExpanded = !s.playlistExpanded)) }) {
                    PlaylistButtons(cb, nav)
                }
                if (s.playlistExpanded) QueuePanel(cb, ui, Modifier.fillMaxWidth().height(280.dp), s.photo.panelOpacity)
            } else VolumeSpeed(cb, ui)
            Signature()
        }
    }
}

@Composable
fun LandscapeLayout(cb: PlayerCallbacks, eq: EqState, s: AppSettings, ui: PlayerUi, photo: Bitmap?, nav: PlayerActions, bgPhoto: Boolean, onUrl: () -> Unit) {
    val q = LocalQuality.current
    val theme = LocalKbTheme.current
    Column(Modifier.fillMaxSize().padding(8.dp).kbShell(theme, q, shellAlpha(s, bgPhoto)).padding(12.dp)) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                Header(s, nav)
                PhotoOrArt(s, ui, photo, Modifier.fillMaxWidth(0.8f).aspectRatio(1f).align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(6.dp))
                ProgressRow(cb, ui)
                Transport(cb, ui, nav, onUrl)
            }
            Column(Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                LcdPanel(ui, s.showRemaining, { cb.setGeneral(s.copy(showRemaining = !s.showRemaining)) }, Modifier.fillMaxWidth(), s.photo.panelOpacity)
                Spacer(Modifier.height(8.dp))
                VisualizerView(s.viz, ui.isPlaying, Modifier.fillMaxWidth().height(160.dp), onSelect = { cb.setViz(s.viz.copy(index = it)) }, onLongPress = nav.openVisualizer)
                Spacer(Modifier.height(6.dp))
                PanelHeader(stringResource(R.string.eq), true, {})
                EqPanel(cb, eq, s)
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                PanelHeader(stringResource(R.string.playlist), true, {}) { PlaylistButtons(cb, nav) }
                QueuePanel(cb, ui, Modifier.fillMaxWidth().weight(1f), s.photo.panelOpacity)
            }
        }
        Signature()
    }
}

@Composable
private fun Header(s: AppSettings, nav: PlayerActions) {
    val theme = LocalKbTheme.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        KbButton3D(Icons.Filled.LibraryMusic, theme.buttons.colors[4], stringResource(R.string.library), nav.openLibrary, size = 44.dp)
        Spacer(Modifier.width(6.dp))
        KbButton3D(Icons.Filled.Palette, theme.buttons.colors[5], stringResource(R.string.editor), nav.openThemes, size = 44.dp)
        Spacer(Modifier.weight(1f))
        ModeSelector(PlayMode.MUSIC, nav.toggleMode, nav.modeSettings, clickSound = nav.clickSound, animate = nav.modeAnimation, switching = nav.switching)
        Spacer(Modifier.weight(1f))
        KbButton3D(Icons.Filled.Settings, theme.buttons.colors[0], stringResource(R.string.settings), nav.openSettings, size = 44.dp)
    }
    GraffitiLogo(Modifier.padding(top = 6.dp))
    EditionLabel(s.edition)
}

@Composable
private fun PhotoOrArt(s: AppSettings, ui: PlayerUi, photo: Bitmap?, modifier: Modifier) {
    val art = rememberArtwork(ui)
    val p = s.photo
    val useArt = p.mode == PhotoMode.ALBUM_ART || p.mode == PhotoMode.OFF || p.mode == PhotoMode.BACKGROUND || !p.hasPhoto
    if (p.mode == PhotoMode.OFF && art == null) return
    PhotoFrame(if (useArt) null else photo, art, p, useArt, modifier)
}

@Composable
private fun ProgressRow(cb: PlayerCallbacks, ui: PlayerUi) {
    val ink = LocalKbTheme.current.shell.ink
    Column {
        ProgressSlider3D(ui.positionMs, ui.durationMs, ui.seekable && ui.durationMs > 0 && !ui.live, cb.seekTo, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            Text(if (ui.live) stringResource(R.string.live) else Format.time(ui.positionMs), color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(if (ui.durationMs > 0) Format.time(ui.durationMs) else "--:--", color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Transport(cb: PlayerCallbacks, ui: PlayerUi, nav: PlayerActions, onUrl: () -> Unit) {
    val b = LocalKbTheme.current.buttons.colors
    val pl = cb
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sz: Dp = ((maxWidth - 6.dp * 6) / 7).coerceIn(44.dp, 72.dp)
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                KbButton3D(Icons.Filled.SkipPrevious, b[0], stringResource(R.string.cd_previous), pl.previous, size = sz, onLongClick = pl.rewind)
                KbButton3D(Icons.Filled.FastRewind, b[8], stringResource(R.string.cd_rewind), pl.rewind, size = sz)
                KbButton3D(Icons.Filled.PlayArrow, b[1], stringResource(R.string.cd_play), pl.play, size = sz, active = ui.isPlaying)
                KbButton3D(Icons.Filled.Pause, b[2], stringResource(R.string.cd_pause), pl.pause, size = sz,
                    active = !ui.isPlaying && ui.state == Player.STATE_READY && ui.positionMs > 0)
                KbButton3D(Icons.Filled.Stop, b[3], stringResource(R.string.cd_stop), pl.stop, size = sz)
                KbButton3D(Icons.Filled.FastForward, b[9], stringResource(R.string.cd_forward), pl.forward, size = sz)
                KbButton3D(Icons.Filled.SkipNext, b[4], stringResource(R.string.cd_next), pl.next, size = sz, onLongClick = pl.forward)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                KbButton3D(Icons.Filled.Shuffle, b[5], stringResource(R.string.cd_shuffle), pl.toggleShuffle, size = sz, active = ui.shuffle,
                    label = stringResource(R.string.shuffle), activeLabel = stringResource(if (ui.shuffle) R.string.on else R.string.off))
                val repLabel = stringResource(when (ui.repeatMode) { Player.REPEAT_MODE_ALL -> R.string.repeat_all; Player.REPEAT_MODE_ONE -> R.string.repeat_one; else -> R.string.repeat_off })
                KbButton3D(if (ui.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat, b[6], stringResource(R.string.cd_repeat),
                    pl.cycleRepeat, size = sz, active = ui.repeatMode != Player.REPEAT_MODE_OFF, label = stringResource(R.string.repeat), activeLabel = repLabel)
                KbButton3D(Icons.Filled.FolderOpen, b[7], stringResource(R.string.cd_open_files), nav.openFiles, size = sz, label = stringResource(R.string.open),
                    onLongClick = nav.openLibrary)
                KbButton3D(Icons.Filled.Radio, b[3], stringResource(R.string.open_url), onUrl, size = sz, label = "URL")
                KbButton3D(Icons.Filled.Fullscreen, b[4], stringResource(R.string.fullscreen), nav.openVisualizer, size = sz, label = "VIZ")
                SpeedButton(cb, ui, sz)
                VolumeButton(cb, ui, sz)
            }
        }
    }
}

@Composable
private fun SpeedButton(cb: PlayerCallbacks, ui: PlayerUi, sz: Dp) {
    val b = LocalKbTheme.current.buttons.colors
    val steps = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
    val next = steps.firstOrNull { it > ui.speed + 0.01f } ?: steps.first()
    KbButton3D(null, b[2], stringResource(R.string.speed) + " " + "%.2fx".format(ui.speed), { cb.setSpeed(next) }, size = sz,
        label = stringResource(R.string.speed).take(5).uppercase(), onLongClick = { cb.setSpeed(1f) }) {
        Text("%.2g×".format(ui.speed), fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF1A1A1A))
    }
}

@Composable
private fun VolumeButton(cb: PlayerCallbacks, ui: PlayerUi, sz: Dp) {
    var open by remember { mutableStateOf(false) }
    val b = LocalKbTheme.current.buttons.colors
    KbButton3D(Icons.AutoMirrored.Filled.VolumeUp, b[1], stringResource(R.string.volume) + " " + (ui.volume * 100).toInt() + "%", { open = !open },
        size = sz, label = "VOL")
    if (open) AlertDialog(onDismissRequest = { open = false }, confirmButton = { TextButton({ open = false }) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.volume)) },
        text = { Column { VolumeSpeed(cb, ui) } })
}

@Composable
private fun VolumeSpeed(cb: PlayerCallbacks, ui: PlayerUi) {
    val sl = LocalKbTheme.current.slider
    val colors = SliderDefaults.colors(thumbColor = sl.knob, activeTrackColor = sl.fill.last(), inactiveTrackColor = sl.track)
    val ink = LocalKbTheme.current.shell.ink
    Column {
        Text(stringResource(R.string.volume) + " ${(ui.volume * 100).toInt()}%", fontSize = 12.sp, color = ink)
        Slider(ui.volume, { cb.setVolume(it) }, colors = colors)
        Text(stringResource(R.string.speed) + " ${"%.2f".format(ui.speed)}x", fontSize = 12.sp, color = ink)
        Slider(ui.speed, { cb.setSpeed(Math.round(it * 20) / 20f) }, valueRange = 0.5f..2f, colors = colors)
    }
}

@Composable
fun EqPanel(cb: PlayerCallbacks, e: EqState, s: AppSettings) {
    val theme = LocalKbTheme.current
    Column(Modifier.fillMaxWidth().kbInset(theme.eq.panel, theme.shell.dark.copy(alpha = .4f), 14.dp, s.photo.panelOpacity).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(e.enabled, { cb.setEq(e.copy(enabled = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = theme.buttons.colors[1]))
            Text(" " + stringResource(R.string.eq_enabled), color = theme.eq.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton({ cb.setEq(e.copy(bass = 0f, treble = 0f, gains = FloatArray(10), presetId = "flat")) }) {
                Text(stringResource(R.string.reset), color = theme.eq.text, fontSize = 12.sp)
            }
        }
        if (!EqSettings.activeOnCurrentFormat) Text(stringResource(R.string.eq_inactive_format), color = Color(0xFFD50000), fontSize = 11.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EqPresets.ALL.forEach { pr ->
                val sel = pr.id == e.presetId
                Text(pr.name, Modifier.clip(RoundedCornerShape(10.dp)).background(if (sel) theme.buttons.colors[1] else theme.eq.track)
                    .clickable { cb.applyPreset(pr.id) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = if (sel) Color(0xFF111111) else Color.White, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0 until EqSettings.BANDS) {
                EqFader(e.gains[i], EqSettings.LABELS[i], theme.eq.caps[i % theme.eq.caps.size], { cb.setBand(i, it) }, Modifier.widthIn(min = 30.dp))
            }
            Spacer(Modifier.width(8.dp))
            EqFader(e.bass, stringResource(R.string.bass), theme.buttons.colors[0], { cb.setEq(e.copy(bass = it)) })
            EqFader(e.treble, stringResource(R.string.treble), theme.buttons.colors[4], { cb.setEq(e.copy(treble = it)) })
        }
        Text(stringResource(R.string.eq_clip_note), color = theme.eq.text.copy(alpha = .7f), fontSize = 10.sp)
    }
}

@Composable
private fun PlaylistButtons(cb: PlayerCallbacks, nav: PlayerActions) {
    val b = LocalKbTheme.current.buttons.colors
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        KbButton3D(Icons.Filled.FolderOpen, b[0], stringResource(R.string.add), nav.openFiles, size = 40.dp)
        KbButton3D(Icons.Filled.DeleteSweep, b[2], stringResource(R.string.clear), cb.clearQueue, size = 40.dp)
        KbButton3D(Icons.AutoMirrored.Filled.QueueMusic, b[4], stringResource(R.string.library), nav.openLibrary, size = 40.dp)
        KbButton3D(Icons.AutoMirrored.Filled.PlaylistPlay, b[6], stringResource(R.string.playlists), nav.openPlaylists, size = 40.dp)
    }
}

@Composable
fun QueuePanel(cb: PlayerCallbacks, ui: PlayerUi, modifier: Modifier, panelAlpha: Float = 1f) {
    val pl = LocalKbTheme.current.playlist
    val frame = LocalKbTheme.current.shell.dark
    val state = rememberLazyListState()
    LaunchedEffect(ui.currentIndex) { if (ui.currentIndex >= 0 && ui.currentIndex < ui.queue.size) state.animateScrollToItem(maxOf(0, ui.currentIndex - 2)) }
    Box(modifier.kbInset(pl.bg, frame, 14.dp, panelAlpha).padding(6.dp)) {
        if (ui.queue.isEmpty()) Text(stringResource(R.string.queue_empty), Modifier.align(Alignment.Center), color = pl.dim, fontFamily = pl.font)
        LazyColumn(state = state) {
            itemsIndexed(ui.queue, key = { i, q -> "$i-${q.uri}" }) { i, q ->
                val cur = i == ui.currentIndex
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (cur) pl.highlight.copy(alpha = .22f) else Color.Transparent)
                    .clickable { cb.jumpTo(i) }.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("%02d. ".format(i + 1), color = if (cur) pl.highlight else pl.dim, fontFamily = pl.font, fontSize = 15.sp)
                    Column(Modifier.weight(1f)) {
                        Text((if (cur) "▶ " else "") + q.title, color = if (cur) pl.highlight else pl.text, fontFamily = pl.font, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        q.artist?.let { Text(it, color = pl.dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    IconButton({ cb.move(i, i - 1) }, Modifier.size(36.dp)) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), tint = pl.dim) }
                    IconButton({ cb.move(i, i + 1) }, Modifier.size(36.dp)) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down), tint = pl.dim) }
                    IconButton({ cb.removeAt(i) }, Modifier.size(36.dp)) { Icon(Icons.Filled.Close, stringResource(R.string.remove), tint = pl.dim) }
                }
            }
        }
    }
}

@Composable
private fun CarMode(cb: PlayerCallbacks, ui: PlayerUi, s: AppSettings) {
    val pl = cb
    Column(Modifier.fillMaxSize().background(Color.Black).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text(stringResource(R.string.car_warning), color = Color(0xFFFFD54F), fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            Text(ui.title ?: stringResource(R.string.no_track), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(ui.artist ?: "", color = Color(0xFFB0BEC5), fontSize = 24.sp, maxLines = 1)
            Text(Format.time(ui.positionMs) + " / " + Format.time(ui.durationMs), color = Color.White, fontSize = 22.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            KbButton3D(Icons.Filled.SkipPrevious, Color(0xFF1E88E5), stringResource(R.string.cd_previous), pl.previous, size = 96.dp)
            if (ui.isPlaying) KbButton3D(Icons.Filled.Pause, Color(0xFFFDD835), stringResource(R.string.cd_pause), pl.pause, size = 110.dp)
            else KbButton3D(Icons.Filled.PlayArrow, Color(0xFF43A047), stringResource(R.string.cd_play), pl.play, size = 110.dp)
            KbButton3D(Icons.Filled.SkipNext, Color(0xFF1E88E5), stringResource(R.string.cd_next), pl.next, size = 96.dp)
        }
        TextButton({ cb.setGeneral(s.copy(uiMode = UiMode.FULL)) }, Modifier.align(Alignment.CenterHorizontally).heightIn(min = 56.dp)) {
            Text(stringResource(R.string.mode_full), color = Color.White, fontSize = 20.sp)
        }
    }
}

@Composable
private fun UrlDialog(onDismiss: () -> Unit, onOpen: (String) -> Boolean) {
    var url by remember { mutableStateOf("https://") }
    var err by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.open_url)) },
        text = {
            Column {
                OutlinedTextField(url, { url = it; err = false }, singleLine = true, isError = err, placeholder = { Text(stringResource(R.string.url_hint)) })
                Text(stringResource(if (err) R.string.url_invalid else R.string.https_note), fontSize = 12.sp,
                    style = TextStyle(color = if (err) Color(0xFFD50000) else Color.Gray))
            }
        },
        confirmButton = { TextButton({ if (!onOpen(url)) err = true }) { Text(stringResource(R.string.cd_play)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
}
