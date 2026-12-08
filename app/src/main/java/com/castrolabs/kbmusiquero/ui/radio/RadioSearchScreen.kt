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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.playback.EngineState
import com.castrolabs.kbmusiquero.radio.RadioLibrary
import com.castrolabs.kbmusiquero.radio.RadioStatus
import com.castrolabs.kbmusiquero.radio.RbCategory
import com.castrolabs.kbmusiquero.radio.RbQuery
import com.castrolabs.kbmusiquero.radio.RbStation
import com.castrolabs.kbmusiquero.ui.SearchUi
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import com.castrolabs.kbmusiquero.ui.components.kbInset

data class SearchCallbacks(
    val back: () -> Unit = {},
    val query: (RbQuery, Boolean) -> Unit = { _, _ -> },
    val loadMore: () -> Unit = {},
    val loadCategories: () -> Unit = {},
    val loadStates: (String) -> Unit = {},
    val preview: (RbStation) -> Unit = {},
    val stopPreview: () -> Unit = {},
    val add: (RbStation) -> Unit = {},
)

/** Buscador del directorio Radio Browser (internacional; Argentina seleccionada por defecto). */
@Composable
fun RadioSearchScreen(s: SearchUi, lib: RadioLibrary, engine: EngineState, cb: SearchCallbacks) {
    val theme = LocalKbTheme.current
    var filters by rememberSaveable { mutableStateOf(false) }
    val q = s.query
    LaunchedEffect(Unit) { cb.loadCategories(); if (!s.searched) cb.query(q, true) }
    Column(Modifier.fillMaxSize().background(theme.shell.dark).safeDrawingPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(cb.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
            Text(stringResource(R.string.r_search_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
            IconButton({ filters = !filters }) { Icon(Icons.Filled.Tune, stringResource(R.string.r_filters), tint = if (filters) Color(0xFFFFD21F) else Color.White) }
        }
        OutlinedTextField(q.name, { cb.query(q.copy(name = it.take(60)), false) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp), singleLine = true,
            label = { Text(stringResource(R.string.r_q_name)) }, colors = fieldColors())
        // Categorías (géneros / etiquetas más usados en Radio Browser)
        if (s.tags.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf(RbCategory("", 0)) + s.tags.take(40)).forEach { t ->
                val sel = q.tag == t.name
                Text(if (t.name.isEmpty()) stringResource(R.string.r_all_genres) else t.name, Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (sel) theme.buttons.colors[1] else Color(0xFF333333)).clickable { cb.query(q.copy(tag = t.name), true) }
                    .padding(horizontal = 10.dp, vertical = 6.dp), color = if (sel) Color(0xFF111111) else Color.White, fontSize = 12.sp)
            }
        }
        if (filters) Column(Modifier.padding(horizontal = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Picker(stringResource(R.string.r_q_country), q.country, s.countries, Modifier.weight(1f)) { cb.query(q.copy(country = it, state = ""), true); cb.loadStates(it) }
                Picker(stringResource(R.string.r_q_state), q.state, s.states, Modifier.weight(1f)) { cb.query(q.copy(state = it), true) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Picker(stringResource(R.string.r_q_language), q.language, s.languages, Modifier.weight(1f)) { cb.query(q.copy(language = it), true) }
                Picker(stringResource(R.string.r_q_codec), q.codec, s.codecs, Modifier.weight(1f)) { cb.query(q.copy(codec = it), true) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(q.frequency, { cb.query(q.copy(frequency = it.take(7)), false) }, Modifier.weight(1f), singleLine = true,
                    label = { Text(stringResource(R.string.r_q_freq)) }, colors = fieldColors())
                OutlinedTextField(q.state.takeIf { false } ?: if (q.bitrateMin > 0) q.bitrateMin.toString() else "", { t -> cb.query(q.copy(bitrateMin = t.filter { it.isDigit() }.take(3).toIntOrNull() ?: 0), false) },
                    Modifier.weight(1f), singleLine = true, label = { Text(stringResource(R.string.r_q_bitrate)) }, colors = fieldColors())
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("clickcount" to R.string.r_o_popular, "votes" to R.string.r_o_votes, "name" to R.string.r_o_name, "bitrate" to R.string.r_o_bitrate).forEach { (o, l) ->
                    val sel = q.order == o
                    Text(stringResource(l), Modifier.padding(vertical = 6.dp).clip(RoundedCornerShape(10.dp)).background(if (sel) theme.buttons.colors[4] else Color(0xFF333333))
                        .clickable { cb.query(q.copy(order = o, reverse = o != "name"), true) }.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = if (sel) Color(0xFF111111) else Color.White, fontSize = 12.sp)
                }
            }
        }
        Text(stringResource(R.string.r_rb_note), color = theme.shell.ink.copy(alpha = .8f), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp))
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp).kbInset(theme.playlist.bg, theme.shell.dark, 14.dp).padding(4.dp)) {
            val state = rememberLazyListState()
            val nearEnd by remember { derivedStateOf { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= s.results.size - 4 } ?: false } }
            LaunchedEffect(nearEnd, s.results.size) { if (nearEnd && s.results.isNotEmpty() && !s.endReached) cb.loadMore() }
            LazyColumn(state = state) {
                itemsIndexed(s.results, key = { _, r -> r.uuid }) { _, r -> ResultRow(r, lib, engine, cb) }
                if (s.loading) item { Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            }
            when {
                s.error != null && s.results.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.r_search_error, s.error), color = Color(0xFFFF8A80))
                    TextButton({ cb.query(q, true) }) { Text(stringResource(R.string.r_retry)) }
                }
                s.searched && !s.loading && s.results.isEmpty() -> Text(stringResource(R.string.r_search_empty), Modifier.align(Alignment.Center), color = theme.playlist.dim)
            }
        }
    }
}

@Composable
private fun ResultRow(r: RbStation, lib: RadioLibrary, engine: EngineState, cb: SearchCallbacks) {
    val pl = LocalKbTheme.current.playlist
    val inLib = lib.stations.any { it.rbUuid == r.uuid } || r.playableUrl?.let { u -> lib.stations.any { com.castrolabs.kbmusiquero.radio.UrlSafety.dedupKey(it.url) == com.castrolabs.kbmusiquero.radio.UrlSafety.dedupKey(u) } } == true
    val previewing = engine.preview && engine.station?.rbUuid == r.uuid
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp)) {
        Text(r.name, color = pl.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listOfNotNull(r.country, r.state, r.language, r.codec, r.bitrate.takeIf { it > 0 }?.let { "$it kbps" }, if (r.hls) "HLS" else null,
            r.guessFrequency()?.let { "${it.first} ${it.second}" }).joinToString(" · "), color = pl.dim, fontSize = 11.sp, maxLines = 2)
        if (r.tags.isNotEmpty()) Text(r.tags.take(5).joinToString(", "), color = pl.dim, fontSize = 10.sp, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (r.playableUrl == null) Text(stringResource(R.string.r_rb_http_only), color = Color(0xFFFFD740), fontSize = 11.sp, modifier = Modifier.weight(1f))
            else {
                if (!r.lastCheckOk) Text(stringResource(R.string.r_rb_check_failed), color = Color(0xFFFFD740), fontSize = 10.sp, modifier = Modifier.weight(1f))
                else Spacer(Modifier.weight(1f))
                if (previewing) {
                    Text(statusText(engine), color = if (engine.status == RadioStatus.PLAYING) Color(0xFF69F0AE) else Color(0xFFFFD740), fontSize = 11.sp)
                    TextButton(cb.stopPreview) { Text(stringResource(R.string.cd_stop)) }
                } else TextButton({ cb.preview(r) }) { Text(stringResource(R.string.r_listen)) }
                TextButton({ cb.add(r) }, enabled = !inLib) { Text(stringResource(if (inLib) R.string.r_in_library else R.string.r_add_short), fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(2.dp).fillMaxWidth().background(pl.dim.copy(alpha = .2f)))
    }
}

@Composable
private fun Picker(label: String, value: String, options: List<RbCategory>, modifier: Modifier, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Text("$label: ${value.ifBlank { stringResource(R.string.r_any) }}", Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2A2A30)).clickable { open = true }.padding(10.dp), color = Color.White, fontSize = 13.sp, maxLines = 1)
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text(stringResource(R.string.r_any)) }, { open = false; onPick("") })
            options.take(120).forEach { o -> DropdownMenuItem({ Text("${o.name} (${o.count})") }, { open = false; onPick(o.name) }) }
        }
    }
    @Suppress("UNUSED_EXPRESSION") Modifier.width(0.dp)
}

@Composable
private fun fieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedLabelColor = Color(0xFFFFD21F), unfocusedLabelColor = Color.LightGray)
