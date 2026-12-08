package com.castrolabs.kbmusiquero.radio

/** Estados reales del modo radio (se derivan de ExoPlayer, la red y el resolvedor; nunca se simulan). */
enum class RadioStatus { IDLE, CONNECTING, BUFFERING, PLAYING, RECONNECTING, STOPPED, ERROR, NO_CONNECTION, UNAVAILABLE }

/** Reintentos con espera progresiva: 1 s, 2 s, 4 s, 8 s, 16 s… hasta [maxDelayMs], con límite de intentos. */
class Backoff(private val maxAttempts: Int = 5, private val baseMs: Long = 1000, private val maxDelayMs: Long = 30_000) {
    var attempt = 0; private set
    fun canRetry() = attempt < maxAttempts
    /** Demora del próximo reintento (y lo cuenta). */
    fun next(): Long {
        val d = (baseMs shl attempt.coerceAtMost(20)).coerceAtMost(maxDelayMs)
        attempt++
        return d
    }
    fun reset() { attempt = 0 }
    val max get() = maxAttempts
}

/** Metadatos "en vivo" de la emisora (ICY / ID3 de HLS). null = la emisora no lo proporciona. */
data class LiveMeta(
    val title: String? = null,
    val artist: String? = null,
    val raw: String? = null,
    val icyName: String? = null,
    val icyGenre: String? = null,
    val icyBitrate: Int? = null,
) {
    val hasSong get() = !title.isNullOrBlank() || !artist.isNullOrBlank()
}

object IcyParser {
    /**
     * "Artista - Título" → (artista, título). Si no hay separador, todo es título.
     * Se descartan textos vacíos o de relleno típicos que no son metadatos reales.
     */
    fun split(streamTitle: String?): Pair<String?, String?> {
        val t = streamTitle?.trim()?.trim('\'', '"')?.trim().orEmpty()
        if (t.isEmpty() || t == "-" || t.equals("unknown", true) || t.equals("null", true)) return null to null
        val i = t.indexOf(" - ")
        return if (i > 0) t.substring(0, i).trim().ifBlank { null } to t.substring(i + 3).trim().ifBlank { null }
        else null to t
    }

    /** Extrae StreamTitle='…'; de un bloque de metadatos ICY crudo. */
    fun streamTitle(block: String): String? =
        Regex("StreamTitle='(.*?)';", RegexOption.DOT_MATCHES_ALL).find(block)?.groupValues?.get(1)?.trim()?.ifBlank { null }
}

object DataUsage {
    /** MB por hora estimados para un bitrate en kbps (decimal, como informan los operadores). */
    fun mbPerHour(kbps: Int): Double = kbps * 3600.0 / 8.0 / 1000.0

    fun formatBytes(b: Long): String = when {
        b < 1024 -> "$b B"
        b < 1024 * 1024 -> "%.1f KB".format(b / 1024.0)
        else -> "%.2f MB".format(b / 1024.0 / 1024.0)
    }
}
