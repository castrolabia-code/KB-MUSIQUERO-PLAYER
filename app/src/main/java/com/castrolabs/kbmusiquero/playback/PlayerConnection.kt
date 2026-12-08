package com.castrolabs.kbmusiquero.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QueueEntry(val index: Int, val uri: String, val title: String, val artist: String?)

/** Información técnica real del stream (de Format). null = no disponible: nunca se inventa. */
data class AudioFormatInfo(
    val mime: String? = null,
    val sampleRate: Int? = null,
    val channels: Int? = null,
    val bitrate: Int? = null,
)

data class PlayerUi(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val state: Int = Player.STATE_IDLE,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artwork: ByteArray? = null,
    val artworkUri: Uri? = null,
    val mediaUri: String? = null,
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    val bufferedMs: Long = 0,
    val seekable: Boolean = false,
    val live: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1f,
    val volume: Float = 0.5f,
    val format: AudioFormatInfo = AudioFormatInfo(),
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = -1,
    val error: String? = null,
    val stationTitle: String? = null,
)

/** Conexión de la UI con el PlaybackService mediante MediaController. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlayerConnection(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _ui = MutableStateFlow(PlayerUi())
    val ui: StateFlow<PlayerUi> = _ui.asStateFlow()
    var controller: MediaController? = null
        private set
    private var poll: Job? = null

    fun connect() {
        if (controller != null) return
        scope.launch {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val c = runCatching { MediaController.Builder(context, token).buildAsync().await() }.getOrNull() ?: return@launch
            controller = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) { refresh() }
                override fun onPlayerError(error: PlaybackException) {
                    _ui.value = _ui.value.copy(error = error.errorCodeName + (error.cause?.message?.let { ": $it" } ?: ""))
                }
            })
            refresh()
            poll = scope.launch {
                while (isActive) {
                    val p = controller ?: break
                    if (p.isPlaying || p.playbackState == Player.STATE_BUFFERING) {
                        _ui.value = _ui.value.copy(positionMs = p.currentPosition.coerceAtLeast(0), bufferedMs = p.bufferedPosition)
                    }
                    delay(if (p.isPlaying) 100 else 400)
                }
            }
        }
    }

    fun release() {
        poll?.cancel()
        controller?.release()
        controller = null
    }

    private fun refresh() {
        val p = controller ?: return
        val md = p.mediaMetadata
        val queue = (0 until p.mediaItemCount).map { i ->
            val m = p.getMediaItemAt(i)
            QueueEntry(i, m.mediaId, m.mediaMetadata.title?.toString() ?: Uri.parse(m.mediaId).lastPathSegment ?: "—",
                m.mediaMetadata.artist?.toString())
        }
        val dur = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        _ui.value = _ui.value.copy(
            connected = true,
            isPlaying = p.isPlaying,
            state = p.playbackState,
            title = md.title?.toString() ?: md.displayTitle?.toString()
                ?: p.currentMediaItem?.let { Uri.parse(it.mediaId).lastPathSegment },
            artist = md.artist?.toString() ?: md.albumArtist?.toString(),
            album = md.albumTitle?.toString(),
            stationTitle = md.station?.toString(),
            artwork = md.artworkData,
            artworkUri = md.artworkUri,
            mediaUri = p.currentMediaItem?.mediaId,
            durationMs = dur,
            positionMs = p.currentPosition.coerceAtLeast(0),
            seekable = p.isCurrentMediaItemSeekable,
            live = p.isCurrentMediaItemLive || (dur == 0L && p.currentMediaItem != null && !p.isCurrentMediaItemSeekable),
            shuffle = p.shuffleModeEnabled,
            repeatMode = p.repeatMode,
            speed = p.playbackParameters.speed,
            volume = p.volume,
            format = formatOf(p.currentTracks),
            queue = queue,
            currentIndex = p.currentMediaItemIndex,
            error = if (p.playerError == null) null else _ui.value.error,
        )
    }

    private fun formatOf(tracks: Tracks): AudioFormatInfo {
        for (g in tracks.groups) {
            if (g.type != C.TRACK_TYPE_AUDIO) continue
            for (i in 0 until g.length) {
                if (!g.isTrackSelected(i)) continue
                val f = g.getTrackFormat(i)
                val br = listOf(f.averageBitrate, f.bitrate, f.peakBitrate).firstOrNull { it != androidx.media3.common.Format.NO_VALUE && it > 0 }
                return AudioFormatInfo(
                    mime = f.sampleMimeType ?: f.containerMimeType,
                    sampleRate = f.sampleRate.takeIf { it > 0 },
                    channels = f.channelCount.takeIf { it > 0 },
                    bitrate = br,
                )
            }
        }
        return AudioFormatInfo()
    }

    // --- Comandos ---
    fun play() { controller?.let { if (it.playbackState == Player.STATE_IDLE) it.prepare(); if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition(0); it.play() } }
    fun pause() { controller?.pause() }
    fun stop() { controller?.let { it.pause(); it.seekTo(0); } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.let { if (it.currentPosition > 3000) it.seekTo(0) else it.seekToPreviousMediaItem() } }
    fun rewind() { controller?.seekBack() }
    fun forward() { controller?.seekForward() }
    fun seekTo(ms: Long) { controller?.seekTo(ms) ; _ui.value = _ui.value.copy(positionMs = ms) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }
    fun setSpeed(s: Float) { controller?.playbackParameters = PlaybackParameters(s.coerceIn(0.5f, 2f)) }
    fun setVolume(v: Float) { controller?.volume = v.coerceIn(0f, 1f) }

    fun playNow(items: List<MediaItem>, start: Int = 0) {
        val c = controller ?: return
        c.setMediaItems(items, start.coerceIn(0, (items.size - 1).coerceAtLeast(0)), 0)
        c.prepare(); c.play()
    }
    fun addToEnd(items: List<MediaItem>) {
        val c = controller ?: return
        val wasEmpty = c.mediaItemCount == 0
        c.addMediaItems(items)
        if (wasEmpty) { c.prepare() }
    }
    fun playNext(items: List<MediaItem>) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) { playNow(items); return }
        c.addMediaItems(c.currentMediaItemIndex + 1, items)
    }
    fun insertAt(index: Int, items: List<MediaItem>) { controller?.let { it.addMediaItems(index.coerceIn(0, it.mediaItemCount), items) } }
    fun jumpTo(index: Int) { controller?.let { it.seekToDefaultPosition(index); it.prepare(); it.play() } }
    fun removeAt(index: Int) { controller?.removeMediaItem(index) }
    fun move(from: Int, to: Int) { controller?.let { if (to in 0 until it.mediaItemCount) it.moveMediaItem(from, to) } }
    fun clearQueue() { controller?.clearMediaItems() }
    fun clearError() { _ui.value = _ui.value.copy(error = null) }

    // --- Comandos propios (modo / radio / temporizador): los ejecuta el servicio, dueño único del reproductor ---
    private fun send(action: String, args: Bundle = Bundle.EMPTY) {
        controller?.sendCustomCommand(KbCommands.command(action), args)
    }
    fun setMode(m: com.castrolabs.kbmusiquero.data.PlayMode) = send(KbCommands.SET_MODE, Bundle().apply { putString("mode", m.name) })
    fun playStation(id: String) = send(KbCommands.RADIO_PLAY, Bundle().apply { putString("id", id) })
    fun previewStation(json: String) = send(KbCommands.RADIO_PLAY, Bundle().apply { putString("json", json) })
    fun stopRadio() = send(KbCommands.RADIO_STOP)
    fun retryRadio() = send(KbCommands.RADIO_RETRY)
    fun stepStation(delta: Int, band: String?) = send(KbCommands.RADIO_STEP, Bundle().apply { putInt("delta", delta); band?.let { putString("band", it) } })
    fun sleep(minutes: Int) = send(KbCommands.SLEEP, Bundle().apply { putInt("minutes", minutes) })
}
