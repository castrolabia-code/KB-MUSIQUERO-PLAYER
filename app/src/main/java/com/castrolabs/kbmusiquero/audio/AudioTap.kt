package com.castrolabs.kbmusiquero.audio

import android.os.SystemClock

/**
 * Buffer circular de muestras PCM reales, escrito desde el pipeline de audio de Media3
 * (TapAudioProcessor) y leído por los visualizadores. Nunca bloquea el hilo de audio:
 * escritura sin locks, la lectura tolera solapamientos mínimos.
 */
object AudioTap {
    const val RING = 1 shl 15 // 32768 frames (~0.7 s a 44.1 kHz)
    private val left = FloatArray(RING)
    private val right = FloatArray(RING)
    @Volatile var sampleRate: Int = 44100; private set
    @Volatile var channels: Int = 2; private set
    @Volatile var writtenFrames: Long = 0; private set
    @Volatile var lastWriteNanos: Long = 0; private set

    /** Estimación de latencia entre la escritura en el pipeline y la salida audible (configurable). */
    @Volatile var latencyMs: Int = 250

    /** Si false, el visualizador no debe animarse (se procesan datos solo si hay consumidores). */
    @Volatile var consumers: Int = 0

    fun configure(sampleRate: Int, channels: Int) { this.sampleRate = sampleRate; this.channels = channels }

    fun flush() { writtenFrames = 0; lastWriteNanos = 0 }

    /** Llamado desde el hilo de audio. [l] y [r] normalizados [-1,1]. */
    fun write(l: FloatArray, r: FloatArray, count: Int) {
        var w = writtenFrames
        for (i in 0 until count) {
            val idx = (w and (RING - 1).toLong()).toInt()
            left[idx] = l[i]; right[idx] = r[i]
            w++
        }
        writtenFrames = w
        lastWriteNanos = SystemClock.elapsedRealtimeNanos()
    }

    /** Copia [n] frames terminando en la posición audible estimada. Devuelve false si no hay señal reciente. */
    fun read(outL: FloatArray, outR: FloatArray, n: Int): Boolean {
        val written = writtenFrames
        val lastWrite = lastWriteNanos
        if (written < n || lastWrite == 0L) return false
        val now = SystemClock.elapsedRealtimeNanos()
        val sinceWriteMs = (now - lastWrite) / 1_000_000
        if (sinceWriteMs > latencyMs + 1500) return false // sin flujo de audio (pausa, cast, etc.)
        val sr = sampleRate
        var head = written + sinceWriteMs * sr / 1000 - latencyMs.toLong() * sr / 1000
        head = head.coerceIn(maxOf(n.toLong(), written - RING + n), written)
        val start = head - n
        for (i in 0 until n) {
            val idx = ((start + i) and (RING - 1).toLong()).toInt()
            outL[i] = left[idx]; outR[i] = right[idx]
        }
        return true
    }
}
