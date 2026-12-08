package com.castrolabs.kbmusiquero.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.theme.ButtonStyle
import com.castrolabs.kbmusiquero.theme.ShellTextures
import com.castrolabs.kbmusiquero.theme.ThemeSpec
import com.castrolabs.kbmusiquero.theme.Themes

val LocalKbTheme = compositionLocalOf { Themes.YELLOW_URBAN }
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalQuality = compositionLocalOf { 1 }

fun Color.lighten(f: Float) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)
fun Color.luminance() = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Carcasa tridimensional: degradado de iluminación + textura del material + bisel + sombra ambiental. */
fun Modifier.kbShell(theme: ThemeSpec, quality: Int, alpha: Float = 1f, corner: Float = theme.shell.corner): Modifier = drawBehind {
    val s = theme.shell
    val cr = CornerRadius(corner.dp.toPx() / 2)
    // sombra ambiental
    if (quality > 0) for (i in 1..6) drawRoundRect(Color.Black.copy(alpha = 0.05f * alpha), Offset(0f, i * 2f), size, cr)
    drawRoundRect(Brush.linearGradient(listOf(s.light, s.base, s.dark), Offset.Zero, Offset(size.width * .4f, size.height)), cornerRadius = cr, alpha = alpha)
    clipRoundRect(cr) { ShellTextures.draw(this, s.copy(textureAlpha = s.textureAlpha * alpha), quality) }
    // bisel: luz superior, sombra inferior
    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .55f * alpha), Color.Transparent), 0f, 24f), cornerRadius = cr, style = Stroke(4f))
    drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .45f * alpha)), size.height - 30f, size.height), cornerRadius = cr, style = Stroke(5f))
    drawRoundRect(s.dark.copy(alpha = .8f * alpha), cornerRadius = cr, style = Stroke(2f))
}

private inline fun DrawScope.clipRoundRect(cr: CornerRadius, block: DrawScope.() -> Unit) {
    val path = androidx.compose.ui.graphics.Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, cr))
    }
    drawContext.canvas.save(); drawContext.canvas.clipPath(path); block(); drawContext.canvas.restore()
}

/** Panel hundido (pantallas, EQ, playlist): profundidad con sombra interior. */
fun Modifier.kbInset(bg: Color, frame: Color, corner: Dp = 14.dp, alpha: Float = 1f): Modifier = drawBehind {
    val cr = CornerRadius(corner.toPx())
    drawRoundRect(Color.White.copy(alpha = .35f * alpha), Offset(0f, 2f), size, cr)          // reflejo inferior del bisel
    drawRoundRect(frame.copy(alpha = alpha), cornerRadius = cr)
    val inset = 3.dp.toPx()
    drawRoundRect(bg.copy(alpha = bg.alpha * alpha), Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(cr.x - inset))
    drawRoundRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .45f * alpha), Color.Transparent), inset, inset + 14f),
        Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(cr.x - inset))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KbButton3D(
    icon: ImageVector?,
    color: Color,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    active: Boolean? = null,
    activeLabel: String? = null,
    label: String? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: (@Composable BoxScope.() -> Unit)? = null,
) {
    val theme = LocalKbTheme.current
    val spec = theme.buttons
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalHapticsEnabled.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val depth by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 900f), label = "press")
    val bodyColor = if (enabled) color else color.copy(alpha = .4f)
    val iconColor = buttonInk(spec, color)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (label != null) Text(label, color = theme.shell.ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Box(
            Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .size(size)
                .semantics {
                    contentDescription = description
                    if (active != null) stateDescription = activeLabel ?: if (active) "ON" else "OFF"
                }
                .combinedClickable(
                    interactionSource = src, indication = null, enabled = enabled, role = Role.Button,
                    onLongClick = onLongClick?.let { lc -> { if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress); lc() } },
                    onClick = { if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
                )
                .drawBehind { drawButton(spec.style, bodyColor, spec.rim, depth, active == true) },
            contentAlignment = Alignment.Center,
        ) {
            val dy = (depth * 3).dp
            if (content != null) Box(Modifier.offset(y = dy), contentAlignment = Alignment.Center, content = content)
            else if (icon != null) Icon(icon, null, tint = iconColor, modifier = Modifier.offset(y = dy).padding(size * 0.22f))
        }
    }
}

private fun DrawScope.drawButton(style: ButtonStyle, c: Color, rim: Color, depth: Float, active: Boolean) {
    val travel = 5.dp.toPx()
    val press = travel * depth
    val w = size.width; val h = size.height - travel
    val cr = CornerRadius(w * 0.24f)
    val top = Offset(0f, press)
    val body = Size(w, h)
    when (style) {
        ButtonStyle.COMIC -> {
            drawRoundRect(Color(0xFF111111), Offset(travel * (1 - depth), travel), body, cr)
            drawRoundRect(c, top, body, cr)
            drawRoundRect(Color.White.copy(alpha = .45f), top + Offset(w * .14f, h * .12f), Size(w * .3f, h * .14f), CornerRadius(h))
            drawRoundRect(Color(0xFF111111), top, body, cr, style = Stroke(3.dp.toPx()))
        }
        ButtonStyle.NEON -> {
            drawRoundRect(Color(0xFF05060A), top, body, cr)
            for (i in 4 downTo 1) drawRoundRect(c.copy(alpha = 0.08f * i * (if (active) 1.6f else 1f)), top, body, cr, style = Stroke(i * 3f))
            drawRoundRect(c, top, body, cr, style = Stroke(2.dp.toPx()))
        }
        else -> {
            // base/sombra (el "lado" del botón)
            drawRoundRect(Color.Black.copy(alpha = .35f), Offset(0f, travel + 2f), body, cr)
            drawRoundRect(c.darken(.45f), Offset(0f, travel * 0.6f + press * 0.4f), body, cr)
            val grad = when (style) {
                ButtonStyle.METAL -> Brush.verticalGradient(listOf(c.lighten(.35f), c, c.darken(.25f), c.lighten(.1f)), press, press + h)
                ButtonStyle.CHROME -> Brush.verticalGradient(listOf(Color.White, c, c.darken(.35f), Color.White, c.darken(.15f)), press, press + h)
                ButtonStyle.CRYSTAL -> Brush.verticalGradient(listOf(c.copy(alpha = .55f).lighten(.3f), c.copy(alpha = .75f)), press, press + h)
                ButtonStyle.WOOD -> Brush.verticalGradient(listOf(c.lighten(.25f), c, c.darken(.3f)), press, press + h)
                ButtonStyle.SOFT -> Brush.verticalGradient(listOf(c.lighten(.6f), c), press, press + h)
                else -> Brush.verticalGradient(listOf(c.lighten(.35f), c, c.darken(.2f)), press, press + h)
            }
            drawRoundRect(grad, top, body, cr)
            if (style == ButtonStyle.METAL) for (i in 0 until 10) { val y = press + h * i / 10f
                drawLine(Color.White.copy(alpha = .06f), Offset(4f, y), Offset(w - 4f, y), 1f) }
            if (style == ButtonStyle.WOOD) drawCircle(rim.copy(alpha = .8f), w * .36f, Offset(w / 2, press + h / 2), style = Stroke(2.dp.toPx()))
            // brillo especular
            if (style != ButtonStyle.SOFT && style != ButtonStyle.WOOD)
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (style == ButtonStyle.CRYSTAL) .7f else .55f), Color.Transparent), press, press + h * .5f),
                    top + Offset(w * .08f, h * .05f), Size(w * .84f, h * .42f), CornerRadius(w * .2f))
            drawRoundRect(rim.copy(alpha = .85f), top, body, cr, style = Stroke(1.5.dp.toPx()))
        }
    }
    if (active) {
        // indicador LED + anillo (no depende solo del color)
        drawCircle(Color.Black.copy(alpha = .5f), 4.5.dp.toPx(), Offset(w - 9.dp.toPx(), press + 9.dp.toPx()))
        drawCircle(Color(0xFF76FF03), 3.dp.toPx(), Offset(w - 9.dp.toPx(), press + 9.dp.toPx()))
        drawRoundRect(Color.White.copy(alpha = .9f), top + Offset(3f, 3f), Size(w - 6f, h - 6f), CornerRadius(cr.x - 3f), style = Stroke(2f))
    }
}

/** Color de ícono/texto sobre un botón 3D según el estilo del tema (lo usan también los rótulos de texto). */
fun buttonInk(spec: com.castrolabs.kbmusiquero.theme.ButtonSpec, color: Color): Color = when (spec.style) {
    ButtonStyle.NEON -> color.lighten(.3f)
    ButtonStyle.COMIC, ButtonStyle.SOFT, ButtonStyle.METAL, ButtonStyle.CHROME, ButtonStyle.WOOD -> spec.icon
    else -> if (color.luminance() > 0.72f) Color(0xFF1A1A1A) else spec.icon
}
