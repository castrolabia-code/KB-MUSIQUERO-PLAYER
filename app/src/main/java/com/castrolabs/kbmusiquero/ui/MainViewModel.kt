package com.castrolabs.kbmusiquero.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.castrolabs.kbmusiquero.KbApp
import com.castrolabs.kbmusiquero.audio.EqPresets
import com.castrolabs.kbmusiquero.audio.EqSettings
import com.castrolabs.kbmusiquero.data.AppSettings
import com.castrolabs.kbmusiquero.data.EditionStyle
import com.castrolabs.kbmusiquero.data.EqState
import com.castrolabs.kbmusiquero.data.LogoSettings
import com.castrolabs.kbmusiquero.data.PhotoSettings
import com.castrolabs.kbmusiquero.data.VizSettings
import com.castrolabs.kbmusiquero.library.LibraryRepository
import com.castrolabs.kbmusiquero.library.Song
import com.castrolabs.kbmusiquero.photo.PhotoFilters
import com.castrolabs.kbmusiquero.photo.PhotoStore
import com.castrolabs.kbmusiquero.playlist.LibraryPathIndex
import com.castrolabs.kbmusiquero.playlist.M3u
import com.castrolabs.kbmusiquero.playlist.PlEntry
import com.castrolabs.kbmusiquero.playlist.PlaylistRepository
import com.castrolabs.kbmusiquero.playlist.SavedPlaylist
import com.castrolabs.kbmusiquero.playback.PlayerConnection
import com.castrolabs.kbmusiquero.playback.QueueCodec
import com.castrolabs.kbmusiquero.skin.CustomTheme
import com.castrolabs.kbmusiquero.skin.KbSkinFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as KbApp).settings
    val player = PlayerConnection(app)
    val library = LibraryRepository(app)
    val playlists = PlaylistRepository(app)

    val settings: StateFlow<AppSettings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _songs = MutableStateFlow<List<Song>?>(null)
    val songs: StateFlow<List<Song>?> = _songs.asStateFlow()
    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    /** Foto con filtro aplicado (bitmap pequeño en memoria). */
    private val _photo = MutableStateFlow<Bitmap?>(null)
    val photo: StateFlow<Bitmap?> = _photo.asStateFlow()
    private var photoKey: Pair<Long, Int>? = null
    private var original: Bitmap? = null

    /** Imagen del logotipo (recortada a cuadrado, pequeña). */
    private val _logo = MutableStateFlow<Bitmap?>(null)
    val logo: StateFlow<Bitmap?> = _logo.asStateFlow()
    private var logoKey: Long? = null

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()
    fun toast(msg: String) { _toast.value = msg }
    fun toastShown() { _toast.value = null }

    /** Modo radio (UI). El servicio es el único dueño del reproductor; esto solo envía comandos. */
    val radio = RadioController(app, viewModelScope, player, repo) { toast(it) }

    init {
        player.connect()
        viewModelScope.launch { playlists.load() }
        // EQ independiente por modo: al cambiar PLAYER ⇄ RADIO la UI muestra el EQ del modo activo.
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(radio.engine.map { it.mode }.distinctUntilChanged(), settings.map { it.loaded to it.radio.eqIndependent }.distinctUntilChanged()) { m, l -> m to l }
                .collect { (m, l) -> if (l.first && eqLoaded) { val e = eqFor(m); _eq.value = e } }
        }
        viewModelScope.launch {
            settings.collect { s ->
                if (!s.loaded) return@collect
                if (!eqLoaded) { eqLoaded = true; val e = eqFor(radio.engine.value.mode); _eq.value = e; EqSettings.update(e.enabled, e.gains, e.bass, e.treble) }
                val key = s.photo.version to s.photo.filter
                if (s.photo.hasPhoto && key != photoKey) { photoKey = key; refreshPhoto(s.photo) }
                if (!s.photo.hasPhoto) { _photo.value = null; photoKey = null; original = null }
                if (s.logo.hasImage && s.logo.version != logoKey) {
                    logoKey = s.logo.version
                    _logo.value = withContext(Dispatchers.IO) { PhotoStore.load(getApplication(), 512, PhotoStore.LOGO) }
                }
                if (!s.logo.hasImage) { _logo.value = null; logoKey = null }
                if (!s.privateSeeded) { seedPrivateAssets(s) }
            }
        }
    }

    private fun refreshPhoto(ph: PhotoSettings) = viewModelScope.launch {
        val bmp = withContext(Dispatchers.Default) {
            val orig = original?.takeIf { photoKey?.first == ph.version } ?: PhotoStore.load(getApplication())?.also { original = it }
            orig?.let { PhotoFilters.apply(it, ph.filter) }
        }
        _photo.value = bmp
    }

    override fun onCleared() { player.release(); super.onCleared() }

    // ---------- Biblioteca ----------
    fun scanLibrary() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            _songs.value = runCatching { library.loadSongs() }.getOrDefault(emptyList())
            _scanning.value = false
        }
    }

    // ---------- Playlists guardadas / M3U ----------
    private fun queueEntries(): List<PlEntry> {
        val c = player.controller ?: return emptyList()
        return (0 until c.mediaItemCount).map { i ->
            val m = c.getMediaItemAt(i)
            val uri = m.localConfiguration?.uri?.toString() ?: m.requestMetadata.mediaUri?.toString() ?: m.mediaId
            PlEntry(uri, m.mediaMetadata.title?.toString() ?: uri.substringAfterLast('/'), m.mediaMetadata.artist?.toString(),
                m.mediaMetadata.albumTitle?.toString())
        }
    }

    fun queueIsEmpty() = (player.controller?.mediaItemCount ?: 0) == 0

    fun saveQueueAsPlaylist(name: String) = viewModelScope.launch {
        val e = queueEntries()
        if (e.isEmpty()) return@launch
        playlists.create(name, e); toast(getApplication<Application>().getString(com.castrolabs.kbmusiquero.R.string.pl_saved, e.size))
    }

    private fun PlEntry.toItem() = QueueCodec.item(uri, title, artist, album)

    fun playPlaylist(p: SavedPlaylist, start: Int = 0) { if (p.entries.isNotEmpty()) player.playNow(p.entries.map { it.toItem() }, start) }
    fun enqueuePlaylist(p: SavedPlaylist) { if (p.entries.isNotEmpty()) player.addToEnd(p.entries.map { it.toItem() }) }
    fun renamePlaylist(id: String, name: String) = viewModelScope.launch { playlists.rename(id, name) }
    fun deletePlaylist(id: String) = viewModelScope.launch { playlists.delete(id) }
    fun removeFromPlaylist(id: String, index: Int) = viewModelScope.launch { playlists.removeEntry(id, index) }
    fun addSongsToPlaylist(id: String, songs: List<Song>) = viewModelScope.launch {
        playlists.append(id, songs.map { PlEntry(it.uri, it.title, it.artist.ifBlank { null }, it.album.ifBlank { null }, it.durationMs) })
    }

    /** Importa un M3U/M3U8. Devuelve el mensaje para el usuario (cuántas se importaron y cuántas no se encontraron). */
    suspend fun importM3u(uri: Uri): String {
        val app = getApplication<Application>()
        val text = withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openInputStream(uri)?.use { ins ->
                    val bytes = ins.readNBytesCompat(M3u.MAX_BYTES + 1)
                    if (bytes.size > M3u.MAX_BYTES) null else bytes.toString(Charsets.UTF_8)
                }
            }.getOrNull()
        } ?: return app.getString(com.castrolabs.kbmusiquero.R.string.pl_import_error)
        val songs = _songs.value ?: runCatching { library.loadSongs() }.getOrDefault(emptyList()).also { _songs.value = it }
        val index = withContext(Dispatchers.Default) {
            LibraryPathIndex(songs.map { Triple(it.folder, it.fileName, PlEntry(it.uri, it.title, it.artist.ifBlank { null }, it.album.ifBlank { null }, it.durationMs)) })
        }
        val parsed = withContext(Dispatchers.Default) { M3u.parse(text) { path -> index.find(path) } }
        if (parsed.entries.isEmpty()) return app.getString(com.castrolabs.kbmusiquero.R.string.pl_import_none, parsed.unresolved.size)
        val name = parsed.name ?: library.displayName(uri)?.substringBeforeLast('.') ?: "M3U"
        playlists.create(name, parsed.entries)
        return app.getString(com.castrolabs.kbmusiquero.R.string.pl_import_done, parsed.entries.size, parsed.unresolved.size)
    }

    fun exportM3u(p: SavedPlaylist, target: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = withContext(Dispatchers.IO) {
            runCatching { app.contentResolver.openOutputStream(target, "wt")?.use { it.write(M3u.write(p.name, p.entries).toByteArray()) } != null }.getOrDefault(false)
        }
        toast(app.getString(if (ok) com.castrolabs.kbmusiquero.R.string.pl_exported else com.castrolabs.kbmusiquero.R.string.pl_export_error))
    }

    fun openDocuments(uris: List<Uri>, append: Boolean = true) {
        val app = getApplication<Application>()
        val items = uris.map { u ->
            runCatching { app.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            QueueCodec.item(u.toString(), library.displayName(u)?.substringBeforeLast('.'))
        }
        if (items.isEmpty()) return
        if (append && (player.controller?.mediaItemCount ?: 0) > 0) player.addToEnd(items) else player.playNow(items)
    }

    fun openUrl(url: String): Boolean {
        val u = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return false
        if (u.scheme != "https" || u.host.isNullOrBlank()) return false
        player.playNow(listOf(QueueCodec.item(u.toString(), u.host)))
        return true
    }

    fun toggleFavorite(uri: String) = viewModelScope.launch { repo.toggleFavorite(uri) }

    // ---------- EQ ----------
    private var eqSave: Job? = null
    private val _eq = MutableStateFlow(EqState())
    /** Estado del EQ para la UI (inmediato; la persistencia se difiere 250 ms). */
    val eq: StateFlow<EqState> = _eq.asStateFlow()
    private var eqLoaded = false
    private fun radioEqActive() = radio.engine.value.mode == com.castrolabs.kbmusiquero.data.PlayMode.RADIO && settings.value.radio.eqIndependent
    private fun eqFor(m: com.castrolabs.kbmusiquero.data.PlayMode) =
        if (m == com.castrolabs.kbmusiquero.data.PlayMode.RADIO && settings.value.radio.eqIndependent) settings.value.radio.eq else settings.value.eq
    fun setEq(e: EqState) {
        _eq.value = e
        EqSettings.update(e.enabled, e.gains, e.bass, e.treble) // efecto inmediato en el hilo de audio
        eqSave?.cancel()
        val radioEq = radioEqActive()
        eqSave = viewModelScope.launch { delay(250); if (radioEq) repo.setRadioEq(e) else repo.setEq(e) }
    }
    /** Al activar/desactivar el EQ independiente de la radio, aplicar de inmediato el EQ que corresponde. */
    fun setRadioSettings(r: com.castrolabs.kbmusiquero.data.RadioSettings) = viewModelScope.launch {
        repo.setRadio(r)
        val m = radio.engine.value.mode
        val e = if (m == com.castrolabs.kbmusiquero.data.PlayMode.RADIO && r.eqIndependent) settings.value.radio.eq else settings.value.eq
        _eq.value = e; EqSettings.update(e.enabled, e.gains, e.bass, e.treble)
    }
    fun setBand(i: Int, db: Float) {
        val cur = _eq.value
        val g = cur.gains.copyOf(); g[i] = db
        setEq(cur.copy(gains = g, presetId = EqPresets.CUSTOM_ID, customGains = g))
    }
    fun applyPreset(id: String) {
        val cur = _eq.value
        val p = EqPresets.byId(id) ?: return
        val g = if (id == EqPresets.CUSTOM_ID) cur.customGains.copyOf() else p.gains.copyOf()
        setEq(cur.copy(gains = g, presetId = id))
    }

    // ---------- Apariencia ----------
    fun setTheme(id: String) = viewModelScope.launch { repo.setTheme(id) }
    fun setEdition(e: EditionStyle) = viewModelScope.launch { repo.setEdition(e) }
    fun setPhoto(p: PhotoSettings) = viewModelScope.launch { repo.setPhoto(p) }
    fun setViz(v: VizSettings) = viewModelScope.launch { repo.setViz(v) }
    fun setGeneral(s: AppSettings) = viewModelScope.launch { repo.setGeneral(s) }
    fun resetAll() = viewModelScope.launch {
        repo.resetAll(); _eq.value = EqState(); EqSettings.update(true, FloatArray(10), 0f, 0f)
    }

    fun pickPhoto(uri: Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) { PhotoStore.importFrom(getApplication(), uri) }
        if (ok) { original = null; val p = settings.value.photo
            repo.setPhoto(p.copy(hasPhoto = true, overlay = true, version = System.currentTimeMillis(),
                mode = p.mode)) }
    }
    fun removePhoto() = viewModelScope.launch {
        withContext(Dispatchers.IO) { PhotoStore.delete(getApplication()) }
        original = null; repo.setPhoto(settings.value.photo.copy(hasPhoto = false, version = System.currentTimeMillis()))
    }
    // ---------- Logotipo ----------
    fun setLogo(l: LogoSettings) = viewModelScope.launch { repo.setLogo(l) }
    fun pickLogo(uri: Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) { PhotoStore.importFrom(getApplication(), uri, PhotoStore.LOGO) }
        if (ok) repo.setLogo(settings.value.logo.copy(hasImage = true, useMainPhoto = false, showImage = true, version = System.currentTimeMillis()))
    }
    fun removeLogo() = viewModelScope.launch {
        withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), PhotoStore.LOGO) }
        repo.setLogo(settings.value.logo.copy(hasImage = false, version = System.currentTimeMillis()))
    }

    /**
     * Edición privada: si el APK se compiló localmente con -PkbPrivatePhoto / -PkbPrivateLogo, las imágenes vienen
     * como assets "private/" (nunca versionadas en el repositorio público) y se importan una sola vez al primer inicio.
     */
    private suspend fun seedPrivateAssets(s: AppSettings) {
        val app = getApplication<Application>()
        val (photoOk, logoOk) = withContext(Dispatchers.IO) {
            fun asset(n: String) = runCatching { app.assets.open("private/$n").use { it.readBytes() } }.getOrNull()
            val ph = if (!s.photo.hasPhoto) asset("kb_photo.jpg")?.let { PhotoStore.importBytes(app, it) } ?: false else false
            val lg = if (!s.logo.hasImage) asset("kb_logo.jpg")?.let { PhotoStore.importBytes(app, it, PhotoStore.LOGO) } ?: false else false
            ph to lg
        }
        val now = System.currentTimeMillis()
        if (photoOk) repo.setPhoto(s.photo.copy(hasPhoto = true, version = now))
        if (logoOk) repo.setLogo(s.logo.copy(hasImage = true, version = now))
        repo.setPrivateSeeded()
    }

    fun restorePhotoEdits() = setPhoto(settings.value.photo.let {
        PhotoSettings(mode = it.mode, hasPhoto = it.hasPhoto, version = it.version, overlay = it.overlay, overlayAllScreens = it.overlayAllScreens)
    })

    // ---------- Temas personalizados ----------
    fun customThemes(): List<CustomTheme> = CustomTheme.listFromJson(settings.value.customThemesJson)
    fun saveCustomTheme(t: CustomTheme, apply: Boolean = true) = viewModelScope.launch {
        val list = customThemes().filterNot { it.id == t.id } + t
        repo.setCustomThemes(CustomTheme.listToJson(list))
        if (apply) repo.setTheme("custom:" + t.id)
    }
    fun deleteCustomTheme(id: String) = viewModelScope.launch {
        repo.setCustomThemes(CustomTheme.listToJson(customThemes().filterNot { it.id == id }))
        if (settings.value.themeId == "custom:$id") repo.setTheme("yellow_urban")
    }

    fun exportSkin(target: Uri, theme: CustomTheme, includePhoto: Boolean) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val photo = if (includePhoto && PhotoStore.exists(app)) PhotoStore.file(app).readBytes() else null
                app.contentResolver.openOutputStream(target, "wt")?.use { KbSkinFormat.write(it, theme, photo, null, com.castrolabs.kbmusiquero.BuildConfig.VERSION_NAME) }
                true
            }.getOrDefault(false)
        }
        _toast.value = if (ok) "OK" else "ERROR"
    }

    /** Devuelve null si OK, o el mensaje de error. */
    suspend fun importSkin(src: Uri): String? = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        try {
            val pkg = app.contentResolver.openInputStream(src)?.use { KbSkinFormat.read(it) } ?: return@withContext "I/O"
            val id = pkg.theme.id.let { base -> if (customThemes().any { it.id == base }) base.take(40) + "_" + (System.currentTimeMillis() % 100000) else base }
            val t = pkg.theme.copy(id = id)
            if (pkg.photo != null && PhotoStore.importBytes(app, pkg.photo)) {
                repo.setPhoto(settings.value.photo.copy(hasPhoto = true, version = System.currentTimeMillis()))
            }
            val list = customThemes() + t
            repo.setCustomThemes(CustomTheme.listToJson(list)); repo.setTheme("custom:$id")
            null
        } catch (e: KbSkinFormat.InvalidSkinException) { e.message ?: "?" } catch (e: Exception) { e.javaClass.simpleName }
    }

    fun photoThumbnailPng(): ByteArray? = _photo.value?.let { b ->
        val s = Bitmap.createScaledBitmap(b, 128, (128f * b.height / b.width).toInt().coerceAtLeast(1), true)
        ByteArrayOutputStream().also { s.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }
}

/** InputStream.readNBytes existe desde Java 11 / API 33: versión compatible con minSdk 29. */
private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    while (out.size() < max) {
        val n = read(buf, 0, minOf(buf.size, max - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
