package com.castrolabs.kbmusiquero.ui.radio

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.playback.EngineBus
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.RadioLibrary
import com.castrolabs.kbmusiquero.radio.Station
import com.castrolabs.kbmusiquero.ui.MainViewModel
import com.castrolabs.kbmusiquero.ui.callbacks

/** Navegación propia del modo radio (pantallas secundarias). */
data class RadioNav(
    val openLibrary: () -> Unit,
    val openSearch: () -> Unit,
    val openSettings: () -> Unit,
    val openDiagnostics: () -> Unit,
    val openViz: () -> Unit,
    val modeSettings: () -> Unit,
)

@Composable
fun RadioHost(vm: MainViewModel, s: AppSettings, ui: PlayerUi, nav: RadioNav, reducedMotion: Boolean) {
    val r = vm.radio
    val engine by r.engine.collectAsState()
    val lib by r.library.collectAsState()
    val eq by vm.eq.collectAsState()
    val notice by EngineBus.notice.collectAsState()
    val ctx = LocalContext.current
    var bankB by rememberSaveable { mutableStateOf(false) }
    var eqOpen by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Station?>(null) }
    var adding by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(engine.sleepAtElapsed) { while (engine.sleepAtElapsed != null) { now = SystemClock.elapsedRealtime(); kotlinx.coroutines.delay(1000) } }
    LaunchedEffect(notice) { if (notice == "mobile_data") { vm.toast(ctx.getString(R.string.r_mobile_warning)); EngineBus.noticeShown() } }
    val band = runCatching { Band.valueOf(s.radio.band) }.getOrDefault(Band.FM)
    // Al sintonizar una emisora de otra banda, el selector de banda la acompaña.
    LaunchedEffect(engine.station?.id) { engine.station?.band?.let { if (it != band) vm.setRadioSettings(s.radio.copy(band = it.name)) } }
    val pc = remember(vm) { vm.callbacks() }
    val cb = RadioCallbacks(
        toggleMode = r::toggleMode, modeSettings = nav.modeSettings, play = { r.play(it) }, playCurrent = r::playCurrent, stop = { r.stop() },
        retry = { r.retry() }, step = { d -> r.step(d, band) }, setBand = { b -> vm.setRadioSettings(s.radio.copy(band = b.name)) },
        setBank = { bankB = it }, toggleFavorite = { r.toggleFavorite(it) }, assignMemory = { slot, id -> r.assignMemory(slot, id) },
        openLibrary = nav.openLibrary, openSearch = nav.openSearch, openAdd = { adding = true }, openSettings = nav.openSettings,
        openDiagnostics = nav.openDiagnostics, openViz = nav.openViz, toggleEq = { eqOpen = !eqOpen }, setVolume = pc.setVolume,
        sleep = { r.sleep(it) }, setVizIndex = { vm.setRadioSettings(s.radio.copy(vizIndex = it)) }, player = pc,
    )
    RadioScreenContent(RadioView(s, engine, lib ?: RadioLibrary(), ui, eq, band, bankB, eqOpen, now, reducedMotion), cb)
    if (adding || editing != null) {
        StationEditor(editing, engine, onTest = { r.preview(it) }, onStopTest = { if (engine.preview) r.stop() },
            onSave = { st, isNew -> r.save(st, isNew) }, onDismiss = { adding = false; editing = null },
            validateUrl = { u -> com.castrolabs.kbmusiquero.radio.UrlSafety.check(u).let { v -> if (v == com.castrolabs.kbmusiquero.radio.UrlSafety.Verdict.OK) null else r.urlError(v) } })
    }
}

@Composable
fun RadioLibraryHost(vm: MainViewModel, onBack: () -> Unit, onSearch: () -> Unit) {
    val r = vm.radio
    val engine by r.engine.collectAsState()
    val lib by r.library.collectAsState()
    var editing by remember { mutableStateOf<Station?>(null) }
    var adding by remember { mutableStateOf(false) }
    RadioLibraryScreen(lib ?: RadioLibrary(), engine, LibraryCallbacks(
        back = onBack, play = { r.play(it) }, toggleFavorite = { r.toggleFavorite(it) }, moveFavorite = { a, b -> r.moveFavorite(a, b) },
        setGroup = { id, g -> r.setGroup(id, g) }, assignMemory = { s, id -> r.assignMemory(s, id) }, clearMemory = { r.clearMemory(it) },
        moveMemory = { a, b -> r.moveMemory(a, b) }, delete = { r.delete(it) }, edit = { st -> if (st == null) adding = true else editing = st },
        openSearch = onSearch, repairCandidates = { r.repairCandidates(it) }, applyRepair = { st, c -> r.applyRepair(st, c) },
    ))
    if (adding || editing != null) {
        StationEditor(editing, engine, onTest = { r.preview(it) }, onStopTest = { if (engine.preview) r.stop() },
            onSave = { st, isNew -> r.save(st, isNew) }, onDismiss = { adding = false; editing = null },
            validateUrl = { u -> com.castrolabs.kbmusiquero.radio.UrlSafety.check(u).let { v -> if (v == com.castrolabs.kbmusiquero.radio.UrlSafety.Verdict.OK) null else r.urlError(v) } })
    }
}

@Composable
fun RadioSearchHost(vm: MainViewModel, onBack: () -> Unit) {
    val r = vm.radio
    val engine by r.engine.collectAsState()
    val lib by r.library.collectAsState()
    val search by r.search.collectAsState()
    RadioSearchScreen(search, lib ?: RadioLibrary(), engine, SearchCallbacks(
        back = onBack, query = { q, now -> r.query(q, now) }, loadMore = r::loadMore, loadCategories = r::loadCategories,
        loadStates = { r.loadStates(it) }, preview = { rb -> rb.toStation(System.currentTimeMillis())?.let { r.preview(it) } },
        stopPreview = { r.stop() }, add = { r.addFromBrowser(it) },
    ))
}

@Composable
fun RadioSettingsHost(vm: MainViewModel, s: AppSettings, ui: PlayerUi, onBack: () -> Unit, diagnostics: Boolean) {
    val r = vm.radio
    val engine by r.engine.collectAsState()
    RadioSettingsScreen(s.radio, RadioSettingsCallbacks(
        back = onBack, set = { vm.setRadioSettings(it) }, importPreview = { r.importPreview(it) }, applyImport = { p, all -> r.applyImport(p, all) },
        export = { u, m3u -> r.export(u, m3u) }, restoreFactory = { r.restoreFactory() },
        diagnostics = { r.diagnostics(ui.format.bitrate?.let { it / 1000 }, com.castrolabs.kbmusiquero.ui.Format.codec(ui.format.mime), ui.format.sampleRate) },
    ), openDiagnostics = diagnostics, sleepAt = engine.sleepAtElapsed, onSleep = { r.sleep(it) })
}
