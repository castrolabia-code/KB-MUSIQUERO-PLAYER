package com.castrolabs.kbmusiquero

import com.castrolabs.kbmusiquero.playlist.LibraryPathIndex
import com.castrolabs.kbmusiquero.playlist.M3u
import com.castrolabs.kbmusiquero.playlist.PlEntry
import com.castrolabs.kbmusiquero.playlist.PlaylistCodec
import com.castrolabs.kbmusiquero.playlist.SavedPlaylist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistTest {
    private val a = PlEntry("content://media/external/audio/media/1", "Ritmo", "KB Crew", "Yellow", 201_000)
    private val b = PlEntry("content://media/external/audio/media/2", "Eco", null, null, -1)

    private val index = LibraryPathIndex(listOf(
        Triple("Music/KB Crew", "ritmo.mp3", a),
        Triple("Download", "eco.flac", b),
        Triple("Music/A", "dup.mp3", a.copy(uri = "content://x/10")),
        Triple("Music/B", "dup.mp3", a.copy(uri = "content://x/11")),
    ))

    @Test fun jsonRoundTrip() {
        val list = listOf(SavedPlaylist("abc123", "Fiesta", listOf(a, b), 42))
        assertEquals(list, PlaylistCodec.fromJson(PlaylistCodec.toJson(list)))
    }

    @Test fun jsonRejectsGarbageAndBadIds() {
        assertTrue(PlaylistCodec.fromJson("no es json").isEmpty())
        assertTrue(PlaylistCodec.fromJson("""[{"id":"../x","n":"a","e":[]}]""").isEmpty())
        assertEquals("Playlist", PlaylistCodec.cleanName("   \u0000 "))
        assertEquals(60, PlaylistCodec.cleanName("x".repeat(100)).length)
    }

    @Test fun m3uWriteThenParseKeepsEntries() {
        val text = M3u.write("Fiesta", listOf(a, b))
        assertTrue(text.startsWith("#EXTM3U\n"))
        val p = M3u.parse(text) { null }
        assertEquals("Fiesta", p.name)
        assertEquals(listOf(a.uri, b.uri), p.entries.map { it.uri })
        assertEquals("Ritmo", p.entries[0].title); assertEquals("KB Crew", p.entries[0].artist); assertEquals(201_000L, p.entries[0].durationMs)
        assertTrue(p.unresolved.isEmpty())
    }

    @Test fun m3uResolvesFilePathsAgainstLibrary() {
        val text = """
            #EXTM3U
            /storage/emulated/0/Music/KB Crew/ritmo.mp3
            C:\Users\pedro\Download\eco.flac
            ../Download/ECO.FLAC
            http://inseguro.example/stream.mp3
            Music/Z/no-existe.mp3
            dup.mp3
        """.trimIndent()
        val p = M3u.parse(text, index::find)
        assertEquals(listOf(a.uri, b.uri, b.uri), p.entries.map { it.uri })
        // http (sin cifrar) no se acepta; archivo inexistente y nombre ambiguo quedan sin resolver (no se adivina)
        assertEquals(3, p.unresolved.size)
    }

    @Test fun indexNeverGuessesAmbiguousNames() {
        assertNull(index.find("dup.mp3"))
        assertEquals("content://x/11", index.find("/sdcard/Music/B/dup.mp3")?.uri)
    }

    @Test fun m3uHandlesBomAndCrLf() {
        val p = M3u.parse("\uFEFF#EXTM3U\r\n#EXTINF:10,Art - Tit\r\nhttps://radio.example/a.mp3\r\n") { null }
        assertEquals(1, p.entries.size); assertEquals("Tit", p.entries[0].title); assertEquals("Art", p.entries[0].artist)
        assertEquals(10_000L, p.entries[0].durationMs)
    }
}
