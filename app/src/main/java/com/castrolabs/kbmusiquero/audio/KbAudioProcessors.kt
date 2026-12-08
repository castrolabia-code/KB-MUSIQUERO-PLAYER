package com.castrolabs.kbmusiquero.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Procesador del EQ dentro del pipeline de Media3 (antes de Sonic: el EQ no altera la velocidad). */
@UnstableApi
class EqAudioProcessor : BaseAudioProcessor() {
    private var eq: Equalizer10Band? = null
    private var appliedVersion = -1L
    private var fmt: AudioFormat = AudioFormat.NOT_SET

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            EqSettings.activeOnCurrentFormat = false
            return AudioFormat.NOT_SET // inactivo: passthrough, se informa a la UI
        }
        EqSettings.activeOnCurrentFormat = true
        fmt = inputAudioFormat
        eq = Equalizer10Band(inputAudioFormat.channelCount, inputAudioFormat.sampleRate)
        appliedVersion = -1
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val e = eq ?: return
        if (appliedVersion != EqSettings.version) {
            e.configure(EqSettings.enabled, EqSettings.gains, EqSettings.bassDb, EqSettings.trebleDb)
            appliedVersion = EqSettings.version
        }
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining).order(ByteOrder.nativeOrder())
        val ch = fmt.channelCount
        inputBuffer.order(ByteOrder.nativeOrder())
        if (fmt.encoding == C.ENCODING_PCM_16BIT) {
            var c = 0
            while (inputBuffer.remaining() >= 2) {
                val x = inputBuffer.short / 32768.0
                val y = e.processSample(c, x)
                out.putShort((y * 32767.0).toInt().coerceIn(-32768, 32767).toShort())
                c = if (c + 1 == ch) 0 else c + 1
            }
        } else {
            var c = 0
            while (inputBuffer.remaining() >= 4) {
                out.putFloat(e.processSample(c, inputBuffer.float.toDouble()).toFloat())
                c = if (c + 1 == ch) 0 else c + 1
            }
        }
        out.flip()
    }

    override fun onFlush() { eq?.reset() }
    override fun onReset() { eq = null; fmt = AudioFormat.NOT_SET }
}

/**
 * Captura de PCM real para visualizadores. Passthrough (no modifica audio).
 * Se ubica después del EQ: el visualizador muestra lo que efectivamente suena.
 */
@UnstableApi
class TapAudioProcessor : BaseAudioProcessor() {
    private var fmt: AudioFormat = AudioFormat.NOT_SET
    private var l = FloatArray(4096)
    private var r = FloatArray(4096)

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            return AudioFormat.NOT_SET
        }
        fmt = inputAudioFormat
        AudioTap.configure(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val ch = fmt.channelCount
        val bytesPer = if (fmt.encoding == C.ENCODING_PCM_16BIT) 2 else 4
        val frames = remaining / (bytesPer * ch)
        if (l.size < frames) { l = FloatArray(frames); r = FloatArray(frames) }
        val src = inputBuffer.duplicate().order(ByteOrder.nativeOrder())
        for (f in 0 until frames) {
            var sl = 0f; var sr = 0f
            for (c in 0 until ch) {
                val v = if (bytesPer == 2) src.short / 32768f else src.float
                if (c == 0) sl = v else if (c == 1) sr = v
            }
            l[f] = sl; r[f] = if (ch == 1) sl else sr
        }
        AudioTap.write(l, r, frames)
        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()
    }

    override fun onFlush() { AudioTap.flush() }
}
