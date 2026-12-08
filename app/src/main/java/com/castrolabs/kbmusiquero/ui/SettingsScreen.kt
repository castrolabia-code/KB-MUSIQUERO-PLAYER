package com.castrolabs.kbmusiquero.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.castrolabs.kbmusiquero.BuildConfig
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.data.GraphicsQuality
import com.castrolabs.kbmusiquero.data.PhotoMode
import com.castrolabs.kbmusiquero.data.TextAlignOpt
import com.castrolabs.kbmusiquero.data.UiMode
import com.castrolabs.kbmusiquero.data.VizSettings
import com.castrolabs.kbmusiquero.photo.PhotoFilters
import com.castrolabs.kbmusiquero.theme.KbFonts
import com.castrolabs.kbmusiquero.ui.components.EditionLabel
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.kbShell
import com.castrolabs.kbmusiquero.viz.Visualizers

@Composable
fun SettingsScreen(vm: MainViewModel, s: AppSettings, onBack: () -> Unit) {
    val theme = LocalKbTheme.current
    val pl = theme.playlist
    var confirmReset by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::pickPhoto) }

    Column(Modifier.fillMaxSize().background(theme.shell.dark).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KbButton3D(Icons.AutoMirrored.Filled.ArrowBack, theme.buttons.colors[4], stringResource(R.string.back), onBack, size = 44.dp)
            Text("  " + stringResource(R.string.settings), color = theme.shell.light, fontSize = 22.sp, fontFamily = theme.titleFont)
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
            // ---- Apariencia / modo ----
            Section(stringResource(R.string.appearance)) {
                Text(stringResource(R.string.ui_mode), color = pl.text)
                ChoiceRow(listOf(UiMode.FULL to stringResource(R.string.mode_full), UiMode.COMPACT to stringResource(R.string.mode_compact),
                    UiMode.CAR to stringResource(R.string.mode_car)), s.uiMode) { vm.setGeneral(s.copy(uiMode = it)) }
                SwitchRow(stringResource(R.string.time_remaining), s.showRemaining) { vm.setGeneral(s.copy(showRemaining = it)) }
            }
            // ---- Nombre de edición ----
            Section(stringResource(R.string.edition)) {
                val e = s.edition
                Box(Modifier.fillMaxWidth().height(64.dp).kbShell(theme, 1).padding(8.dp), contentAlignment = Alignment.Center) { EditionLabel(e) }
                OutlinedTextField(e.text, { vm.setEdition(e.copy(text = it.take(40))) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.edition_text)) })
                Text(stringResource(R.string.font), color = pl.text)
                ChoiceRow(KbFonts.EDITION.mapIndexed { i, f -> i to f.first }, e.fontIndex) { vm.setEdition(e.copy(fontIndex = it)) }
                LabeledSlider(stringResource(R.string.size), e.sizeSp, 12f..40f, { vm.setEdition(e.copy(sizeSp = it)) }) { "%.0f sp".format(it) }
                Text(stringResource(R.string.color), color = pl.text)
                ColorRow(e.color) { vm.setEdition(e.copy(color = it)) }
                Text(stringResource(R.string.align), color = pl.text)
                ChoiceRow(listOf(TextAlignOpt.START to "◧", TextAlignOpt.CENTER to "▣", TextAlignOpt.END to "◨"), e.align) { vm.setEdition(e.copy(align = it)) }
                LabeledSlider(stringResource(R.string.offset_x), e.offsetX, -60f..60f, { vm.setEdition(e.copy(offsetX = it)) }) { "%.0f".format(it) }
                LabeledSlider(stringResource(R.string.offset_y), e.offsetY, -20f..20f, { vm.setEdition(e.copy(offsetY = it)) }) { "%.0f".format(it) }
                SwitchRow(stringResource(R.string.shadow), e.shadow) { vm.setEdition(e.copy(shadow = it)) }
                SwitchRow(stringResource(R.string.outline), e.outline) { vm.setEdition(e.copy(outline = it)) }
                SwitchRow(stringResource(R.string.rainbow), e.rainbow) { vm.setEdition(e.copy(rainbow = it)) }
                TextButton({ vm.setEdition(com.castrolabs.kbmusiquero.data.EditionStyle()) }) { Text(stringResource(R.string.reset_section)) }
            }
            // ---- Fotografía ----
            Section(stringResource(R.string.photo)) {
                val p = s.photo
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(stringResource(R.string.photo_pick)) }
                    if (p.hasPhoto) OutlinedButton({ vm.removePhoto() }) { Text(stringResource(R.string.photo_remove)) }
                }
                Text(stringResource(R.string.photo_mode), color = pl.text)
                ChoiceRow(listOf(PhotoMode.FRAME to stringResource(R.string.photo_mode_frame), PhotoMode.BACKGROUND to stringResource(R.string.photo_mode_background),
                    PhotoMode.BOTH to stringResource(R.string.photo_mode_both), PhotoMode.ALBUM_ART to stringResource(R.string.photo_mode_album),
                    PhotoMode.OFF to stringResource(R.string.photo_mode_off)), p.mode) { vm.setPhoto(p.copy(mode = it)) }
                if (p.hasPhoto) {
                    Text(stringResource(R.string.filter), color = pl.text)
                    val names = listOf(R.string.f_original, R.string.f_bw, R.string.f_sepia, R.string.f_comic, R.string.f_pencil, R.string.f_graffiti,
                        R.string.f_painting, R.string.f_popart, R.string.f_neon, R.string.f_retro).map { stringResource(it) }
                    ChoiceRow((0 until PhotoFilters.COUNT).map { it to names[it] }, p.filter) { vm.setPhoto(p.copy(filter = it)) }
                    Text(stringResource(R.string.filter_note), color = pl.dim, fontSize = 11.sp)
                    LabeledSlider(stringResource(R.string.zoom), p.zoom, 1f..3f, { vm.setPhoto(p.copy(zoom = it)) })
                    LabeledSlider(stringResource(R.string.pos_x), p.offsetX, -1f..1f, { vm.setPhoto(p.copy(offsetX = it)) })
                    LabeledSlider(stringResource(R.string.pos_y), p.offsetY, -1f..1f, { vm.setPhoto(p.copy(offsetY = it)) })
                    LabeledSlider(stringResource(R.string.rotation), p.rotation, -180f..180f, { vm.setPhoto(p.copy(rotation = it)) }) { "%.0f°".format(it) }
                    LabeledSlider(stringResource(R.string.brightness), p.brightness, -0.5f..0.5f, { vm.setPhoto(p.copy(brightness = it)) })
                    LabeledSlider(stringResource(R.string.contrast), p.contrast, 0.5f..2f, { vm.setPhoto(p.copy(contrast = it)) })
                    LabeledSlider(stringResource(R.string.saturation), p.saturation, 0f..2f, { vm.setPhoto(p.copy(saturation = it)) })
                    LabeledSlider(stringResource(R.string.photo_opacity), p.photoOpacity, 0f..1f, { vm.setPhoto(p.copy(photoOpacity = it)) }) { "${(it * 100).toInt()} %" }
                    LabeledSlider(stringResource(R.string.shell_opacity), p.shellOpacity, 0.3f..1f, { vm.setPhoto(p.copy(shellOpacity = it)) }) { "${(it * 100).toInt()} %" }
                    LabeledSlider(stringResource(R.string.panel_opacity), p.panelOpacity, 0.5f..1f, { vm.setPhoto(p.copy(panelOpacity = it)) }) { "${(it * 100).toInt()} %" }
                    LabeledSlider(stringResource(R.string.bg_blur), p.backgroundBlur, 0f..1f, { vm.setPhoto(p.copy(backgroundBlur = it)) })
                    SwitchRow(stringResource(R.string.contrast_layer), p.contrastLayer) { vm.setPhoto(p.copy(contrastLayer = it)) }
                    TextButton({ vm.restorePhotoEdits() }) { Text(stringResource(R.string.restore_original)) }
                }
            }
            // ---- Visualizadores ----
            Section(stringResource(R.string.visualizer)) {
                val v = s.viz
                ChoiceRow(Visualizers.NAMES.mapIndexed { i, n -> i to "${i + 1}. $n" }, v.index) { vm.setViz(v.copy(index = it)) }
                LabeledSlider(stringResource(R.string.sensitivity), v.sensitivity, 0.3f..3f, { vm.setViz(v.copy(sensitivity = it)) })
                LabeledSlider(stringResource(R.string.visual_speed), v.speed, 0.2f..3f, { vm.setViz(v.copy(speed = it)) })
                LabeledSlider(stringResource(R.string.intensity), v.intensity, 0.3f..2.5f, { vm.setViz(v.copy(intensity = it)) })
                LabeledSlider(stringResource(R.string.smoothing), v.smoothing, 0f..0.95f, { vm.setViz(v.copy(smoothing = it)) })
                LabeledSlider(stringResource(R.string.density), v.density, 0.3f..2f, { vm.setViz(v.copy(density = it)) })
                LabeledSlider(stringResource(R.string.sync_offset), v.syncMs.toFloat(), 0f..800f, { vm.setViz(v.copy(syncMs = it.toInt())) }) { "${it.toInt()} ms" }
                SwitchRow(stringResource(R.string.custom_colors), v.customColors) { vm.setViz(v.copy(customColors = it)) }
                if (v.customColors) { ColorRow(v.colorA) { vm.setViz(v.copy(colorA = it)) }; ColorRow(v.colorB) { vm.setViz(v.copy(colorB = it)) } }
                TextButton({ vm.setViz(VizSettings(index = v.index)) }) { Text(stringResource(R.string.reset_section)) }
            }
            // ---- Rendimiento / accesibilidad ----
            Section(stringResource(R.string.performance)) {
                Text(stringResource(R.string.quality), color = pl.text)
                ChoiceRow(listOf(GraphicsQuality.LOW to stringResource(R.string.quality_low), GraphicsQuality.BALANCED to stringResource(R.string.quality_balanced),
                    GraphicsQuality.HIGH to stringResource(R.string.quality_high)), s.quality) { vm.setGeneral(s.copy(quality = it)) }
            }
            Section(stringResource(R.string.accessibility)) {
                SwitchRow(stringResource(R.string.haptics), s.haptics) { vm.setGeneral(s.copy(haptics = it)) }
                SwitchRow(stringResource(R.string.splash), s.splash) { vm.setGeneral(s.copy(splash = it)) }
            }
            // ---- Idioma ----
            Section(stringResource(R.string.language)) {
                val cur = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
                ChoiceRow(listOf("" to stringResource(R.string.lang_system), "es" to "Español", "en" to "English", "pt" to "Português"), cur) {
                    AppCompatDelegate.setApplicationLocales(if (it.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(it))
                }
            }
            Section(stringResource(R.string.privacy)) { Text(stringResource(R.string.privacy_summary), color = pl.text, fontSize = 13.sp) }
            Section(stringResource(R.string.about)) {
                Text("KB MUSIQUERO PLAYER — By Castro Labs", color = pl.text)
                Text(stringResource(R.string.version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), color = pl.dim, fontSize = 12.sp)
                Text(stringResource(R.string.pending_features), color = pl.dim, fontSize = 12.sp)
                OutlinedButton({ confirmReset = true }, Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.reset_all)) }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(40.dp))
        }
    }
    if (confirmReset) AlertDialog(onDismissRequest = { confirmReset = false }, text = { Text(stringResource(R.string.reset_confirm)) },
        confirmButton = { TextButton({ vm.resetAll(); confirmReset = false }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.cancel)) } })
}
