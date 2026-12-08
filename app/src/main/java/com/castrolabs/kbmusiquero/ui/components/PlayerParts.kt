package com.castrolabs.kbmusiquero.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Size as ASize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.EditionStyle
import com.castrolabs.kbmusiquero.data.LogoSettings
import com.castrolabs.kbmusiquero.data.OverlayArea
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.castrolabs.kbmusiquero.theme.Legibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.rememberTextMeasurer
import com.castrolabs.kbmusiquero.data.PhotoSettings
import com.castrolabs.kbmusiquero.data.TextAlignOpt
import com.castrolabs.kbmusiquero.playback.PlayerUi
import com.castrolabs.kbmusiquero.theme.KbFonts
import com.castrolabs.kbmusiquero.ui.Format
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.media3.common.Player

/** Imagen del logotipo provista por KbRoot (null = emblema vectorial por defecto). */
val LocalLogoImage = androidx.compose.runtime.staticCompositionLocalOf<ImageBitmap?> { null }
val LocalLogoSettings = androidx.compose.runtime.staticCompositionLocalOf { LogoSettings() }

/**
 * Título "KB MUSIQUERO PLAYER" estilo grafiti: "MUSIQUERO" grande y "KB" / "PLAYER" como tags laterales.
 * Letra Sedgwick Ave Display, extrusión 3D con sombra, contorno exterior claro ("cutback"), delineado interior
 * oscuro y relleno multicolor por letra con brillo. El doble delineado mantiene la lectura en los 20 temas.
 */
@Composable
fun GraffitiLogo(modifier: Modifier = Modifier, maxSp: Float = 64f) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "KB MUSIQUERO PLAYER" },
        contentAlignment = Alignment.Center) {
        val main = "MUSIQUERO"
        val base = TextStyle(fontFamily = KbFonts.Graffiti, fontSize = 100.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center)
        val w100 = remember { measurer.measure(main, base).size.width }
        val avail = with(density) { maxWidth.toPx() }
        val fs = (100f * avail * 0.80f / w100).coerceAtMost(maxSp)
        val tag = fs * 0.40f
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.rotate(-3f).layout { m, c ->
            // los tags se superponen con offsets: recortar el alto sobrante para no dejar hueco bajo el título
            val pl = m.measure(c); val h = (pl.height - with(density) { (tag * 0.85f).dp.roundToPx() }).coerceAtLeast(1)
            layout(pl.width, h) { pl.place(0, 0) }
        }) {
            Box(Modifier.fillMaxWidth(0.86f), contentAlignment = Alignment.CenterStart) {
                GraffitiWord("KB", tag, Modifier.offset(y = (tag * 0.35f).dp).rotate(-6f), colorShift = 0)
            }
            GraffitiWord(main, fs, Modifier.offset(y = (-tag * 0.25f).dp), colorShift = 0)
            Box(Modifier.fillMaxWidth(0.86f).offset(y = (-tag * 0.85f).dp), contentAlignment = Alignment.CenterEnd) {
                GraffitiWord("PLAYER", tag, Modifier.rotate(-4f), colorShift = 3)
            }
        }
    }
}

/** Una palabra con las capas grafiti (sombra 3D, cutback claro, delineado oscuro, relleno multicolor, destello). */
@Composable
fun GraffitiWord(text: String, sizeSp: Float, modifier: Modifier = Modifier, colorShift: Int = 0) {
    val theme = LocalKbTheme.current
    val ink = remember(theme) { Legibility.logoInk(theme) }
    val density = LocalDensity.current
    val style = TextStyle(fontFamily = KbFonts.Graffiti, fontSize = sizeSp.sp, letterSpacing = 1.sp)
    val unit = with(density) { (sizeSp / 40f).dp.toPx() }
    val colored = buildAnnotatedString {
        var ci = colorShift
        text.forEach { ch ->
            if (ch == ' ') append(ch) else {
                val c = theme.logoColors[ci++ % theme.logoColors.size]
                withStyle(SpanStyle(brush = Brush.verticalGradient(listOf(c.lighten(.5f), c, c.darken(.18f))))) { append(ch) }
            }
        }
    }
    val cutback = if (ink.outline == Legibility.INK_DARK) Color.White else Color(0xFFFFF8E1)
    Box(modifier, contentAlignment = Alignment.Center) {
        for (i in 6 downTo 1) Text(text, Modifier.offset(x = (i * unit * .22f).let { with(density) { it.toDp() } }, y = (i * unit * .3f).let { with(density) { it.toDp() } }),
            style = style.copy(color = Color(0xFF0A0A0A).copy(alpha = .6f + i * .04f), drawStyle = Stroke(width = unit * 6.5f, join = StrokeJoin.Round)), maxLines = 1, softWrap = false)
        Text(text, style = style.copy(color = cutback, drawStyle = Stroke(width = unit * 6.5f, join = StrokeJoin.Round)), maxLines = 1, softWrap = false)
        Text(text, style = style.copy(color = Color(0xFF141218), drawStyle = Stroke(width = unit * 3f, join = StrokeJoin.Round)), maxLines = 1, softWrap = false)
        Text(colored, style = style, maxLines = 1, softWrap = false)
        Text(text, Modifier.offset(x = (-0.5).dp, y = (-0.8).dp).alpha(.18f), style = style.copy(color = Color.White), maxLines = 1, softWrap = false)
    }
}

/** Emblema circular con anillo 3D. Si no hay imagen, dibuja un disco de vinilo original (vectorial). */
@Composable
fun LogoBadge(img: ImageBitmap?, ls: LogoSettings, modifier: Modifier) {
    val theme = LocalKbTheme.current
    val ring = Brush.sweepGradient(theme.logoColors + theme.logoColors.first())
    Box(modifier.shadowCompat().clip(CircleShape).background(ring).padding(3.dp).clip(CircleShape).background(Color(0xFF111111)),
        contentAlignment = Alignment.Center) {
        if (img != null) {
            Image(img, null, Modifier.fillMaxSize().scale(ls.zoom), contentScale = ContentScale.Crop,
                alignment = androidx.compose.ui.BiasAlignment(0f, ls.offsetY.coerceIn(-1f, 1f)))
        } else {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                for (k in 1..5) drawCircle(Color.White.copy(alpha = .10f), r * (0.45f + k * 0.1f), style = Stroke(1.2f))
                drawCircle(Brush.linearGradient(theme.logoColors), r * 0.38f)
                drawCircle(Color(0xFF111111), r * 0.07f)
                drawArc(Color.White.copy(alpha = .35f), 200f, 50f, false, style = Stroke(r * 0.06f, cap = StrokeCap.Round),
                    topLeft = Offset(r * 0.2f, r * 0.2f), size = Size(r * 1.6f, r * 1.6f))
            }
        }
        // brillo superior
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .22f), Color.Transparent, Color.Transparent))))
    }
}

private fun Modifier.shadowCompat() = this.then(Modifier.drawBehind {
    drawCircle(Color.Black.copy(alpha = .35f), size.minDimension / 2, center = Offset(size.width / 2 + 2f, size.height / 2 + 4f))
})

@Composable
fun EditionLabel(e: EditionStyle, modifier: Modifier = Modifier) {
    val theme = LocalKbTheme.current
    val family = KbFonts.EDITION.getOrNull(e.fontIndex)?.second ?: KbFonts.Marker
    val align = when (e.align) { TextAlignOpt.START -> TextAlign.Start; TextAlignOpt.CENTER -> TextAlign.Center; TextAlignOpt.END -> TextAlign.End }
    val col = if (e.color == 0L) Legibility.logoInk(theme).fill else Color(e.color.toInt())
    val style = TextStyle(fontFamily = family, fontSize = e.sizeSp.sp, textAlign = align,
        shadow = if (e.shadow) Shadow(Color.Black.copy(alpha = .45f), Offset(3f, 4f), 4f) else null)
    val content = if (e.rainbow) buildAnnotatedString {
        e.text.forEachIndexed { i, ch -> withStyle(SpanStyle(color = theme.logoColors[i % theme.logoColors.size])) { append(ch) } }
    } else buildAnnotatedString { append(e.text) }
    Box(modifier.fillMaxWidth().offset(e.offsetX.dp, e.offsetY.dp)) {
        // contorno automático si el color elegido no contrasta lo suficiente con la carcasa del tema
        val autoOutline = !e.rainbow && Legibility.contrast(col, theme.shell.base.copy(alpha = 1f)) < 3.0
        if (e.outline || autoOutline || e.rainbow) Text(e.text, Modifier.fillMaxWidth(), style = style.copy(color = if (e.rainbow) Color(0xFF141218) else if (col.luminance() < .5f) Color.White else Color.Black,
            drawStyle = Stroke(width = 6f, join = androidx.compose.ui.graphics.StrokeJoin.Round), shadow = null), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(content, Modifier.fillMaxWidth(), style = style.copy(color = col), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Display digital: tiempo, metadatos y datos técnicos reales (nunca inventados). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LcdPanel(ui: PlayerUi, showRemaining: Boolean, onToggleTime: () -> Unit, modifier: Modifier = Modifier, panelAlpha: Float = 1f, big: Boolean = false) {
    val d = LocalKbTheme.current.display
    val glow = Shadow(d.glow.copy(alpha = .8f), Offset.Zero, 12f)
    Row(modifier.kbInset(d.bg, d.frame, 14.dp, panelAlpha).drawBehind {
        if (d.scanlines) { var y = 0f; while (y < size.height) { drawLine(Color.Black.copy(alpha = .18f), Offset(8f, y), Offset(size.width - 8f, y), 1f); y += 4f } }
    }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val timeText = if (ui.live) stringResource(R.string.live) else if (showRemaining && ui.durationMs > 0) "-" + Format.time(ui.durationMs - ui.positionMs) else Format.time(ui.positionMs)
        Text(timeText, Modifier.semantics { contentDescription = "" }.clickable(onClickLabel = null) { onToggleTime() }
            .padding(end = 10.dp),
            style = TextStyle(fontFamily = d.font, fontSize = if (big) 54.sp else 40.sp, color = d.text, shadow = glow), maxLines = 1)
        Column(Modifier.weight(1f)) {
            val title = ui.title ?: stringResource(R.string.no_track)
            val line = listOfNotNull(ui.artist, title, ui.album).joinToString("  ·  ")
            Text(ui.stationTitle?.let { "$it — $line" } ?: line, Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
                style = TextStyle(fontFamily = d.font, fontSize = 15.sp, color = d.text, shadow = glow), maxLines = 1)
            Spacer(Modifier.height(4.dp))
            val f = ui.format
            val ch = when (f.channels) { null -> null; 1 -> stringResource(R.string.mono); 2 -> stringResource(R.string.stereo); else -> stringResource(R.string.channels_n, f.channels) }
            val info = listOfNotNull(Format.codec(f.mime), f.bitrate?.let { "${it / 1000} kbps" },
                f.sampleRate?.let { if (it % 1000 == 0) "${it / 1000} kHz" else "%.1f kHz".format(it / 1000f) }, ch).joinToString("  ")
            Text(info.ifEmpty { "—" }, style = TextStyle(fontFamily = d.font, fontSize = 12.sp, color = d.dim), maxLines = 1)
            val st = when {
                ui.state == Player.STATE_BUFFERING -> stringResource(R.string.state_buffering)
                ui.isPlaying -> stringResource(R.string.state_playing)
                ui.state == Player.STATE_READY && ui.positionMs > 0 -> stringResource(R.string.state_paused)
                else -> stringResource(R.string.state_stopped)
            }
            Text("$st  ${if (ui.durationMs > 0) Format.time(ui.durationMs) else ""}  ${"%.2fx".format(ui.speed)}",
                style = TextStyle(fontFamily = d.font, fontSize = 12.sp, color = d.dim), maxLines = 1)
        }
    }
}

/** Matriz de color de la foto (brillo, contraste, saturación) aplicada en tiempo real. */
fun photoColorFilter(p: PhotoSettings): ColorFilter {
    val sat = ColorMatrix().apply { setToSaturation(p.saturation) }
    val c = p.contrast; val t = (1 - c) * 128f + p.brightness * 255f
    val con = ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f))
    sat.timesAssign(con)
    return ColorFilter.colorMatrix(sat)
}

@Composable
fun rememberArtwork(ui: PlayerUi): ImageBitmap? {
    val ctx = LocalContext.current
    var art by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(ui.artwork, ui.mediaUri, ui.artworkUri) {
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                ui.artwork?.let { b -> BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = if (b.size > 400_000) 2 else 1 }) }
                    ?: ui.mediaUri?.let { u -> Uri.parse(u).takeIf { it.authority == "media" }?.let { ctx.contentResolver.loadThumbnail(it, ASize(512, 512), null) } }
            }.getOrNull()?.asImageBitmap()
        }
        art = decoded
    }
    return art
}

@Composable
fun PhotoFrame(photo: Bitmap?, art: ImageBitmap?, p: PhotoSettings, useAlbumArt: Boolean, modifier: Modifier = Modifier) {
    val theme = LocalKbTheme.current
    Box(modifier.kbInset(theme.shell.light, theme.shell.dark, 18.dp).padding(6.dp).clip(RoundedCornerShape(14.dp))
        .semantics { contentDescription = "" }, contentAlignment = Alignment.Center) {
        val img = if (useAlbumArt) art else photo?.asImageBitmap()
        if (img != null) {
            Image(img, null, Modifier.fillMaxSize().then(if (!useAlbumArt) Modifier.scale(p.zoom).offset((p.offsetX * 60).dp, (p.offsetY * 60).dp).rotate(p.rotation) else Modifier),
                contentScale = ContentScale.Crop, alpha = if (useAlbumArt) 1f else p.photoOpacity,
                colorFilter = if (useAlbumArt) null else photoColorFilter(p))
        } else {
            Box(Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.linearGradient(theme.logoColors.map { it.copy(alpha = .55f) }))
                for (i in 0 until 9) drawLine(Color.White.copy(alpha = .2f), Offset(0f, size.height * i / 8), Offset(size.width, size.height * (i - 3) / 8), 6f)
            }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MusicNote, null, tint = Color.White, modifier = Modifier.fillMaxSize(0.45f))
            }
        }
    }
}

/** Barra de progreso tridimensional con perilla; arrastre o toque para saltar. */
@Composable
fun ProgressSlider3D(positionMs: Long, durationMs: Long, enabled: Boolean, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    val s = LocalKbTheme.current.slider
    var dragFrac by remember { mutableStateOf<Float?>(null) }
    val frac = dragFrac ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val desc = stringResource(R.string.cd_seek)
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height(40.dp)
            .semantics {
                contentDescription = desc
                progressBarRangeInfo = ProgressBarRangeInfo(frac, 0f..1f)
                if (enabled) setProgress { v -> onSeek((v * durationMs).toLong()); true }
            }
            .pointerInput(enabled, durationMs) {
                if (!enabled) return@pointerInput
                detectTapGestures { o -> onSeek(((o.x / size.width).coerceIn(0f, 1f) * durationMs).toLong()) }
            }
            .pointerInput(enabled, durationMs) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragFrac = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { dragFrac?.let { onSeek((it * durationMs).toLong()) }; dragFrac = null },
                    onDragCancel = { dragFrac = null },
                ) { change, _ -> dragFrac = (change.position.x / size.width).coerceIn(0f, 1f) }
            }
            .drawBehind {
                val cy = size.height / 2; val th = 10.dp.toPx(); val kr = 14.dp.toPx()
                val x0 = kr; val x1 = size.width - kr; val xk = x0 + (x1 - x0) * frac
                drawRoundRect(Color.Black.copy(alpha = .35f), Offset(x0, cy - th / 2 + 2), Size(x1 - x0, th), CornerRadius(th))
                drawRoundRect(s.track, Offset(x0, cy - th / 2), Size(x1 - x0, th), CornerRadius(th))
                if (xk > x0) drawRoundRect(Brush.horizontalGradient(if (s.fill.size > 1) s.fill else s.fill + s.fill, x0, x1), Offset(x0, cy - th / 2), Size(xk - x0, th), CornerRadius(th), alpha = if (enabled) 1f else .3f)
                drawRoundRect(Color.White.copy(alpha = .25f), Offset(x0, cy - th / 2 + 1), Size(x1 - x0, th * .35f), CornerRadius(th))
                // perilla tipo engranaje
                drawCircle(Color.Black.copy(alpha = .35f), kr, Offset(xk + 2, cy + 3))
                for (t in 0 until 8) { val a = t * Math.PI / 4
                    drawLine(s.knob.darken(.2f), Offset(xk, cy), Offset(xk + (kotlin.math.cos(a) * kr * 1.05).toFloat(), cy + (kotlin.math.sin(a) * kr * 1.05).toFloat()), 6.dp.toPx(), StrokeCap.Round) }
                drawCircle(Brush.radialGradient(listOf(s.knob.lighten(.5f), s.knob, s.knob.darken(.3f)), Offset(xk - kr * .3f, cy - kr * .3f), kr * 1.3f), kr * .85f, Offset(xk, cy))
                drawCircle(s.knobAccent, kr * .32f, Offset(xk, cy)); drawCircle(Color.White.copy(alpha = .7f), kr * .12f, Offset(xk - kr * .1f, cy - kr * .1f))
            })
    }
}

/** Fader vertical del EQ con escala dB. */
@Composable
fun EqFader(valueDb: Float, label: String, capColor: Color, onChange: (Float) -> Unit, modifier: Modifier = Modifier, min: Float = -12f, max: Float = 12f) {
    val e = LocalKbTheme.current.eq
    var drag by remember { mutableFloatStateOf(valueDb) }
    var dragging by remember { mutableStateOf(false) }
    val v = if (dragging) drag else valueDb
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text((if (v > 0) "+" else "") + "%.0f".format(v), color = e.text, fontSize = 9.sp, maxLines = 1)
        Box(Modifier.width(30.dp).height(120.dp)
            .semantics {
                contentDescription = "$label Hz"
                progressBarRangeInfo = ProgressBarRangeInfo(v, min..max, steps = 47)
                setProgress { nv -> onChange(nv.coerceIn(min, max)); true }
            }
            .pointerInput(Unit) {
                detectDragGestures(onDragStart = { o -> dragging = true; drag = (max - (o.y / size.height) * (max - min)).coerceIn(min, max); onChange(drag) },
                    onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { change, _ ->
                    drag = (max - (change.position.y / size.height) * (max - min)).coerceIn(min, max)
                    drag = (Math.round(drag * 2) / 2f); onChange(drag)
                }
            }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onChange(0f) }) }
            .drawBehind {
                val cx = size.width / 2; val top = 10f; val bot = size.height - 10f
                for (i in 0..8) { val y = top + (bot - top) * i / 8; drawLine(e.tick, Offset(2f, y), Offset(cx - 7f, y), if (i == 4) 2.5f else 1f); drawLine(e.tick, Offset(cx + 7f, y), Offset(size.width - 2f, y), if (i == 4) 2.5f else 1f) }
                drawRoundRect(e.track, Offset(cx - 4f, top), Size(8f, bot - top), CornerRadius(4f))
                drawRoundRect(Color.White.copy(alpha = .15f), Offset(cx - 1f, top), Size(2f, bot - top), CornerRadius(2f))
                val y = top + (bot - top) * (1 - (v - min) / (max - min))
                val cw = size.width * .78f; val ch = 18.dp.toPx()
                drawRoundRect(Color.Black.copy(alpha = .4f), Offset(cx - cw / 2 + 2, y - ch / 2 + 3), Size(cw, ch), CornerRadius(6f))
                drawRoundRect(Brush.verticalGradient(listOf(capColor.lighten(.45f), capColor, capColor.darken(.35f)), y - ch / 2, y + ch / 2), Offset(cx - cw / 2, y - ch / 2), Size(cw, ch), CornerRadius(6f))
                drawLine(Color.White.copy(alpha = .9f), Offset(cx - cw * .3f, y), Offset(cx + cw * .3f, y), 3f, StrokeCap.Round)
                drawRoundRect(Color.Black.copy(alpha = .5f), Offset(cx - cw / 2, y - ch / 2), Size(cw, ch), CornerRadius(6f), style = Stroke(1.5f))
            })
        Text(label, color = e.text, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun Signature(modifier: Modifier = Modifier) {
    val theme = LocalKbTheme.current
    Box(modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.by_castro_labs), style = TextStyle(fontFamily = KbFonts.Marker, fontSize = 15.sp, color = theme.shell.ink,
            shadow = Shadow(theme.shell.light.copy(alpha = .9f), Offset(0f, 2f), 2f)))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanelHeader(title: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    val theme = LocalKbTheme.current
    Row(modifier.fillMaxWidth().clickable { onToggle() }.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text((if (expanded) "▾ " else "▸ ") + title, Modifier.weight(1f), style = TextStyle(fontFamily = KbFonts.Montserrat, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Legibility.logoInk(theme).fill),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing()
    }
}

/**
 * Velo fotográfico: la foto se dibuja ENCIMA de toda la interfaz con transparencia configurable.
 * No tiene manejadores de toque, así que nunca bloquea botones ni sliders.
 */
@Composable
fun PhotoVeil(photo: Bitmap, p: PhotoSettings, modifier: Modifier = Modifier) {
    val frac = when (p.overlayArea) { OverlayArea.FULL -> 1f; OverlayArea.TOP_HALF -> 0.5f; OverlayArea.TOP_THIRD -> 0.34f }
    val img = remember(photo) { photo.asImageBitmap() }
    Box(modifier.fillMaxSize().semantics { contentDescription = "" }) {
        Image(img, null,
            Modifier.fillMaxWidth().fillMaxHeight(frac).align(Alignment.TopCenter).clipToBounds()
                .graphicsLayer { alpha = p.overlayOpacity.coerceIn(0f, 1f); compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (p.overlayFade) drawRect(Brush.verticalGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                }
                .scale(p.zoom).rotate(p.rotation),
            contentScale = ContentScale.Crop, alignment = androidx.compose.ui.BiasAlignment(p.offsetX.coerceIn(-1f, 1f), p.offsetY.coerceIn(-1f, 1f)),
            colorFilter = photoColorFilter(p))
    }
}
