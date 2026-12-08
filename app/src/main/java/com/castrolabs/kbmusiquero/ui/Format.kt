package com.castrolabs.kbmusiquero.ui

object Format {
    fun time(ms: Long): String {
        val t = (ms.coerceAtLeast(0) / 1000)
        val h = t / 3600; val m = (t % 3600) / 60; val s = t % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
    fun codec(mime: String?): String? = when (mime) {
        null -> null
        "audio/mpeg" -> "MP3"; "audio/mp4a-latm" -> "AAC"; "audio/flac" -> "FLAC"; "audio/vorbis" -> "OGG"
        "audio/opus" -> "OPUS"; "audio/raw" -> "PCM"; "audio/wav", "audio/x-wav" -> "WAV"; "audio/alac" -> "ALAC"
        "audio/ac3" -> "AC3"; "audio/eac3" -> "E-AC3"; "audio/x-ms-wma" -> "WMA"
        else -> mime.substringAfter('/').uppercase().take(8)
    }
}
