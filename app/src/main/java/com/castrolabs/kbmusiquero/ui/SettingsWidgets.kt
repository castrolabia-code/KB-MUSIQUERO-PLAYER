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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.ui.components.LocalKbTheme

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val pl = LocalKbTheme.current.playlist
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp)).background(pl.bg.copy(alpha = .92f)).padding(12.dp)) {
        Text(title, color = pl.highlight, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = LocalKbTheme.current.titleFont)
        content()
    }
}

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, fmt: (Float) -> String = { "%.2f".format(it) }) {
    val pl = LocalKbTheme.current.playlist
    Column(Modifier.fillMaxWidth()) {
        Row { Text(label, color = pl.text, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(fmt(value), color = pl.dim, fontSize = 12.sp) }
        Slider(value.coerceIn(range.start, range.endInclusive), onChange, valueRange = range)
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
fun ColorRow(selected: Long?, onSelect: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SWATCHES.forEach { c ->
            val sel = selected == c
            Box(Modifier.size(36.dp).semantics { contentDescription = "#%08X".format(c); this.selected = sel }.clip(CircleShape).background(Color(c.toInt()))
                .border(if (sel) 3.dp else 1.dp, if (sel) Color(0xFF00E5FF) else Color.Gray, CircleShape).clickable { onSelect(c) })
        }
    }
}
