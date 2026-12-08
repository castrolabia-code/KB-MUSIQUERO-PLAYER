package com.castrolabs.kbmusiquero.audio

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.tanh

/**
 * Ecualizador gráfico real de 10 bandas (filtros peaking, Q≈1.41 ~ 1 octava),
 * más control de graves (low-shelf 100 Hz) y agudos (high-shelf 8 kHz).
 * Protección interna contra clipping: pre-atenuación automática según la máxima ganancia positiva
 * y limitador suave por encima de -0.5 dBFS (solo cuando hay ganancias aplicadas;
 * con el EQ plano la señal pasa bit a bit, sin coloración).
 */
class Equalizer10Band(private val channels: Int, private var sampleRate: Int) {
    private val bands = Array(channels) { Array(EqSettings.BANDS) { Biquad() } }
    private val bass = Array(channels) { Biquad() }
    private val treble = Array(channels) { Biquad() }
    private var preGain = 1.0
    var enabled = true
        private set
    /** true cuando no hay ninguna ganancia aplicada: la señal pasa intacta (sin limitador). */
    var flat = true
        private set

    init { configure(true, FloatArray(EqSettings.BANDS), 0f, 0f) }

    fun configure(enabled: Boolean, gains: FloatArray, bassDb: Float, trebleDb: Float) {
        this.enabled = enabled
        this.flat = gains.all { it == 0f } && bassDb == 0f && trebleDb == 0f
        for (ch in 0 until channels) {
            for (b in 0 until EqSettings.BANDS) {
                val g = gains.getOrElse(b) { 0f }.toDouble()
                if (g == 0.0) bands[ch][b].setBypass()
                else bands[ch][b].setPeaking(sampleRate, EqSettings.FREQUENCIES[b], Q, g)
            }
            if (bassDb == 0f) bass[ch].setBypass() else bass[ch].setLowShelf(sampleRate, 100.0, bassDb.toDouble())
            if (trebleDb == 0f) treble[ch].setBypass() else treble[ch].setHighShelf(sampleRate, 8000.0, trebleDb.toDouble())
        }
        // Estimación conservadora del máximo realce para pre-atenuar (headroom).
        var maxBoost = 0.0
        val probe = bands[0]
        val freqs = doubleArrayOf(31.0, 45.0, 62.0, 90.0, 125.0, 180.0, 250.0, 350.0, 500.0, 700.0, 1000.0, 1400.0,
            2000.0, 2800.0, 4000.0, 5600.0, 8000.0, 11000.0, 16000.0)
        for (f in freqs) {
            if (f >= sampleRate * 0.45) continue
            var db = 0.0
            for (bq in probe) db += bq.magnitudeDb(f, sampleRate)
            db += bass[0].magnitudeDb(f, sampleRate) + treble[0].magnitudeDb(f, sampleRate)
            maxBoost = max(maxBoost, db)
        }
        preGain = 10.0.pow(-maxBoost / 20.0)
    }

    fun reset() {
        for (ch in 0 until channels) { bands[ch].forEach { it.reset() }; bass[ch].reset(); treble[ch].reset() }
    }

    /** Procesa una muestra normalizada [-1,1] del canal [ch]. */
    fun processSample(ch: Int, x: Double): Double {
        if (!enabled || flat) return x
        var y = x * preGain
        val chain = bands[ch]
        for (i in chain.indices) y = chain[i].process(y)
        y = bass[ch].process(y)
        y = treble[ch].process(y)
        return softClip(y)
    }

    /** Respuesta total teórica en dB (para dibujar la curva del EQ en la UI y pruebas). */
    fun responseDb(freq: Double): Double {
        var db = 20 * kotlin.math.log10(preGain)
        for (bq in bands[0]) db += bq.magnitudeDb(freq, sampleRate)
        db += bass[0].magnitudeDb(freq, sampleRate) + treble[0].magnitudeDb(freq, sampleRate)
        return db
    }

    companion object {
        const val Q = 1.41
        private const val KNEE = 0.944 // ~ -0.5 dBFS
        fun softClip(y: Double): Double {
            val a = abs(y)
            if (a <= KNEE) return y
            val over = (a - KNEE) / (1 - KNEE)
            val shaped = KNEE + (1 - KNEE) * tanh(over)
            return if (y < 0) -shaped else shaped
        }
    }
}
