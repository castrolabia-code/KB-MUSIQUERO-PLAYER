package com.castrolabs.kbmusiquero.ui.components

import android.view.SoundEffectConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.PlayMode

/**
 * PLAYER / RADIO — MODE SELECTOR. Botón físico virtual de la carcasa:
 *  - toque corto: cambia de modo directamente (sin menús ni confirmaciones);
 *  - pulsación larga: abre los ajustes del modo activo;
 *  - LED: verde = PLAYER, rojo = RADIO (además del texto: no depende solo del color).
 * Toma los colores del tema actual (carcasa, borde y botones), así que acompaña a los 20 temas y al editor.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModeSelector(
    mode: PlayMode,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    clickSound: Boolean = false,
    animate: Boolean = true,
    switching: Boolean = false,
) {
    val theme = LocalKbTheme.current
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalHapticsEnabled.current
    val view = LocalView.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val radio = mode == PlayMode.RADIO
    val pos by animateFloatAsState(if (radio) 1f else 0f, tween(if (animate) 250 else 0), label = "mode")
    val depth by animateFloatAsState(if (pressed) 1f else 0f, tween(60), label = "press")
    val desc = stringResource(R.string.mode_selector_cd)
    val state = stringResource(if (radio) R.string.mode_radio else R.string.mode_player)
    val longLabel = stringResource(R.string.mode_selector_long)
    val toggleLabel = stringResource(R.string.mode_selector_toggle)
    val body = theme.shell.dark
    val rim = theme.buttons.rim
    val lit = theme.buttons.colors[1]
    Box(
        modifier
            .width(height * 2.9f).height(height + 5.dp)
            .semantics { contentDescription = desc; stateDescription = state }
            .combinedClickable(
                interactionSource = src, indication = null, role = Role.Switch,
                onClickLabel = toggleLabel, onLongClickLabel = longLabel,
                onLongClick = { if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLongPress() },
                onClick = {
                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (clickSound) view.playSoundEffect(SoundEffectConstants.CLICK)
                    onToggle()
                },
            )
            .drawBehind {
                val travel = 5.dp.toPx(); val press = travel * depth
                val w = size.width; val h = size.height - travel
                val cr = CornerRadius(h / 2)
                drawRoundRect(Color.Black.copy(alpha = .35f), Offset(0f, travel + 2f), Size(w, h), cr)
                drawRoundRect(body.darken(.35f), Offset(0f, travel * .6f + press * .4f), Size(w, h), cr)
                drawRoundRect(Brush.verticalGradient(listOf(body.lighten(.25f), body, body.darken(.25f)), press, press + h), Offset(0f, press), Size(w, h), cr)
                // corredera: mitad iluminada que se desplaza hacia el modo activo
                val inset = 3.dp.toPx(); val half = (w - inset * 2) / 2
                val x = inset + half * pos
                drawRoundRect(Brush.verticalGradient(listOf(lit.lighten(.35f), lit, lit.darken(.2f)), press, press + h),
                    Offset(x, press + inset), Size(half, h - inset * 2), CornerRadius((h - inset * 2) / 2))
                drawRoundRect(Color.White.copy(alpha = .35f), Offset(x + half * .1f, press + inset * 1.6f), Size(half * .8f, (h - inset * 2) * .3f), CornerRadius(h))
                drawRoundRect(rim.copy(alpha = .9f), Offset(0f, press), Size(w, h), cr, style = Stroke(1.5.dp.toPx()))
                // LEDs
                val ledR = 3.2.dp.toPx(); val ly = press + h / 2
                val greenOn = !radio; val redOn = radio
                drawCircle(Color.Black.copy(alpha = .55f), ledR + 1.5f, Offset(inset + 9.dp.toPx(), ly))
                drawCircle(if (greenOn) Color(0xFF76FF03) else Color(0xFF1B3A10), ledR, Offset(inset + 9.dp.toPx(), ly))
                if (greenOn && !switching) drawCircle(Color(0xFF76FF03).copy(alpha = .25f), ledR * 2.4f, Offset(inset + 9.dp.toPx(), ly))
                drawCircle(Color.Black.copy(alpha = .55f), ledR + 1.5f, Offset(w - inset - 9.dp.toPx(), ly))
                drawCircle(if (redOn) Color(0xFFFF1744) else Color(0xFF3A1010), ledR, Offset(w - inset - 9.dp.toPx(), ly))
                if (redOn && !switching) drawCircle(Color(0xFFFF1744).copy(alpha = .25f), ledR * 2.4f, Offset(w - inset - 9.dp.toPx(), ly))
            },
    ) {
        Row(Modifier.fillMaxSize().drawBehind { }, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            val onLit = if (lit.luminance() > .6f) Color(0xFF111111) else Color.White
            val off = if (body.luminance() > .55f) Color(0xFF222222).copy(alpha = .7f) else Color.White.copy(alpha = .7f)
            Text("PLAYER", color = if (!radio) onLit else off, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
            Text("RADIO", color = if (radio) onLit else off, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
        }
    }
}
