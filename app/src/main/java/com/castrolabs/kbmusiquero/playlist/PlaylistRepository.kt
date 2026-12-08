package com.castrolabs.kbmusiquero.playlist

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Playlists guardadas en un JSON del almacenamiento interno (escritura atómica vía archivo temporal). */
class PlaylistRepository(context: Context) {
    private val file = File(context.filesDir, "playlists.json")
    private val mutex = Mutex()
    private val _all = MutableStateFlow<List<SavedPlaylist>>(emptyList())
    val all: StateFlow<List<SavedPlaylist>> = _all.asStateFlow()
    private var loaded = false

    suspend fun load() = mutex.withLock {
        if (loaded) return@withLock
        _all.value = withContext(Dispatchers.IO) { PlaylistCodec.fromJson(file.takeIf { it.exists() }?.readText()) }
        loaded = true
    }

    private suspend fun persist(list: List<SavedPlaylist>) {
        _all.value = list
        withContext(Dispatchers.IO) {
            val tmp = File(file.parentFile, "playlists.json.tmp")
            tmp.writeText(PlaylistCodec.toJson(list))
            tmp.renameTo(file)
        }
    }

    suspend fun create(name: String, entries: List<PlEntry>): SavedPlaylist = mutex.withLock {
        val p = SavedPlaylist(UUID.randomUUID().toString().replace("-", "").take(16), PlaylistCodec.cleanName(name),
            entries.take(PlaylistCodec.MAX_ENTRIES), System.currentTimeMillis())
        persist(_all.value + p); p
    }

    suspend fun rename(id: String, name: String) = mutex.withLock {
        persist(_all.value.map { if (it.id == id) it.copy(name = PlaylistCodec.cleanName(name), updated = System.currentTimeMillis()) else it })
    }

    suspend fun append(id: String, entries: List<PlEntry>) = mutex.withLock {
        persist(_all.value.map {
            if (it.id == id) it.copy(entries = (it.entries + entries).take(PlaylistCodec.MAX_ENTRIES), updated = System.currentTimeMillis()) else it
        })
    }

    suspend fun removeEntry(id: String, index: Int) = mutex.withLock {
        persist(_all.value.map {
            if (it.id == id && index in it.entries.indices) it.copy(entries = it.entries.toMutableList().apply { removeAt(index) }, updated = System.currentTimeMillis()) else it
        })
    }

    suspend fun delete(id: String) = mutex.withLock { persist(_all.value.filterNot { it.id == id }) }
}
