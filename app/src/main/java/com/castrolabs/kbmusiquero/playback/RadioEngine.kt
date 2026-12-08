package com.castrolabs.kbmusiquero.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyHeaders
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import com.castrolabs.kbmusiquero.audio.EqSettings
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.data.RadioSettings
import com.castrolabs.kbmusiquero.data.SettingsRepository
import com.castrolabs.kbmusiquero.radio.Backoff
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.IcyParser
import com.castrolabs.kbmusiquero.radio.LiveMeta
import com.castrolabs.kbmusiquero.radio.RadioBrowserClient
import com.castrolabs.kbmusiquero.radio.RadioRepository
import com.castrolabs.kbmusiquero.radio.RadioStatus
import com.castrolabs.kbmusiquero.radio.Resolution
import com.castrolabs.kbmusiquero.radio.Station
import com.castrolabs.kbmusiquero.radio.StationSource
import com.castrolabs.kbmusiquero.radio.StreamKind
import com.castrolabs.kbmusiquero.radio.StreamResolver
import com.castrolabs.kbmusiquero.radio.UrlSafety
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicLong

/**
 * Lógica de los modos MUSIC / RADIO sobre el ÚNICO ExoPlayer del PlaybackService.
 * Nunca hay dos reproducciones: cambiar de modo detiene (con fundido) lo anterior antes de iniciar lo nuevo.
 * Todo se ejecuta en el hilo principal (scope del servicio).
 */
@UnstableApi
class RadioEngine(
    private val ctx: Context,
    private val exo: ExoPlayer,
    private val scope: CoroutineScope,
    private val settings: SettingsRepository,
    private val radioRepo: RadioRepository,
    private val networkBytes: AtomicLong,
    private val userAgent: String,
    private val saveMusicQueue: suspend (Player) -> Unit,
) {
    var mode = PlayMode.MUSIC; private set
    /** Volumen elegido por el usuario (el fundido modifica el del ExoPlayer, nunca este). */
    var userVolume = SettingsRepository.DEFAULT_VOLUME
    private var wantPlaying = false
    private var current: Station? = null
    private var preview = false
    private var attemptJob: Job? = null
    private var modeJob: Job? = null
    private var sleepJob: Job? = null
    private var fadeJob: Job? = null
    private var resolver: StreamResolver? = null
    private var backoff = Backoff()
    private var usingAlt = false
    private var reachedPlaying = false
    private var pendingFadeIn = false
    private var mobileWarned = false
    private var lastNetwork: Network? = null
    private var bytesAtStart = 0L
    private var connectStarted = 0L
    private val cm = ctx.getSystemService(ConnectivityManager::class.java)
    private val rb by lazy { RadioBrowserClient(userAgent) }
    private val badgeCache = HashMap<String, ByteArray>()
    /** Copia local de los ajustes de radio (se actualiza al cambiar; evita lecturas asíncronas en caminos críticos). */
    @Volatile var radioSettings = RadioSettings(); private set

    private data class MusicSnapshot(val items: List<MediaItem>, val index: Int, val pos: Long, val shuffle: Boolean, val repeat: Int, val speed: Float)
    private var music: MusicSnapshot? = null

    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { scope.launch { onNetwork(network, available = true) } }
        override fun onLost(network: Network) { scope.launch { onNetwork(network, available = false) } }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { scope.launch { publishNetwork() ; enforceWifiOnly() } }
    }

    fun start(initialMode: PlayMode) {
        mode = initialMode
        EngineBus.update { it.copy(mode = initialMode) }
        runCatching { cm?.registerDefaultNetworkCallback(netCallback) }
        publishNetwork()
        scope.launch { settings.settings.collect { radioSettings = it.radio } }
        scope.launch {
            while (isActive) {
                if (mode == PlayMode.RADIO) EngineBus.update { it.copy(sessionBytes = networkBytes.get()) }
                delay(1000)
            }
        }
    }

    fun release() {
        runCatching { cm?.unregisterNetworkCallback(netCallback) }
        cancelActive()
        sleepJob?.cancel()
    }

    fun isRadioItem(m: MediaItem?) = m?.mediaId?.startsWith(RADIO_PREFIX) == true
    val radioActive get() = mode == PlayMode.RADIO

    // ------------------------------------------------------------------ Modo
    /** Cambia de modo sin reiniciar el servicio. Si el modo anterior sonaba, el nuevo continúa; si no, queda detenido. */
    fun setMode(target: PlayMode, startStation: Station? = null, startPreview: Boolean = false) {
        if (target == mode && startStation == null) return
        modeJob?.cancel()
        modeJob = scope.launch {
            val wasPlaying = if (mode == PlayMode.RADIO) wantPlaying else (exo.isPlaying || (exo.playWhenReady && exo.playbackState == Player.STATE_BUFFERING))
            EngineBus.update { it.copy(switching = true) }
            if (exo.isPlaying) fade(0f, 160)
            if (mode == PlayMode.MUSIC && target == PlayMode.RADIO) snapshotMusic()
            if (mode == PlayMode.RADIO) { cancelActive(); wantPlaying = false }
            exo.stop()
            val from = mode
            mode = target
            settings.setMode(target)
            applyEq(target)
            EngineBus.update { it.copy(mode = target) }
            if (target == PlayMode.RADIO) {
                if (from == PlayMode.MUSIC) exo.clearMediaItems()
                exo.volume = userVolume
                val lib = radioRepo.load()
                val st = startStation ?: lib.byId(lib.lastStationId) ?: lib.memories.firstNotNullOfOrNull { lib.byId(it) } ?: lib.stations.firstOrNull()
                showIdle(st)
                if (st != null && (startStation != null || wasPlaying)) play(st, startPreview)
            } else {
                restoreMusic(wasPlaying)
            }
            EngineBus.update { it.copy(switching = false) }
        }
    }

    /** Arranque del servicio en modo radio: muestra la última emisora, sin conectar (no hay autoarranque). */
    suspend fun enterRadioIdle() {
        val lib = radioRepo.load()
        showIdle(lib.byId(lib.lastStationId) ?: lib.memories.firstNotNullOfOrNull { lib.byId(it) })
        applyEq(PlayMode.RADIO)
    }

    private fun showIdle(st: Station?) {
        current = st; preview = false
        EngineBus.update { it.copy(station = st, preview = false, status = RadioStatus.IDLE, meta = LiveMeta(), error = RadioErrorKind.NONE,
            errorDetail = null, attempt = 0, resolvedUrl = null, resolvedKind = null, contentType = null, redirects = emptyList()) }
        // Item sin preparar: la sesión/notificación conocen la emisora, pero no se abre ninguna conexión.
        if (st != null) exo.setMediaItem(item(st, st.url, null)) else exo.clearMediaItems()
    }

    /** Llamado cuando alguien carga canciones estando en modo radio (p. ej. "Abrir con…"): pasa a MUSIC sin reproducir radio. */
    fun forceMusicMode(restoreSnapshot: Boolean) {
        if (mode != PlayMode.MUSIC) {
            cancelActive(); wantPlaying = false
            mode = PlayMode.MUSIC
            scope.launch { settings.setMode(PlayMode.MUSIC); applyEq(PlayMode.MUSIC) }
            EngineBus.update { it.copy(mode = PlayMode.MUSIC, status = RadioStatus.IDLE) }
            exo.stop()
            exo.volume = userVolume
            val snap = music
            if (restoreSnapshot && snap != null) {
                exo.setMediaItems(snap.items, snap.index, snap.pos); exo.shuffleModeEnabled = snap.shuffle; exo.repeatMode = snap.repeat
            } else exo.clearMediaItems()
        }
    }

    private suspend fun snapshotMusic() {
        if (exo.mediaItemCount == 0 || isRadioItem(exo.currentMediaItem)) return
        music = MusicSnapshot((0 until exo.mediaItemCount).map { exo.getMediaItemAt(it) }, exo.currentMediaItemIndex,
            exo.currentPosition.coerceAtLeast(0), exo.shuffleModeEnabled, exo.repeatMode, exo.playbackParameters.speed)
        saveMusicQueue(exo)
    }

    private suspend fun restoreMusic(play: Boolean) {
        val snap = music ?: settings.loadQueue()?.let { q ->
            val items = QueueCodec.decode(q.json)
            if (items.isEmpty()) null else MusicSnapshot(items, q.index.coerceIn(0, items.size - 1), q.positionMs, q.shuffle, q.repeat, q.speed)
        }
        exo.clearMediaItems()
        exo.volume = userVolume
        if (snap == null) return
        exo.setMediaItems(snap.items, snap.index, snap.pos)
        exo.shuffleModeEnabled = snap.shuffle; exo.repeatMode = snap.repeat
        exo.playbackParameters = PlaybackParameters(snap.speed.coerceIn(0.5f, 2f))
        exo.prepare()
        if (play) { exo.volume = 0f; exo.play(); fade(userVolume, 250) }
    }

    private suspend fun applyEq(m: PlayMode) {
        val s = settings.current()
        val e = if (m == PlayMode.RADIO && s.radio.eqIndependent) s.radio.eq else s.eq
        EqSettings.update(e.enabled, e.gains, e.bass, e.treble)
    }

    // ------------------------------------------------------------------ Radio
    fun play(st: Station, isPreview: Boolean = false) {
        if (mode != PlayMode.RADIO) { setMode(PlayMode.RADIO, st, isPreview); return }
        cancelActive()
        current = st; preview = isPreview; wantPlaying = true; usingAlt = false; reachedPlaying = false
        backoff = Backoff(radioSettings.maxRetries)
        bytesAtStart = networkBytes.get()
        EngineBus.update { it.copy(station = st, preview = isPreview, status = RadioStatus.CONNECTING, meta = LiveMeta(), error = RadioErrorKind.NONE,
            errorDetail = null, attempt = 0, resolvedUrl = null, resolvedKind = null, contentType = null, redirects = emptyList(), connectMs = null) }
        if (!isPreview && radioRepo.library.value?.byId(st.id) != null) scope.launch { radioRepo.update { it.copy(lastStationId = st.id) } }
        attempt()
    }

    /** Play desde la notificación / auriculares / botón PLAY con la emisora actual. */
    fun resume() {
        val st = current ?: return
        if (wantPlaying && EngineBus.state.value.status in ACTIVE) return
        play(st, preview)
    }

    fun retry() { current?.let { play(it, preview) } }

    fun stop() {
        cancelActive()
        wantPlaying = false
        exo.stop() // libera la conexión de red
        exo.volume = userVolume
        if (mode == PlayMode.RADIO) EngineBus.update { it.copy(status = RadioStatus.STOPPED, attempt = 0) }
    }

    fun step(delta: Int, band: Band?) {
        val lib = radioRepo.library.value ?: return
        val b = band ?: current?.band ?: Band.FM
        val next = lib.step(current?.id, b, delta) ?: return
        if (wantPlaying || mode != PlayMode.RADIO) play(next) else showIdle(next).also {
            scope.launch { radioRepo.update { it.copy(lastStationId = next.id) } }
        }
    }

    private fun cancelActive() {
        attemptJob?.cancel(); attemptJob = null
        resolver?.cancel(); resolver = null // corta la conexión obsoleta (cambio de emisora)
        fadeJob?.cancel()
        pendingFadeIn = false
    }

    private fun attempt() {
        val st = current ?: return
        attemptJob?.cancel()
        resolver?.cancel()
        attemptJob = scope.launch {
            val net = netInfo()
            publishNetwork()
            if (!net.connected) { exo.stop(); fail(RadioErrorKind.NO_NETWORK, null, retryable = false, unavailable = false); return@launch }
            val rs = radioSettings
            if (rs.wifiOnly && net.metered) { exo.stop(); fail(RadioErrorKind.WIFI_ONLY, null, retryable = false, unavailable = false); return@launch }
            if (net.metered && rs.mobileWarning && !mobileWarned) { mobileWarned = true; EngineBus.notice("mobile_data") }
            val url = if (usingAlt) st.altUrl ?: st.url else st.url
            val r = StreamResolver(userAgent, rs.connectTimeoutS * 1000, rs.readTimeoutS * 1000).also { resolver = it }
            connectStarted = SystemClock.elapsedRealtime()
            val res = withContext(Dispatchers.IO) { r.resolve(url) }
            if (!isActive || r.cancelled) return@launch
            when (res) {
                is Resolution.Ok -> {
                    EngineBus.update { it.copy(resolvedUrl = UrlSafety.redact(res.url), resolvedKind = res.kind, contentType = res.contentType,
                        redirects = res.redirects, meta = it.meta.copy(icyName = res.icyName, icyGenre = res.icyGenre, icyBitrate = res.icyBitrate)) }
                    exo.setMediaItem(item(st, res.url, res.kind))
                    exo.prepare()
                    exo.volume = 0f; pendingFadeIn = true
                    exo.play()
                }
                is Resolution.Fail -> when (res.reason) {
                    Resolution.Reason.CANCELLED -> Unit
                    Resolution.Reason.NO_CONNECTION -> fail(RadioErrorKind.NO_NETWORK, res.detail, retryable = true, unavailable = false)
                    Resolution.Reason.TIMEOUT -> fail(RadioErrorKind.TIMEOUT, null, retryable = true, unavailable = false)
                    Resolution.Reason.IO -> fail(RadioErrorKind.UNKNOWN, res.detail, retryable = true, unavailable = false)
                    Resolution.Reason.HTTP_ERROR -> {
                        val c = res.httpCode ?: 0
                        fail(RadioErrorKind.HTTP, res.detail, retryable = c >= 500 || c == 429 || c == 408, unavailable = c in 400..499 && c != 429 && c != 408)
                    }
                    Resolution.Reason.NOT_AUDIO -> fail(RadioErrorKind.NOT_AUDIO, res.detail, retryable = false, unavailable = true)
                    Resolution.Reason.CLEARTEXT -> fail(RadioErrorKind.CLEARTEXT, null, retryable = false, unavailable = false)
                    Resolution.Reason.TLS -> fail(RadioErrorKind.TLS, res.detail, retryable = false, unavailable = false)
                    Resolution.Reason.INVALID_URL -> fail(RadioErrorKind.INVALID_URL, null, retryable = false, unavailable = false)
                    Resolution.Reason.TOO_MANY_REDIRECTS -> fail(RadioErrorKind.HTTP, "demasiadas redirecciones", retryable = false, unavailable = true)
                }
            }
        }
    }

    private fun fail(kind: RadioErrorKind, detail: String?, retryable: Boolean, unavailable: Boolean) {
        val st = current ?: return
        val alt = st.altUrl
        if (!usingAlt && alt != null && UrlSafety.isPlayable(alt) && kind !in NETWORK_KINDS) { usingAlt = true; attempt(); return }
        if (retryable && wantPlaying && backoff.canRetry()) {
            val d = backoff.next()
            EngineBus.update { it.copy(status = RadioStatus.RECONNECTING, error = kind, errorDetail = UrlSafety.redactText(detail),
                attempt = backoff.attempt, maxAttempts = backoff.max) }
            attemptJob = scope.launch { delay(d); usingAlt = false; attempt() }
            return
        }
        exo.stop()
        exo.volume = userVolume
        val status = when {
            kind == RadioErrorKind.NO_NETWORK || kind == RadioErrorKind.WIFI_ONLY -> RadioStatus.NO_CONNECTION
            unavailable -> RadioStatus.UNAVAILABLE
            else -> RadioStatus.ERROR
        }
        // Sin red: se mantiene la intención de reproducir para reconectar solo cuando vuelva la conexión.
        if (status != RadioStatus.NO_CONNECTION) wantPlaying = false
        EngineBus.update { it.copy(status = status, error = kind, errorDetail = UrlSafety.redactText(detail), attempt = backoff.attempt, maxAttempts = backoff.max) }
    }

    // ------------------------------------------------------------------ Eventos del reproductor
    fun onEvents(p: Player) {
        if (mode != PlayMode.RADIO || !wantPlaying || !isRadioItem(p.currentMediaItem)) return
        val st = EngineBus.state.value.status
        when {
            p.isPlaying -> if (st != RadioStatus.PLAYING) onPlaying()
            p.playbackState == Player.STATE_BUFFERING && st in setOf(RadioStatus.PLAYING, RadioStatus.CONNECTING) ->
                EngineBus.update { it.copy(status = if (reachedPlaying) RadioStatus.BUFFERING else RadioStatus.CONNECTING) }
            p.playbackState == Player.STATE_ENDED -> fail(RadioErrorKind.SERVER_CLOSED, null, retryable = true, unavailable = false)
        }
    }

    private fun onPlaying() {
        val first = !reachedPlaying
        reachedPlaying = true
        backoff.reset()
        EngineBus.update { it.copy(status = RadioStatus.PLAYING, error = RadioErrorKind.NONE, errorDetail = null, attempt = 0,
            connectMs = if (first) SystemClock.elapsedRealtime() - connectStarted else it.connectMs) }
        if (pendingFadeIn) { pendingFadeIn = false; fadeJob = scope.launch { fade(userVolume, 300) } }
        val st = current ?: return
        if (first && !preview) scope.launch {
            radioRepo.update { lib -> if (lib.byId(st.id) != null) lib.played(st.id).markVerified(st.id, true, System.currentTimeMillis()) else lib }
        }
        if (first && st.source == StationSource.RADIO_BROWSER && st.rbUuid != null) {
            scope.launch(Dispatchers.IO) { rb.countClick(st.rbUuid); EngineBus.update { it.copy(rbServer = rb.lastServer) } }
        }
    }

    fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (mode != PlayMode.RADIO || playWhenReady || !wantPlaying) return
        // Auriculares desconectados o foco perdido de forma permanente: se detiene y se libera la red.
        if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY || reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS) stop()
    }

    fun onPlayerError(e: PlaybackException) {
        if (mode != PlayMode.RADIO || !wantPlaying) return
        val detail = e.errorCodeName
        when (e.errorCode) {
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> { exo.seekToDefaultPosition(); exo.prepare(); exo.play() }
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_TIMEOUT, PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                fail(if (netInfo().connected) RadioErrorKind.TIMEOUT else RadioErrorKind.NO_NETWORK, detail, retryable = true, unavailable = false)
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> {
                val code = (e.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode ?: 0
                fail(RadioErrorKind.HTTP, "HTTP $code", retryable = code >= 500 || code == 429, unavailable = code in 400..499 && code != 429)
            }
            PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED -> fail(RadioErrorKind.CLEARTEXT, null, retryable = false, unavailable = false)
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED, PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, PlaybackException.ERROR_CODE_DECODING_FAILED ->
                fail(RadioErrorKind.DECODER, detail, retryable = false, unavailable = true)
            else -> fail(RadioErrorKind.UNKNOWN, detail, retryable = true, unavailable = false)
        }
    }

    /** Metadatos reales: ICY (Icecast/Shoutcast) e ID3 temporizados de HLS. Nunca se completan con datos inventados. */
    fun onMetadata(md: Metadata) {
        if (mode != PlayMode.RADIO) return
        var meta = EngineBus.state.value.meta
        for (i in 0 until md.length()) {
            when (val e = md[i]) {
                is IcyInfo -> {
                    val (artist, title) = IcyParser.split(e.title)
                    meta = meta.copy(title = title, artist = artist, raw = e.title)
                }
                is IcyHeaders -> meta = meta.copy(icyName = e.name ?: meta.icyName, icyGenre = e.genre ?: meta.icyGenre,
                    icyBitrate = e.bitrate.takeIf { it > 0 }?.let { it / 1000 } ?: meta.icyBitrate)
                is TextInformationFrame -> when (e.id) {
                    "TIT2" -> meta = meta.copy(title = e.values.firstOrNull()?.ifBlank { null } ?: meta.title)
                    "TPE1" -> meta = meta.copy(artist = e.values.firstOrNull()?.ifBlank { null } ?: meta.artist)
                }
            }
        }
        EngineBus.update { it.copy(meta = meta) }
    }

    // ------------------------------------------------------------------ Red
    private data class Net(val connected: Boolean, val metered: Boolean, val label: String)

    private fun netInfo(): Net {
        val n = cm?.activeNetwork ?: return Net(false, false, "sin conexión")
        val c = cm.getNetworkCapabilities(n) ?: return Net(false, false, "sin conexión")
        val label = when {
            c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
            c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Otra"
        }
        return Net(c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET), !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED), label)
    }

    private fun publishNetwork() { val n = netInfo(); EngineBus.update { it.copy(network = n.label, metered = n.metered) } }

    private suspend fun enforceWifiOnly() {
        if (mode != PlayMode.RADIO || !wantPlaying) return
        if (radioSettings.wifiOnly && netInfo().metered) { cancelActive(); exo.stop(); fail(RadioErrorKind.WIFI_ONLY, null, false, false) }
    }

    private fun onNetwork(n: Network, available: Boolean) {
        publishNetwork()
        if (mode != PlayMode.RADIO || !wantPlaying) { if (available) lastNetwork = n; return }
        val st = EngineBus.state.value.status
        if (available) {
            val changed = lastNetwork != null && lastNetwork != n
            lastNetwork = n
            // Volvió la red o cambió Wi-Fi ↔ datos: reconexión inmediata (la conexión anterior quedó muerta).
            if (st == RadioStatus.NO_CONNECTION || st == RadioStatus.RECONNECTING || changed) {
                backoff.reset(); cancelActive(); attempt()
            }
        } else if (cm?.activeNetwork == null) {
            EngineBus.update { it.copy(status = RadioStatus.NO_CONNECTION, error = RadioErrorKind.NO_NETWORK) }
        }
    }

    // ------------------------------------------------------------------ Temporizador
    fun sleep(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) { EngineBus.update { it.copy(sleepAtElapsed = null, sleepTotalMin = 0) }; return }
        val total = minutes * 60_000L
        EngineBus.update { it.copy(sleepAtElapsed = SystemClock.elapsedRealtime() + total, sleepTotalMin = minutes) }
        sleepJob = scope.launch {
            delay((total - FADE_SLEEP_MS).coerceAtLeast(0))
            if (exo.isPlaying) fade(0f, FADE_SLEEP_MS)
            if (mode == PlayMode.RADIO) stop() else exo.pause()
            exo.volume = userVolume
            EngineBus.update { it.copy(sleepAtElapsed = null, sleepTotalMin = 0) }
        }
    }

    // ------------------------------------------------------------------ Utilidades
    private suspend fun fade(to: Float, ms: Long) {
        val from = exo.volume
        val steps = (ms / 20).coerceAtLeast(1)
        for (i in 1..steps) { exo.volume = from + (to - from) * i / steps; delay(20) }
        exo.volume = to
    }

    private fun item(st: Station, url: String, kind: StreamKind?): MediaItem {
        val label = listOfNotNull(st.name, st.bandLabel().takeIf { st.band != Band.ONLINE }, st.city).joinToString(" · ")
        val md = MediaMetadata.Builder()
            .setTitle(st.name).setArtist(label).setStation(st.name).setGenre(st.genre)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION).setIsPlayable(true).setIsBrowsable(false)
            .setArtworkData(badge(st), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .build()
        return MediaItem.Builder().setMediaId(RADIO_PREFIX + st.id).setUri(url)
            .apply { if (kind == StreamKind.HLS) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .setMediaMetadata(md).build()
    }

    /** Insignia original generada (iniciales sobre un color derivado del nombre): no usa logos de terceros. */
    private fun badge(st: Station): ByteArray = badgeCache.getOrPut(st.id + st.shortName) {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val hue = ((st.name.hashCode() and 0x7fffffff) % 360).toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.65f, 0.55f)); c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        p.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.45f, 0.85f)); p.style = Paint.Style.STROKE; p.strokeWidth = 14f
        c.drawCircle(size / 2f, size / 2f, size / 2f - 10f, p)
        p.style = Paint.Style.FILL; p.color = android.graphics.Color.WHITE; p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER
        val text = StationBadge.initials(st)
        p.textSize = if (text.length <= 2) 110f else 78f
        c.drawText(text, size / 2f, size / 2f - (p.descent() + p.ascent()) / 2, p)
        ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    companion object {
        const val RADIO_PREFIX = "radio:"
        private const val FADE_SLEEP_MS = 4000L
        private val ACTIVE = setOf(RadioStatus.CONNECTING, RadioStatus.BUFFERING, RadioStatus.PLAYING, RadioStatus.RECONNECTING)
        private val NETWORK_KINDS = setOf(RadioErrorKind.NO_NETWORK, RadioErrorKind.WIFI_ONLY)
    }
}

/** Iniciales de la insignia generada (compartido con la UI). */
object StationBadge {
    fun initials(st: Station): String {
        val words = st.shortName.ifBlank { st.name }.split(' ', '-', '_').filter { it.isNotBlank() }
        val digits = st.shortName.filter { it.isDigit() }
        return when {
            digits.length in 2..4 && words.size <= 2 -> digits
            words.size >= 2 -> (words[0].take(1) + words[1].take(1)).uppercase()
            else -> words.firstOrNull()?.take(3)?.uppercase() ?: "KB"
        }
    }
}
