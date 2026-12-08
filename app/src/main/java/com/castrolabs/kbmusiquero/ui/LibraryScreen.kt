package com.castrolabs.kbmusiquero.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.library.LibraryQuery
import com.castrolabs.kbmusiquero.library.Song
import com.castrolabs.kbmusiquero.ui.components.KbButton3D
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.kbInset

private enum class LibTab(val res: Int) { SONGS(R.string.songs), ARTISTS(R.string.artists), ALBUMS(R.string.albums), GENRES(R.string.genres),
    YEARS(R.string.years), FOLDERS(R.string.folders), FAVORITES(R.string.favorites), RECENT(R.string.recently_added) }

@Composable
fun LibraryScreen(vm: MainViewModel, s: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val theme = LocalKbTheme.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; if (it) vm.scanLibrary() }
    val songs by vm.songs.collectAsState()
    val scanning by vm.scanning.collectAsState()
    LaunchedEffect(granted) { if (granted && songs == null) vm.scanLibrary() }

    var tab by rememberSaveable { mutableStateOf(LibTab.SONGS) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(LibraryQuery.Sort.TITLE) }
    var asc by rememberSaveable { mutableStateOf(true) }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    val pl = theme.playlist

    Column(Modifier.fillMaxSize().background(pl.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KbButton3D(Icons.AutoMirrored.Filled.ArrowBack, theme.buttons.colors[4], stringResource(R.string.back), { if (group != null) group = null else onBack() }, size = 44.dp)
            Text("  " + (group ?: stringResource(R.string.library)), color = pl.text, fontSize = 22.sp, fontFamily = com.castrolabs.kbmusiquero.theme.KbFonts.Montserrat, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 1)
            if (granted) IconButton({ vm.scanLibrary() }) { Icon(Icons.Filled.Refresh, stringResource(R.string.scanning), tint = pl.text) }
        }
        if (!granted) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.perm_audio), color = pl.text)
                Spacer(Modifier.width(12.dp))
                Button({ launcher.launch(perm) }, Modifier.padding(top = 16.dp)) { Text(stringResource(R.string.grant)) }
            }
            return@Column
        }
        if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        ScrollableTabRow(tab.ordinal, containerColor = pl.bg, contentColor = pl.highlight, edgePadding = 8.dp) {
            LibTab.entries.forEach { t -> Tab(tab == t, { tab = t; group = null }, text = { Text(stringResource(t.res)) }) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text(stringResource(R.string.search)) })
            var menu by remember { mutableStateOf(false) }
            Box {
                IconButton({ menu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.sort), tint = pl.text) }
                DropdownMenu(menu, { menu = false }) {
                    LibraryQuery.Sort.entries.forEach { so ->
                        DropdownMenuItem({ Text(so.name.lowercase().replace('_', ' ') + if (so == sort) (if (asc) " ↑" else " ↓") else "") },
                            { if (so == sort) asc = !asc else { sort = so; asc = true }; menu = false })
                    }
                }
            }
        }
        val all = songs ?: emptyList()
        val base = remember(all, tab, s.favorites) {
            when (tab) { LibTab.FAVORITES -> all.filter { it.uri in s.favorites }; LibTab.RECENT -> all.sortedByDescending { it.dateAdded }.take(200); else -> all }
        }
        val filtered = remember(base, query) { LibraryQuery.filter(base, query) }
        val keyOf: ((Song) -> String)? = when (tab) {
            LibTab.ARTISTS -> { x -> x.artist.ifBlank { "—" } }; LibTab.ALBUMS -> { x -> x.album.ifBlank { "—" } }
            LibTab.GENRES -> { x -> x.genre?.ifBlank { null } ?: "—" }; LibTab.YEARS -> { x -> if (x.year > 0) x.year.toString() else "—" }
            LibTab.FOLDERS -> { x -> x.folder.ifBlank { "/" } }; else -> null
        }
        Text(stringResource(R.string.scan_count, filtered.size), color = pl.dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp))
        if (keyOf != null && group == null) {
            val groups = remember(filtered, tab) { filtered.groupBy(keyOf).toSortedMap(String.CASE_INSENSITIVE_ORDER).entries.toList() }
            LazyColumn(Modifier.fillMaxSize().padding(8.dp).kbInset(pl.bg, theme.shell.base, 12.dp).padding(6.dp)) {
                items(groups, key = { it.key }) { (k, list) ->
                    Row(Modifier.fillMaxWidth().clickable { group = k }.padding(12.dp)) {
                        Text(k, color = pl.text, fontFamily = pl.font, fontSize = 17.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${list.size}", color = pl.dim)
                    }
                }
            }
        } else {
            val shown = remember(filtered, group, sort, asc) {
                val g = if (group != null && keyOf != null) filtered.filter { keyOf(it) == group } else filtered
                LibraryQuery.sort(g, sort, asc)
            }
            Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ vm.player.playNow(shown.take(5000).map { it.toMediaItem() }) }) { Icon(Icons.Filled.PlayArrow, null); Text(stringResource(R.string.play_all)) }
                Button({ vm.player.playNow(shown.shuffled().take(5000).map { it.toMediaItem() }) }) { Icon(Icons.Filled.Shuffle, null); Text(stringResource(R.string.shuffle_all)) }
            }
            SongList(vm, shown, s.favorites)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongList(vm: MainViewModel, songs: List<Song>, favs: Set<String>) {
    val theme = LocalKbTheme.current
    val pl = theme.playlist
    LazyColumn(Modifier.fillMaxSize().padding(8.dp).kbInset(pl.bg, theme.shell.base, 12.dp).padding(6.dp)) {
        itemsIndexed(songs, key = { _, x -> x.id }) { i, song ->
            var menu by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().combinedClickable(onLongClick = { menu = true }) {
                // Reproduce desde esta canción con una ventana acotada de la lista (evita colas gigantes en memoria)
                val from = maxOf(0, i - 500); val to = minOf(songs.size, i + 2000)
                vm.player.playNow(songs.subList(from, to).map { it.toMediaItem() }, i - from)
            }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = pl.text, fontFamily = pl.font, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(song.artist, song.album).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { stringResource(R.string.unknown_artist) },
                        color = pl.dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(Format.time(song.durationMs), color = pl.dim, fontSize = 12.sp)
                IconButton({ vm.toggleFavorite(song.uri) }) {
                    Icon(if (song.uri in favs) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, stringResource(R.string.toggle_favorite),
                        tint = if (song.uri in favs) Color(0xFFFF1744) else pl.dim)
                }
                Box {
                    IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, null, tint = pl.dim) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text(stringResource(R.string.play_now)) }, { vm.player.playNow(listOf(song.toMediaItem())); menu = false })
                        DropdownMenuItem({ Text(stringResource(R.string.play_next)) }, { vm.player.playNext(listOf(song.toMediaItem())); menu = false })
                        DropdownMenuItem({ Text(stringResource(R.string.add_to_queue)) }, { vm.player.addToEnd(listOf(song.toMediaItem())); menu = false })
                        val pls by vm.playlists.all.collectAsState()
                        pls.forEach { p ->
                            DropdownMenuItem({ Text(stringResource(R.string.pl_add_to, p.name), maxLines = 1) }, { vm.addSongsToPlaylist(p.id, listOf(song)); menu = false })
                        }
                    }
                }
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") FontWeight.Bold
}
