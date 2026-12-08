package com.castrolabs.kbmusiquero.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Pruebas deterministas (sin red) de la lógica de radio. */
class RadioLogicTest {
    private val catalogFile = listOf("src/main/assets/radio/default_stations.json", "app/src/main/assets/radio/default_stations.json")
        .map(::File).first { it.exists() }
    private val catalog by lazy { FactoryCatalog.parse(catalogFile.readText()) }

    private fun st(id: String, url: String, band: Band = Band.FM, f: String? = null, name: String = id) =
        Station(id = id, name = name, url = url, band = band, frequency = f)

    // ---------- Catálogo de fábrica ----------
    @Test fun factoryCatalogHas20ValidStationsAndMemories() {
        assertEquals(20, catalog.stations.size)
        assertEquals(20, catalog.stations.map { it.id }.toSet().size)
        assertTrue(catalog.stations.all { UrlSafety.isPlayable(it.url) })
        assertTrue(catalog.stations.all { it.source == StationSource.FACTORY })
        assertEquals((1..20).toSet(), catalog.memories.keys)
        assertEquals(20, catalog.memories.values.toSet().size)
    }

    @Test fun freshInstallPreassignsMemories() {
        val lib = RadioLibrary.mergeCatalog(null, catalog, 5)
        assertEquals(20, lib.stations.size)
        assertEquals(20, lib.memories.filterNotNull().size)
        assertEquals(catalog.memories[1], lib.memories[0])
        assertEquals(catalog.version, lib.catalogVersion)
    }

    @Test fun catalogUpdateDoesNotResurrectNorOverwriteNorDuplicate() {
        var lib = RadioLibrary.mergeCatalog(null, catalog)
        val a = lib.stations[0]; val b = lib.stations[1]; val c = lib.stations[2]
        lib = lib.delete(a.id)                                         // borrada por el usuario
        lib = lib.edit(b.copy(name = "Mi nombre"))                     // personalizada
        lib = lib.assignMemory(1, c.id)                                // memoria del usuario
        val dupUrl = c.url + "?sid=123"                                // misma emisora con parámetro de sesión
        val newer = catalog.copy(version = catalog.version + 1, stations = catalog.stations.map {
            if (it.id == c.id) it.copy(genre = "Nuevo género") else it
        } + st("f_nueva", "https://nueva.example/live") + st("f_dup", dupUrl))
        val out = RadioLibrary.mergeCatalog(lib, newer)
        assertNull(out.byId(a.id))
        assertEquals("Mi nombre", out.byId(b.id)!!.name)
        assertEquals("Nuevo género", out.byId(c.id)!!.genre)          // no personalizada: se actualiza
        assertNotNull(out.byId("f_nueva"))
        assertNull(out.byId("f_dup"))                                   // duplicada por URL
        assertEquals(c.id, out.memories[0])
        assertEquals(out.stations.size, out.stations.map { it.id }.toSet().size)
        // misma versión: no cambia nada
        assertEquals(out, RadioLibrary.mergeCatalog(out, newer))
        // restaurar fábrica sí la devuelve
        assertNotNull(RadioLibrary.restoreFactory(out, newer).byId(a.id))
    }

    @Test fun deletingClearsMemoriesFavoritesRecents() {
        var lib = RadioLibrary.mergeCatalog(null, catalog)
        val id = lib.memories[4]!!
        lib = lib.toggleFavorite(id).played(id)
        lib = lib.delete(id)
        assertFalse(id in lib.memories); assertFalse(lib.isFavorite(id)); assertFalse(id in lib.recents)
        assertTrue(id in lib.deletedFactory)
    }

    // ---------- Memorias y favoritas ----------
    @Test fun memoriesAssignMoveClear() {
        var lib = RadioLibrary(stations = listOf(st("u_a", "https://a.ex/s"), st("u_b", "https://b.ex/s")))
        lib = lib.assignMemory(3, "u_a").assignMemory(7, "u_b")
        assertEquals(3, lib.memoryOf("u_a")); assertEquals(7, lib.memoryOf("u_b"))
        lib = lib.moveMemory(3, 7)
        assertEquals(7, lib.memoryOf("u_a")); assertEquals(3, lib.memoryOf("u_b"))
        lib = lib.clearMemory(7)
        assertNull(lib.memoryOf("u_a"))
        assertEquals(20, lib.memories.size)
    }

    @Test fun favoritesToggleOrderGroups() {
        var lib = RadioLibrary(stations = listOf(st("u_a", "https://a.ex/"), st("u_b", "https://b.ex/"), st("u_c", "https://c.ex/")))
        lib = lib.toggleFavorite("u_a").toggleFavorite("u_b").toggleFavorite("u_c")
        assertEquals(listOf("u_a", "u_b", "u_c"), lib.favorites)
        lib = lib.moveFavorite(2, 0)
        assertEquals(listOf("u_c", "u_a", "u_b"), lib.favorites)
        lib = lib.toggleFavorite("u_a").setGroup("u_b", "Noticias")
        assertEquals(listOf("u_c", "u_b"), lib.favorites)
        assertEquals("Noticias", lib.groups["u_b"])
        assertNull(lib.setGroup("u_b", null).groups["u_b"])
    }

    @Test fun recentsAreCappedAndMostRecentFirst() {
        val many = (0 until 40).map { st("u_s$it", "https://s$it.ex/") }
        var lib = RadioLibrary(stations = many)
        many.forEach { lib = lib.played(it.id) }
        lib = lib.played("u_s3")
        assertEquals(RadioLibrary.MAX_RECENTS, lib.recents.size)
        assertEquals("u_s3", lib.recents.first())
        assertEquals(lib.recents.size, lib.recents.toSet().size)
    }

    // ---------- Dial: solo emisoras reales ----------
    @Test fun dialStepsOnlyThroughRealStationsAndWraps() {
        val lib = RadioLibrary(stations = listOf(st("u_c", "https://c.ex/", f = "102.3"), st("u_a", "https://a.ex/", f = "88.1"),
            st("u_b", "https://b.ex/", f = "95.5"), st("u_am", "https://am.ex/", Band.AM, "790")))
        assertEquals(listOf("u_a", "u_b", "u_c"), lib.bandStations(Band.FM).map { it.id })
        assertEquals("u_c", lib.step("u_b", Band.FM, 1)!!.id)
        assertEquals("u_a", lib.step("u_c", Band.FM, 1)!!.id)
        assertEquals("u_c", lib.step("u_a", Band.FM, -1)!!.id)
        assertEquals("u_a", lib.step(null, Band.FM, 1)!!.id)
        assertEquals("u_am", lib.step("u_am", Band.AM, 1)!!.id)
        assertNull(lib.step(null, Band.ONLINE, 1))
    }

    @Test fun frequencyLookupFindsSharedFrequency() {
        val lib = RadioLibrary(stations = listOf(st("u_a", "https://a.ex/", f = "99.9"), st("u_b", "https://b.ex/", f = "99,9"),
            st("u_c", "https://c.ex/", f = "100.1")))
        assertEquals(setOf("u_a", "u_b"), lib.byFrequency(Band.FM, "99,9").map { it.id }.toSet())
        assertTrue(lib.byFrequency(Band.FM, "91.1").isEmpty())
        assertTrue(lib.byFrequency(Band.FM, "abc").isEmpty())
    }

    // ---------- Persistencia ----------
    @Test fun libraryJsonRoundTripAndCorruptInput() {
        var lib = RadioLibrary.mergeCatalog(null, catalog).toggleFavorite("f_mitre").setGroup("f_mitre", "AM").played("f_mitre")
        lib = lib.copy(lastStationId = "f_mitre").delete(lib.stations.last().id)
        val back = RadioLibrary.fromJson(lib.toJson())
        assertEquals(lib, back)
        assertNull(RadioLibrary.fromJson("{no es json"))
        // ids inválidos y referencias colgantes se descartan
        val bad = """{"stations":[{"id":"../../etc","name":"x","url":"https://a.ex/"},{"id":"u_ok","name":"ok","url":"https://b.ex/"}],
            "memories":["u_ok","u_fantasma"],"favorites":["u_fantasma","u_ok"]}"""
        val r = RadioLibrary.fromJson(bad)!!
        assertEquals(listOf("u_ok"), r.stations.map { it.id })
        assertEquals("u_ok", r.memories[0]); assertNull(r.memories[1])
        assertEquals(listOf("u_ok"), r.favorites)
    }

    @Test fun duplicateDetectionIgnoresSessionParamsAndCase() {
        val lib = RadioLibrary(stations = listOf(st("u_a", "https://Stream.Example.com/live?sid=1&x=2")))
        assertNotNull(lib.findDuplicate(st("u_z", "https://stream.example.com:443/live?x=2&nimblesessionid=99")))
        assertNull(lib.findDuplicate(st("u_z", "https://stream.example.com/otra")))
    }

    // ---------- Seguridad de URL ----------
    @Test fun urlSafetyVerdicts() {
        assertEquals(UrlSafety.Verdict.OK, UrlSafety.check("https://radio.example/stream.mp3"))
        assertEquals(UrlSafety.Verdict.CLEARTEXT_HTTP, UrlSafety.check("http://radio.example/stream"))
        assertEquals(UrlSafety.Verdict.FORBIDDEN_SCHEME, UrlSafety.check("file:///sdcard/x.mp3"))
        assertEquals(UrlSafety.Verdict.FORBIDDEN_SCHEME, UrlSafety.check("javascript:alert(1)"))
        assertEquals(UrlSafety.Verdict.FORBIDDEN_SCHEME, UrlSafety.check("content://media/x"))
        assertEquals(UrlSafety.Verdict.FORBIDDEN_SCHEME, UrlSafety.check("rtsp://x.example/a"))
        assertEquals(UrlSafety.Verdict.CREDENTIALS, UrlSafety.check("https://user:pw@radio.example/s"))
        assertEquals(UrlSafety.Verdict.EMPTY, UrlSafety.check("  "))
        assertEquals(UrlSafety.Verdict.MALFORMED, UrlSafety.check("https://a b.example/"))
        assertEquals(UrlSafety.Verdict.TOO_LONG, UrlSafety.check("https://a.example/" + "x".repeat(3000)))
        // loopback en claro solo con el permiso de pruebas
        assertEquals(UrlSafety.Verdict.CLEARTEXT_HTTP, UrlSafety.check("http://127.0.0.1:8080/s"))
        assertEquals(UrlSafety.Verdict.OK, UrlSafety.check("http://127.0.0.1:8080/s", allowCleartextLoopback = true))
        assertEquals(UrlSafety.Verdict.CLEARTEXT_HTTP, UrlSafety.check("http://evil.example/s", allowCleartextLoopback = true))
    }

    @Test fun redactionHidesSecrets() {
        val r = UrlSafety.redact("https://u:p@cdn.example/live.m3u8?token=abc123&format=aac&api_key=zz&sig=QQ")
        assertFalse(r.contains("abc123")); assertFalse(r.contains("zz")); assertFalse(r.contains("QQ")); assertFalse(r.contains("u:p"))
        assertTrue(r.contains("format=aac"))
        assertTrue(r.contains("cdn.example"))
        val t = UrlSafety.redactText("Error en https://cdn.example/a?auth=SECRETO y más")
        assertFalse(t.contains("SECRETO"))
    }

    // ---------- Detección de contenido ----------
    @Test fun snifferDistinguishesHlsFromStationLists() {
        val hls = "#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:6\n#EXTINF:6,\nseg1.aac\n"
        val master = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=64000\nchunklist.m3u8\n"
        val list = "#EXTM3U\n#EXTINF:-1,Radio Uno\nhttps://uno.example/live\n#EXTINF:-1,Radio Dos\nhttps://dos.example/live\n"
        val bare = "https://uno.example/live\nhttps://dos.example/live\n"
        val pls = "[playlist]\nNumberOfEntries=1\nFile1=https://uno.example/live\nTitle1=Uno\n"
        assertEquals(StreamKind.HLS, StreamSniffer.sniff("application/vnd.apple.mpegurl", hls.toByteArray()))
        assertEquals(StreamKind.HLS, StreamSniffer.sniff("audio/x-mpegurl", master.toByteArray()))
        assertEquals(StreamKind.M3U_LIST, StreamSniffer.sniff("audio/x-mpegurl", list.toByteArray()))
        assertEquals(StreamKind.M3U_LIST, StreamSniffer.sniff("text/plain", bare.toByteArray()))
        assertEquals(StreamKind.PLS_LIST, StreamSniffer.sniff("audio/x-scpls", pls.toByteArray()))
        assertEquals(StreamKind.HTML, StreamSniffer.sniff("text/html", "<!DOCTYPE html><html>".toByteArray()))
        assertEquals(listOf("https://uno.example/live", "https://dos.example/live"), StreamSniffer.parseList(StreamKind.M3U_LIST, list))
        assertEquals(listOf("https://uno.example/live"), StreamSniffer.parseList(StreamKind.PLS_LIST, pls))
    }

    @Test fun snifferRecognizesAudioSignatures() {
        fun bytes(vararg b: Int) = ByteArray(16) { i -> (b.getOrElse(i) { 0 }).toByte() }
        assertEquals(StreamKind.AUDIO, StreamSniffer.sniff(null, bytes('I'.code, 'D'.code, '3'.code, 4)))
        assertEquals(StreamKind.AUDIO, StreamSniffer.sniff(null, bytes(0xFF, 0xFB, 0x90, 0x64)))   // MP3
        assertEquals(StreamKind.AUDIO, StreamSniffer.sniff(null, bytes(0xFF, 0xF1, 0x50, 0x80)))   // ADTS AAC
        assertEquals(StreamKind.AUDIO, StreamSniffer.sniff(null, bytes('O'.code, 'g'.code, 'g'.code, 'S'.code)))
        assertEquals(StreamKind.AUDIO, StreamSniffer.sniff("audio/mpeg", bytes(1, 2, 3, 4)))
        val ts = ByteArray(400).also { it[0] = 0x47; it[188] = 0x47 }
        assertEquals(StreamKind.AUDIO, StreamSniffer.sniff(null, ts))
        assertEquals(StreamKind.UNKNOWN, StreamSniffer.sniff(null, bytes(1, 2, 3, 4)))
    }

    // ---------- Metadatos ICY ----------
    @Test fun icySplitAndParse() {
        assertEquals("Soda Stereo" to "De música ligera", IcyParser.split("Soda Stereo - De música ligera"))
        assertEquals(null to "Noticias de las 12", IcyParser.split("Noticias de las 12"))
        assertEquals(null to null, IcyParser.split("  "))
        assertEquals(null to null, IcyParser.split("-"))
        assertEquals(null to null, IcyParser.split(null))
        assertEquals("A - B", IcyParser.streamTitle("StreamTitle='A - B';StreamUrl='';"))
        assertNull(IcyParser.streamTitle("StreamTitle='';"))
        assertFalse(LiveMeta().hasSong)
        assertTrue(LiveMeta(title = "x").hasSong)
    }

    // ---------- Reintentos ----------
    @Test fun backoffIsExponentialCappedAndLimited() {
        val b = Backoff(maxAttempts = 7, baseMs = 1000, maxDelayMs = 30_000)
        val delays = ArrayList<Long>()
        while (b.canRetry()) delays += b.next()
        assertEquals(listOf(1000L, 2000, 4000, 8000, 16000, 30000, 30000), delays)
        assertFalse(b.canRetry())
        b.reset(); assertTrue(b.canRetry()); assertEquals(0, b.attempt)
    }

    // ---------- Consumo de datos ----------
    @Test fun dataUsageEstimate() {
        assertEquals(57.6, DataUsage.mbPerHour(128), 0.001)
        assertEquals(28.8, DataUsage.mbPerHour(64), 0.001)
        assertEquals("512 B", DataUsage.formatBytes(512))
        assertTrue(DataUsage.formatBytes(3L * 1024 * 1024).startsWith("3"))
    }

    // ---------- Radio Browser (fixture local, sin red) ----------
    @Test fun radioBrowserFixtureParsing() {
        val json = javaClass.classLoader!!.getResource("radio/rb_search.json")!!.readText()
        val list = RbParser.stations(json)
        assertEquals(3, list.size)                                   // las entradas sin uuid/nombre se descartan
        val a = list[0]
        assertEquals("https://stream.example.invalid/live.mp3", a.playableUrl)
        assertEquals(Band.FM to "99.9", a.guessFrequency())
        val s = a.toStation(10)!!
        assertEquals("rb_11111111-aaaa-bbbb-cccc-000000000001", s.id)
        assertEquals(a.uuid, s.rbUuid); assertEquals(StationSource.RADIO_BROWSER, s.source); assertFalse(s.verified)
        assertNull(s.logoUrl)
        assertNull(list[1].playableUrl); assertNull(list[1].toStation(0))      // solo http: no se ofrece
        assertEquals(Band.AM to "1110", list[2].guessFrequency())
        assertTrue(list[2].hls)
        assertEquals(listOf("de1.api.radio-browser.info"),
            RbParser.servers("""[{"name":"de1.api.radio-browser.info"},{"name":"evil.example.com"},{"name":"de1.api.radio-browser.info"}]"""))
        assertEquals(RbCategory("rock", 12), RbParser.categories("""[{"name":"rock","stationcount":12},{"name":""}]""")[0])
    }

    @Test fun radioBrowserQueryParams() {
        val p = RbQuery(name = "rock & pop", bitrateMin = 128).params(30, 30)
        assertTrue(p.contains("name=rock+%26+pop") || p.contains("name=rock%20%26%20pop"))
        assertTrue(p.contains("country=Argentina"))
        assertTrue(p.contains("offset=30")); assertTrue(p.contains("limit=30"))
        assertTrue(p.contains("bitrateMin=128"))
        assertTrue(p.contains("hidebroken=true"))
    }

    // ---------- Importar / exportar ----------
    @Test fun importM3uPlsWithPreviewDedupAndRejection() {
        val cur = RadioLibrary(stations = listOf(st("u_a", "https://uno.example/live")))
        val m3u = "#EXTM3U\n#EXTINF:-1,Uno\nhttps://uno.example/live\n#EXTINF:-1,Dos\nhttps://dos.example/live\n" +
            "#EXTINF:-1,Insegura\nhttp://tres.example/live\n#EXTINF:-1,Archivo\nfile:///etc/passwd\n"
        val p = RadioIo.preview(m3u, cur, 0)!!
        assertEquals("M3U", p.kind); assertEquals(listOf("Dos"), p.toAdd.map { it.name })
        assertEquals(1, p.duplicates)
        assertTrue(p.rejected >= 1)
        val pls = RadioIo.preview("[playlist]\nFile1=https://cuatro.example/s\nTitle1=Cuatro\nNumberOfEntries=1\n", cur, 0)!!
        assertEquals("PLS", pls.kind); assertEquals("Cuatro", pls.toAdd.single().name)
        assertNull(RadioIo.preview("#EXTM3U\n#EXT-X-TARGETDURATION:6\nseg.aac\n", cur, 0))   // HLS no es una lista
        assertNull(RadioIo.preview("cualquier cosa", cur, 0))
        assertEquals(RadioIo.stableId("https://dos.example/live"), RadioIo.stableId("https://DOS.example/live?sid=7"))
    }

    @Test fun backupExportImportRoundTrip() {
        val lib = RadioLibrary.mergeCatalog(null, catalog).toggleFavorite("f_mitre")
            .upsert(st("u_mia", "https://mia.example/s", Band.ONLINE, name = "Mía"))
        val json = RadioIo.backupJson(lib, "0.3.0")
        val p = RadioIo.preview(json, RadioLibrary(), 0)!!
        assertEquals("JSON", p.kind)
        assertEquals(lib.stations.size, p.toAdd.size)
        assertEquals(listOf("f_mitre"), p.backup!!.favorites)
        val again = RadioIo.preview(json, lib, 0)!!
        assertEquals(0, again.toAdd.size); assertEquals(lib.stations.size, again.duplicates)
        val m3u = RadioIo.m3u(lib.stations)
        assertTrue(m3u.startsWith("#EXTM3U"))
        assertEquals(lib.stations.size, RadioIo.parseM3u(m3u).size)
    }
}
