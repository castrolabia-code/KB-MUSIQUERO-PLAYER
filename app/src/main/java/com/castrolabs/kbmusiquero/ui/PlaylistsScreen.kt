package com.castrolabs.kbmusiquero.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.playlist.SavedPlaylist
import com.castrolabs.kbmusiquero.theme.KbFonts
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import kotlinx.coroutines.launch

/** Playlists guardadas: crear desde la cola, reproducir, agregar, renombrar, exportar/importar M3U y eliminar. */
@Composable
fun PlaylistsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val theme = LocalKbTheme.current
    val pl = theme.playlist
    val all by vm.playlists.all.collectAsState()
    val scope = rememberCoroutineScope()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf<Pair<String?, String>?>(null) } // (id o null = nueva desde la cola, nombre)
    var deleting by remember { mutableStateOf<SavedPlaylist?>(null) }
    var exporting by remember { mutableStateOf<SavedPlaylist?>(null) }

    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { vm.toast(vm.importM3u(uri)) }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val p = exporting; exporting = null
        if (uri != null && p != null) vm.exportM3u(p, uri)
    }

    Column(Modifier.fillMaxSize().background(pl.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KbButton3D(Icons.AutoMirrored.Filled.ArrowBack, theme.buttons.colors[4], stringResource(R.string.back), onBack, size = 44.dp)
            Text("  " + stringResource(R.string.playlists), color = pl.text, fontSize = 22.sp, fontFamily = KbFonts.Montserrat,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 1)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ naming = null to "" }, enabled = !vm.queueIsEmpty()) { Text(stringResource(R.string.pl_save_queue)) }
            OutlinedButton({ import.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "application/x-mpegurl", "text/plain", "application/octet-stream")) }) {
                Text(stringResource(R.string.pl_import))
            }
        }
        if (all.isEmpty()) {
            Text(stringResource(R.string.pl_empty), color = pl.dim, modifier = Modifier.padding(20.dp))
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
            all.forEach { p ->
                item(key = p.id) {
                    val open = openId == p.id
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(pl.text.copy(alpha = .07f))) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { openId = if (open) null else p.id }.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, color = pl.text, fontWeight = FontWeight.Bold, fontFamily = KbFonts.Montserrat, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.pl_songs, p.entries.size), color = pl.dim, fontSize = 12.sp)
                            }
                            Text(if (open) "▾" else "▸", color = pl.highlight, fontSize = 18.sp)
                        }
                        if (open) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button({ vm.playPlaylist(p) }, enabled = p.entries.isNotEmpty()) { Text(stringResource(R.string.pl_play)) }
                                OutlinedButton({ vm.enqueuePlaylist(p) }, enabled = p.entries.isNotEmpty()) { Text(stringResource(R.string.pl_enqueue)) }
                                OutlinedButton({ naming = p.id to p.name }) { Text(stringResource(R.string.pl_rename)) }
                                OutlinedButton({ exporting = p; export.launch(p.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_") + ".m3u8") }) { Text(stringResource(R.string.pl_export)) }
                                OutlinedButton({ deleting = p }) { Text(stringResource(R.string.pl_delete)) }
                            }
                            Text(stringResource(R.string.pl_export_note), color = pl.dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                            Column(Modifier.fillMaxWidth().padding(6.dp)) {
                                p.entries.take(300).forEachIndexed { i, e ->
                                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { vm.playPlaylist(p, i) }.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(e.title, color = pl.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                                            e.artist?.let { Text(it, color = pl.dim, maxLines = 1, fontSize = 12.sp) }
                                        }
                                        IconButton({ vm.removeFromPlaylist(p.id, i) }) { Icon(Icons.Filled.Close, stringResource(R.string.remove), tint = pl.dim) }
                                    }
                                }
                                if (p.entries.size > 300) Text("+${p.entries.size - 300}", color = pl.dim, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    naming?.let { (id, initial) ->
        var name by remember(id) { mutableStateOf(initial) }
        AlertDialog(onDismissRequest = { naming = null },
            title = { Text(stringResource(if (id == null) R.string.pl_save_queue else R.string.pl_rename)) },
            text = { OutlinedTextField(name, { name = it.take(60) }, singleLine = true, label = { Text(stringResource(R.string.pl_name)) }) },
            confirmButton = {
                TextButton({
                    if (id == null) vm.saveQueueAsPlaylist(name.ifBlank { "Playlist" }) else vm.renamePlaylist(id, name)
                    naming = null
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton({ naming = null }) { Text(stringResource(R.string.cancel)) } })
    }
    deleting?.let { p ->
        AlertDialog(onDismissRequest = { deleting = null }, text = { Text(stringResource(R.string.pl_delete_confirm, p.name)) },
            confirmButton = { TextButton({ vm.deletePlaylist(p.id); deleting = null; if (openId == p.id) openId = null }) { Text(stringResource(R.string.pl_delete)) } },
            dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
