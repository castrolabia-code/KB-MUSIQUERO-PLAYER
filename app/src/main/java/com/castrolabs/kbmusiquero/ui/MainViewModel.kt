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
import com.castrolabs.kbmusiquero.data.PhotoSettings
import com.castrolabs.kbmusiquero.data.VizSettings
import com.castrolabs.kbmusiquero.library.LibraryRepository
import com.castrolabs.kbmusiquero.library.Song
import com.castrolabs.kbmusiquero.photo.PhotoFilters
import com.castrolabs.kbmusiquero.photo.PhotoStore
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as KbApp).settings
    val player = PlayerConnection(app)
    val library = LibraryRepository(app)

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

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()
    fun toast(msg: String) { _toast.value = msg }
    fun toastShown() { _toast.value = null }

    init {
        player.connect()
        viewModelScope.launch {
            settings.collect { s ->
                if (!s.loaded) return@collect
                if (!eqLoaded) { eqLoaded = true; _eq.value = s.eq; EqSettings.update(s.eq.enabled, s.eq.gains, s.eq.bass, s.eq.treble) }
                val key = s.photo.version to s.photo.filter
                if (s.photo.hasPhoto && key != photoKey) { photoKey = key; refreshPhoto(s.photo) }
                if (!s.photo.hasPhoto) { _photo.value = null; photoKey = null; original = null }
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
    fun setEq(e: EqState) {
        _eq.value = e
        EqSettings.update(e.enabled, e.gains, e.bass, e.treble) // efecto inmediato en el hilo de audio
        eqSave?.cancel()
        eqSave = viewModelScope.launch { delay(250); repo.setEq(e) }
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
            repo.setPhoto(p.copy(hasPhoto = true, version = System.currentTimeMillis(), mode = if (p.mode == com.castrolabs.kbmusiquero.data.PhotoMode.OFF) com.castrolabs.kbmusiquero.data.PhotoMode.FRAME else p.mode)) }
    }
    fun removePhoto() = viewModelScope.launch {
        withContext(Dispatchers.IO) { PhotoStore.delete(getApplication()) }
        original = null; repo.setPhoto(settings.value.photo.copy(hasPhoto = false, version = System.currentTimeMillis()))
    }
    fun restorePhotoEdits() = setPhoto(settings.value.photo.let { PhotoSettings(mode = it.mode, hasPhoto = it.hasPhoto, version = it.version) })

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
