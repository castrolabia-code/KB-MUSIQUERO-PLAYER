package com.castrolabs.kbmusiquero.ui

import android.app.Application
import android.net.Uri
import com.castrolabs.kbmusiquero.BuildConfig
import com.castrolabs.kbmusiquero.R
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.data.RadioSettings
import com.castrolabs.kbmusiquero.data.SettingsRepository
import com.castrolabs.kbmusiquero.playback.EngineBus
import com.castrolabs.kbmusiquero.playback.EngineState
import com.castrolabs.kbmusiquero.playback.PlayerConnection
import com.castrolabs.kbmusiquero.radio.Band
import com.castrolabs.kbmusiquero.radio.DataUsage
import com.castrolabs.kbmusiquero.radio.RadioBrowserClient
import com.castrolabs.kbmusiquero.radio.RadioIo
import com.castrolabs.kbmusiquero.radio.RadioLibrary
import com.castrolabs.kbmusiquero.radio.RadioRepository
import com.castrolabs.kbmusiquero.radio.RbCategory
import com.castrolabs.kbmusiquero.radio.RbQuery
import com.castrolabs.kbmusiquero.radio.RbStation
import com.castrolabs.kbmusiquero.radio.Station
import com.castrolabs.kbmusiquero.radio.StationSource
import com.castrolabs.kbmusiquero.radio.UrlSafety
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado del buscador de Radio Browser. */
data class SearchUi(
    val query: RbQuery = RbQuery(),
    val results: List<RbStation> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val endReached: Boolean = false,
    val searched: Boolean = false,
    val tags: List<RbCategory> = emptyList(),
    val countries: List<RbCategory> = emptyList(),
    val states: List<RbCategory> = emptyList(),
    val languages: List<RbCategory> = emptyList(),
    val codecs: List<RbCategory> = emptyList(),
)

/** Lógica de la UI de radio. No reproduce nada por sí misma: envía comandos al servicio (dueño único del reproductor). */
class RadioController(
    private val app: Application,
    private val scope: CoroutineScope,
    private val player: PlayerConnection,
    private val settings: SettingsRepository,
    private val toast: (String) -> Unit,
) {
    val repo = RadioRepository.get(app)
    val library: StateFlow<RadioLibrary?> = repo.library
    val engine: StateFlow<EngineState> = EngineBus.state
    private val rb = RadioBrowserClient("KBMusiqueroPlayer/${BuildConfig.VERSION_NAME} (Android; +https://github.com/castrolabia-code/KB-MUSIQUERO-PLAYER)")

    init { scope.launch { repo.load() } }

    // ---------------- Modo ----------------
    fun toggleMode() = player.setMode(if (engine.value.mode == PlayMode.RADIO) PlayMode.MUSIC else PlayMode.RADIO)
    fun setMode(m: PlayMode) = player.setMode(m)

    // ---------------- Transporte ----------------
    fun play(id: String) = player.playStation(id)
    fun playCurrent() { engine.value.station?.let { if (it.id in (library.value?.stations?.map { s -> s.id } ?: emptyList())) player.playStation(it.id) else player.previewStation(it.toJson().toString()) } }
    fun stop() = player.stopRadio()
    fun retry() = player.retryRadio()
    fun step(delta: Int, band: Band) = player.stepStation(delta, band.name)
    fun preview(st: Station) = player.previewStation(st.toJson().toString())
    fun sleep(min: Int) = player.sleep(min)

    // ---------------- Biblioteca ----------------
    private fun edit(f: (RadioLibrary) -> RadioLibrary) = scope.launch { repo.update(f) }
    fun toggleFavorite(id: String) = edit { it.toggleFavorite(id) }
    fun moveFavorite(from: Int, to: Int) = edit { it.moveFavorite(from, to) }
    fun setGroup(id: String, g: String?) = edit { it.setGroup(id, g) }
    fun assignMemory(slot: Int, id: String) = edit { it.assignMemory(slot, id) }.also { toast(app.getString(R.string.r_memory_saved, slot)) }
    fun clearMemory(slot: Int) = edit { it.clearMemory(slot) }
    fun moveMemory(from: Int, to: Int) = edit { it.moveMemory(from, to) }
    fun delete(id: String) = edit { it.delete(id) }
    fun restoreFactory() = scope.launch {
        repo.update { RadioLibrary.restoreFactory(it, repo.factoryCatalog(), System.currentTimeMillis()) }
        toast(app.getString(R.string.r_factory_restored))
    }

    /** Guarda una emisora nueva o editada. Devuelve el mensaje de error, o null si se guardó. */
    fun save(st: Station, isNew: Boolean): String? {
        val v = UrlSafety.check(st.url)
        if (st.name.isBlank()) return app.getString(R.string.r_err_name)
        if (v != UrlSafety.Verdict.OK) return urlError(v)
        st.altUrl?.let { a -> val va = UrlSafety.check(a); if (va != UrlSafety.Verdict.OK) return app.getString(R.string.r_alt_url) + ": " + urlError(va) }
        val lib = library.value
        if (isNew && lib?.findDuplicate(st) != null) return app.getString(R.string.r_err_duplicate, lib.findDuplicate(st)?.name ?: "")
        edit { if (isNew) it.upsert(st) else it.edit(st) }
        toast(app.getString(R.string.r_saved))
        return null
    }

    fun urlError(v: UrlSafety.Verdict): String = app.getString(when (v) {
        UrlSafety.Verdict.CLEARTEXT_HTTP -> R.string.r_err_http
        UrlSafety.Verdict.FORBIDDEN_SCHEME -> R.string.r_err_scheme
        UrlSafety.Verdict.CREDENTIALS -> R.string.r_err_credentials
        UrlSafety.Verdict.EMPTY -> R.string.r_err_url_empty
        else -> R.string.r_err_url
    })

    fun addFromBrowser(r: RbStation) {
        val st = r.toStation(System.currentTimeMillis()) ?: run { toast(app.getString(R.string.r_err_http)); return }
        val dup = library.value?.findDuplicate(st)
        if (dup != null) { toast(app.getString(R.string.r_err_duplicate, dup.name)); return }
        edit { it.upsert(st) }
        toast(app.getString(R.string.r_added, st.name))
    }

    // ---------------- Radio Browser ----------------
    private val _search = MutableStateFlow(SearchUi())
    val search: StateFlow<SearchUi> = _search.asStateFlow()
    private var searchJob: Job? = null
    private var catsLoaded = false

    fun loadCategories() {
        if (catsLoaded) return
        catsLoaded = true
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { listOf(rb.tags(), rb.countries(), rb.languages(), rb.codecs(), rb.states("Argentina")) }
            }
            r.onSuccess { l -> _search.update { it.copy(tags = l[0], countries = l[1], languages = l[2], codecs = l[3], states = l[4]) } }
                .onFailure { catsLoaded = false }
        }
    }

    fun loadStates(country: String) = scope.launch {
        val st = withContext(Dispatchers.IO) { runCatching { if (country.isBlank()) emptyList() else rb.states(country) }.getOrDefault(emptyList()) }
        _search.update { it.copy(states = st) }
    }

    /** Búsqueda con espera de 450 ms (debounce): cada tecla cancela la búsqueda anterior. */
    fun query(q: RbQuery, immediate: Boolean = false) {
        _search.update { it.copy(query = q) }
        searchJob?.cancel()
        searchJob = scope.launch {
            if (!immediate) delay(450)
            _search.update { it.copy(loading = true, error = null) }
            val r = withContext(Dispatchers.IO) { runCatching { rb.search(q, 0, PAGE) } }
            _search.update { s ->
                r.fold({ list -> s.copy(results = list, loading = false, endReached = list.size < PAGE, searched = true) },
                    { e -> s.copy(loading = false, error = e.javaClass.simpleName, searched = true) })
            }
        }
    }

    fun loadMore() {
        val s = _search.value
        if (s.loading || s.endReached) return
        searchJob?.cancel()
        searchJob = scope.launch {
            _search.update { it.copy(loading = true) }
            val r = withContext(Dispatchers.IO) { runCatching { rb.search(s.query, s.results.size, PAGE) } }
            _search.update { cur ->
                r.fold({ list -> cur.copy(results = (cur.results + list).distinctBy { it.uuid }, loading = false, endReached = list.size < PAGE) },
                    { e -> cur.copy(loading = false, error = e.javaClass.simpleName) })
            }
        }
    }

    /** REPARAR EMISORA: candidatos de Radio Browser (por UUID y por nombre). Nada se reemplaza sin confirmación. */
    suspend fun repairCandidates(st: Station): List<RbStation> = withContext(Dispatchers.IO) {
        val out = ArrayList<RbStation>()
        st.rbUuid?.let { u -> runCatching { rb.byUuid(u) }.getOrNull()?.let(out::add) }
        runCatching { rb.search(RbQuery(name = st.name, country = "", countryCode = st.countryCode ?: ""), 0, 15) }.getOrNull()?.let(out::addAll)
        out.filter { it.playableUrl != null && UrlSafety.dedupKey(it.playableUrl!!) != UrlSafety.dedupKey(st.url) }.distinctBy { it.uuid }
    }

    /** Reemplazo confirmado: la URL anterior pasa a "URL alternativa" (no se pierde). */
    fun applyRepair(st: Station, c: RbStation) {
        val url = c.playableUrl ?: return
        edit { it.edit(st.copy(url = url, altUrl = st.url, rbUuid = st.rbUuid ?: c.uuid, verified = false)) }
        toast(app.getString(R.string.r_repaired))
    }

    // ---------------- Importar / exportar (SAF) ----------------
    suspend fun importPreview(uri: Uri): RadioIo.Preview? = withContext(Dispatchers.IO) {
        val text = runCatching {
            app.contentResolver.openInputStream(uri)?.use { ins ->
                val b = ins.readBytes(); if (b.size > RadioIo.MAX_IMPORT_BYTES) null else b.toString(Charsets.UTF_8)
            }
        }.getOrNull() ?: return@withContext null
        RadioIo.preview(text, repo.load(), System.currentTimeMillis())
    }

    fun applyImport(p: RadioIo.Preview, restoreAll: Boolean) = scope.launch {
        repo.update { cur ->
            if (restoreAll && p.backup != null) {
                // Restaurar: biblioteca de la copia; se conservan las emisoras actuales que no estén en la copia.
                val extra = cur.stations.filter { s -> p.backup.findDuplicate(s) == null }
                p.backup.copy(stations = p.backup.stations + extra, catalogVersion = maxOf(cur.catalogVersion, p.backup.catalogVersion))
            } else p.toAdd.fold(cur) { acc, s -> acc.upsert(s) }
        }
        toast(app.getString(R.string.r_import_done, if (restoreAll && p.backup != null) p.backup.stations.size else p.toAdd.size))
    }

    fun export(uri: Uri, m3u: Boolean) = scope.launch {
        val lib = repo.load()
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write((if (m3u) RadioIo.m3u(lib.stations) else RadioIo.backupJson(lib, BuildConfig.VERSION_NAME)).toByteArray())
                } != null
            }.getOrDefault(false)
        }
        toast(app.getString(if (ok) R.string.r_exported else R.string.pl_export_error))
    }

    // ---------------- Ajustes ----------------
    fun setRadio(r: RadioSettings) = scope.launch { settings.setRadio(r) }

    // ---------------- Diagnóstico ----------------
    fun diagnostics(bitrateKbps: Int?, codec: String?, sampleRate: Int?): String {
        val e = engine.value
        val st = e.station
        val sb = StringBuilder()
        sb.appendLine("KB MUSIQUERO PLAYER ${BuildConfig.VERSION_NAME} — diagnóstico de radio")
        sb.appendLine("Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
        sb.appendLine("Modo: ${e.mode}  Estado: ${e.status}  Error: ${e.error}${e.errorDetail?.let { " ($it)" } ?: ""}")
        sb.appendLine("Emisora: ${st?.name ?: "—"} [${st?.id ?: "—"}] ${st?.bandLabel() ?: ""}  Origen: ${st?.source ?: "—"}  Verificada: ${st?.verified ?: "—"}")
        sb.appendLine("URL: ${UrlSafety.redact(st?.url)}")
        if (st?.altUrl != null) sb.appendLine("URL alternativa: ${UrlSafety.redact(st.altUrl)}")
        sb.appendLine("URL final: ${e.resolvedUrl ?: "—"}  Tipo: ${e.resolvedKind ?: "—"}  Content-Type: ${e.contentType ?: "—"}")
        e.redirects.forEach { sb.appendLine("  $it") }
        sb.appendLine("Códec: ${codec ?: "—"}  Bitrate: ${bitrateKbps?.let { "$it kbps" } ?: e.meta.icyBitrate?.let { "$it kbps (ICY)" } ?: "—"}  Frecuencia: ${sampleRate?.let { "$it Hz" } ?: "—"}")
        sb.appendLine("ICY nombre: ${e.meta.icyName ?: "—"}  género: ${e.meta.icyGenre ?: "—"}  título: ${e.meta.raw ?: "—"}")
        sb.appendLine("Conexión inicial: ${e.connectMs?.let { "$it ms" } ?: "—"}  Reintentos: ${e.attempt}/${e.maxAttempts}")
        sb.appendLine("Red: ${e.network}${if (e.metered) " (medida)" else ""}  Datos de la sesión: ${DataUsage.formatBytes(e.sessionBytes)}")
        sb.appendLine("Radio Browser: ${e.rbServer ?: "sin uso en esta sesión"}")
        return UrlSafety.redactText(sb.toString())
    }

    companion object { const val PAGE = 30 }
}

/** Nueva emisora del usuario con id estable derivado de la URL. */
fun newUserStation(name: String, url: String) = Station(id = "u_" + RadioIo.stableId(url), name = name, url = url,
    shortName = name.take(Station.MAX_SHORT), source = StationSource.USER, createdAt = System.currentTimeMillis())
