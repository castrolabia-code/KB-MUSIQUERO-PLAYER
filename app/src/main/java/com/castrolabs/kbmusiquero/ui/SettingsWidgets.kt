package com.castrolabs.kbmusiquero.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.castrolabs.kbmusiquero.theme.KbFonts
import com.castrolabs.kbmusiquero.theme.Legibility

/**
 * Sección de ajustes desplegable. El estado abierto/cerrado sobrevive a rotaciones (rememberSaveable).
 * [collapsible]=false la deja siempre abierta.
 */
@Composable
fun Section(title: String, initiallyExpanded: Boolean = false, collapsible: Boolean = true, subtitle: String? = null,
            content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalKbTheme.current
    val pl = theme.playlist
    var open by rememberSaveable(title) { mutableStateOf(initiallyExpanded || !collapsible) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "chev")
    val head = Legibility.readable(pl.highlight, pl.bg.copy(alpha = 1f), 3.0)
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(16.dp)).background(pl.bg.copy(alpha = .94f))) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .then(if (collapsible) Modifier.clickable(onClickLabel = title) { open = !open } else Modifier)
            .semantics { if (collapsible) stateDescription = if (open) "abierto" else "cerrado" }
            .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = head, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = KbFonts.Montserrat)
                if (subtitle != null && !open) Text(subtitle, color = pl.dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (collapsible) Icon(Icons.Filled.ExpandMore, null, tint = head, modifier = Modifier.rotate(rot))
        }
        AnimatedVisibility(open) {
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) { content() }
        }
    }
}

/** Sub-grupo desplegable dentro de una sección (p. ej. "Ajustes de imagen"). */
@Composable
fun SubGroup(title: String, initiallyExpanded: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val pl = LocalKbTheme.current.playlist
    var open by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "chev2")
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(pl.text.copy(alpha = .07f))) {
        Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).clickable(onClickLabel = title) { open = !open }.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = pl.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = KbFonts.Montserrat, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ExpandMore, null, tint = pl.text, modifier = Modifier.rotate(rot))
        }
        AnimatedVisibility(open) { Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) { content() } }
    }
}

/**
 * Slider con estado local: mientras se arrastra muestra el valor propio y no el que vuelve de DataStore,
 * así el control no "salta" aunque la persistencia tarde unos milisegundos.
 */
@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, fmt: (Float) -> String = { "%.2f".format(it) }) {
    val pl = LocalKbTheme.current.playlist
    var local by remember { mutableFloatStateOf(value) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(value) { if (!dragging) local = value }
    Column(Modifier.fillMaxWidth()) {
        Row { Text(label, color = pl.text, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(fmt(local), color = pl.dim, fontSize = 12.sp) }
        Slider(local.coerceIn(range.start, range.endInclusive), { dragging = true; local = it; onChange(it) }, valueRange = range,
            onValueChangeFinished = { dragging = false })
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pl = LocalKbTheme.current.playlist
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = pl.text, fontSize = 14.sp, modifier = Modifier.weight(1f)); Switch(checked, onChange)
    }
}

@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val theme = LocalKbTheme.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (v, label) ->
            val sel = v == selected
            Text(label, Modifier.semantics { this.selected = sel }.clip(RoundedCornerShape(12.dp))
                .background(if (sel) theme.playlist.highlight else theme.playlist.text.copy(alpha = .12f))
                .clickable { onSelect(v) }.heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                color = if (sel) Color(0xFF111111) else theme.playlist.text, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

val SWATCHES = listOf(0xFF2B2118, 0xFFFFFFFF, 0xFF000000, 0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5,
    0xFF8E24AA, 0xFFEC407A, 0xFFD4AF37, 0xFF00E5FF, 0xFF76FF03, 0xFFFF77E9, 0xFF795548, 0xFF9E9E9E, 0xFFFFD21F)

@Composable
fun ColorRow(selected: Long?, allowAuto: Boolean = false, onSelect: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (allowAuto) {
            val sel = selected == 0L
            Box(Modifier.size(36.dp).semantics { contentDescription = "Auto"; this.selected = sel }.clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color.White, Color.Black)))
                .border(if (sel) 3.dp else 1.dp, if (sel) Color(0xFF00E5FF) else Color.Gray, CircleShape).clickable { onSelect(0L) },
                contentAlignment = Alignment.Center) { Text("A", color = Color(0xFFFF1744), fontWeight = FontWeight.Black, fontSize = 14.sp) }
        }
        SWATCHES.forEach { c ->
            val sel = selected == c
            Box(Modifier.size(36.dp).semantics { contentDescription = "#%08X".format(c); this.selected = sel }.clip(CircleShape).background(Color(c.toInt()))
                .border(if (sel) 3.dp else 1.dp, if (sel) Color(0xFF00E5FF) else Color.Gray, CircleShape).clickable { onSelect(c) })
        }
    }
}
