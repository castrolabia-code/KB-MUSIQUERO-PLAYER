package com.castrolabs.kbmusiquero.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.castrolabs.kbmusiquero.data.GraphicsQuality
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.ui.radio.RadioHost
import com.castrolabs.kbmusiquero.ui.radio.RadioLibraryHost
import com.castrolabs.kbmusiquero.ui.radio.RadioNav
import com.castrolabs.kbmusiquero.ui.radio.RadioSearchHost
import com.castrolabs.kbmusiquero.ui.radio.RadioSettingsHost
import com.castrolabs.kbmusiquero.skin.CustomTheme
import com.castrolabs.kbmusiquero.theme.KbFonts
import com.castrolabs.kbmusiquero.theme.ThemeResolver
import com.castrolabs.kbmusiquero.theme.Themes
import com.castrolabs.kbmusiquero.ui.components.EditionLabel
import com.castrolabs.kbmusiquero.ui.components.GraffitiLogo
import com.castrolabs.kbmusiquero.ui.components.PhotoVeil
import com.castrolabs.kbmusiquero.ui.components.LocalHapticsEnabled
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.LocalQuality
import com.castrolabs.kbmusiquero.ui.components.kbShell
import com.castrolabs.kbmusiquero.R
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay

enum class Screen { PLAYER, LIBRARY, SETTINGS, THEMES, VISUALIZER, PLAYLISTS, RADIO_LIBRARY, RADIO_SEARCH, RADIO_SETTINGS, RADIO_DIAG }

@Composable
fun KbRoot(incomingUri: Uri?, onIncomingConsumed: () -> Unit) {
    val vm: MainViewModel = viewModel()
    val s by vm.settings.collectAsState()
    val ui by vm.player.ui.collectAsState()
    val photo by vm.photo.collectAsState()
    val toast by vm.toast.collectAsState()
    val engine by vm.radio.engine.collectAsState()
    val ctx = LocalContext.current
    val reducedMotion = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val customs = remember(s.customThemesJson) { CustomTheme.listFromJson(s.customThemesJson) }
    val theme = remember(s.themeId, customs) { ThemeResolver.resolve(s.themeId, customs) }
    val quality = when (s.quality) { GraphicsQuality.LOW -> 0; GraphicsQuality.BALANCED -> 1; GraphicsQuality.HIGH -> 2 }
    var screen by rememberSaveable { mutableStateOf(Screen.PLAYER) }
    var splashDone by rememberSaveable { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }

    val openFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) { vm.openDocuments(uris); vm.toast(ctx.getString(R.string.files_opened, uris.size)) }
    }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) }
    LaunchedEffect(incomingUri, ui.connected) {
        if (incomingUri != null && ui.connected) { vm.openDocuments(listOf(incomingUri), append = false); onIncomingConsumed() }
    }
    LaunchedEffect(toast) { toast?.let { snack.showSnackbar(it); vm.toastShown() } }

    val scheme = if (theme.dark) darkColorScheme(primary = theme.buttons.colors[1], secondary = theme.shell.accent)
                 else lightColorScheme(primary = theme.shell.dark, secondary = theme.shell.accent)
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalKbTheme provides theme, LocalQuality provides quality, LocalHapticsEnabled provides s.haptics) {
            Box(Modifier.fillMaxSize().background(theme.shell.dark)) {
                if (!s.loaded) return@Box
                if (!splashDone && s.splash && !reducedMotion) {
                    Splash(s) { splashDone = true }
                } else {
                    BackHandler(screen != Screen.PLAYER) { screen = Screen.PLAYER }
                    val modeAnim = s.radio.modeAnimation && !reducedMotion
                    val nav = PlayerActions(
                        openFiles = { openFiles.launch(arrayOf("audio/*", "application/ogg")) },
                        openLibrary = { screen = Screen.LIBRARY }, openSettings = { screen = Screen.SETTINGS },
                        openThemes = { screen = Screen.THEMES }, openVisualizer = { screen = Screen.VISUALIZER },
                        openPlaylists = { screen = Screen.PLAYLISTS },
                        toggleMode = { vm.radio.toggleMode() }, modeSettings = { screen = Screen.SETTINGS },
                        clickSound = s.radio.clickSound, modeAnimation = modeAnim, switching = engine.switching,
                    )
                    val radioNav = RadioNav(
                        openLibrary = { screen = Screen.RADIO_LIBRARY }, openSearch = { screen = Screen.RADIO_SEARCH },
                        openSettings = { screen = Screen.RADIO_SETTINGS }, openDiagnostics = { screen = Screen.RADIO_DIAG },
                        openViz = { screen = Screen.VISUALIZER }, modeSettings = { screen = Screen.RADIO_SETTINGS },
                    )
                    AnimatedContent(screen, transitionSpec = { fadeIn(tween(if (reducedMotion) 0 else 180)) togetherWith fadeOut(tween(if (reducedMotion) 0 else 120)) }, label = "nav") { sc ->
                        when (sc) {
                            // PLAYER ⇄ RADIO: transición de ~250 ms (desactivable y nula con "reducir movimiento").
                            Screen.PLAYER -> AnimatedContent(engine.mode, transitionSpec = {
                                fadeIn(tween(if (modeAnim) 250 else 0)) togetherWith fadeOut(tween(if (modeAnim) 200 else 0))
                            }, label = "mode") { m ->
                                if (m == PlayMode.RADIO) RadioHost(vm, s, ui, radioNav, reducedMotion) else PlayerScreen(vm, s, ui, photo, nav)
                            }
                            Screen.LIBRARY -> LibraryScreen(vm, s, onBack = { screen = Screen.PLAYER })
                            Screen.SETTINGS -> SettingsScreen(vm, s, onBack = { screen = Screen.PLAYER })
                            Screen.THEMES -> ThemesScreen(vm, s, onBack = { screen = Screen.PLAYER })
                            Screen.VISUALIZER -> VisualizerScreen(vm, if (engine.mode == PlayMode.RADIO) s.copy(viz = s.viz.copy(index = s.radio.vizIndex)) else s, ui,
                                onBack = { screen = Screen.PLAYER },
                                onSelect = if (engine.mode == PlayMode.RADIO) { i -> vm.setRadioSettings(s.radio.copy(vizIndex = i)) } else null)
                            Screen.PLAYLISTS -> PlaylistsScreen(vm, onBack = { screen = Screen.PLAYER })
                            Screen.RADIO_LIBRARY -> RadioLibraryHost(vm, onBack = { screen = Screen.PLAYER }, onSearch = { screen = Screen.RADIO_SEARCH })
                            Screen.RADIO_SEARCH -> RadioSearchHost(vm, onBack = { screen = Screen.PLAYER })
                            Screen.RADIO_SETTINGS -> RadioSettingsHost(vm, s, ui, onBack = { screen = Screen.PLAYER }, diagnostics = false)
                            Screen.RADIO_DIAG -> RadioSettingsHost(vm, s, ui, onBack = { screen = Screen.PLAYER }, diagnostics = true)
                        }
                    }
                    val veil = photo
                    if (veil != null && s.photo.hasPhoto && s.photo.overlay && (s.photo.overlayAllScreens || screen == Screen.PLAYER)) {
                        PhotoVeil(veil, s.photo)
                    }
                }
                SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
            }
        }
    }
}

/** Encendido del equipo: carcasa → display → logotipo → edición → firma. ~1.6 s, sin esperas artificiales extra. */
@Composable
private fun Splash(s: com.castrolabs.kbmusiquero.data.AppSettings, onDone: () -> Unit) {
    val theme = LocalKbTheme.current
    val shell = remember { Animatable(0.85f) }
    val glow = remember { Animatable(0f) }
    val logo = remember { Animatable(0f) }
    val sig = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        shell.animateTo(1f, tween(350)); glow.animateTo(1f, tween(300)); logo.animateTo(1f, tween(450)); sig.animateTo(1f, tween(300)); delay(150); onDone()
    }
    Box(Modifier.fillMaxSize().background(theme.shell.dark), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(0.88f).scale(shell.value).kbShell(theme, 1).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(10.dp).alpha(glow.value).background(theme.display.glow))
            Spacer(Modifier.height(16.dp))
            Box(Modifier.alpha(logo.value).scale(0.8f + 0.2f * logo.value)) { GraffitiLogo() }
            Box(Modifier.alpha(logo.value)) { EditionLabel(s.edition) }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.by_castro_labs), Modifier.alpha(sig.value), style = TextStyle(fontFamily = KbFonts.Marker, fontSize = 18.sp, color = theme.shell.ink))
        }
    }
}

@Suppress("unused") private val keepThemes = Themes.ALL
@Suppress("unused") private val keepColor = Color.Unspecified
