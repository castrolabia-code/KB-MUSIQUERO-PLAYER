package com.castrolabs.kbmusiquero.skin

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Formato .kbskin: ZIP con manifest.json versionado + recursos opcionales (thumbnail.png, photo.jpg|webp|png).
 * Defensas: lista blanca de nombres (sin rutas, sin "..", sin directorios), máx. 8 entradas,
 * máx. 4 MiB por entrada y 10 MiB en total (contados al descomprimir: protege contra zip bombs),
 * manifiesto ≤ 64 KiB, sin código ni scripts.
 */
object KbSkinFormat {
    const val FORMAT_VERSION = 1
    const val MAX_ENTRIES = 8
    const val MAX_ENTRY_BYTES = 4L * 1024 * 1024
    const val MAX_TOTAL_BYTES = 10L * 1024 * 1024
    const val MAX_MANIFEST_BYTES = 64L * 1024
    private val ALLOWED = setOf("manifest.json", "thumbnail.png", "photo.jpg", "photo.png", "photo.webp")

    class SkinPackage(val theme: CustomTheme, val photo: ByteArray?, val photoName: String?, val thumbnail: ByteArray?)

    class InvalidSkinException(msg: String) : Exception(msg)

    fun write(out: OutputStream, theme: CustomTheme, photo: ByteArray? = null, thumbnail: ByteArray? = null, appVersion: String = "") {
        ZipOutputStream(out).use { zip ->
            val manifest = JSONObject().apply {
                put("format", "kbskin"); put("formatVersion", FORMAT_VERSION); put("minAppFormat", 1)
                put("generator", "KB MUSIQUERO PLAYER $appVersion".trim()); put("theme", theme.toJson())
                put("hasPhoto", photo != null)
            }
            zip.putNextEntry(ZipEntry("manifest.json")); zip.write(manifest.toString(2).toByteArray()); zip.closeEntry()
            if (thumbnail != null) { zip.putNextEntry(ZipEntry("thumbnail.png")); zip.write(thumbnail); zip.closeEntry() }
            if (photo != null) { zip.putNextEntry(ZipEntry("photo.jpg")); zip.write(photo); zip.closeEntry() }
        }
    }

    fun read(input: InputStream): SkinPackage {
        val files = HashMap<String, ByteArray>()
        var total = 0L; var count = 0
        ZipInputStream(input).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                count++
                if (count > MAX_ENTRIES) throw InvalidSkinException("Demasiados archivos")
                val name = e.name
                if (e.isDirectory || name.contains('/') || name.contains('\\') || name.contains("..") || name !in ALLOWED) {
                    throw InvalidSkinException("Entrada no permitida: ${name.take(60)}")
                }
                if (files.containsKey(name)) throw InvalidSkinException("Entrada duplicada")
                val limit = if (name == "manifest.json") MAX_MANIFEST_BYTES else MAX_ENTRY_BYTES
                val buf = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var size = 0L
                while (true) {
                    val n = zip.read(chunk); if (n < 0) break
                    size += n; total += n
                    if (size > limit) throw InvalidSkinException("Archivo demasiado grande")
                    if (total > MAX_TOTAL_BYTES) throw InvalidSkinException("Paquete demasiado grande")
                    buf.write(chunk, 0, n)
                }
                files[name] = buf.toByteArray()
            }
        }
        val mBytes = files["manifest.json"] ?: throw InvalidSkinException("Falta manifest.json")
        val manifest = runCatching { JSONObject(String(mBytes, Charsets.UTF_8)) }.getOrElse { throw InvalidSkinException("Manifiesto ilegible") }
        if (manifest.optString("format") != "kbskin") throw InvalidSkinException("No es un .kbskin")
        val v = manifest.optInt("formatVersion", -1)
        if (v < 1 || v > FORMAT_VERSION) throw InvalidSkinException("Versión de formato no compatible: $v")
        val theme = runCatching { CustomTheme.fromJson(manifest.getJSONObject("theme")) }
            .getOrElse { throw InvalidSkinException("Tema inválido: ${it.message}") }
        val photoName = listOf("photo.jpg", "photo.png", "photo.webp").firstOrNull { files.containsKey(it) }
        val photo = photoName?.let { files[it] }
        if (photo != null && !looksLikeImage(photo)) throw InvalidSkinException("Imagen inválida")
        val thumb = files["thumbnail.png"]?.takeIf { looksLikeImage(it) }
        return SkinPackage(theme, photo, photoName, thumb)
    }

    /** Verificación de firma mágica (JPEG / PNG / WebP). La decodificación real se hace con límites en Android. */
    fun looksLikeImage(b: ByteArray): Boolean {
        if (b.size < 12) return false
        val jpg = b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()
        val png = b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte()
        val webp = String(b, 0, 4, Charsets.US_ASCII) == "RIFF" && String(b, 8, 4, Charsets.US_ASCII) == "WEBP"
        return jpg || png || webp
    }
}
