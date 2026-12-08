package com.castrolabs.kbmusiquero.radio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Biblioteca de radio persistida en filesDir/radio_library.json (escritura atómica vía archivo temporal).
 * Instancia única por proceso (la usan el servicio y la UI): ver [get].
 * Si el archivo está dañado se conserva una copia ".corrupt" y se arranca desde el catálogo de fábrica.
 */
class RadioRepository private constructor(private val ctx: Context) {
    private val file = File(ctx.filesDir, "radio_library.json")
    private val mutex = Mutex()
    private val _lib = MutableStateFlow<RadioLibrary?>(null)
    val library: StateFlow<RadioLibrary?> = _lib.asStateFlow()

    private var factory: FactoryCatalog? = null

    fun factoryCatalog(): FactoryCatalog = factory ?: FactoryCatalog.parse(
        ctx.assets.open("radio/default_stations.json").use { it.readBytes().toString(Charsets.UTF_8) }).also { factory = it }

    suspend fun load(): RadioLibrary = mutex.withLock {
        _lib.value?.let { return it }
        withContext(Dispatchers.IO) {
            val existing = if (file.isFile) {
                RadioLibrary.fromJson(file.readText()).also { if (it == null) file.copyTo(File(file.path + ".corrupt"), overwrite = true) }
            } else null
            val merged = RadioLibrary.mergeCatalog(existing, factoryCatalog(), System.currentTimeMillis())
            if (merged != existing) write(merged)
            _lib.value = merged
            merged
        }
    }

    /** Aplica una transformación y persiste. Devuelve el resultado. */
    suspend fun update(f: (RadioLibrary) -> RadioLibrary): RadioLibrary {
        val cur = load()
        return mutex.withLock {
            val next = f(_lib.value ?: cur)
            if (next != _lib.value) { withContext(Dispatchers.IO) { write(next) }; _lib.value = next }
            next
        }
    }

    private fun write(lib: RadioLibrary) {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(lib.toJson())
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    companion object {
        @Volatile private var instance: RadioRepository? = null
        fun get(ctx: Context): RadioRepository = instance ?: synchronized(this) {
            instance ?: RadioRepository(ctx.applicationContext).also { instance = it }
        }
    }
}
