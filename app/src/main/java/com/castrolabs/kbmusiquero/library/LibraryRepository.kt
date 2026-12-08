package com.castrolabs.kbmusiquero.library

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import com.castrolabs.kbmusiquero.playback.QueueCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Song(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String?,
    val year: Int,
    val durationMs: Long,
    val folder: String,
    val fileName: String,
    val dateAdded: Long,
    val size: Long,
    val mime: String?,
) {
    val artUri: String get() = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString()
    fun toMediaItem(): MediaItem = QueueCodec.item(uri, title, artist, album, artUri)
}

/**
 * Biblioteca basada en MediaStore (escaneo del sistema, incremental por naturaleza: MediaStore
 * detecta altas y bajas). Proyección mínima para que 25.000 canciones ocupen pocos MB.
 * Pendiente (ver ROADMAP): índice Room propio + carpetas SAF + exclusiones.
 */
class LibraryRepository(private val context: Context) {
    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val cols = mutableListOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.YEAR, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.RELATIVE_PATH, MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE, MediaStore.Audio.Media.MIME_TYPE,
        )
        if (Build.VERSION.SDK_INT >= 30) cols += MediaStore.Audio.Media.GENRE
        val out = ArrayList<Song>()
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        context.contentResolver.query(base, cols.toTypedArray(), "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iT = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iA = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAl = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iAlId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iY = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val iD = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iP = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val iN = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val iDa = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val iS = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val iM = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val iG = if (Build.VERSION.SDK_INT >= 30) c.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
            out.ensureCapacity(c.count)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val unknown = "<unknown>"
                out += Song(
                    id = id,
                    uri = ContentUris.withAppendedId(base, id).toString(),
                    title = c.getString(iT)?.takeIf { it.isNotBlank() } ?: c.getString(iN) ?: "?",
                    artist = c.getString(iA)?.takeIf { it.isNotBlank() && it != unknown } ?: "",
                    album = c.getString(iAl)?.takeIf { it != unknown } ?: "",
                    albumId = c.getLong(iAlId),
                    genre = if (iG >= 0) c.getString(iG) else null,
                    year = c.getInt(iY),
                    durationMs = c.getLong(iD),
                    folder = c.getString(iP)?.trimEnd('/') ?: "",
                    fileName = c.getString(iN) ?: "",
                    dateAdded = c.getLong(iDa),
                    size = c.getLong(iS),
                    mime = c.getString(iM),
                )
            }
        }
        out
    }

    /** Nombre visible de un documento SAF (para títulos de archivos abiertos manualmente). */
    fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()
}

/** Filtro y orden puros (testeables). */
object LibraryQuery {
    enum class Sort { TITLE, ARTIST, ALBUM, YEAR, DATE_ADDED, DURATION }

    fun filter(songs: List<Song>, q: String): List<Song> {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return songs
        return songs.filter {
            it.title.lowercase().contains(t) || it.artist.lowercase().contains(t) || it.album.lowercase().contains(t) ||
                (it.genre?.lowercase()?.contains(t) == true) || it.fileName.lowercase().contains(t) ||
                it.folder.lowercase().contains(t) || (it.year > 0 && it.year.toString() == t)
        }
    }

    fun sort(songs: List<Song>, sort: Sort, asc: Boolean): List<Song> {
        val cmp: Comparator<Song> = when (sort) {
            Sort.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            Sort.ARTIST -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }.thenBy { it.album.lowercase() }
            Sort.ALBUM -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.album }.thenBy { it.title.lowercase() }
            Sort.YEAR -> compareBy { it.year }
            Sort.DATE_ADDED -> compareBy { it.dateAdded }
            Sort.DURATION -> compareBy { it.durationMs }
        }
        return if (asc) songs.sortedWith(cmp) else songs.sortedWith(cmp.reversed())
    }
}
