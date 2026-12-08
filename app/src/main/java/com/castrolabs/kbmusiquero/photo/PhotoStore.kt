package com.castrolabs.kbmusiquero.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File

/**
 * Almacena la fotografía personal SOLO en el almacenamiento interno privado de la app.
 * Decodifica a resolución acotada (máx. 1600 px) para evitar problemas de memoria.
 */
object PhotoStore {
    const val MAX_DIM = 1600
    private fun dir(ctx: Context) = File(ctx.filesDir, "photo").apply { mkdirs() }
    const val PHOTO = "original.jpg"
    /** Imagen del logotipo "MUSIQUERO" (independiente de la foto principal). */
    const val LOGO = "logo.jpg"
    fun file(ctx: Context, name: String = PHOTO) = File(dir(ctx), name)
    fun exists(ctx: Context, name: String = PHOTO) = file(ctx, name).exists()

    /** Copia redimensionada a JPEG interno. Devuelve true si tuvo éxito. */
    fun importFrom(ctx: Context, uri: Uri, name: String = PHOTO): Boolean = runCatching {
        val bmp = decodeBounded(ctx, uri) ?: return false
        val tmp = File(dir(ctx), "tmp_$name")
        tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bmp.recycle()
        tmp.renameTo(file(ctx, name))
    }.getOrDefault(false)

    fun importBytes(ctx: Context, bytes: ByteArray, name: String = PHOTO): Boolean = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0 || opts.outWidth.toLong() * opts.outHeight > 80_000_000L) return false
        var sample = 1
        while (opts.outWidth / sample > MAX_DIM * 2 || opts.outHeight / sample > MAX_DIM * 2) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return false
        val scaled = scaleDown(bmp)
        file(ctx, name).outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        true
    }.getOrDefault(false)

    fun delete(ctx: Context, name: String = PHOTO) { file(ctx, name).delete() }

    fun load(ctx: Context, maxDim: Int = MAX_DIM, name: String = PHOTO): Bitmap? {
        val f = file(ctx, name); if (!f.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim * 2 || opts.outHeight / sample > maxDim * 2) sample *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun decodeBounded(ctx: Context, uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= 28) {
            val src = ImageDecoder.createSource(ctx.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val w = info.size.width; val h = info.size.height
                val scale = minOf(1f, MAX_DIM.toFloat() / maxOf(w, h))
                decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else null
    }

    private fun scaleDown(b: Bitmap): Bitmap {
        val m = maxOf(b.width, b.height)
        if (m <= MAX_DIM) return b
        val s = MAX_DIM.toFloat() / m
        return Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true).also { if (it != b) b.recycle() }
    }
}
