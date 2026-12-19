package com.tuapp.voicecommands

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import kotlin.concurrent.thread

class VoskRecognizer(
    private val context: Context,
    private val modelName: String = "vosk-model-small-es-0.42",
    private val onPartial: (String) -> Unit,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var audioRecord: AudioRecord? = null
    @Volatile private var isRunning = false
    private var captureThread: Thread? = null

    private val sampleRate = 16000

    fun start() {
        if (isRunning) return
        isRunning = true

        StorageService.unpack(
            context,
            modelName,
            "model",
            { unpackedModel ->
                model = unpackedModel
                recognizer = Recognizer(unpackedModel, sampleRate.toFloat())
                iniciarCaptura()
            },
            { exception ->
                Log.e("VoskRecognizer", "Error unpack: ${exception.message}", exception)
                onError("Error al cargar modelo: ${exception.message}")
                isRunning = false
            }
        )
    }

    private fun iniciarCaptura() {
        captureThread = thread(name = "VoskCapture") {
            try {
                val bufferSize = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )

                if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                    onError("No se pudo inicializar AudioRecord")
                    stop()
                    return@thread
                }

                audioRecord?.startRecording()
                val buffer = ShortArray(bufferSize / 2)

                while (isRunning) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: -1
                    if (read > 0) {
                        if (recognizer?.acceptWaveForm(buffer, read) == true) {
                            val json = recognizer?.result ?: continue
                            val text = JSONObject(json).optString("text", "").trim()
                            if (text.isNotEmpty()) onResult(text)
                        } else {
                            val json = recognizer?.partialResult ?: continue
                            val partial = JSONObject(json).optString("partial", "").trim()
                            if (partial.isNotEmpty()) onPartial(partial)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("VoskRecognizer", "Error: ${e.message}", e)
                onError(e.message ?: "Error desconocido")
                stop()
            }
        }
    }

    fun stop() {
        isRunning = false
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioRecord?.release() } catch (_: Exception) {}
        audioRecord = null

        try { recognizer?.close() } catch (_: Exception) {}
        recognizer = null

        try { model?.close() } catch (_: Exception) {}
        model = null

        captureThread?.interrupt()
        captureThread = null
    }

    fun finalizeResult() {
        try {
            val json = recognizer?.finalResult ?: return
            val text = JSONObject(json).optString("text", "").trim()
            if (text.isNotEmpty()) onResult(text)
        } catch (_: Exception) {}
    }
}
