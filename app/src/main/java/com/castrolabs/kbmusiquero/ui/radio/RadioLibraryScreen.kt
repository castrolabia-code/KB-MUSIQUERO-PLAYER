package com.castrolabs.kbmusiquero.ui.radio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.playback.EngineState
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.RadioLibrary
import com.castrolabs.kbmusiquero.radio.RadioStatus
import com.castrolabs.kbmusiquero.radio.RbStation
import com.castrolabs.kbmusiquero.radio.Station
import com.castrolabs.kbmusiquero.radio.StationSource
import com.castrolabs.kbmusiquero.radio.UrlSafety
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.kbInset
import com.castrolabs.kbmusiquero.ui.newUserStation
import kotlinx.coroutines.launch

enum class LibTab { ALL, AM, FM, ONLINE, FAVORITES, MEMORIES, RECENTS, MINE, SEARCH }

data class LibraryCallbacks(
    val back: () -> Unit = {},
    val play: (String) -> Unit = {},
    val toggleFavorite: (String) -> Unit = {},
    val moveFavorite: (Int, Int) -> Unit = { _, _ -> },
    val setGroup: (String, String?) -> Unit = { _, _ -> },
    val assignMemory: (Int, String) -> Unit = { _, _ -> },
    val clearMemory: (Int) -> Unit = {},
    val moveMemory: (Int, Int) -> Unit = { _, _ -> },
    val delete: (String) -> Unit = {},
    val edit: (Station?) -> Unit = {},
    val openSearch: () -> Unit = {},
    val repairCandidates: suspend (Station) -> List<RbStation> = { emptyList() },
    val applyRepair: (Station, RbStation) -> Unit = { _, _ -> },
)

@Composable
fun RadioLibraryScreen(lib: RadioLibrary, engine: EngineState, cb: LibraryCallbacks, initialTab: LibTab = LibTab.ALL) {
    val theme = LocalKbTheme.current
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var filter by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<Station?>(null) }
    var memoryFor by remember { mutableStateOf<Station?>(null) }
    var groupFor by remember { mutableStateOf<Station?>(null) }
    var repairFor by remember { mutableStateOf<Station?>(null) }
    var pickForSlot by remember { mutableStateOf(0) }
    val tabs = LibTab.entries
    val tabNames = listOf(R.string.r_tab_all, R.string.r_tab_am, R.string.r_tab_fm, R.string.r_tab_online, R.string.r_tab_fav, R.string.r_tab_mem,
        R.string.r_tab_recent, R.string.r_tab_mine, R.string.r_tab_search)
    Column(Modifier.fillMaxSize().background(theme.shell.dark).safeDrawingPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(cb.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
            Text(stringResource(R.string.r_library), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
            IconButton({ cb.edit(null) }) { Icon(Icons.Filled.Add, stringResource(R.string.r_add), tint = Color.White) }
        }
        ScrollableTabRow(selectedTabIndex = tab.ordinal, containerColor = theme.shell.dark, contentColor = Color.White, edgePadding = 4.dp) {
            tabs.forEachIndexed { i, t ->
                Tab(tab == t, { if (t == LibTab.SEARCH) cb.openSearch() else tab = t }, text = { Text(stringResource(tabNames[i]), fontSize = 13.sp) })
            }
        }
        if (tab != LibTab.MEMORIES) OutlinedTextField(filter, { filter = it.take(40) }, Modifier.fillMaxWidth().padding(8.dp), singleLine = true,
            placeholder = { Text(stringResource(R.string.r_filter)) })
        if (tab == LibTab.FAVORITES) {
            val groups = lib.favorites.mapNotNull { lib.groups[it] }.distinct().sorted()
            if (groups.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf<String?>(null) + groups).forEach { g ->
                    val sel = group == g
                    Text(g ?: stringResource(R.string.r_all_groups), Modifier.clip(RoundedCornerShape(10.dp)).background(if (sel) theme.buttons.colors[1] else Color(0xFF333333))
                        .clickable { group = g }.padding(horizontal = 10.dp, vertical = 6.dp), color = if (sel) Color(0xFF111111) else Color.White, fontSize = 12.sp)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp).kbInset(theme.playlist.bg, theme.shell.dark, 14.dp).padding(4.dp)) {
            if (tab == LibTab.MEMORIES) {
                LazyColumn {
                    items((1..RadioLibrary.MEMORIES).toList()) { slot ->
                        val st = lib.byId(lib.memories[slot - 1])
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${if (slot <= 10) "A" else "B"} %02d".format(slot), color = theme.playlist.highlight, fontWeight = FontWeight.Black, modifier = Modifier.width(56.dp))
                            Column(Modifier.weight(1f).clickable { st?.let { cb.play(it.id) } }) {
                                Text(st?.name ?: stringResource(R.string.r_memory_empty), color = if (st != null) theme.playlist.text else theme.playlist.dim, maxLines = 1)
                                st?.let { Text(it.bandLabel(), color = theme.playlist.dim, fontSize = 11.sp) }
                            }
                            IconButton({ pickForSlot = slot }) { Icon(Icons.Filled.Add, stringResource(R.string.r_memory_assign_action), tint = theme.playlist.dim) }
                            IconButton({ cb.moveMemory(slot, slot - 1) }, enabled = slot > 1) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), tint = theme.playlist.dim) }
                            IconButton({ cb.moveMemory(slot, slot + 1) }, enabled = slot < RadioLibrary.MEMORIES) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down), tint = theme.playlist.dim) }
                            IconButton({ cb.clearMemory(slot) }, enabled = st != null) { Icon(Icons.Filled.Close, stringResource(R.string.r_memory_clear), tint = theme.playlist.dim) }
                        }
                    }
                }
            } else {
                val list = remember(lib, tab, filter, group) { tabList(lib, tab, filter, group) }
                if (list.isEmpty()) Text(stringResource(R.string.r_empty_list), Modifier.align(Alignment.Center), color = theme.playlist.dim)
                LazyColumn {
                    itemsIndexed(list, key = { _, s -> s.id }) { i, st ->
                        StationRow(st, lib, engine, cb, favIndex = if (tab == LibTab.FAVORITES && group == null && filter.isBlank()) i else -1,
                            favCount = list.size,
                            onMemory = { memoryFor = st }, onDelete = { confirmDelete = st }, onGroup = { groupFor = st }, onRepair = { repairFor = st })
                    }
                }
            }
        }
    }
    confirmDelete?.let { st ->
        AlertDialog(onDismissRequest = { confirmDelete = null }, title = { Text(stringResource(R.string.r_delete_title)) },
            text = { Text(stringResource(if (st.source == StationSource.FACTORY) R.string.r_delete_factory_text else R.string.r_delete_text, st.name)) },
            confirmButton = { TextButton({ cb.delete(st.id); confirmDelete = null }) { Text(stringResource(R.string.remove)) } },
            dismissButton = { TextButton({ confirmDelete = null }) { Text(stringResource(R.string.cancel)) } })
    }
    memoryFor?.let { st ->
        MemoryPicker(lib, st, onPick = { slot -> cb.assignMemory(slot, st.id); memoryFor = null }, onDismiss = { memoryFor = null })
    }
    if (pickForSlot > 0) StationPicker(lib, onPick = { st -> cb.assignMemory(pickForSlot, st.id); pickForSlot = 0 }, onDismiss = { pickForSlot = 0 })
    groupFor?.let { st ->
        var g by remember(st.id) { mutableStateOf(lib.groups[st.id] ?: "") }
        AlertDialog(onDismissRequest = { groupFor = null }, title = { Text(stringResource(R.string.r_group)) },
            text = { OutlinedTextField(g, { g = it.take(30) }, singleLine = true, label = { Text(stringResource(R.string.r_group_name)) }) },
            confirmButton = { TextButton({ cb.setGroup(st.id, g.ifBlank { null }); groupFor = null }) { Text(stringResource(R.string.r_save)) } },
            dismissButton = { TextButton({ groupFor = null }) { Text(stringResource(R.string.cancel)) } })
    }
    repairFor?.let { st -> RepairDialog(st, cb) { repairFor = null } }
}

fun tabList(lib: RadioLibrary, tab: LibTab, filter: String, group: String?): List<Station> {
    val base = when (tab) {
        LibTab.ALL -> lib.stations.sortedBy { it.name.lowercase() }
        LibTab.AM -> lib.bandStations(Band.AM)
        LibTab.FM -> lib.bandStations(Band.FM)
        LibTab.ONLINE -> lib.bandStations(Band.ONLINE)
        LibTab.FAVORITES -> lib.favorites.mapNotNull { lib.byId(it) }.filter { group == null || lib.groups[it.id] == group }
        LibTab.RECENTS -> lib.recents.mapNotNull { lib.byId(it) }
        LibTab.MINE -> lib.stations.filter { it.source != StationSource.FACTORY || it.customized }.sortedBy { it.name.lowercase() }
        LibTab.MEMORIES, LibTab.SEARCH -> emptyList()
    }
    val f = filter.trim().lowercase()
    return if (f.isEmpty()) base else base.filter { s ->
        listOfNotNull(s.name, s.shortName, s.city, s.genre, s.frequency, s.country).any { it.lowercase().contains(f) }
    }
}

@Composable
private fun StationRow(st: Station, lib: RadioLibrary, engine: EngineState, cb: LibraryCallbacks, favIndex: Int, favCount: Int,
                       onMemory: () -> Unit, onDelete: () -> Unit, onGroup: () -> Unit, onRepair: () -> Unit) {
    val theme = LocalKbTheme.current
    val pl = theme.playlist
    val cur = engine.station?.id == st.id
    var menu by remember { mutableStateOf(false) }
    val fav = lib.isFavorite(st.id)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (cur) pl.highlight.copy(alpha = .2f) else Color.Transparent)
        .clickable(onClickLabel = stringResource(R.string.cd_play)) { cb.play(st.id) }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        StationBadgeView(st, 40.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text((if (cur && engine.status == RadioStatus.PLAYING) "▶ " else "") + st.name, color = if (cur) pl.highlight else pl.text, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            val mem = lib.memoryOf(st.id)?.let { "M%02d".format(it) }
            Text(listOfNotNull(st.bandLabel(), st.city, mem, lib.groups[st.id]).joinToString(" · "), color = pl.dim, fontSize = 11.sp, maxLines = 1)
            Text(stringResource(if (st.verified) R.string.r_verified else R.string.r_unverified), color = if (st.verified) Color(0xFF69F0AE) else Color(0xFFFFD740), fontSize = 10.sp)
        }
        if (favIndex >= 0) {
            IconButton({ cb.moveFavorite(favIndex, favIndex - 1) }, enabled = favIndex > 0) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), tint = pl.dim) }
            IconButton({ cb.moveFavorite(favIndex, favIndex + 1) }, enabled = favIndex < favCount - 1) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down), tint = pl.dim) }
        }
        IconButton({ cb.toggleFavorite(st.id) }) {
            Icon(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, stringResource(if (fav) R.string.r_fav_remove else R.string.r_fav_add),
                tint = if (fav) Color(0xFFFF5252) else pl.dim)
        }
        Box {
            IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.r_more), tint = pl.dim) }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text(stringResource(R.string.cd_play)) }, { menu = false; cb.play(st.id) }, leadingIcon = { Icon(Icons.Filled.PlayArrow, null) })
                DropdownMenuItem({ Text(stringResource(R.string.r_edit)) }, { menu = false; cb.edit(st) })
                DropdownMenuItem({ Text(stringResource(R.string.r_memory_assign_action)) }, { menu = false; onMemory() })
                if (fav) DropdownMenuItem({ Text(stringResource(R.string.r_group)) }, { menu = false; onGroup() })
                DropdownMenuItem({ Text(stringResource(R.string.r_repair)) }, { menu = false; onRepair() })
                DropdownMenuItem({ Text(stringResource(R.string.remove)) }, { menu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun MemoryPicker(lib: RadioLibrary, st: Station, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var slot by remember { mutableStateOf(0) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.r_memory_assign_action) + ": " + st.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                (1..RadioLibrary.MEMORIES).chunked(5).forEach { row ->
                    Row { row.forEach { s ->
                        val occ = lib.byId(lib.memories[s - 1])
                        Text("%02d".format(s), Modifier.padding(3.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (slot == s) Color(0xFFFFD21F) else if (occ != null) Color(0xFF555555) else Color(0xFF2E7D32))
                            .clickable { slot = s }.padding(horizontal = 10.dp, vertical = 8.dp)
                            .semantics { contentDescription = "M$s ${occ?.name ?: ""}" }, color = if (slot == s) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                    } }
                }
                if (slot > 0) Text(stringResource(R.string.r_memory_assign_text, st.name, slot, lib.byId(lib.memories[slot - 1])?.name ?: stringResource(R.string.r_memory_empty)), fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton({ if (slot > 0) onPick(slot) }, enabled = slot > 0) { Text(stringResource(R.string.r_save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun StationPicker(lib: RadioLibrary, onPick: (Station) -> Unit, onDismiss: () -> Unit) {
    var f by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.r_pick_station)) },
        text = {
            Column {
                OutlinedTextField(f, { f = it.take(30) }, singleLine = true, placeholder = { Text(stringResource(R.string.r_filter)) })
                LazyColumn(Modifier.height(320.dp)) {
                    items(tabList(lib, LibTab.ALL, f, null), key = { it.id }) { s ->
                        Text("${s.name} — ${s.bandLabel()}", Modifier.fillMaxWidth().clickable { onPick(s) }.padding(10.dp))
                    }
                }
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun RepairDialog(st: Station, cb: LibraryCallbacks, onDismiss: () -> Unit) {
    var cands by remember { mutableStateOf<List<RbStation>?>(null) }
    var chosen by remember { mutableStateOf<RbStation?>(null) }
    val scope = rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(st.id) { cands = runCatching { cb.repairCandidates(st) }.getOrDefault(emptyList()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.r_repair) + ": " + st.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.r_repair_intro), fontSize = 12.sp)
                Text(stringResource(R.string.r_repair_current, UrlSafety.redact(st.url)), fontSize = 11.sp, color = Color.Gray)
                when (val c = cands) {
                    null -> Text(stringResource(R.string.r_searching))
                    emptyList<RbStation>() -> Text(stringResource(R.string.r_repair_none))
                    else -> c.forEach { r ->
                        val sel = chosen?.uuid == r.uuid
                        Column(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (sel) Color(0x33FFD21F) else Color.Transparent).clickable { chosen = r }.padding(6.dp)) {
                            Text(r.name, fontWeight = FontWeight.Bold)
                            Text(listOfNotNull(r.country, r.state, r.codec, r.bitrate.takeIf { it > 0 }?.let { "$it kbps" }).joinToString(" · "), fontSize = 11.sp)
                            Text(UrlSafety.redact(r.playableUrl), fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
                chosen?.let { Text(stringResource(R.string.r_repair_confirm), fontSize = 12.sp, color = Color(0xFFE65100)) }
            }
        },
        confirmButton = { TextButton({ chosen?.let { cb.applyRepair(st, it) }; onDismiss() }, enabled = chosen != null) { Text(stringResource(R.string.r_repair_apply)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
    @Suppress("UNUSED_EXPRESSION") scope
}

// ----------------------------------------------------------------------------------- Alta / edición
/**
 * Formulario de emisora. Obligatorios: nombre y URL. PROBAR RADIO reproduce la URL como vista previa (sin guardarla)
 * y muestra el resultado real; se puede guardar sin verificar.
 */
@Composable
fun StationEditor(original: Station?, engine: EngineState, onTest: (Station) -> Unit, onStopTest: () -> Unit,
                  onSave: (Station, Boolean) -> String?, onDismiss: () -> Unit, validateUrl: (String) -> String? = { null }) {
    Dialog(onDismissRequest = { onStopTest(); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        StationEditorForm(original, engine, onTest, onStopTest, onSave, onDismiss, validateUrl, Modifier.fillMaxWidth(0.95f))
    }
}

/** Contenido del formulario (separado del diálogo para poder capturarlo y reutilizarlo). */
@Composable
fun StationEditorForm(original: Station?, engine: EngineState, onTest: (Station) -> Unit, onStopTest: () -> Unit,
                      onSave: (Station, Boolean) -> String?, onDismiss: () -> Unit, validateUrl: (String) -> String? = { null },
                      modifier: Modifier = Modifier, initiallyTested: Boolean = false) {
    val isNew = original == null
    var name by remember { mutableStateOf(original?.name ?: "") }
    var url by remember { mutableStateOf(original?.url ?: "https://") }
    var short by remember { mutableStateOf(original?.shortName ?: "") }
    var band by remember { mutableStateOf(original?.band ?: Band.ONLINE) }
    var freq by remember { mutableStateOf(original?.frequency ?: "") }
    var country by remember { mutableStateOf(original?.country ?: "Argentina") }
    var city by remember { mutableStateOf(original?.city ?: "") }
    var genre by remember { mutableStateOf(original?.genre ?: "") }
    var logo by remember { mutableStateOf(original?.logoUrl ?: "") }
    var alt by remember { mutableStateOf(original?.altUrl ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var tested by remember { mutableStateOf(initiallyTested) }
    fun build(): Station {
        val base = original ?: newUserStation(name.trim(), url.trim())
        return base.copy(name = name.trim().take(Station.MAX_NAME), url = url.trim(), shortName = short.trim().ifBlank { name.trim() }.take(Station.MAX_SHORT),
            band = band, frequency = freq.trim().ifBlank { null }, country = country.trim().ifBlank { null }, countryCode = if (country.trim().equals("Argentina", true)) "AR" else base.countryCode,
            city = city.trim().ifBlank { null }, genre = genre.trim().ifBlank { null }, logoUrl = logo.trim().ifBlank { null }, altUrl = alt.trim().ifBlank { null })
    }
    val previewOk = tested && engine.preview && engine.status == RadioStatus.PLAYING && engine.station?.url == url.trim()
    run {
        Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF1E1E22)).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text(stringResource(if (isNew) R.string.r_add else R.string.r_edit), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (original?.source == StationSource.FACTORY) Text(stringResource(R.string.r_factory_edit_note), color = Color.Gray, fontSize = 11.sp)
            Field(stringResource(R.string.r_f_name) + " *", name) { name = it.take(Station.MAX_NAME) }
            Field(stringResource(R.string.r_f_url) + " *", url) { url = it.take(Station.MAX_URL); tested = false }
            Text(stringResource(R.string.https_note), color = Color.Gray, fontSize = 11.sp)
            Field(stringResource(R.string.r_f_short), short) { short = it.take(Station.MAX_SHORT) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                Band.entries.forEach { b ->
                    Text(b.name, Modifier.clip(RoundedCornerShape(8.dp)).background(if (band == b) Color(0xFFFFD21F) else Color(0xFF3A3A40)).clickable { band = b }
                        .padding(horizontal = 14.dp, vertical = 8.dp), color = if (band == b) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                }
            }
            if (band != Band.ONLINE) Field(stringResource(R.string.r_f_freq), freq) { freq = it.take(8) }
            Field(stringResource(R.string.r_f_country), country) { country = it.take(60) }
            Field(stringResource(R.string.r_f_city), city) { city = it.take(60) }
            Field(stringResource(R.string.r_f_genre), genre) { genre = it.take(60) }
            Field(stringResource(R.string.r_f_logo), logo) { logo = it.take(Station.MAX_URL) }
            Text(stringResource(R.string.r_f_logo_note), color = Color.Gray, fontSize = 11.sp)
            Field(stringResource(R.string.r_alt_url), alt) { alt = it.take(Station.MAX_URL) }
            Spacer(Modifier.height(8.dp))
            // Resultado de PROBAR RADIO (estado real del reproductor)
            if (tested && engine.preview) {
                val msg = when (engine.status) {
                    RadioStatus.PLAYING -> stringResource(R.string.r_test_ok)
                    RadioStatus.CONNECTING, RadioStatus.BUFFERING, RadioStatus.RECONNECTING -> statusText(engine)
                    else -> statusText(engine) + (errorText(engine)?.let { ": $it" } ?: "")
                }
                Text(msg, color = if (engine.status == RadioStatus.PLAYING) Color(0xFF69F0AE) else Color(0xFFFFD740), fontWeight = FontWeight.Bold)
            }
            error?.let { Text(it, color = Color(0xFFFF8A80)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton({
                    error = validateUrl(url.trim())
                    if (error == null) { onTest(build()); tested = true } else tested = false
                }) { Text(stringResource(R.string.r_test), color = Color(0xFF80D8FF), fontWeight = FontWeight.Black) }
                TextButton({ onStopTest(); onDismiss() }) { Text(stringResource(R.string.cancel), color = Color.White) }
                TextButton({
                    val st = build().let { if (previewOk) it.copy(verified = true, lastOkAt = System.currentTimeMillis()) else if (isNew || it.url != original?.url) it.copy(verified = false) else it }
                    error = onSave(st, isNew)
                    if (error == null) { onStopTest(); onDismiss() }
                }) { Text(stringResource(if (previewOk || (!isNew && original?.verified == true && original.url == url.trim())) R.string.r_save else R.string.r_save_unverified), color = Color(0xFFFFD21F), fontWeight = FontWeight.Black) }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth().padding(top = 4.dp), singleLine = true, label = { Text(label) },
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedLabelColor = Color(0xFFFFD21F), unfocusedLabelColor = Color.LightGray))
}
