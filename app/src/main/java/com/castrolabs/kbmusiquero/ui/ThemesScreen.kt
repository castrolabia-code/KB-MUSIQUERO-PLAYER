package com.castrolabs.kbmusiquero.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.skin.CustomTheme
import com.castrolabs.kbmusiquero.theme.ThemeResolver
import com.castrolabs.kbmusiquero.theme.ThemeSpec
import com.castrolabs.kbmusiquero.theme.Themes
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.LocalQuality
import com.castrolabs.kbmusiquero.ui.components.kbInset
import com.castrolabs.kbmusiquero.ui.components.kbShell
import kotlinx.coroutines.launch

@Composable
fun ThemesScreen(vm: MainViewModel, s: AppSettings, onBack: () -> Unit) {
    val theme = LocalKbTheme.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val customs = remember(s.customThemesJson) { CustomTheme.listFromJson(s.customThemesJson) }
    var editing by remember { mutableStateOf<CustomTheme?>(null) }
    var exporting by remember { mutableStateOf<CustomTheme?>(null) }
    var includePhoto by remember { mutableStateOf(false) }
    var askPhoto by remember { mutableStateOf<CustomTheme?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val t = exporting; if (uri != null && t != null) { vm.exportSkin(uri, t, includePhoto); vm.toast(ctx.getString(R.string.skin_exported)) }
        exporting = null
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val err = vm.importSkin(uri)
            vm.toast(if (err == null) ctx.getString(R.string.skin_imported) else ctx.getString(R.string.skin_invalid, err))
        }
    }
    fun export(t: CustomTheme) { askPhoto = t }

    Column(Modifier.fillMaxSize().background(theme.shell.dark).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KbButton3D(Icons.AutoMirrored.Filled.ArrowBack, theme.buttons.colors[4], stringResource(R.string.back), onBack, size = 44.dp)
            Text("  " + stringResource(R.string.themes), color = com.castrolabs.kbmusiquero.theme.Legibility.inkOn(theme.shell.dark.copy(alpha = 1f)), fontSize = 22.sp, fontFamily = com.castrolabs.kbmusiquero.theme.KbFonts.Montserrat, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        }
        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ editing = CustomTheme("mix_" + System.currentTimeMillis() % 1_000_000, "Mi Tema",
                shellFrom = s.themeId.takeIf { Themes.byId(it) != null } ?: "yellow_urban") }) { Text(stringResource(R.string.new_custom)) }
            OutlinedButton({ importLauncher.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.import_skin), color = theme.shell.light) }
        }
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (customs.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.mix_editor), color = theme.shell.light, fontSize = 16.sp) }
            items(customs, key = { "c-" + it.id }) { ct ->
                val spec = remember(ct) { ThemeResolver.compose(ct) }
                Column {
                    ThemeCard(spec, s.themeId == spec.id) { vm.setTheme(spec.id) }
                    Row {
                        TextButton({ editing = ct }) { Text(stringResource(R.string.editor).take(6), fontSize = 11.sp, color = theme.shell.light) }
                        TextButton({ vm.saveCustomTheme(ct.copy(id = ct.id.take(30) + "_c" + System.currentTimeMillis() % 10000, name = (ct.name + " 2").take(40)), apply = false) }) {
                            Text(stringResource(R.string.duplicate).take(4), fontSize = 11.sp, color = theme.shell.light) }
                        TextButton({ export(ct) }) { Text("⇪", fontSize = 14.sp, color = theme.shell.light) }
                        TextButton({ vm.deleteCustomTheme(ct.id) }) { Text("✕", fontSize = 14.sp, color = theme.shell.light) }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Text("20 × Castro Labs", color = theme.shell.light, fontSize = 16.sp) }
            items(Themes.ALL, key = { it.id }) { t -> ThemeCard(t, s.themeId == t.id) { vm.setTheme(t.id) } }
        }
    }

    editing?.let { ct -> MixEditor(ct, onDismiss = { editing = null }, onSave = { vm.saveCustomTheme(it); editing = null }, onExport = { export(it) }) }
    askPhoto?.let { t ->
        AlertDialog(onDismissRequest = { askPhoto = null }, text = { Text(stringResource(R.string.include_photo_q)) },
            confirmButton = { TextButton({ includePhoto = true; exporting = t; askPhoto = null; exportLauncher.launch(t.name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".kbskin") }) { Text(stringResource(R.string.include_photo_yes)) } },
            dismissButton = { TextButton({ includePhoto = false; exporting = t; askPhoto = null; exportLauncher.launch(t.name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".kbskin") }) { Text(stringResource(R.string.include_photo_no)) } })
    }
}

/** Vista previa en miniatura: carcasa, display, botones y EQ del tema real. */
@Composable
fun ThemeCard(t: ThemeSpec, selected: Boolean, onClick: () -> Unit) {
    CompositionLocalProvider(LocalKbTheme provides t) {
        Column(Modifier.fillMaxWidth().aspectRatio(0.8f).semantics { contentDescription = t.name; this.selected = selected }
            .clip(RoundedCornerShape(18.dp)).border(if (selected) 4.dp else 0.dp, if (selected) Color(0xFF00E5FF) else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).kbShell(t, LocalQuality.current.coerceAtMost(1)).padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween) {
            Text(t.name, style = TextStyle(fontFamily = com.castrolabs.kbmusiquero.theme.KbFonts.Montserrat, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontSize = 15.sp, color = com.castrolabs.kbmusiquero.theme.Legibility.logoInk(t).fill), maxLines = 1)
            Box(Modifier.fillMaxWidth().height(34.dp).kbInset(t.display.bg, t.display.frame, 8.dp), contentAlignment = Alignment.Center) {
                Text("02:45", style = TextStyle(fontFamily = t.display.font, color = t.display.text, fontSize = 18.sp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                KbButton3D(Icons.Filled.SkipPrevious, t.buttons.colors[0], "", {}, size = 36.dp, enabled = true)
                KbButton3D(Icons.Filled.PlayArrow, t.buttons.colors[1], "", {}, size = 36.dp)
                KbButton3D(Icons.Filled.SkipNext, t.buttons.colors[4], "", {}, size = 36.dp)
            }
            Row(Modifier.fillMaxWidth().height(22.dp).kbInset(t.playlist.bg, t.shell.dark, 6.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                t.eq.caps.take(10).forEachIndexed { i, c -> Box(Modifier.weight(1f).padding(horizontal = 1.dp).height((6 + (i * 7) % 12).dp).background(c)) }
            }
        }
    }
}

@Composable
private fun MixEditor(initial: CustomTheme, onDismiss: () -> Unit, onSave: (CustomTheme) -> Unit, onExport: (CustomTheme) -> Unit) {
    var ct by remember { mutableStateOf(initial) }
    val opts = Themes.ALL.map { it.id to it.name }
    val preview = remember(ct) { ThemeResolver.compose(ct) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mix_editor)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) { Box(Modifier.width(170.dp)) { ThemeCard(preview, false) {} } }
                OutlinedTextField(ct.name, { ct = ct.copy(name = it.take(40)) }, singleLine = true, label = { Text(stringResource(R.string.theme_name)) })
                @Composable fun comp(label: Int, sel: String, set: (String) -> CustomTheme) { Text(stringResource(label), fontSize = 13.sp); ChoiceRow(opts, sel) { ct = set(it) } }
                comp(R.string.comp_shell, ct.shellFrom) { ct.copy(shellFrom = it) }
                comp(R.string.comp_buttons, ct.buttonsFrom) { ct.copy(buttonsFrom = it) }
                comp(R.string.comp_display, ct.displayFrom) { ct.copy(displayFrom = it) }
                comp(R.string.comp_slider, ct.sliderFrom) { ct.copy(sliderFrom = it) }
                comp(R.string.comp_eq, ct.eqFrom) { ct.copy(eqFrom = it) }
                comp(R.string.comp_playlist, ct.playlistFrom) { ct.copy(playlistFrom = it) }
                comp(R.string.comp_logo, ct.logoFrom) { ct.copy(logoFrom = it) }
                Text(stringResource(R.string.primary_color), fontSize = 13.sp); ColorRow(ct.primary) { ct = ct.copy(primary = it) }
                Text(stringResource(R.string.secondary_color), fontSize = 13.sp); ColorRow(ct.secondary) { ct = ct.copy(secondary = it) }
                LabeledSlider(stringResource(R.string.texture_strength), ct.textureAlpha, 0f..1f, { ct = ct.copy(textureAlpha = it) })
                Row {
                    TextButton({ ct = ct.copy(primary = null, secondary = null, textureAlpha = 1f) }) { Text(stringResource(R.string.reset)) }
                    TextButton({ onExport(ct) }) { Text(stringResource(R.string.export_skin)) }
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = { TextButton({ if (ct.name.isNotBlank()) onSave(ct) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
}
