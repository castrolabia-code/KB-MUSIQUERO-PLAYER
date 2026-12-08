package com.castrolabs.kbmusiquero.photo

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Diez filtros artísticos locales por procesamiento de imagen clásico (matrices de color,
 * posterización, detección de bordes Sobel, semitono). No es IA generativa. Nada se envía a servidores.
 */
object PhotoFilters {
    const val COUNT = 10
    const val ORIGINAL = 0; const val BW = 1; const val SEPIA = 2; const val COMIC = 3; const val PENCIL = 4
    const val GRAFFITI = 5; const val PAINTING = 6; const val POPART = 7; const val NEON = 8; const val RETRO = 9

    /** Aplica el filtro sobre una copia (≤ 900 px para mantenerlo rápido). */
    fun apply(src: Bitmap, filter: Int): Bitmap {
        if (filter == ORIGINAL) return src
        val maxDim = 900
        val s = min(1f, maxDim.toFloat() / max(src.width, src.height))
        val b = if (s < 1f) Bitmap.createScaledBitmap(src, (src.width * s).toInt(), (src.height * s).toInt(), true)
                else src.copy(Bitmap.Config.ARGB_8888, false)
        val w = b.width; val h = b.height
        val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        val out = process(px, w, h, filter)
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Núcleo puro (testeable en JVM): ARGB IntArray → ARGB IntArray. */
    fun process(px: IntArray, w: Int, h: Int, filter: Int): IntArray {
        val out = IntArray(px.size)
        val lum = FloatArray(px.size) { val c = px[it]; (0.299f * r(c) + 0.587f * g(c) + 0.114f * b(c)) }
        when (filter) {
            BW -> for (i in px.indices) { val l = lum[i].toInt(); out[i] = argb(l, l, l) }
            SEPIA -> for (i in px.indices) { val c = px[i]
                out[i] = argb((r(c) * .393f + g(c) * .769f + b(c) * .189f).toInt(), (r(c) * .349f + g(c) * .686f + b(c) * .168f).toInt(),
                    (r(c) * .272f + g(c) * .534f + b(c) * .131f).toInt()) }
            PENCIL -> { val e = sobel(lum, w, h)
                for (i in px.indices) { val v = (255 - min(255f, e[i] * 1.6f)).toInt(); val paper = (v * 0.92f + 20).toInt(); out[i] = argb(paper, paper, paper) } }
            COMIC -> { val e = sobel(lum, w, h)
                for (i in px.indices) { val c = px[i]
                    if (e[i] > 90f) out[i] = argb(15, 15, 15)
                    else out[i] = argb(post(boost(r(c)), 4), post(boost(g(c)), 4), post(boost(b(c)), 4)) } }
            GRAFFITI -> { val e = sobel(lum, w, h)
                for (i in px.indices) { val c = px[i]
                    val (rr, gg, bb) = saturate(r(c), g(c), b(c), 1.9f)
                    out[i] = if (e[i] > 110f) argb(25, 20, 30) else argb(post(rr, 5), post(gg, 5), post(bb, 5)) } }
            PAINTING -> { // filtro de mediana/media por cuantización de luminancia (aprox. Kuwahara simplificado)
                val rad = 3
                for (y in 0 until h) for (x in 0 until w) {
                    var bestVar = Float.MAX_VALUE; var br = 0; var bg = 0; var bb = 0
                    for (q in 0 until 4) {
                        val x0 = if (q % 2 == 0) x - rad else x; val y0 = if (q < 2) y - rad else y
                        var sr = 0; var sg = 0; var sb = 0; var sl = 0f; var sl2 = 0f; var n = 0
                        var yy = max(0, y0); while (yy <= min(h - 1, y0 + rad)) { var xx = max(0, x0); while (xx <= min(w - 1, x0 + rad)) {
                            val c = px[yy * w + xx]; val l = lum[yy * w + xx]
                            sr += r(c); sg += g(c); sb += b(c); sl += l; sl2 += l * l; n++; xx += 1 }; yy += 1 }
                        if (n == 0) continue
                        val mean = sl / n; val v = sl2 / n - mean * mean
                        if (v < bestVar) { bestVar = v; br = sr / n; bg = sg / n; bb = sb / n }
                    }
                    val (rr, gg, bb2) = saturate(br, bg, bb, 1.25f)
                    out[y * w + x] = argb(rr, gg, bb2)
                } }
            POPART -> { val pal = intArrayOf(0xFF1A1A6E.toInt(), 0xFFE6007E.toInt(), 0xFFFFE600.toInt(), 0xFF00B7EB.toInt())
                for (i in px.indices) { val l = lum[i]; out[i] = pal[min(3, (l / 64f).toInt())]
                    val x = i % w; val y = i / w
                    if (l > 200 && (x % 6 < 2 && y % 6 < 2)) out[i] = 0xFFFFFFFF.toInt() } }
            NEON -> { val e = sobel(lum, w, h)
                for (i in px.indices) { val c = px[i]; val k = min(1f, e[i] / 180f)
                    val (rr, gg, bb) = saturate(r(c), g(c), b(c), 2.2f)
                    out[i] = argb((rr * k * 1.4f + 10).toInt(), (gg * k * 1.4f + 5).toInt(), (bb * k * 1.6f + 25).toInt()) } }
            RETRO -> for (i in px.indices) { val c = px[i]; val x = i % w; val y = i / w
                val dx = (x - w / 2f) / (w / 2f); val dy = (y - h / 2f) / (h / 2f); val vig = 1f - 0.45f * min(1f, dx * dx + dy * dy)
                val rr = (r(c) * 0.9f + 30) * vig; val gg = (g(c) * 0.8f + 20) * vig; val bb = (b(c) * 0.6f + 25) * vig
                out[i] = argb(rr.toInt(), gg.toInt(), bb.toInt()) }
            else -> System.arraycopy(px, 0, out, 0, px.size)
        }
        return out
    }

    private fun sobel(l: FloatArray, w: Int, h: Int): FloatArray {
        val e = FloatArray(l.size)
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val i = y * w + x
            val gx = -l[i - w - 1] - 2 * l[i - 1] - l[i + w - 1] + l[i - w + 1] + 2 * l[i + 1] + l[i + w + 1]
            val gy = -l[i - w - 1] - 2 * l[i - w] - l[i - w + 1] + l[i + w - 1] + 2 * l[i + w] + l[i + w + 1]
            e[i] = sqrt(gx * gx + gy * gy)
        }
        return e
    }

    private fun r(c: Int) = (c shr 16) and 0xFF
    private fun g(c: Int) = (c shr 8) and 0xFF
    private fun b(c: Int) = c and 0xFF
    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
    private fun post(v: Int, levels: Int): Int { val step = 255f / (levels - 1); return ((v / step).toInt() * step).toInt() }
    private fun boost(v: Int) = min(255, (v * 1.15f).toInt())
    private fun saturate(r: Int, g: Int, b: Int, f: Float): Triple<Int, Int, Int> {
        val l = 0.299f * r + 0.587f * g + 0.114f * b
        return Triple((l + (r - l) * f).toInt().coerceIn(0, 255), (l + (g - l) * f).toInt().coerceIn(0, 255), (l + (b - l) * f).toInt().coerceIn(0, 255))
    }
    @Suppress("unused") private fun dist(a: Int, b: Int) = abs(a - b)
}
