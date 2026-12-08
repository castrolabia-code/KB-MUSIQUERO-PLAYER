package com.castrolabs.kbmusiquero.radio

import java.net.URI

/**
 * Política de URLs de streaming.
 *  - Solo https:// para reproducir: el tráfico sin cifrar está deshabilitado para toda la app
 *    (network_security_config) y no se habilita, ni global ni por dominio.
 *  - http:// se reconoce para poder explicar el motivo del rechazo, pero no se reproduce.
 *  - Esquemas peligrosos (javascript:, file:, content:, data:, intent:, smb:, ftp:…) se rechazan siempre.
 *  - Credenciales embebidas (usuario:clave@host) se rechazan: no se guardan ni se envían.
 */
object UrlSafety {
    enum class Verdict { OK, EMPTY, TOO_LONG, MALFORMED, CLEARTEXT_HTTP, FORBIDDEN_SCHEME, CREDENTIALS, NO_HOST }

    fun check(raw: String?, allowCleartextLoopback: Boolean = false): Verdict {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return Verdict.EMPTY
        if (s.length > Station.MAX_URL) return Verdict.TOO_LONG
        if (s.any { it.isWhitespace() || it.code < 0x20 }) return Verdict.MALFORMED
        val u = runCatching { URI(s) }.getOrNull() ?: return Verdict.MALFORMED
        val scheme = u.scheme?.lowercase() ?: return Verdict.MALFORMED
        when (scheme) {
            "https" -> Unit
            "http" -> {
                val loop = u.host == "127.0.0.1" || u.host == "localhost"
                if (!(allowCleartextLoopback && loop)) return Verdict.CLEARTEXT_HTTP
            }
            else -> return Verdict.FORBIDDEN_SCHEME
        }
        if (u.rawUserInfo != null) return Verdict.CREDENTIALS
        if (u.host.isNullOrBlank()) return Verdict.NO_HOST
        return Verdict.OK
    }

    fun isPlayable(raw: String?) = check(raw) == Verdict.OK

    /** Clave para detectar duplicados: esquema y host en minúsculas, sin barra final ni parámetros de sesión. */
    fun dedupKey(raw: String): String {
        val u = runCatching { URI(raw.trim()) }.getOrNull() ?: return raw.trim().lowercase()
        val q = u.rawQuery?.split('&')?.filterNot { p -> SESSION_PARAMS.any { p.lowercase().startsWith("$it=") } }
            ?.sorted()?.joinToString("&")?.ifBlank { null }
        val port = if (u.port == -1 || u.port == 443) "" else ":${u.port}"
        return "${u.scheme?.lowercase()}://${u.host?.lowercase()}$port${(u.rawPath ?: "").trimEnd('/')}${q?.let { "?$it" } ?: ""}"
    }
    private val SESSION_PARAMS = listOf("sid", "nimblesessionid", "session", "_", "t", "ts", "cb", "dist")

    /**
     * Redacta datos sensibles para diagnósticos: credenciales y valores de parámetros con aspecto de token.
     * La ruta y el host quedan visibles (son necesarios para diagnosticar).
     */
    fun redact(raw: String?): String {
        if (raw.isNullOrBlank()) return "—"
        val u = runCatching { URI(raw.trim()) }.getOrNull() ?: return "[URL no válida]"
        val q = u.rawQuery?.split('&')?.joinToString("&") { p ->
            val k = p.substringBefore('=')
            if (p.contains('=') && SENSITIVE.any { k.lowercase().contains(it) }) "$k=***" else p
        }
        val user = if (u.rawUserInfo != null) "***@" else ""
        val port = if (u.port == -1) "" else ":${u.port}"
        return "${u.scheme}://$user${u.host}$port${u.rawPath ?: ""}${q?.let { "?$it" } ?: ""}"
    }
    private val SENSITIVE = listOf("token", "key", "auth", "sig", "pass", "secret", "session", "sid", "jwt", "hash", "uid", "user")

    /** Redacta además cualquier URL dentro de un texto libre (mensajes de error). */
    fun redactText(text: String?): String =
        text?.replace(Regex("""https?://[^\s"'<>]+""")) { redact(it.value) } ?: ""
}
