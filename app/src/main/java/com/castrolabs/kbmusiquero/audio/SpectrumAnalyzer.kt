package com.castrolabs.kbmusiquero.audio

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/** Fotograma de análisis consumido por los visualizadores. Todo proviene de muestras reales. */
class VizFrame(bandCount: Int, waveSize: Int) {
    val bands = FloatArray(bandCount)        // 0..1, suavizado
    val peaks = FloatArray(bandCount)        // 0..1, con caída
    val waveL = FloatArray(waveSize)         // -1..1
    val waveR = FloatArray(waveSize)
    var rmsL = 0f; var rmsR = 0f
    var peakL = 0f; var peakR = 0f
    var bass = 0f; var mid = 0f; var treble = 0f
    var beat = false
    var hasSignal = false
    var time = 0f
}

/**
 * Análisis: ventana Hann, FFT 2048, agrupación logarítmica 30 Hz–16 kHz, escala dB,
 * suavizado temporal (ataque/caída), RMS, pico por canal, detección simple de golpe en graves.
 */
class SpectrumAnalyzer(val bandCount: Int = 64, val fftSize: Int = 2048, val waveSize: Int = 512) {
    private val fft = Fft(fftSize)
    private val window = Fft.hann(fftSize)
    private val re = DoubleArray(fftSize)
    private val im = DoubleArray(fftSize)
    private val bufL = FloatArray(fftSize)
    private val bufR = FloatArray(fftSize)
    private val raw = FloatArray(bandCount)
    private var bassAvg = 0f
    val frame = VizFrame(bandCount, waveSize)

    var sensitivity = 1f   // 0.3..3
    var smoothing = 0.6f   // 0..0.95

    /** Analiza un bloque arbitrario (usado en pruebas y por [update]). */
    fun analyze(l: FloatArray, r: FloatArray, sampleRate: Int, dt: Float) {
        // Espectro de la mezcla mono
        var sumL = 0.0; var sumR = 0.0; var pkL = 0f; var pkR = 0f
        for (i in 0 until fftSize) {
            val m = (l[i] + r[i]) * 0.5
            re[i] = m * window[i]; im[i] = 0.0
            sumL += l[i] * l[i]; sumR += r[i] * r[i]
            pkL = max(pkL, abs(l[i])); pkR = max(pkR, abs(r[i]))
        }
        fft.transform(re, im)
        val binHz = sampleRate.toDouble() / fftSize
        val fMin = 30.0; val fMax = minOf(16000.0, sampleRate / 2.0 - binHz)
        for (b in 0 until bandCount) {
            val f0 = fMin * (fMax / fMin).pow(b.toDouble() / bandCount)
            val f1 = fMin * (fMax / fMin).pow((b + 1).toDouble() / bandCount)
            var k0 = (f0 / binHz).toInt(); var k1 = (f1 / binHz).toInt()
            if (k1 <= k0) k1 = k0 + 1
            k0 = k0.coerceIn(1, fftSize / 2 - 1); k1 = k1.coerceIn(k0 + 1, fftSize / 2)
            var mag = 0.0
            for (k in k0 until k1) mag = max(mag, sqrt(re[k] * re[k] + im[k] * im[k]))
            // normalización: amplitud de un seno a escala completa con Hann ≈ N/4
            val amp = mag / (fftSize / 4.0)
            val db = 20 * log10(amp + 1e-9)
            raw[b] = (((db + 66) / 66).toFloat() * sensitivity).coerceIn(0f, 1f)
        }
        val att = 0.35f; val dec = smoothing.coerceIn(0f, 0.95f)
        for (b in 0 until bandCount) {
            val cur = frame.bands[b]; val v = raw[b]
            frame.bands[b] = if (v > cur) cur + (v - cur) * (1 - att * dec) else cur * dec + v * (1 - dec)
            frame.peaks[b] = if (frame.bands[b] >= frame.peaks[b]) frame.bands[b] else max(0f, frame.peaks[b] - dt * 0.5f)
        }
        val step = fftSize / waveSize
        for (i in 0 until waveSize) { frame.waveL[i] = l[i * step]; frame.waveR[i] = r[i * step] }
        frame.rmsL = sqrt(sumL / fftSize).toFloat(); frame.rmsR = sqrt(sumR / fftSize).toFloat()
        frame.peakL = pkL; frame.peakR = pkR
        frame.bass = avg(0, bandCount / 6); frame.mid = avg(bandCount / 6, bandCount * 2 / 3); frame.treble = avg(bandCount * 2 / 3, bandCount)
        frame.beat = frame.bass > 0.25f && frame.bass > bassAvg * 1.35f
        bassAvg = bassAvg * 0.92f + frame.bass * 0.08f
        frame.hasSignal = true
        frame.time += dt
    }

    private fun avg(a: Int, b: Int): Float { var s = 0f; for (i in a until b) s += frame.bands[i]; return s / (b - a) }

    /** Lee del AudioTap y actualiza. Si no hay audio (pausa / salida remota), decae a cero. */
    fun update(playing: Boolean, dt: Float): VizFrame {
        if (playing && AudioTap.read(bufL, bufR, fftSize)) {
            analyze(bufL, bufR, AudioTap.sampleRate, dt)
        } else {
            for (b in 0 until bandCount) { frame.bands[b] *= 0.85f; frame.peaks[b] = max(0f, frame.peaks[b] - dt * 0.5f) }
            for (i in 0 until waveSize) { frame.waveL[i] *= 0.8f; frame.waveR[i] *= 0.8f }
            frame.rmsL *= 0.85f; frame.rmsR *= 0.85f; frame.peakL *= 0.85f; frame.peakR *= 0.85f
            frame.bass *= 0.85f; frame.mid *= 0.85f; frame.treble *= 0.85f
            frame.beat = false; frame.hasSignal = false
            frame.time += dt * 0.2f
        }
        return frame
    }
}
