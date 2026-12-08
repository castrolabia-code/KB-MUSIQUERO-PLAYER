package com.castrolabs.kbmusiquero

import com.castrolabs.kbmusiquero.skin.CustomTheme
import com.castrolabs.kbmusiquero.skin.KbSkinFormat
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SkinSecurityTest {
    private val theme = CustomTheme("mix_1", "Mi Tema", shellFrom = "cyber_night", buttonsFrom = "comic_beats", primary = 0xFFFF0000)
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(64)

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bo = ByteArrayOutputStream()
        ZipOutputStream(bo).use { z -> for ((n, b) in entries) { z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
        return bo.toByteArray()
    }
    private fun manifest(v: Int = 1, t: JSONObject = theme.toJson()) =
        JSONObject().put("format", "kbskin").put("formatVersion", v).put("theme", t).toString().toByteArray()
    private fun expectInvalid(bytes: ByteArray) {
        try { KbSkinFormat.read(ByteArrayInputStream(bytes)); fail("debió rechazarse") } catch (_: KbSkinFormat.InvalidSkinException) {}
    }

    @Test fun roundTrip() {
        val bo = ByteArrayOutputStream(); KbSkinFormat.write(bo, theme, jpeg)
        val pkg = KbSkinFormat.read(ByteArrayInputStream(bo.toByteArray()))
        assertEquals(theme, pkg.theme); assertNotNull(pkg.photo)
    }

    @Test fun exportWithoutPhotoHasNoPhoto() {
        val bo = ByteArrayOutputStream(); KbSkinFormat.write(bo, theme, null)
        assertEquals(null, KbSkinFormat.read(ByteArrayInputStream(bo.toByteArray())).photo)
    }

    @Test fun rejectsZipSlip() = expectInvalid(zip("manifest.json" to manifest(), "../evil.so" to ByteArray(10)))
    @Test fun rejectsSubdirectories() = expectInvalid(zip("manifest.json" to manifest(), "res/photo.jpg" to jpeg))
    @Test fun rejectsExecutableContent() = expectInvalid(zip("manifest.json" to manifest(), "classes.dex" to ByteArray(10)))
    @Test fun rejectsMissingManifest() = expectInvalid(zip("photo.jpg" to jpeg))
    @Test fun rejectsFutureVersion() = expectInvalid(zip("manifest.json" to manifest(v = 99)))
    @Test fun rejectsUnknownComponent() = expectInvalid(zip("manifest.json" to manifest(t = theme.toJson().put("shell", "../../x"))))
    @Test fun rejectsBadId() = expectInvalid(zip("manifest.json" to manifest(t = theme.toJson().put("id", "A B/../c"))))
    @Test fun rejectsFakeImage() = expectInvalid(zip("manifest.json" to manifest(), "photo.jpg" to ByteArray(100) { 1 }))
    @Test fun rejectsGarbage() = expectInvalid(ByteArray(500) { it.toByte() })
    @Test fun rejectsDuplicateEntries() {
        // ZipOutputStream no permite duplicados: se arma manualmente concatenando dos zips válidos no es posible; se usa nombre distinto en mayúsculas
        expectInvalid(zip("manifest.json" to manifest(), "MANIFEST.JSON" to manifest()))
    }

    @Test fun rejectsZipBomb() {
        val huge = ByteArray(5 * 1024 * 1024) // 5 MiB de ceros → se comprime a pocos KB
        val z = zip("manifest.json" to manifest(), "photo.jpg" to (jpeg + huge))
        assertTrue("debe comprimirse mucho", z.size < 100_000)
        expectInvalid(z)
    }

    @Test fun rejectsTooManyEntries() {
        val many = (0 until 12).map { "photo.jpg" to jpeg }.toTypedArray()
        val bo = ByteArrayOutputStream()
        ZipOutputStream(bo).use { z -> z.putNextEntry(ZipEntry("manifest.json")); z.write(manifest()); z.closeEntry()
            many.forEachIndexed { i, (_, b) -> z.putNextEntry(ZipEntry("x$i.png")); z.write(b); z.closeEntry() } }
        expectInvalid(bo.toByteArray())
    }

    @Test fun customThemeListIgnoresInvalidItems() {
        val good = theme.toJson(); val bad = JSONObject().put("id", "x").put("name", "y").put("shell", "nope")
        val list = CustomTheme.listFromJson("[$good,$bad]")
        assertEquals(1, list.size)
    }
}
