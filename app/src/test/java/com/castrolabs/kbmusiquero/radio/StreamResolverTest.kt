package com.castrolabs.kbmusiquero.radio

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Servidor HTTP de pruebas controlado (solo 127.0.0.1): redirecciones, tipos de contenido, listas M3U/PLS,
 * HLS, páginas web, errores HTTP, tiempo de espera y cancelación. No depende de Internet.
 * El permiso de texto claro existe SOLO para loopback y SOLO en pruebas (allowCleartextLoopback).
 */
class StreamResolverTest {
    /** Servidor HTTP/1.0 mínimo sobre ServerSocket (el classpath de Android no trae com.sun.net.httpserver). */
    private class Route(val code: Int, val type: String?, val body: ByteArray, val headers: Map<String, String> = emptyMap(), val slow: Boolean = false)

    private lateinit var server: ServerSocket
    private lateinit var base: String
    private val routes = HashMap<String, Route>()
    private val release = CountDownLatch(1)
    @Volatile private var lastUa: String? = null

    private val mp3Frame = ByteArray(2048) { i -> when (i % 417) { 0 -> 0xFF.toByte(); 1 -> 0xFB.toByte(); 2 -> 0x90.toByte(); else -> 0 } }

    private fun serve(sock: Socket) = thread(isDaemon = true) {
        sock.use { s ->
            val ins = s.getInputStream().bufferedReader(Charsets.ISO_8859_1)
            val path = ins.readLine()?.split(' ')?.getOrNull(1) ?: return@thread
            while (true) { val l = ins.readLine() ?: break; if (l.isEmpty()) break
                if (l.startsWith("User-Agent:", true)) lastUa = l.substringAfter(':').trim() }
            val r = routes[path] ?: Route(404, "text/plain", "no".toByteArray())
            if (r.slow) { release.await(10, TimeUnit.SECONDS); return@thread }
            val out = s.getOutputStream()
            val h = StringBuilder("HTTP/1.0 ${r.code} X\r\n")
            r.type?.let { h.append("Content-Type: $it\r\n") }
            r.headers.forEach { (k, v) -> h.append("$k: $v\r\n") }
            h.append("Content-Length: ${r.body.size}\r\nConnection: close\r\n\r\n")
            runCatching { out.write(h.toString().toByteArray(Charsets.ISO_8859_1)); out.write(r.body); out.flush() }
        }
    }

    @Before fun start() {
        server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        base = "http://127.0.0.1:${server.localPort}"
        thread(isDaemon = true) { while (!server.isClosed) runCatching { serve(server.accept()) } }
        fun route(path: String, code: Int, type: String?, body: ByteArray, headers: Map<String, String> = emptyMap()) {
            routes[path] = Route(code, type, body, headers)
        }
        route("/live.mp3", 200, "audio/mpeg", mp3Frame, mapOf("icy-name" to "Radio Prueba", "icy-genre" to "Rock", "icy-br" to "128"))
        route("/noct", 200, null, mp3Frame)
        route("/r1", 302, null, ByteArray(0), mapOf("Location" to "/r2"))
        route("/r2", 301, null, ByteArray(0), mapOf("Location" to "$base/live.mp3"))
        route("/loop", 302, null, ByteArray(0), mapOf("Location" to "/loop"))
        route("/list.m3u", 200, "audio/x-mpegurl", "#EXTM3U\n#EXTINF:-1,Caída\n$base/missing\n#EXTINF:-1,Buena\n$base/live.mp3\n".toByteArray())
        route("/list.pls", 200, "audio/x-scpls", "[playlist]\nFile1=$base/live.mp3\nTitle1=Uno\nNumberOfEntries=1\n".toByteArray())
        route("/hls.m3u8", 200, "application/vnd.apple.mpegurl", "#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:6\n#EXTINF:6,\nseg1.aac\n".toByteArray())
        route("/page", 200, "text/html; charset=utf-8", "<!DOCTYPE html><html><body>Escuchá en vivo</body></html>".toByteArray())
        route("/empty.m3u", 200, "audio/x-mpegurl", "#EXTM3U\n# nada\n".toByteArray())
        routes["/slow"] = Route(200, null, ByteArray(0), slow = true)
    }

    @After fun stop() { release.countDown(); server.close() }

    private fun resolver(readMs: Int = 3000) = StreamResolver("KBMusiqueroPlayer/test", 3000, readMs, allowCleartextLoopback = true)

    @Test fun directAudioWithIcyHeadersAndUserAgent() {
        val r = resolver().resolve("$base/live.mp3") as Resolution.Ok
        assertEquals(StreamKind.AUDIO, r.kind)
        assertEquals("Radio Prueba", r.icyName); assertEquals("Rock", r.icyGenre); assertEquals(128, r.icyBitrate)
        assertEquals("KBMusiqueroPlayer/test", lastUa)
        assertTrue(r.redirects.isEmpty())
    }

    @Test fun audioDetectedBySignatureWithoutContentType() {
        assertEquals(StreamKind.AUDIO, (resolver().resolve("$base/noct") as Resolution.Ok).kind)
    }

    @Test fun followsRedirectChain() {
        val r = resolver().resolve("$base/r1") as Resolution.Ok
        assertEquals("$base/live.mp3", r.url)
        assertEquals(2, r.redirects.size)
    }

    @Test fun redirectLoopIsLimited() {
        assertEquals(Resolution.Reason.TOO_MANY_REDIRECTS, (resolver().resolve("$base/loop") as Resolution.Fail).reason)
    }

    @Test fun m3uStationListIsUnpackedSkippingDeadEntries() {
        val r = resolver().resolve("$base/list.m3u") as Resolution.Ok
        assertEquals("$base/live.mp3", r.url)
        assertEquals(StreamKind.AUDIO, r.kind)
    }

    @Test fun plsListIsUnpacked() {
        assertEquals("$base/live.mp3", (resolver().resolve("$base/list.pls") as Resolution.Ok).url)
    }

    @Test fun hlsManifestIsNotTreatedAsStationList() {
        val r = resolver().resolve("$base/hls.m3u8") as Resolution.Ok
        assertEquals(StreamKind.HLS, r.kind); assertEquals("$base/hls.m3u8", r.url)
    }

    @Test fun htmlPageHttpErrorsAndEmptyLists() {
        assertEquals(Resolution.Reason.NOT_AUDIO, (resolver().resolve("$base/page") as Resolution.Fail).reason)
        val f = resolver().resolve("$base/missing") as Resolution.Fail
        assertEquals(Resolution.Reason.HTTP_ERROR, f.reason); assertEquals(404, f.httpCode)
        assertEquals(Resolution.Reason.NOT_AUDIO, (resolver().resolve("$base/empty.m3u") as Resolution.Fail).reason)
    }

    @Test fun cleartextAndDangerousSchemesRejectedBeforeConnecting() {
        val strict = StreamResolver("ua", 1000, 1000)
        assertEquals(Resolution.Reason.CLEARTEXT, (strict.resolve("$base/live.mp3") as Resolution.Fail).reason)
        assertEquals(Resolution.Reason.INVALID_URL, (strict.resolve("file:///etc/hosts") as Resolution.Fail).reason)
    }

    @Test fun readTimeout() {
        assertEquals(Resolution.Reason.TIMEOUT, (resolver(readMs = 400).resolve("$base/slow") as Resolution.Fail).reason)
    }

    @Test fun cancellationStopsPendingRequest() {
        val res = resolver(readMs = 8000)
        var out: Resolution? = null
        val t = thread { out = res.resolve("$base/slow") }
        Thread.sleep(300)
        res.cancel()
        t.join(5000)
        assertEquals(Resolution.Reason.CANCELLED, (out as Resolution.Fail).reason)
    }

    @Test fun unreachableHost() {
        val f = StreamResolver("ua", 1000, 1000).resolve("https://host-inexistente.invalid/s") as Resolution.Fail
        assertTrue(f.reason == Resolution.Reason.NO_CONNECTION || f.reason == Resolution.Reason.IO || f.reason == Resolution.Reason.TIMEOUT)
    }
}
