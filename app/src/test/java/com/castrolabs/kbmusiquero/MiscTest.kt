package com.castrolabs.kbmusiquero

import com.castrolabs.kbmusiquero.library.LibraryQuery
import com.castrolabs.kbmusiquero.library.Song
import com.castrolabs.kbmusiquero.photo.PhotoFilters
import com.castrolabs.kbmusiquero.skin.CustomTheme
import com.castrolabs.kbmusiquero.theme.Texture
import com.castrolabs.kbmusiquero.theme.Themes
import com.castrolabs.kbmusiquero.ui.Format
import com.castrolabs.kbmusiquero.viz.Visualizers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiscTest {
    @Test fun timeFormat() {
        assertEquals("00:00", Format.time(0)); assertEquals("02:45", Format.time(165_000)); assertEquals("1:01:01", Format.time(3_661_000))
        assertEquals("00:00", Format.time(-5))
    }

    @Test fun twentyDistinctThemes() {
        assertEquals(20, Themes.ALL.size)
        assertEquals(20, Themes.ALL.map { it.id }.toSet().size)
        assertEquals("yellow_urban", Themes.ALL.first().id)
        // cada tema usa un material/textura propio: no son simples variaciones de color
        assertEquals(Texture.entries.size, Themes.ALL.map { it.shell.texture }.toSet().size)
        assertEquals(Themes.ALL.map { it.id }.toSet(), CustomTheme.KNOWN_IDS)
        for (t in Themes.ALL) assertEquals(t.name, 10, t.buttons.colors.size)
    }

    @Test fun twentyVisualizers() {
        assertEquals(20, Visualizers.COUNT); assertEquals(20, Visualizers.NAMES.toSet().size)
    }

    private fun song(id: Long, t: String, a: String, y: Int = 2000) = Song(id, "content://x/$id", t, a, "Album $a", 1, "Cumbia", y, 1000L * id, "Music", "$t.mp3", id, 1, "audio/mpeg")

    @Test fun libraryFilterAndSort() {
        val list = listOf(song(1, "Ritmo de Pedro", "Pedro"), song(2, "Melodía Libre", "Ana", 1999), song(3, "Fiesta", "Zoe"))
        assertEquals(1, LibraryQuery.filter(list, "pedro").size)
        assertEquals(3, LibraryQuery.filter(list, "cumbia").size)
        assertEquals(1, LibraryQuery.filter(list, "1999").size)
        assertEquals(listOf(3L, 1L, 2L), LibraryQuery.sort(list, LibraryQuery.Sort.ARTIST, false).map { it.id })
        assertEquals("Ana", LibraryQuery.sort(list, LibraryQuery.Sort.ARTIST, true).first().artist)
        assertEquals(3L, LibraryQuery.sort(list, LibraryQuery.Sort.DURATION, false).first().id)
    }

    @Test fun libraryScales25k() {
        val big = (0 until 25_000).map { song(it.toLong(), "Song $it", "Artist ${it % 500}") }
        val t0 = System.nanoTime()
        val r = LibraryQuery.sort(LibraryQuery.filter(big, "artist 42"), LibraryQuery.Sort.TITLE, true)
        val ms = (System.nanoTime() - t0) / 1e6
        assertTrue(r.isNotEmpty()); assertTrue("búsqueda en 25k tardó $ms ms", ms < 2000)
    }

    @Test fun allPhotoFiltersRunAndKeepSize() {
        val w = 40; val h = 30
        val px = IntArray(w * h) { i -> (0xFF shl 24) or ((i * 7 % 256) shl 16) or ((i * 3 % 256) shl 8) or (i % 256) }
        for (f in 0 until PhotoFilters.COUNT) {
            val out = PhotoFilters.process(px, w, h, f)
            assertEquals(px.size, out.size)
            assertTrue(out.all { (it ushr 24) == 0xFF })
        }
        val bw = PhotoFilters.process(px, w, h, PhotoFilters.BW)
        assertTrue(bw.all { ((it shr 16) and 0xFF) == ((it shr 8) and 0xFF) && ((it shr 8) and 0xFF) == (it and 0xFF) })
    }

    /** Legibilidad: relleno ≥ 4.5:1 contra la carcasa base; relleno o contorno ≥ 3:1 contra cada tono; relleno/contorno ≥ 4.5:1. 20 temas. */
    @Test fun logoIsReadableOnAllThemes() {
        for (t in Themes.ALL) {
            val ink = com.castrolabs.kbmusiquero.theme.Legibility.logoInk(t)
            val base = com.castrolabs.kbmusiquero.theme.Legibility.contrast(ink.fill, t.shell.base.copy(alpha = 1f))
            // en cada tono de la carcasa, el relleno o el contorno (3 dp) deben separar la letra del fondo (≥ 3:1)
            val worst = listOf(t.shell.base, t.shell.light, t.shell.dark).minOf { tone ->
                maxOf(com.castrolabs.kbmusiquero.theme.Legibility.contrast(ink.fill, tone.copy(alpha = 1f)),
                      com.castrolabs.kbmusiquero.theme.Legibility.contrast(ink.outline, tone.copy(alpha = 1f)))
            }
            val outline = com.castrolabs.kbmusiquero.theme.Legibility.contrast(ink.fill, ink.outline)
            assertTrue("${t.id}: base=$base", base >= 4.5)
            assertTrue("${t.id}: peor tono=$worst", worst >= 3.0)
            assertTrue("${t.id}: contorno=$outline", outline >= 4.5)
        }
    }

    @Test fun contrastMatchesWcagReference() {
        val L = com.castrolabs.kbmusiquero.theme.Legibility
        assertEquals(21.0, L.contrast(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White), 0.01)
        assertEquals(1.0, L.contrast(androidx.compose.ui.graphics.Color.Red, androidx.compose.ui.graphics.Color.Red), 1e-9)
    }
}
