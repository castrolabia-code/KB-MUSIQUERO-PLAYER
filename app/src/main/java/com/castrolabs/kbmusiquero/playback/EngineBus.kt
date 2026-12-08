package com.castrolabs.kbmusiquero.playback

import android.os.Bundle
import androidx.media3.session.SessionCommand
import com.castrolabs.kbmusiquero.data.PlayMode
import com.castrolabs.kbmusiquero.radio.LiveMeta
import com.castrolabs.kbmusiquero.radio.RadioStatus
import com.castrolabs.kbmusiquero.radio.Station
import com.castrolabs.kbmusiquero.radio.StreamKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Motivo concreto del último error de radio (para mostrar un mensaje claro y para el diagnóstico). */
enum class RadioErrorKind { NONE, NO_NETWORK, WIFI_ONLY, TIMEOUT, HTTP, NOT_AUDIO, CLEARTEXT, INVALID_URL, TLS, DECODER, SERVER_CLOSED, UNKNOWN }

/** Estado del motor de reproducción publicado por el PlaybackService (el ÚNICO que lo escribe). */
data class EngineState(
    val mode: PlayMode = PlayMode.MUSIC,
    /** true mientras dura la transición PLAYER ⇄ RADIO (fundido sin superposición). */
    val switching: Boolean = false,
    val status: RadioStatus = RadioStatus.IDLE,
    val station: Station? = null,
    val preview: Boolean = false,
    val meta: LiveMeta = LiveMeta(),
    val error: RadioErrorKind = RadioErrorKind.NONE,
    val errorDetail: String? = null,
    val attempt: Int = 0,
    val maxAttempts: Int = 0,
    val resolvedUrl: String? = null,
    val resolvedKind: StreamKind? = null,
    val contentType: String? = null,
    val redirects: List<String> = emptyList(),
    val sessionBytes: Long = 0,
    val network: String = "—",
    val metered: Boolean = false,
    val connectMs: Long? = null,
    /** Fin del temporizador (elapsedRealtime) o null. */
    val sleepAtElapsed: Long? = null,
    val sleepTotalMin: Int = 0,
    val rbServer: String? = null,
)

/** Bus en memoria del proceso: el servicio publica, la UI observa. Los comandos viajan por la MediaSession. */
object EngineBus {
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()
    internal fun update(f: (EngineState) -> EngineState) = _state.update(f)

    /** Avisos puntuales (p. ej. uso de datos móviles). La UI los consume una vez. */
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()
    internal fun notice(code: String) { _notice.value = code }
    fun noticeShown() { _notice.value = null }
}

/** Comandos propios de la sesión (solo se aceptan desde la propia app). */
object KbCommands {
    const val SET_MODE = "kb.mode.set"           // arg "mode" = MUSIC | RADIO
    const val RADIO_PLAY = "kb.radio.play"       // arg "id" (emisora de la biblioteca) o "json" (vista previa)
    const val RADIO_STOP = "kb.radio.stop"
    const val RADIO_RETRY = "kb.radio.retry"
    const val RADIO_STEP = "kb.radio.step"       // arg "delta" (+1/-1), arg "band"
    const val SLEEP = "kb.sleep"                 // arg "minutes" (0 = cancelar)

    val ALL = listOf(SET_MODE, RADIO_PLAY, RADIO_STOP, RADIO_RETRY, RADIO_STEP, SLEEP)
    fun command(action: String) = SessionCommand(action, Bundle.EMPTY)
}
