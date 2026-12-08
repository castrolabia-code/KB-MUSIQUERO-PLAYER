package com.castrolabs.kbmusiquero

import com.castrolabs.kbmusiquero.audio.Biquad
import com.castrolabs.kbmusiquero.audio.EqPresets
import com.castrolabs.kbmusiquero.audio.EqSettings
import com.castrolabs.kbmusiquero.audio.Equalizer10Band
import com.castrolabs.kbmusiquero.audio.Fft
import com.castrolabs.kbmusiquero.audio.SpectrumAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Pruebas con señales sintéticas originales: senos, silencio, ruido. */
class AudioDspTest {
    private val sr = 44100

    private fun sine(freq: Double, amp: Double, n: Int) = DoubleArray(n) { amp * sin(2 * PI * freq * it / sr) }

    /** RMS en dB de la salida del EQ (canal 0) descartando el transitorio inicial. */
    private fun eqGainDb(eq: Equalizer10Band, freq: Double, amp: Double = 0.1): Double {
        eq.reset()
        val x = sine(freq, amp, sr) // 1 s
        var si = 0.0; var so = 0.0
        for (i in x.indices) { val y = eq.processSample(0, x[i]); if (i > sr / 4) { si += x[i] * x[i]; so += y * y } }
        return 10 * log10(so / si)
    }

    @Test fun biquadPeakingHasExpectedGainAtCenter() {
        val b = Biquad(); b.setPeaking(sr, 1000.0, 1.41, 9.0)
        assertEquals(9.0, b.magnitudeDb(1000.0, sr), 0.05)
        assertTrue(abs(b.magnitudeDb(62.0, sr)) < 0.5)
    }

    @Test fun flatEqIsBitTransparent() {
        val eq = Equalizer10Band(2, sr)
        val x = sine(440.0, 0.5, 2000)
        for (v in x) assertEquals(v, eq.processSample(0, v), 1e-12)
    }

    @Test fun cutAt1kIsAudibleAndMeasured() {
        val eq = Equalizer10Band(1, sr)
        val g = FloatArray(10); g[5] = -12f
        eq.configure(true, g, 0f, 0f)
        assertEquals(-12.0, eqGainDb(eq, 1000.0), 0.6)
        assertTrue("62 Hz no debe verse afectado", abs(eqGainDb(eq, 62.0)) < 0.6)
    }

    @Test fun boostChangesRelativeBalanceWithHeadroom() {
        val eq = Equalizer10Band(1, sr)
        val g = FloatArray(10); g[1] = 12f // 62 Hz
        eq.configure(true, g, 0f, 0f)
        val low = eqGainDb(eq, 62.0); val mid = eqGainDb(eq, 1000.0)
        assertEquals(12.0, low - mid, 1.0)
        assertTrue("Pre-atenuación anti-clipping: el realce neto no supera 0 dB", low < 0.5)
    }

    @Test fun eachBandAffectsItsOwnFrequency() {
        for (b in 0 until 10) {
            val eq = Equalizer10Band(1, sr)
            val g = FloatArray(10); g[b] = -10f
            eq.configure(true, g, 0f, 0f)
            val f = EqSettings.FREQUENCIES[b]
            assertEquals("banda $b", -10.0, eq.responseDb(f), 0.6)
        }
    }

    @Test fun bassAndTrebleShelves() {
        val eq = Equalizer10Band(1, sr)
        eq.configure(true, FloatArray(10), -8f, 0f)
        assertTrue(eq.responseDb(40.0) < -6.0)
        assertTrue(abs(eq.responseDb(4000.0)) < 0.5)
        eq.configure(true, FloatArray(10), 0f, -8f)
        assertTrue(eq.responseDb(15000.0) < -6.0)
        assertTrue(abs(eq.responseDb(200.0)) < 0.5)
    }

    @Test fun softClipNeverExceedsFullScale() {
        for (x in listOf(0.5, 0.95, 1.0, 1.5, 3.0, 100.0)) {
            val y = Equalizer10Band.softClip(x); assertTrue(y <= 1.0); assertEquals(-y, Equalizer10Band.softClip(-x), 1e-12)
        }
        assertEquals(0.5, Equalizer10Band.softClip(0.5), 1e-12)
    }

    @Test fun flatEqPassesLoudPeaksUntouched() {
        val eq = Equalizer10Band(2, sr)
        eq.configure(true, FloatArray(10), 0f, 0f)
        for (v in listOf(0.999, -0.999, 0.97, 0.5, -0.1)) assertEquals(v, eq.processSample(0, v), 0.0)
    }

    @Test fun extremeBoostDoesNotClip() {
        val eq = Equalizer10Band(1, sr)
        eq.configure(true, FloatArray(10) { 12f }, 12f, 12f)
        val x = sine(100.0, 0.99, sr / 2)
        var peak = 0.0; for (v in x) peak = maxOf(peak, abs(eq.processSample(0, v)))
        assertTrue("pico=$peak", peak <= 1.0)
    }

    @Test fun fftFindsSineBin() {
        val n = 2048; val fft = Fft(n)
        val re = DoubleArray(n) { sin(2 * PI * 1000.0 * it / sr) }; val im = DoubleArray(n)
        fft.transform(re, im)
        var best = 0; var bestMag = 0.0
        for (k in 1 until n / 2) { val m = sqrt(re[k] * re[k] + im[k] * im[k]); if (m > bestMag) { bestMag = m; best = k } }
        assertEquals((1000.0 * n / sr).toInt(), best)
    }

    @Test fun analyzerBandMatchesTone() {
        val a = SpectrumAnalyzer()
        val n = a.fftSize
        val l = FloatArray(n) { (0.5 * sin(2 * PI * 2000.0 * it / sr)).toFloat() }
        repeat(10) { a.analyze(l, l, sr, 1 / 60f) }
        val bands = a.frame.bands
        val max = bands.indices.maxByOrNull { bands[it] }!!
        // banda esperada para 2 kHz en escala log 30 Hz..16 kHz
        val expected = (log10(2000.0 / 30.0) / log10(16000.0 / 30.0) * a.bandCount).toInt()
        assertTrue("max=$max expected=$expected", abs(max - expected) <= 1)
        assertTrue(a.frame.rmsL in 0.34f..0.37f) // 0.5/√2
    }

    @Test fun analyzerSilenceIsZero() {
        val a = SpectrumAnalyzer(); val z = FloatArray(a.fftSize)
        repeat(5) { a.analyze(z, z, sr, 1 / 60f) }
        assertTrue(a.frame.bands.all { it == 0f }); assertEquals(0f, a.frame.rmsL, 0f)
    }

    @Test fun analyzerSeparatesStereoChannels() {
        val a = SpectrumAnalyzer(); val n = a.fftSize
        val l = FloatArray(n) { (0.8 * sin(2 * PI * 440.0 * it / sr)).toFloat() }; val r = FloatArray(n)
        a.analyze(l, r, sr, 1 / 60f)
        assertTrue(a.frame.rmsL > 0.5f); assertEquals(0f, a.frame.rmsR, 1e-6f)
    }

    @Test fun noiseProducesBroadSpectrum() {
        val a = SpectrumAnalyzer(); val rnd = Random(1); val n = a.fftSize
        val x = FloatArray(n) { (rnd.nextFloat() - .5f) * .8f }
        repeat(10) { a.analyze(x, x, sr, 1 / 60f) }
        assertTrue(a.frame.bands.count { it > 0.2f } > a.bandCount / 2)
    }

    @Test fun twentyPresetsValid() {
        assertEquals(20, EqPresets.ALL.size)
        assertEquals(20, EqPresets.ALL.map { it.id }.toSet().size)
        for (p in EqPresets.ALL) { assertEquals(10, p.gains.size); assertTrue(p.gains.all { it in -12f..12f }) }
        val names = EqPresets.ALL.map { it.name }
        for (n in listOf("Flat", "Pop", "Rock", "Jazz", "Classical", "Electronic", "Dance", "Hip Hop", "Reggaetón", "Cumbia", "Cuarteto",
            "Folklore", "Acoustic", "Vocal", "Bass Boost", "Treble Boost", "Lounge", "Metal", "Podcast", "Custom")) assertTrue(n, n in names)
    }
}
