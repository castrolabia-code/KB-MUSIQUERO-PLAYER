package com.castrolabs.kbmusiquero.viz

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
import com.castrolabs.kbmusiquero.audio.VizFrame
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class VizConfig(val intensity: Float = 1f, val speed: Float = 1f, val density: Float = 1f, val quality: Int = 1)

/** Estado persistente por visualizador (partículas, ondas, fases). */
class VizState {
    var phase = 0f
    var rot = 0f
    val px = FloatArray(400); val py = FloatArray(400); val vx = FloatArray(400); val vy = FloatArray(400)
    val life = FloatArray(400); val pc = IntArray(400)
    var next = 0
    val ripX = FloatArray(32); val ripY = FloatArray(32); val ripR = FloatArray(32); val ripA = FloatArray(32); var ripNext = 0
    val ecg = FloatArray(256); var ecgHead = 0; var ecgAcc = 0f; var beatT = 1f
    val trail = ArrayDeque<FloatArray>()
    val rnd = Random(7)
    var lastBeat = false
}

object Visualizers {
    val NAMES = listOf(
        "Classic Spectrum", "Rainbow Spectrum", "Neon Bars", "Stereo Wave", "Oscilloscope",
        "Analog VU Meter", "Digital VU Meter", "Circular Spectrum", "Radial Pulse", "Particle Explosion",
        "Cosmic Galaxy", "Infinite Tunnel", "Psychedelic Waves", "Electric Plasma", "Fire Spectrum",
        "Water Ripples", "Dancing Cubes", "Aurora Lights", "Heartbeat", "Holographic Sphere",
    )
    val COUNT = NAMES.size

    private fun pal(p: List<Color>, t: Float): Color {
        if (p.size == 1) return p[0]
        val x = (t.coerceIn(0f, 1f)) * (p.size - 1); val i = min(p.size - 2, x.toInt()); val f = x - i
        val a = p[i]; val b = p[i + 1]
        return Color(a.red + (b.red - a.red) * f, a.green + (b.green - a.green) * f, a.blue + (b.blue - a.blue) * f, 1f)
    }
    private fun hue(h: Float, s: Float = 1f, v: Float = 1f): Color = Color.hsv(((h % 360f) + 360f) % 360f, s, v)
    private fun band(f: VizFrame, i: Int, n: Int): Float { // reagrupa 64 bandas en n
        val per = f.bands.size.toFloat() / n; val a = (i * per).toInt(); val b = max(a + 1, ((i + 1) * per).toInt())
        var m = 0f; for (k in a until min(b, f.bands.size)) m = max(m, f.bands[k]); return m
    }
    private fun peak(f: VizFrame, i: Int, n: Int): Float {
        val per = f.peaks.size.toFloat() / n; val a = (i * per).toInt(); val b = max(a + 1, ((i + 1) * per).toInt())
        var m = 0f; for (k in a until min(b, f.peaks.size)) m = max(m, f.peaks[k]); return m
    }

    fun draw(index: Int, d: DrawScope, f: VizFrame, p: List<Color>, cfg: VizConfig, st: VizState, dt: Float) = with(d) {
        val w = size.width; val h = size.height; val k = cfg.intensity
        st.phase += dt * cfg.speed
        val q = cfg.quality
        when (index) {
            0 -> { // Classic: barras LED segmentadas con picos
                val n = 20; val gap = w * 0.012f; val bw = (w - gap * (n + 1)) / n; val seg = max(3f, h / 22f)
                for (i in 0 until n) { val v = min(1f, band(f, i, n) * k); val x = gap + i * (bw + gap)
                    var y = h - seg; var lvl = 0f
                    while (lvl < v && y > 0) { val t = 1 - y / h
                        val c = if (t < .6f) Color(0xFF00E676) else if (t < .85f) Color(0xFFFFEA00) else Color(0xFFFF1744)
                        drawRect(c, Offset(x, y + 1), Size(bw, seg - 2)); y -= seg; lvl = 1 - y / h }
                    val pk = min(1f, peak(f, i, n) * k); drawRect(Color.White, Offset(x, h - pk * h - 3), Size(bw, 3f)) }
            }
            1 -> { // Rainbow suave
                val n = (48 * cfg.density).toInt().coerceIn(16, 64); val bw = w / n
                for (i in 0 until n) { val v = min(1f, band(f, i, n) * k); val c = hue(i * 300f / n + st.phase * 20)
                    drawRoundRect(Brush.verticalGradient(listOf(c, c.copy(alpha = .3f)), h - v * h, h), Offset(i * bw + 1, h - v * h), Size(bw - 2, v * h), CornerRadius(bw / 3)) }
            }
            2 -> { // Neon espejado
                val n = 24; val bw = w / n; val mid = h / 2
                for (i in 0 until n) { val v = min(1f, band(f, i, n) * k) * mid * .95f; val c = pal(p, i / (n - 1f)); val x = i * bw + bw / 2
                    if (q > 0) drawLine(c.copy(alpha = .25f), Offset(x, mid - v), Offset(x, mid + v), bw * .8f, StrokeCap.Round)
                    drawLine(c, Offset(x, mid - v), Offset(x, mid + v), bw * .35f, StrokeCap.Round) }
            }
            3 -> { // Onda estéreo L arriba / R abajo
                for (ch in 0..1) { val wave = if (ch == 0) f.waveL else f.waveR; val cy = h * (if (ch == 0) .27f else .73f)
                    val path = Path(); val n = wave.size
                    for (i in 0 until n) { val x = w * i / (n - 1); val y = cy + wave[i] * h * .24f * k; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
                    val c = pal(p, if (ch == 0) .2f else .8f)
                    if (q > 0) drawPath(path, c.copy(alpha = .3f), style = Stroke(6f)); drawPath(path, c, style = Stroke(2f)) }
                drawLine(Color.White.copy(alpha = .2f), Offset(0f, h / 2), Offset(w, h / 2), 1f)
            }
            4 -> { // Osciloscopio XY (Lissajous) con fósforo
                val grid = Color(0xFF00E676).copy(alpha = .15f)
                for (i in 1..3) { drawLine(grid, Offset(w * i / 4, 0f), Offset(w * i / 4, h)); drawLine(grid, Offset(0f, h * i / 4), Offset(w, h * i / 4)) }
                val cx = w / 2; val cy = h / 2; val sc = min(w, h) * .45f * k
                val path = Path(); val n = f.waveL.size
                for (i in 0 until n) { val x = cx + (f.waveL[i] - f.waveR[i]) * .707f * sc; val y = cy - (f.waveL[i] + f.waveR[i]) * .707f * sc
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
                drawPath(path, Color(0xFF69F0AE).copy(alpha = .35f), style = Stroke(5f)); drawPath(path, Color(0xFFB9F6CA), style = Stroke(1.5f))
            }
            5 -> { // VU analógico doble
                for (ch in 0..1) { val rms = if (ch == 0) f.rmsL else f.rmsR
                    val db = 20 * log10(rms + 1e-6f); val t = ((db + 40) / 43f * k).coerceIn(0f, 1f)
                    val cx = w * (if (ch == 0) .27f else .73f); val cy = h * .92f; val r = min(w * .24f, h * .8f)
                    drawRoundRect(Color(0xFFFFF3D6), Offset(cx - r * 1.05f, cy - r * 1.1f), Size(r * 2.1f, r * 1.2f), CornerRadius(12f))
                    for (m in 0..10) { val a = (-140 + m * 10) * PI / 180; val red = m >= 8
                        drawLine(if (red) Color(0xFFD50000) else Color(0xFF333333), Offset(cx + (cos(a) * r * .8f).toFloat(), cy + (sin(a) * r * .8f).toFloat()),
                            Offset(cx + (cos(a) * r * .92f).toFloat(), cy + (sin(a) * r * .92f).toFloat()), if (m % 5 == 0) 3f else 1.5f) }
                    val ang = (-140 + t * 100) * PI / 180
                    drawLine(Color(0xFF111111), Offset(cx, cy), Offset(cx + (cos(ang) * r * .95f).toFloat(), cy + (sin(ang) * r * .95f).toFloat()), 3f, StrokeCap.Round)
                    drawCircle(Color(0xFF333333), 6f, Offset(cx, cy)) }
            }
            6 -> { // VU digital
                val segs = 28
                for (ch in 0..1) { val v = (((20 * log10((if (ch == 0) f.rmsL else f.rmsR) + 1e-6f)) + 48) / 48f * k).coerceIn(0f, 1f)
                    val pk = (((20 * log10((if (ch == 0) f.peakL else f.peakR) + 1e-6f)) + 48) / 48f).coerceIn(0f, 1f)
                    val y = h * (if (ch == 0) .2f else .58f); val sh = h * .28f; val sw = w / segs
                    for (s in 0 until segs) { val t = s / (segs - 1f); val on = t <= v; val isPk = abs(t - pk) < 1f / segs
                        val c = if (t < .7f) Color(0xFF00E676) else if (t < .88f) Color(0xFFFFEA00) else Color(0xFFFF1744)
                        drawRect(if (on || isPk) c else c.copy(alpha = .12f), Offset(s * sw + 1, y), Size(sw - 2, sh)) } }
            }
            7 -> { // Circular
                val n = (64 * cfg.density).toInt().coerceIn(24, 96); val cx = w / 2; val cy = h / 2; val r0 = min(w, h) * .2f
                rotate(st.phase * 10, Offset(cx, cy)) {
                    for (i in 0 until n) { val v = band(f, i % 32, 32) * k; val a = 2 * PI * i / n
                        val c = pal(p, i.toFloat() / n); val len = r0 * .2f + v * min(w, h) * .3f
                        drawLine(c, Offset(cx + (cos(a) * r0).toFloat(), cy + (sin(a) * r0).toFloat()),
                            Offset(cx + (cos(a) * (r0 + len)).toFloat(), cy + (sin(a) * (r0 + len)).toFloat()), 2 * PI.toFloat() * r0 / n * .6f, StrokeCap.Round) } }
                drawCircle(pal(p, .5f).copy(alpha = .3f + f.bass * .5f), r0 * (0.9f + f.bass * .2f), Offset(cx, cy))
            }
            8 -> { // Pulso radial
                val cx = w / 2; val cy = h / 2; val m = min(w, h) / 2
                if (f.beat) st.beatT = 0f; st.beatT = min(1f, st.beatT + dt * 3)
                drawCircle(pal(p, 0f).copy(alpha = (1 - st.beatT) * .4f), m * (0.3f + st.beatT * .7f), Offset(cx, cy))
                val levels = floatArrayOf(f.bass, f.mid, f.treble)
                for (i in 0..2) drawCircle(pal(p, i / 2f), m * (0.25f + i * .2f) * (0.6f + levels[i] * k * .8f), Offset(cx, cy), style = Stroke(4f + levels[i] * 10f))
            }
            9 -> { // Explosión de partículas
                val cx = w / 2; val cy = h / 2; val maxP = (200 * cfg.density * (if (q == 0) .5f else 1f)).toInt().coerceIn(40, 400)
                val emit = ((f.bass * 6 + (if (f.beat) 30 else 0)) * k).toInt()
                repeat(emit) { val i = st.next; st.next = (st.next + 1) % maxP; val a = st.rnd.nextFloat() * 2 * PI.toFloat(); val sp = (80 + st.rnd.nextFloat() * 300) * (0.5f + f.bass)
                    st.px[i] = cx; st.py[i] = cy; st.vx[i] = cos(a) * sp; st.vy[i] = sin(a) * sp; st.life[i] = 1f; st.pc[i] = st.rnd.nextInt(p.size) }
                for (i in 0 until maxP) if (st.life[i] > 0) { st.px[i] += st.vx[i] * dt; st.py[i] += st.vy[i] * dt; st.vy[i] += 60 * dt; st.life[i] -= dt * .8f
                    drawCircle(p[st.pc[i] % p.size].copy(alpha = st.life[i].coerceIn(0f, 1f)), 2f + 3 * st.life[i], Offset(st.px[i], st.py[i])) }
            }
            10 -> { // Galaxia cósmica
                val cx = w / 2; val cy = h / 2; st.rot += dt * cfg.speed * (0.2f + f.mid * 1.5f)
                val n = (300 * cfg.density * (if (q == 0) .5f else 1f)).toInt()
                for (i in 0 until n) { val t = i / n.toFloat(); val arm = i % 3; val bnd = band(f, (t * 31).toInt(), 32)
                    val r = t * min(w, h) * .48f * (0.85f + bnd * .3f * k); val a = t * 9f + arm * 2.094f + st.rot
                    val x = cx + cos(a) * r; val y = cy + sin(a) * r * .55f
                    drawCircle(pal(p, t).copy(alpha = (0.3f + bnd * .7f).coerceIn(0f, 1f)), 1f + bnd * 3f, Offset(x, y)) }
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .6f + f.bass * .4f), Color.Transparent), Offset(cx, cy), min(w, h) * .12f * (1 + f.bass)), min(w, h) * .12f * (1 + f.bass), Offset(cx, cy))
            }
            11 -> { // Túnel infinito
                val cx = w / 2; val cy = h / 2; st.phase += dt * (0.5f + (f.bass + f.mid) * 2f * k)
                val rings = 14
                for (i in rings downTo 1) { val z = ((i - (st.phase % 1f)) / rings).coerceIn(0.08f, 1f); val s = 1f / (z * 4f)
                    val rw = w * .12f * s; val rh = h * .12f * s; val bi = (i * 4) % 32
                    rotate(st.phase * 15 + i * 6, Offset(cx, cy)) {
                        drawRect(pal(p, bi / 31f).copy(alpha = (1 - z) * (0.3f + band(f, bi, 32))), Offset(cx - rw, cy - rh), Size(rw * 2, rh * 2), style = Stroke(2f + band(f, bi, 32) * 6f)) } }
            }
            12 -> { // Ondas psicodélicas
                val layers = 6
                for (l in 0 until layers) { val path = Path(); val amp = h * .18f * (0.2f + band(f, l * 5, 32) * k * 1.4f); val fr = 1.5f + l * .7f
                    val yb = h * (l + 1) / (layers + 1)
                    var x = 0f; path.moveTo(0f, yb)
                    while (x <= w) { path.lineTo(x, yb + sin(x / w * fr * 2 * PI.toFloat() + st.phase * (1 + l * .3f)) * amp); x += 8f }
                    drawPath(path, hue(st.phase * 40 + l * 50f, .8f), style = Stroke(3f + l)) }
            }
            13 -> { // Plasma eléctrico
                val cx = w / 2; val cy = h / 2; val bolts = (2 + (f.mid + f.treble) * 8 * k).toInt()
                drawCircle(Brush.radialGradient(listOf(pal(p, .5f).copy(alpha = .8f), Color.Transparent), Offset(cx, cy), min(w, h) * .2f), min(w, h) * .2f, Offset(cx, cy))
                repeat(bolts) { b -> val a = st.rnd.nextFloat() * 2 * PI.toFloat(); val len = min(w, h) * (0.25f + band(f, (b * 7) % 32, 32) * .3f)
                    val path = Path(); path.moveTo(cx, cy); var x = cx; var y = cy; val steps = 8
                    for (s in 1..steps) { val t = s / steps.toFloat(); val j = (st.rnd.nextFloat() - .5f) * 30 * (0.3f + f.treble * 2)
                        x = cx + cos(a) * len * t - sin(a) * j; y = cy + sin(a) * len * t + cos(a) * j; path.lineTo(x, y) }
                    if (q > 0) drawPath(path, pal(p, .3f).copy(alpha = .3f), style = Stroke(7f)); drawPath(path, Color.White, style = Stroke(1.5f)) }
            }
            14 -> { // Espectro de fuego
                val n = 32; val bw = w / n
                for (i in 0 until n) { val v = min(1f, band(f, i, n) * k); val hh = v * h
                    val fl = 1f + (st.rnd.nextFloat() - .5f) * .15f
                    val path = Path(); val x = i * bw
                    path.moveTo(x, h); path.quadraticTo(x + bw * .1f, h - hh * .6f, x + bw / 2, h - hh * fl); path.quadraticTo(x + bw * .9f, h - hh * .6f, x + bw, h); path.close()
                    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFF9100), Color(0xFFD50000), Color(0x00D50000)), h - hh, h)) }
            }
            15 -> { // Ondas de agua
                drawRect(Brush.verticalGradient(listOf(Color(0xFF01579B).copy(alpha = .4f), Color(0xFF002F4F).copy(alpha = .4f))))
                for (b in 0 until 8) { val v = band(f, b * 4, 32)
                    if (v * k > 0.55f && st.rnd.nextFloat() < v * .3f) { val i = st.ripNext; st.ripNext = (st.ripNext + 1) % 32
                        st.ripX[i] = w * (b + .5f) / 8 + (st.rnd.nextFloat() - .5f) * w / 10; st.ripY[i] = h * (.3f + st.rnd.nextFloat() * .4f); st.ripR[i] = 2f; st.ripA[i] = v } }
                for (i in 0 until 32) if (st.ripA[i] > 0.01f) { st.ripR[i] += dt * 90 * cfg.speed; st.ripA[i] *= (1 - dt * .9f)
                    drawCircle(pal(p, i / 31f).copy(alpha = st.ripA[i]), st.ripR[i], Offset(st.ripX[i], st.ripY[i]), style = Stroke(2f))
                    drawCircle(Color.White.copy(alpha = st.ripA[i] * .5f), st.ripR[i] * .7f, Offset(st.ripX[i], st.ripY[i]), style = Stroke(1f)) }
            }
            16 -> { // Cubos danzantes (isométricos)
                val cols = 8; val rows = 3; val cw = w / (cols + 2); val bh = h * .55f
                for (r in 0 until rows) for (c in 0 until cols) { val v = min(1f, band(f, c * 4 + r, 32) * k)
                    val x = cw * (c + 1) + r * cw * .35f; val base = h * .92f - r * h * .14f; val top = base - v * bh * .7f - 6
                    val col = pal(p, c / (cols - 1f)); val s = cw * .4f
                    val front = Path().apply { moveTo(x - s, base); lineTo(x - s, top); lineTo(x, top + s * .5f); lineTo(x, base + s * .5f); close() }
                    val side = Path().apply { moveTo(x, base + s * .5f); lineTo(x, top + s * .5f); lineTo(x + s, top); lineTo(x + s, base); close() }
                    val cap = Path().apply { moveTo(x - s, top); lineTo(x, top - s * .5f); lineTo(x + s, top); lineTo(x, top + s * .5f); close() }
                    drawPath(front, col); drawPath(side, col.copy(red = col.red * .6f, green = col.green * .6f, blue = col.blue * .6f)); drawPath(cap, col.copy(red = min(1f, col.red * 1.3f + .1f), green = min(1f, col.green * 1.3f + .1f), blue = min(1f, col.blue * 1.3f + .1f))) }
            }
            17 -> { // Aurora
                val curtains = 5
                for (cI in 0 until curtains) { val e = band(f, 4 + cI * 5, 32) * k; val col = pal(p, cI / (curtains - 1f))
                    var x = 0f; val step = if (q == 0) 10f else 5f
                    while (x < w) { val yTop = h * (.15f + .1f * cI) + sin(x / w * 6 + st.phase * (0.6f + cI * .2f)) * h * .08f
                        val len = h * (.2f + e * .5f)
                        drawLine(Brush.verticalGradient(listOf(col.copy(alpha = 0f), col.copy(alpha = .25f + e * .4f), col.copy(alpha = 0f)), yTop, yTop + len), Offset(x, yTop), Offset(x, yTop + len), step)
                        x += step * 1.6f } }
            }
            18 -> { // Latido (ECG)
                st.ecgAcc += dt * 60 * cfg.speed
                if (f.beat && !st.lastBeat) st.beatT = 0f
                st.lastBeat = f.beat
                while (st.ecgAcc >= 1f) { st.ecgAcc -= 1f; st.beatT += 1f
                    val bt = st.beatT; val spike = when { bt < 2 -> -0.2f; bt < 4 -> 1f; bt < 6 -> -0.45f; bt < 9 -> 0.15f; else -> 0f }
                    st.ecg[st.ecgHead] = spike * (0.4f + (f.rmsL + f.rmsR) * 2f * k) + (st.rnd.nextFloat() - .5f) * f.treble * .05f
                    st.ecgHead = (st.ecgHead + 1) % st.ecg.size }
                val path = Path(); val n = st.ecg.size
                for (i in 0 until n) { val v = st.ecg[(st.ecgHead + i) % n]; val x = w * i / (n - 1); val y = h * .55f - v * h * .4f; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
                drawPath(path, Color(0xFFFF1744).copy(alpha = .3f), style = Stroke(6f)); drawPath(path, Color(0xFFFF5252), style = Stroke(2f))
                val hs = 1f + (1 - min(1f, st.beatT / 12f)) * .3f
                drawCircle(Color(0xFFFF1744).copy(alpha = .8f), min(w, h) * .05f * hs, Offset(w * .92f, h * .15f))
            }
            else -> { // 19 Esfera holográfica
                val cx = w / 2; val cy = h / 2; val R = min(w, h) * .36f; st.rot += dt * cfg.speed * (0.3f + f.mid)
                val n = (220 * cfg.density * (if (q == 0) .5f else 1f)).toInt().coerceIn(60, 400); val ga = PI.toFloat() * (3 - sqrt(5f))
                val cr = cos(st.rot); val sr = sin(st.rot); val tilt = .35f
                for (i in 0 until n) { val y = 1 - (i / (n - 1f)) * 2; val rr = sqrt(1 - y * y); val th = ga * i
                    val x0 = cos(th) * rr; val z0 = sin(th) * rr
                    val disp = 1f + band(f, i % 32, 32) * .35f * k
                    val x = (x0 * cr - z0 * sr) * disp; val z = (x0 * sr + z0 * cr) * disp; val yy = y * disp
                    val y2 = yy * cos(tilt) - z * sin(tilt); val z2 = yy * sin(tilt) + z * cos(tilt)
                    val persp = 1f / (1.8f - z2 * .5f)
                    drawCircle(hue(i * 1.6f + st.phase * 30, .6f).copy(alpha = (0.35f + (z2 + 1) * .3f).coerceIn(0f, 1f)), 1.2f + persp * 2.2f, Offset(cx + x * R * persp * 1.3f, cy + y2 * R * persp * 1.3f)) }
            }
        }
    }
}
