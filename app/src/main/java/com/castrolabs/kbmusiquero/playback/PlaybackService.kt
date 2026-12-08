package com.castrolabs.kbmusiquero.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.castrolabs.kbmusiquero.KbApp
import com.castrolabs.kbmusiquero.MainActivity
import com.castrolabs.kbmusiquero.audio.AudioTap
import com.castrolabs.kbmusiquero.audio.EqAudioProcessor
import com.castrolabs.kbmusiquero.audio.EqSettings
import com.castrolabs.kbmusiquero.audio.TapAudioProcessor
import com.castrolabs.kbmusiquero.data.SettingsRepository
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Única fuente de verdad de la reproducción: un ExoPlayer dentro de un MediaSessionService.
 * Notificación, pantalla bloqueada, auriculares y Bluetooth llegan por la MediaSession.
 */
@UnstableApi
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repo: SettingsRepository

    private class KbRenderersFactory(context: Context) : DefaultRenderersFactory(context) {
        override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
            DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(EqAudioProcessor(), TapAudioProcessor()))
                .build()
    }

    override fun onCreate() {
        super.onCreate()
        repo = (application as KbApp).settings
        // Cargar EQ persistido antes de reproducir.
        runBlocking {
            val s = repo.current()
            EqSettings.update(s.eq.enabled, s.eq.gains, s.eq.bass, s.eq.treble)
            AudioTap.latencyMs = s.viz.syncMs
        }
        val player = ExoPlayer.Builder(this, KbRenderersFactory(this))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()

        val intent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(intent)
            .setCallback(object : MediaSession.Callback {
                override fun onAddMediaItems(
                    mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> =
                    Futures.immediateFuture(mediaItems.map(QueueCodec::resolve).toMutableList())
            })
            .build()

        restoreQueue(player)
        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                        Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) saveQueue(p)
            }
        })
        scope.launch { while (true) { delay(10_000); session?.player?.let { if (it.isPlaying) saveQueue(it) } } }
        scope.launch {
            repo.settings.map { it.viz.syncMs }.distinctUntilChanged().collect { AudioTap.latencyMs = it }
        }
    }

    private fun restoreQueue(player: ExoPlayer) {
        scope.launch {
            val saved = repo.loadQueue()
            if (saved == null) { player.volume = SettingsRepository.DEFAULT_VOLUME; return@launch }
            player.volume = saved.volume.coerceIn(0f, 1f)
            val items = QueueCodec.decode(saved.json)
            if (items.isEmpty() || player.mediaItemCount > 0) return@launch
            player.setMediaItems(items, saved.index.coerceIn(0, items.size - 1), saved.positionMs.coerceAtLeast(0))
            player.shuffleModeEnabled = saved.shuffle
            player.repeatMode = saved.repeat
            player.playbackParameters = PlaybackParameters(saved.speed.coerceIn(0.5f, 2f))
            player.prepare() // preparado, sin reproducir automáticamente
        }
    }

    private fun saveQueue(p: Player) {
        val items = (0 until p.mediaItemCount).map { p.getMediaItemAt(it) }
        val q = SettingsRepository.SavedQueue(QueueCodec.encode(items), p.currentMediaItemIndex, p.currentPosition,
            p.shuffleModeEnabled, p.repeatMode, p.playbackParameters.speed, p.volume)
        scope.launch { repo.saveQueue(q) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        session?.run {
            saveQueueBlocking(player)
            player.release(); release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }

    private fun saveQueueBlocking(p: Player) {
        val items = (0 until p.mediaItemCount).map { p.getMediaItemAt(it) }
        val q = SettingsRepository.SavedQueue(QueueCodec.encode(items), p.currentMediaItemIndex, p.currentPosition,
            p.shuffleModeEnabled, p.repeatMode, p.playbackParameters.speed, p.volume)
        runBlocking { repo.saveQueue(q) }
    }
}
