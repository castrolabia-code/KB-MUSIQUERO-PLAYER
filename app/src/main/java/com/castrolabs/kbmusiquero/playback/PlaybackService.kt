package com.castrolabs.kbmusiquero.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.castrolabs.kbmusiquero.BuildConfig
import com.castrolabs.kbmusiquero.KbApp
import com.castrolabs.kbmusiquero.MainActivity
import com.castrolabs.kbmusiquero.audio.AudioTap
import com.castrolabs.kbmusiquero.audio.EqAudioProcessor
import com.castrolabs.kbmusiquero.audio.EqSettings
import com.castrolabs.kbmusiquero.audio.TapAudioProcessor
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.data.SettingsRepository
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.RadioRepository
import com.castrolabs.kbmusiquero.radio.Station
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
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

/**
 * Única fuente de verdad de la reproducción: un ExoPlayer dentro de un MediaSessionService, para MÚSICA y RADIO.
 * Notificación, pantalla bloqueada, auriculares y Bluetooth llegan por la MediaSession.
 * El cambio de modo no recrea el servicio ni el reproductor (ver [RadioEngine]).
 */
@UnstableApi
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repo: SettingsRepository
    private lateinit var engine: RadioEngine
    private val networkBytes = AtomicLong()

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
        // Cargar EQ y modo persistidos antes de reproducir.
        val initial = runBlocking { repo.current() }
        val initialMode = initial.radio.mode
        val eq0 = if (initialMode == PlayMode.RADIO && initial.radio.eqIndependent) initial.radio.eq else initial.eq
        EqSettings.update(eq0.enabled, eq0.gains, eq0.bass, eq0.treble)
        AudioTap.latencyMs = initial.viz.syncMs

        val userAgent = "KBMusiqueroPlayer/${BuildConfig.VERSION_NAME} (Android; +https://github.com/castrolabia-code/KB-MUSIQUERO-PLAYER)"
        // HTTP de Media3: User-Agent identificable, tiempos de espera configurables, sin saltos HTTPS→HTTP y conteo de bytes de red.
        val byteCounter = object : TransferListener {
            override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
            override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
            override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
                if (isNetwork) networkBytes.addAndGet(bytesTransferred.toLong())
            }
            override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
        }
        val http = DataSource.Factory {
            val rs = if (::engine.isInitialized) engine.radioSettings else initial.radio
            DefaultHttpDataSource.Factory()
                .setUserAgent(userAgent)
                .setConnectTimeoutMs(rs.connectTimeoutS * 1000)
                .setReadTimeoutMs(rs.readTimeoutS * 1000)
                .setAllowCrossProtocolRedirects(false)
                .setTransferListener(byteCounter)
                .createDataSource()
        }
        val player = ExoPlayer.Builder(this, KbRenderersFactory(this))
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(this, http)))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()

        engine = RadioEngine(this, player, scope, repo, RadioRepository.get(this), networkBytes, userAgent) { p -> saveQueueNow(p) }
        engine.start(initialMode)

        val intent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, ModeAwarePlayer(player, engine))
            .setSessionActivity(intent)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
                    val base = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    // Los comandos propios solo se ofrecen a la propia app (no a otras apps conectadas a la sesión).
                    if (controller.packageName == packageName) KbCommands.ALL.forEach { base.add(KbCommands.command(it)) }
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session).setAvailableSessionCommands(base.build()).build()
                }

                override fun onCustomCommand(
                    session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (controller.packageName != packageName) return Futures.immediateFuture(SessionResult(androidx.media3.session.SessionError.ERROR_PERMISSION_DENIED))
                    handleCommand(customCommand.customAction, args)
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }

                override fun onAddMediaItems(
                    mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> =
                    Futures.immediateFuture(mediaItems.map(QueueCodec::resolve).toMutableList())
            })
            .build()

        restoreState(player, initialMode)
        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                engine.onEvents(p)
                if (engine.radioActive || engine.isRadioItem(p.currentMediaItem)) return // la cola musical no se pisa con la radio
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                        Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) saveQueue(p)
            }
            override fun onPlayerError(error: PlaybackException) = engine.onPlayerError(error)
            override fun onMetadata(metadata: Metadata) = engine.onMetadata(metadata)
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = engine.onPlayWhenReadyChanged(playWhenReady, reason)
        })
        scope.launch { while (true) { delay(10_000); session?.player?.let { if (it.isPlaying && !engine.radioActive) saveQueue(player) } } }
        scope.launch {
            repo.settings.map { it.viz.syncMs }.distinctUntilChanged().collect { AudioTap.latencyMs = it }
        }
    }

    private fun handleCommand(action: String, args: Bundle) {
        when (action) {
            KbCommands.SET_MODE -> runCatching { PlayMode.valueOf(args.getString("mode") ?: "") }.getOrNull()?.let { engine.setMode(it) }
            KbCommands.RADIO_PLAY -> {
                val json = args.getString("json")
                if (json != null) {
                    runCatching { Station.fromJson(JSONObject(json)) }.getOrNull()?.let { engine.play(it, isPreview = true) }
                } else {
                    val id = args.getString("id") ?: return
                    scope.launch { RadioRepository.get(this@PlaybackService).load().byId(id)?.let { engine.play(it) } }
                }
            }
            KbCommands.RADIO_STOP -> engine.stop()
            KbCommands.RADIO_RETRY -> engine.retry()
            KbCommands.RADIO_STEP -> engine.step(args.getInt("delta", 1), args.getString("band")?.let { runCatching { Band.valueOf(it) }.getOrNull() })
            KbCommands.SLEEP -> engine.sleep(args.getInt("minutes", 0))
        }
    }

    private fun restoreState(player: ExoPlayer, mode: PlayMode) {
        scope.launch {
            engine.userVolume = repo.loadVolume().coerceIn(0f, 1f)
            player.volume = engine.userVolume
            if (mode == PlayMode.RADIO) { engine.enterRadioIdle(); return@launch } // sin autoarranque de la radio
            val saved = repo.loadQueue() ?: return@launch
            val items = QueueCodec.decode(saved.json)
            if (items.isEmpty() || player.mediaItemCount > 0) return@launch
            player.setMediaItems(items, saved.index.coerceIn(0, items.size - 1), saved.positionMs.coerceAtLeast(0))
            player.shuffleModeEnabled = saved.shuffle
            player.repeatMode = saved.repeat
            player.playbackParameters = PlaybackParameters(saved.speed.coerceIn(0.5f, 2f))
            player.prepare() // preparado, sin reproducir automáticamente
        }
    }

    private fun snapshot(p: Player): SettingsRepository.SavedQueue {
        val items = (0 until p.mediaItemCount).map { p.getMediaItemAt(it) }
        return SettingsRepository.SavedQueue(QueueCodec.encode(items), p.currentMediaItemIndex, p.currentPosition,
            p.shuffleModeEnabled, p.repeatMode, p.playbackParameters.speed, engine.userVolume)
    }

    private fun saveQueue(p: Player) { val q = snapshot(p); scope.launch { repo.saveQueue(q) } }
    private suspend fun saveQueueNow(p: Player) { repo.saveQueue(snapshot(p)) }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        session?.run {
            val exo = (player as ModeAwarePlayer).wrappedPlayer
            if (!engine.radioActive && !engine.isRadioItem(exo.currentMediaItem)) runBlocking { repo.saveQueue(snapshot(exo)) }
            runBlocking { repo.saveVolume(engine.userVolume) }
            engine.release()
            exo.release(); release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Reproductor que ve la sesión (notificación, Bluetooth, la UI): en modo radio, PLAY/PAUSA/STOP/SIGUIENTE/ANTERIOR
     * actúan sobre la emisora (pausa = detener y liberar la red; siguiente/anterior = emisora contigua de la banda).
     */
    private inner class ModeAwarePlayer(private val exo: ExoPlayer, private val engine: RadioEngine) : ForwardingPlayer(exo) {
        private val radioExtra = Player.Commands.Builder()
            .addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, Player.COMMAND_PLAY_PAUSE, Player.COMMAND_PREPARE, Player.COMMAND_STOP).build()

        override fun getAvailableCommands(): Player.Commands =
            if (engine.radioActive) super.getAvailableCommands().buildUpon().addAll(radioExtra).build() else super.getAvailableCommands()
        override fun isCommandAvailable(command: Int) = getAvailableCommands().contains(command)

        override fun play() { if (engine.radioActive) engine.resume() else super.play() }
        override fun prepare() { if (engine.radioActive) Unit else super.prepare() }
        override fun pause() { if (engine.radioActive) engine.stop() else super.pause() }
        override fun setPlayWhenReady(playWhenReady: Boolean) {
            if (engine.radioActive) { if (playWhenReady) engine.resume() else engine.stop() } else super.setPlayWhenReady(playWhenReady)
        }
        override fun stop() { if (engine.radioActive) engine.stop() else super.stop() }
        override fun seekToNext() { if (engine.radioActive) engine.step(1, null) else super.seekToNext() }
        override fun seekToPrevious() { if (engine.radioActive) engine.step(-1, null) else super.seekToPrevious() }
        override fun seekToNextMediaItem() { if (engine.radioActive) engine.step(1, null) else super.seekToNextMediaItem() }
        override fun seekToPreviousMediaItem() { if (engine.radioActive) engine.step(-1, null) else super.seekToPreviousMediaItem() }
        override fun hasNextMediaItem() = engine.radioActive || super.hasNextMediaItem()
        override fun hasPreviousMediaItem() = engine.radioActive || super.hasPreviousMediaItem()

        override fun getVolume() = engine.userVolume
        override fun setVolume(volume: Float) {
            engine.userVolume = volume.coerceIn(0f, 1f)
            super.setVolume(engine.userVolume)
            scope.launch { repo.saveVolume(engine.userVolume) }
        }

        // Cargar canciones estando en modo radio pasa a MUSIC (nunca se mezclan radio y canciones en la cola).
        override fun setMediaItems(mediaItems: MutableList<MediaItem>) { toMusic(mediaItems, false); super.setMediaItems(mediaItems) }
        override fun setMediaItems(mediaItems: MutableList<MediaItem>, resetPosition: Boolean) { toMusic(mediaItems, false); super.setMediaItems(mediaItems, resetPosition) }
        override fun setMediaItems(mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long) { toMusic(mediaItems, false); super.setMediaItems(mediaItems, startIndex, startPositionMs) }
        override fun setMediaItem(mediaItem: MediaItem) { toMusic(listOf(mediaItem), false); super.setMediaItem(mediaItem) }
        override fun addMediaItems(mediaItems: MutableList<MediaItem>) { toMusic(mediaItems, true); super.addMediaItems(mediaItems) }
        override fun addMediaItems(index: Int, mediaItems: MutableList<MediaItem>) { toMusic(mediaItems, true); super.addMediaItems(index, mediaItems) }

        private fun toMusic(items: List<MediaItem>, restore: Boolean) {
            if (engine.radioActive && items.none { engine.isRadioItem(it) }) engine.forceMusicMode(restore)
        }
    }
}
