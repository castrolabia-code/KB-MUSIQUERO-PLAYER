package com.castrolabs.kbmusiquero.ui.radio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.RadioLook
import com.castrolabs.kbmusiquero.data.RadioSettings
import com.castrolabs.kbmusiquero.data.RadioStyle
import com.castrolabs.kbmusiquero.radio.RadioIo
import com.castrolabs.kbmusiquero.ui.ChoiceRow
import com.castrolabs.kbmusiquero.ui.LabeledSlider
import com.castrolabs.kbmusiquero.ui.Section
import com.castrolabs.kbmusiquero.ui.SwitchRow
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import kotlinx.coroutines.launch

data class RadioSettingsCallbacks(
    val back: () -> Unit = {},
    val set: (RadioSettings) -> Unit = {},
    val importPreview: suspend (Uri) -> RadioIo.Preview? = { null },
    val applyImport: (RadioIo.Preview, Boolean) -> Unit = { _, _ -> },
    val export: (Uri, Boolean) -> Unit = { _, _ -> },
    val restoreFactory: () -> Unit = {},
    val diagnostics: () -> String = { "" },
)

@Composable
fun RadioSettingsScreen(r: RadioSettings, cb: RadioSettingsCallbacks, openDiagnostics: Boolean = false, sleepAt: Long? = null, onSleep: (Int) -> Unit = {}) {
    var sleepOpen by remember { mutableStateOf(false) }
    if (sleepOpen) SleepDialog(sleepAt, onSleep) { sleepOpen = false }
    val theme = LocalKbTheme.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<RadioIo.Preview?>(null) }
    var importErr by remember { mutableStateOf(false) }
    var confirmFactory by remember { mutableStateOf(false) }
    var diag by remember { mutableStateOf(if (openDiagnostics) cb.diagnostics() else null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { val p = cb.importPreview(uri); if (p == null) importErr = true else preview = p }
    }
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { cb.export(it, false) } }
    val exportM3u = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri -> uri?.let { cb.export(it, true) } }
    Column(Modifier.fillMaxSize().background(theme.shell.dark).safeDrawingPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(cb.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
            Text(stringResource(R.string.r_settings), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp)) {
            Section(stringResource(R.string.r_s_look), initiallyExpanded = true) {
                Text(stringResource(R.string.r_s_style), color = Color.White)
                ChoiceRow(listOf(RadioStyle.VINTAGE to stringResource(R.string.r_vintage), RadioStyle.DIGITAL to stringResource(R.string.r_digital)), r.style) { cb.set(r.copy(style = it)) }
                Text(stringResource(R.string.r_s_finish), color = Color.White)
                ChoiceRow(listOf(RadioLook.FOLLOW_THEME to stringResource(R.string.r_look_theme), RadioLook.WALNUT to stringResource(R.string.r_look_walnut),
                    RadioLook.BRUSHED_STEEL to stringResource(R.string.r_look_steel)), r.look) { cb.set(r.copy(look = it)) }
                SwitchRow(stringResource(R.string.r_s_anim), r.modeAnimation) { cb.set(r.copy(modeAnimation = it)) }
                SwitchRow(stringResource(R.string.r_s_click), r.clickSound) { cb.set(r.copy(clickSound = it)) }
            }
            Section(stringResource(R.string.r_s_audio)) {
                SwitchRow(stringResource(R.string.r_s_eq_ind), r.eqIndependent) { cb.set(r.copy(eqIndependent = it)) }
                Text(stringResource(R.string.r_s_eq_note), color = Color.LightGray, fontSize = 11.sp)
            }
            Section(stringResource(R.string.r_s_network)) {
                LabeledSlider(stringResource(R.string.r_s_conn_timeout), r.connectTimeoutS.toFloat(), 3f..60f, { cb.set(r.copy(connectTimeoutS = it.toInt())) }) { "${it.toInt()} s" }
                LabeledSlider(stringResource(R.string.r_s_read_timeout), r.readTimeoutS.toFloat(), 5f..120f, { cb.set(r.copy(readTimeoutS = it.toInt())) }) { "${it.toInt()} s" }
                LabeledSlider(stringResource(R.string.r_s_retries), r.maxRetries.toFloat(), 0f..20f, { cb.set(r.copy(maxRetries = it.toInt())) }) { "${it.toInt()}" }
                SwitchRow(stringResource(R.string.r_s_wifi_only), r.wifiOnly) { cb.set(r.copy(wifiOnly = it)) }
                SwitchRow(stringResource(R.string.r_s_mobile_warn), r.mobileWarning) { cb.set(r.copy(mobileWarning = it)) }
                Text(stringResource(R.string.r_s_net_note), color = Color.LightGray, fontSize = 11.sp)
            }
            Section(stringResource(R.string.r_sleep)) {
                OutlinedButton({ sleepOpen = true }) { Text(stringResource(R.string.r_sleep)) }
            }
            Section(stringResource(R.string.r_s_io)) {
                Button({ importer.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "audio/x-scpls", "application/json", "text/plain", "application/octet-stream")) }) {
                    Text(stringResource(R.string.r_import))
                }
                Text(stringResource(R.string.r_import_note), color = Color.LightGray, fontSize = 11.sp)
                OutlinedButton({ exportJson.launch("musiquero_radios.json") }) { Text(stringResource(R.string.r_export_json)) }
                OutlinedButton({ exportM3u.launch("musiquero_radios.m3u") }) { Text(stringResource(R.string.r_export_m3u)) }
                OutlinedButton({ confirmFactory = true }) { Text(stringResource(R.string.r_factory_restore)) }
            }
            Section(stringResource(R.string.r_diag), initiallyExpanded = openDiagnostics) {
                OutlinedButton({ diag = cb.diagnostics() }) { Text(stringResource(R.string.r_diag_refresh)) }
                diag?.let { text ->
                    SelectionContainer { Text(text, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                    Button({
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("KB Musiquero diagnóstico", text))
                    }) { Text(stringResource(R.string.r_diag_copy)) }
                    Text(stringResource(R.string.r_diag_note), color = Color.LightGray, fontSize = 11.sp)
                }
            }
        }
    }
    preview?.let { p ->
        AlertDialog(onDismissRequest = { preview = null }, title = { Text(stringResource(R.string.r_import_preview, p.kind)) },
            text = {
                Column {
                    Text(stringResource(R.string.r_import_counts, p.toAdd.size, p.duplicates, p.rejected))
                    p.toAdd.take(12).forEach { Text("• ${it.name}", fontSize = 12.sp) }
                    if (p.toAdd.size > 12) Text("…", fontSize = 12.sp)
                    if (p.backup != null) Text(stringResource(R.string.r_import_backup_note), fontSize = 12.sp, color = Color(0xFFE65100))
                }
            },
            confirmButton = {
                Row {
                    if (p.backup != null) TextButton({ cb.applyImport(p, true); preview = null }) { Text(stringResource(R.string.r_import_restore)) }
                    TextButton({ cb.applyImport(p, false); preview = null }, enabled = p.toAdd.isNotEmpty()) { Text(stringResource(R.string.r_import_add)) }
                }
            },
            dismissButton = { TextButton({ preview = null }) { Text(stringResource(R.string.cancel)) } })
    }
    if (importErr) AlertDialog(onDismissRequest = { importErr = false }, title = { Text(stringResource(R.string.r_import)) },
        text = { Text(stringResource(R.string.r_import_invalid)) }, confirmButton = { TextButton({ importErr = false }) { Text(stringResource(R.string.close)) } })
    if (confirmFactory) AlertDialog(onDismissRequest = { confirmFactory = false }, title = { Text(stringResource(R.string.r_factory_restore)) },
        text = { Text(stringResource(R.string.r_factory_restore_text)) },
        confirmButton = { TextButton({ cb.restoreFactory(); confirmFactory = false }) { Text(stringResource(R.string.r_factory_restore)) } },
        dismissButton = { TextButton({ confirmFactory = false }) { Text(stringResource(R.string.cancel)) } })
    @Suppress("UNUSED_EXPRESSION") Modifier.fillMaxWidth()
}
