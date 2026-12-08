package com.castrolabs.kbmusiquero.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Texturas procedurales de materiales (sin imágenes con licencia de terceros). Determinísticas por semilla. */
object ShellTextures {
    fun draw(scope: DrawScope, s: ShellSpec, quality: Int) = with(scope) {
        val r = Random(42)
        val w = size.width; val h = size.height
        val a = s.textureAlpha
        val density = when (quality) { 0 -> 0.5f; 1 -> 1f; else -> 1.6f }
        fun n(base: Int) = (base * density).toInt().coerceAtLeast(4)
        when (s.texture) {
            Texture.GRAFFITI -> {
                val cols = listOf(Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFF8E24AA), Color(0xFFFB8C00), Color(0xFF00ACC1))
                // trazos de aerosol
                repeat(n(18)) {
                    val p = Path(); var x = r.nextFloat() * w; var y = r.nextFloat() * h
                    p.moveTo(x, y)
                    repeat(4) { x += (r.nextFloat() - 0.5f) * w * 0.35f; y += (r.nextFloat() - 0.5f) * h * 0.12f
                        p.quadraticTo(x + (r.nextFloat() - .5f) * 120f, y + (r.nextFloat() - .5f) * 120f, x, y) }
                    drawPath(p, cols[r.nextInt(cols.size)].copy(alpha = 0.10f * a), style = Stroke(r.nextFloat() * 26f + 8f, cap = StrokeCap.Round))
                }
                // gotas
                repeat(n(40)) {
                    val c = cols[r.nextInt(cols.size)].copy(alpha = 0.16f * a)
                    val x = r.nextFloat() * w; val y = r.nextFloat() * h; val rad = r.nextFloat() * 7f + 2f
                    drawCircle(c, rad, Offset(x, y))
                    if (r.nextFloat() < 0.4f) drawLine(c, Offset(x, y), Offset(x, y + rad * (3 + r.nextFloat() * 6)), rad * 0.6f, StrokeCap.Round)
                }
                // estrellas y coronas urbanas
                repeat(n(10)) {
                    val cx = r.nextFloat() * w; val cy = r.nextFloat() * h; val rad = r.nextFloat() * 18f + 8f
                    val star = Path()
                    for (k in 0 until 10) { val ang = k * PI / 5 - PI / 2; val rr = if (k % 2 == 0) rad else rad * 0.45f
                        val px = cx + (cos(ang) * rr).toFloat(); val py = cy + (sin(ang) * rr).toFloat()
                        if (k == 0) star.moveTo(px, py) else star.lineTo(px, py) }
                    star.close(); drawPath(star, Color(0xFF2B2118).copy(alpha = 0.10f * a), style = Stroke(3f))
                }
                // ruido de papel/grano
                repeat(n(600)) { drawCircle(Color.Black.copy(alpha = 0.035f * a), 1.2f, Offset(r.nextFloat() * w, r.nextFloat() * h)) }
            }
            Texture.CARBON -> {
                val cell = 14f; var y = 0f; var row = 0
                while (y < h) { var x = if (row % 2 == 0) 0f else cell; while (x < w) {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF2A2F3A).copy(alpha = a), Color(0xFF0B0D11).copy(alpha = a)), Offset(x, y), Offset(x + cell, y + cell / 2)), Offset(x, y), Size(cell, cell / 2))
                    x += cell * 2 }; y += cell / 2; row++ }
                drawLine(Color(0xFFB14CFF).copy(alpha = .5f * a), Offset(0f, h * .18f), Offset(w, h * .18f), 2f)
                drawLine(Color(0xFF00E5FF).copy(alpha = .5f * a), Offset(0f, h * .82f), Offset(w, h * .82f), 2f)
            }
            Texture.ALUMINUM -> { // aluminio anodizado perforado con reflejo diagonal
                drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = .0f), Color.White.copy(alpha = .3f * a), Color.White.copy(alpha = 0f)), Offset(0f, 0f), Offset(w, h * .6f)))
                val step = 18f; var y = step
                while (y < h) { var x = step + (if ((y / step).toInt() % 2 == 0) 0f else step / 2)
                    while (x < w) { drawCircle(Color.Black.copy(alpha = .28f * a), 3.2f, Offset(x, y)); drawCircle(Color.White.copy(alpha = .22f * a), 3.2f, Offset(x + .8f, y + 1.2f), style = Stroke(.8f)); x += step }
                    y += step }
            }
            Texture.BRUSHED -> {
                repeat(n(260)) { val y = r.nextFloat() * h
                    drawLine((if (r.nextBoolean()) Color.White else Color.Black).copy(alpha = (r.nextFloat() * 0.07f) * a), Offset(0f, y), Offset(w, y + r.nextFloat() * 3f), r.nextFloat() * 2f + .5f) }
                repeat(6) { i -> val x = w * (i + 0.5f) / 6; drawCircle(Color.Black.copy(alpha = .25f * a), 5f, Offset(x, 14f)); drawCircle(Color.White.copy(alpha = .3f * a), 2f, Offset(x - 1, 13f)) }
            }
            Texture.PEARL -> {
                drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = .8f * a), Color(0xFFE1F5FE).copy(alpha = .3f * a), Color.Transparent), Offset(w * .3f, h * .2f), w))
                repeat(n(30)) { drawCircle(Color(0xFFB3E5FC).copy(alpha = .12f * a), r.nextFloat() * 40f + 10f, Offset(r.nextFloat() * w, r.nextFloat() * h)) }
            }
            Texture.RETRO_GRID -> {
                val horizon = h * 0.35f
                drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFD319), Color(0xFFFF3EA5)), horizon - w * .25f, horizon), w * 0.22f, Offset(w / 2, horizon), alpha = .35f * a)
                val lines = 18
                for (i in 0..lines) { val x = w * i / lines; drawLine(Color(0xFFFF3EA5).copy(alpha = .3f * a), Offset(w / 2 + (x - w / 2) * 0.1f, horizon), Offset(x * 3 - w, h), 1.5f) }
                var y = horizon; var step = 6f
                while (y < h) { drawLine(Color(0xFF19F5D0).copy(alpha = .28f * a), Offset(0f, y), Offset(w, y), 1.5f); y += step; step *= 1.25f }
            }
            Texture.BLACK_GOLD -> {
                repeat(n(24)) { i -> val y = h * i / 24f; drawLine(Color(0xFFD4AF37).copy(alpha = .05f * a), Offset(0f, y), Offset(w, y + h * .2f), 1f) }
                drawRoundRect(Color(0xFFD4AF37).copy(alpha = .7f * a), Offset(10f, 10f), Size(w - 20f, h - 20f), CornerRadius(s.corner), style = Stroke(2f))
                drawRoundRect(Color(0xFFD4AF37).copy(alpha = .3f * a), Offset(18f, 18f), Size(w - 36f, h - 36f), CornerRadius(s.corner), style = Stroke(1f))
            }
            Texture.JUNGLE -> {
                repeat(n(26)) { val cx = r.nextFloat() * w; val cy = r.nextFloat() * h; val len = r.nextFloat() * 90f + 40f
                    rotate(r.nextFloat() * 360f, Offset(cx, cy)) {
                        val leaf = Path().apply { moveTo(cx, cy); quadraticTo(cx + len * .5f, cy - len * .35f, cx + len, cy); quadraticTo(cx + len * .5f, cy + len * .35f, cx, cy) }
                        drawPath(leaf, Color(if (r.nextBoolean()) 0xFF0B3517 else 0xFF4CC264).copy(alpha = .35f * a))
                    } }
                repeat(n(20)) { val x = r.nextFloat() * w; drawLine(Color(0xFFFFEB3B).copy(alpha = .18f * a), Offset(x, 0f), Offset(x, r.nextFloat() * h * .3f), 6f, StrokeCap.Round) }
            }
            Texture.CIRCUITS -> {
                repeat(n(40)) { var x = r.nextFloat() * w; var y = r.nextFloat() * h; val p = Path(); p.moveTo(x, y)
                    repeat(3) { if (r.nextBoolean()) x += (r.nextFloat() - .5f) * 200f else y += (r.nextFloat() - .5f) * 200f; p.lineTo(x, y) }
                    drawPath(p, Color(0xFF7A2E00).copy(alpha = .35f * a), style = Stroke(2.5f)); drawCircle(Color(0xFF00E5FF).copy(alpha = .5f * a), 4f, Offset(x, y)) }
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .25f * a), Color.Transparent, Color.White.copy(alpha = .1f * a))))
            }
            Texture.SPLATTER -> {
                val cols = listOf(Color(0xFFFF1744), Color(0xFF2979FF), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFFD500F9), Color(0xFFFF9100))
                repeat(n(16)) { val c = cols[r.nextInt(cols.size)]; val cx = r.nextFloat() * w; val cy = r.nextFloat() * h; val rad = r.nextFloat() * 50f + 20f
                    drawCircle(c.copy(alpha = .45f * a), rad, Offset(cx, cy))
                    repeat(12) { val ang = r.nextFloat() * 2 * PI; val d = rad * (1.1f + r.nextFloat() * 1.4f)
                        drawCircle(c.copy(alpha = .45f * a), r.nextFloat() * rad * .18f + 2f, Offset(cx + (cos(ang) * d).toFloat(), cy + (sin(ang) * d).toFloat())) } }
            }
            Texture.WOOD -> {
                var y = 0f
                while (y < h) { val th = r.nextFloat() * 10f + 3f
                    val p = Path(); p.moveTo(0f, y); var x = 0f
                    while (x < w) { x += 40f; p.lineTo(x, y + sin(x / 70f + y) * 4f) }
                    drawPath(p, Color(0xFF3E220E).copy(alpha = (.12f + r.nextFloat() * .15f) * a), style = Stroke(th * .4f)); y += th }
                repeat(3) { drawOval(Color(0xFF3E220E).copy(alpha = .25f * a), Offset(r.nextFloat() * w, r.nextFloat() * h), Size(50f, 18f), style = Stroke(3f)) }
            }
            Texture.CRYSTAL -> {
                repeat(n(14)) { val p = Path(); val x = r.nextFloat() * w; val y = r.nextFloat() * h; val s2 = r.nextFloat() * 160f + 60f
                    p.moveTo(x, y); p.lineTo(x + s2, y + s2 * .3f); p.lineTo(x + s2 * .4f, y + s2); p.close()
                    drawPath(p, Color.White.copy(alpha = .14f * a)); drawPath(p, Color.White.copy(alpha = .35f * a), style = Stroke(1.5f)) }
                drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = .45f * a), Color.Transparent, Color.White.copy(alpha = .25f * a)), Offset.Zero, Offset(w, h)))
            }
            Texture.INDUSTRIAL -> {
                val plate = 140f; var y = 0f
                while (y < h) { var x = 0f; while (x < w) {
                    drawRect(Color.Black.copy(alpha = .3f * a), Offset(x, y), Size(plate, plate), style = Stroke(2f))
                    for (c in listOf(Offset(x + 10, y + 10), Offset(x + plate - 10, y + 10), Offset(x + 10, y + plate - 10), Offset(x + plate - 10, y + plate - 10))) {
                        drawCircle(Color(0xFF15171A).copy(alpha = .8f * a), 5f, c); drawCircle(Color.White.copy(alpha = .25f * a), 2f, c - Offset(1f, 1f)) }
                    x += plate }; y += plate }
                var x = -h; while (x < w) { drawLine(Color(0xFFFF6D00).copy(alpha = .35f * a), Offset(x, h), Offset(x + 30, h - 30), 10f); x += 40f }
            }
            Texture.HALFTONE -> {
                val step = 16f; var y = 0f
                while (y < h) { var x = 0f; while (x < w) { val rad = 2f + 4f * (y / h)
                    drawCircle(Color(0xFF0277BD).copy(alpha = .35f * a), rad, Offset(x + (if ((y / step).toInt() % 2 == 0) 0f else step / 2), y)); x += step }; y += step }
                repeat(5) { val cx = r.nextFloat() * w; val cy = r.nextFloat() * h
                    for (k in 0 until 16) { val ang = k * PI / 8; drawLine(Color.White.copy(alpha = .4f * a), Offset(cx, cy), Offset(cx + (cos(ang) * 60).toFloat(), cy + (sin(ang) * 60).toFloat()), 3f) } }
            }
            Texture.GALAXY -> {
                drawCircle(Brush.radialGradient(listOf(Color(0xFF7C4DFF).copy(alpha = .45f * a), Color.Transparent), Offset(w * .7f, h * .3f), w * .6f), w * .6f, Offset(w * .7f, h * .3f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFE040FB).copy(alpha = .3f * a), Color.Transparent), Offset(w * .2f, h * .75f), w * .5f), w * .5f, Offset(w * .2f, h * .75f))
                repeat(n(220)) { drawCircle(Color.White.copy(alpha = r.nextFloat() * .8f * a), r.nextFloat() * 1.8f + .3f, Offset(r.nextFloat() * w, r.nextFloat() * h)) }
            }
            Texture.CANDY -> {
                var x = -h
                while (x < w) { drawLine(Color.White.copy(alpha = .35f * a), Offset(x, 0f), Offset(x + h, h), 22f); x += 70f }
                repeat(n(30)) { drawCircle(listOf(Color(0xFFA0C4FF), Color(0xFF9BE7C4), Color(0xFFFFF3A3))[it % 3].copy(alpha = .5f * a), r.nextFloat() * 8f + 4f, Offset(r.nextFloat() * w, r.nextFloat() * h)) }
            }
            Texture.CHROME -> {
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .9f * a), Color(0xFF5D646E).copy(alpha = .6f * a), Color(0xFFF5F7FA).copy(alpha = .8f * a),
                    Color(0xFF8A929C).copy(alpha = .6f * a), Color.White.copy(alpha = .7f * a))))
                repeat(4) { val y = h * (it + 1) / 5f; drawLine(Color.White.copy(alpha = .6f * a), Offset(0f, y), Offset(w, y - 40f), 3f) }
            }
            Texture.MATRIX -> {
                val col = 18f; var x = 4f
                while (x < w) { var y = r.nextFloat() * 200f - 200f; val len = r.nextInt(6, 24)
                    for (k in 0 until len) { val al = (k.toFloat() / len) * .5f * a
                        drawRect(Color(0xFF00FF41).copy(alpha = al), Offset(x, y), Size(8f, 10f)); y += 16f }
                    x += col }
            }
            Texture.SUNSET -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF2D1B69).copy(alpha = a), Color(0xFF8E44AD).copy(alpha = a), Color(0xFFFF4E50).copy(alpha = a), Color(0xFFF9D423).copy(alpha = a))))
                val sunC = Offset(w / 2, h * .45f); val rad = w * .28f
                drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF3A3), Color(0xFFFF4E50)), sunC.y - rad, sunC.y + rad), rad, sunC, alpha = .55f * a)
                repeat(7) { i -> val y = sunC.y + rad * (i / 7f); drawRect(Color(0xFF8E44AD).copy(alpha = .5f * a), Offset(sunC.x - rad, y), Size(rad * 2, 3f + i)) }
            }
            Texture.HOLO -> {
                drawRect(Brush.linearGradient(listOf(Color(0xFFFF77E9), Color(0xFF77FFE4), Color(0xFF77B5FF), Color(0xFFFFF177), Color(0xFFFF77E9)), Offset.Zero, Offset(w, h)), alpha = .45f * a)
                repeat(n(20)) { val y = r.nextFloat() * h; drawLine(Color.White.copy(alpha = .25f * a), Offset(0f, y), Offset(w, y + 80f), r.nextFloat() * 8f) }
            }
        }
    }
}
