package com.castrolabs.kbmusiquero.audio

/** Parámetros compartidos entre la UI (escritura) y el hilo de audio (lectura). */
object EqSettings {
    val FREQUENCIES = doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
    val LABELS = arrayOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    const val MIN_DB = -12f
    const val MAX_DB = 12f
    const val BANDS = 10

    @Volatile var enabled: Boolean = true
    @Volatile var gains: FloatArray = FloatArray(BANDS)
    @Volatile var bassDb: Float = 0f
    @Volatile var trebleDb: Float = 0f
    /** Se incrementa cada vez que cambia algo, para que el hilo de audio recalcule coeficientes. */
    @Volatile var version: Long = 0
        private set

    /** Si el procesador quedó inactivo (formato no PCM 16-bit/float), la UI lo informa. */
    @Volatile var activeOnCurrentFormat: Boolean = true

    fun update(enabled: Boolean = this.enabled, gains: FloatArray = this.gains, bass: Float = bassDb, treble: Float = trebleDb) {
        this.enabled = enabled
        this.gains = gains.copyOf().also { g -> for (i in g.indices) g[i] = g[i].coerceIn(MIN_DB, MAX_DB) }
        this.bassDb = bass.coerceIn(MIN_DB, MAX_DB)
        this.trebleDb = treble.coerceIn(MIN_DB, MAX_DB)
        version++
    }
}
