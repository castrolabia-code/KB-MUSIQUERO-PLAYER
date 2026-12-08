package com.castrolabs.kbmusiquero.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import org.json.JSONArray
import org.json.JSONObject

/** Serializa la cola para restaurarla tras reiniciar. Solo URIs y metadatos textuales. */
object QueueCodec {
    fun item(uri: String, title: String?, artist: String? = null, album: String? = null, artUri: String? = null): MediaItem {
        val md = MediaMetadata.Builder()
            .setTitle(title).setArtist(artist).setAlbumTitle(album)
            .apply { if (artUri != null) setArtworkUri(Uri.parse(artUri)) }
            .build()
        return MediaItem.Builder()
            .setMediaId(uri)
            .setUri(uri)
            .setMediaMetadata(md)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(uri)).build())
            .build()
    }

    /** Reconstruye un item recibido por la sesión (el URI puede venir solo en requestMetadata). */
    fun resolve(m: MediaItem): MediaItem {
        if (m.localConfiguration != null) return m
        val uri = m.requestMetadata.mediaUri ?: m.mediaId.takeIf { it.contains(":") }?.let(Uri::parse) ?: return m
        return m.buildUpon().setUri(uri).build()
    }

    fun encode(items: List<MediaItem>): String {
        val arr = JSONArray()
        for (m in items) {
            val uri = m.localConfiguration?.uri?.toString() ?: m.mediaId
            arr.put(JSONObject().apply {
                put("u", uri)
                m.mediaMetadata.title?.let { put("t", it.toString()) }
                m.mediaMetadata.artist?.let { put("a", it.toString()) }
                m.mediaMetadata.albumTitle?.let { put("l", it.toString()) }
                m.mediaMetadata.artworkUri?.let { put("i", it.toString()) }
            })
        }
        return arr.toString()
    }

    fun decode(json: String): List<MediaItem> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val u = o.optString("u").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            item(u, o.optString("t").ifBlank { null }, o.optString("a").ifBlank { null }, o.optString("l").ifBlank { null },
                o.optString("i").ifBlank { null })
        }
    }.getOrDefault(emptyList())
}
