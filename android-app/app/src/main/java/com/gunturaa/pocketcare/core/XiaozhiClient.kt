package com.gunturaa.pocketcare.core

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.gunturaa.pocketcare.data.XiaozhiConfig
import com.gunturaa.pocketcare.data.XiaozhiState
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import io.github.jaredmdobson.concentus.OpusApplication
import io.github.jaredmdobson.concentus.OpusDecoder
import io.github.jaredmdobson.concentus.OpusEncoder
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native Xiaozhi AI WebSocket + Pure-Java Opus Audio + Device-Side MCP Client.
 * Turns an Android phone directly into a Xiaozhi voice client without ESP32 hardware.
 */
class XiaozhiClient(
    private val onStateChanged: (XiaozhiState) -> Unit,
    private val onEmotionChanged: (String) -> Unit,
    private val onTranscript: (isUser: Boolean, text: String, tag: String?) -> Unit,
    private val onError: (String) -> Unit,
    private val onExecuteMcpTool: (name: String, args: JSONObject) -> Pair<Boolean, String>
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var sessionId: String = ""

    @Volatile
    var autoListenEnabled: Boolean = false

    private val isRecording = AtomicBoolean(false)
    private var recordThread: Thread? = null

    private var serverSampleRate: Int = 24000
    private var serverFrameDurationMs: Int = 60
    private var opusDecoder: OpusDecoder? = null
    private var audioTrack: AudioTrack? = null
    private val playbackLock = Any()

    fun isConnected(): Boolean = webSocket != null

    fun connect(config: XiaozhiConfig) {
        disconnect()
        val targetUrl = config.wsUrl.ifBlank { XiaozhiOtaClient.DEFAULT_WS_URL }
        onStateChanged(XiaozhiState.CONNECTING)

        val builder = Request.Builder()
            .url(targetUrl)
            .header("Protocol-Version", "1")
            .header("Device-Id", config.deviceId)
            .header("Client-Id", config.clientId)
        if (config.wsToken.isNotBlank()) {
            builder.header("Authorization", "Bearer ${config.wsToken}")
        }

        webSocket = http.newWebSocket(builder.build(), object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val hello = JSONObject().apply {
                    put("type", "hello")
                    put("version", 1)
                    put("features", JSONObject().put("mcp", true))
                    put("transport", "websocket")
                    put(
                        "audio_params",
                        JSONObject().apply {
                            put("format", "opus")
                            put("sample_rate", CAPTURE_SAMPLE_RATE)
                            put("channels", 1)
                            put("frame_duration", CAPTURE_FRAME_MS)
                        }
                    )
                }
                ws.send(hello.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleServerJson(ws, text)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                playOpusPacket(bytes.toByteArray())
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                stopAudioResources()
                webSocket = null
                onStateChanged(XiaozhiState.DISCONNECTED)
                val codeInfo = response?.code?.let { " (HTTP $it)" } ?: ""
                onError("Koneksi Xiaozhi terputus$codeInfo: ${t.message ?: t.javaClass.simpleName}")
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                stopAudioResources()
                webSocket = null
                onStateChanged(XiaozhiState.DISCONNECTED)
            }
        })
    }

    fun disconnect() {
        stopListening(sendStopEvent = false)
        stopAudioResources()
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        sessionId = ""
        onStateChanged(XiaozhiState.DISCONNECTED)
    }

    @SuppressLint("MissingPermission")
    fun startListening() {
        val ws = webSocket ?: run {
            onError("Xiaozhi belum terhubung. Tekan HUBUNGKAN XIAOZHI terlebih dahulu.")
            return
        }
        if (isRecording.get()) return

        // Interrupt ongoing TTS playback before listening.
        abortSpeaking()

        val startMsg = JSONObject().apply {
            if (sessionId.isNotBlank()) put("session_id", sessionId)
            put("type", "listen")
            put("state", "start")
            put("mode", if (autoListenEnabled) "auto" else "manual")
        }
        ws.send(startMsg.toString())
        onStateChanged(XiaozhiState.LISTENING)

        isRecording.set(true)
        recordThread = Thread {
            var recorder: AudioRecord? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    CAPTURE_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val frameSamples = CAPTURE_SAMPLE_RATE * CAPTURE_FRAME_MS / 1000 // 960 samples (60ms)
                val bufferBytes = maxOf(minBuf, frameSamples * 4)

                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    CAPTURE_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    onError("Mikrofon tidak dapat diinisialisasi. Pastikan izin mikrofon aktif.")
                    isRecording.set(false)
                    onStateChanged(XiaozhiState.READY)
                    return@Thread
                }

                val encoder = OpusEncoder(CAPTURE_SAMPLE_RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP).apply {
                    bitrate = 24000
                }
                val pcmFrame = ShortArray(frameSamples)
                val opusOut = ByteArray(1275)

                recorder.startRecording()
                while (isRecording.get() && webSocket != null) {
                    var offset = 0
                    while (offset < frameSamples && isRecording.get()) {
                        val read = recorder.read(pcmFrame, offset, frameSamples - offset)
                        if (read <= 0) break
                        offset += read
                    }
                    if (offset == frameSamples && isRecording.get()) {
                        val encodedLen = encoder.encode(pcmFrame, 0, frameSamples, opusOut, 0, opusOut.size)
                        if (encodedLen > 0) {
                            webSocket?.send(opusOut.toByteString(0, encodedLen))
                        }
                    }
                }
            } catch (e: Exception) {
                onError("Gagal streaming suara: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                try {
                    recorder?.stop()
                    recorder?.release()
                } catch (_: Exception) {
                }
            }
        }.apply {
            name = "PocketCare-Xiaozhi-Mic"
            start()
        }
    }

    fun stopListening(sendStopEvent: Boolean = true) {
        if (!isRecording.compareAndSet(true, false)) return
        try {
            recordThread?.join(500)
        } catch (_: Exception) {
        }
        recordThread = null

        if (sendStopEvent) {
            val stopMsg = JSONObject().apply {
                if (sessionId.isNotBlank()) put("session_id", sessionId)
                put("type", "listen")
                put("state", "stop")
            }
            webSocket?.send(stopMsg.toString())
            onStateChanged(XiaozhiState.READY)
        }
    }

    fun sendTextUtterance(text: String) {
        val ws = webSocket ?: return
        abortSpeaking()
        val msg = JSONObject().apply {
            if (sessionId.isNotBlank()) put("session_id", sessionId)
            put("type", "listen")
            put("state", "detect")
            put("text", text)
            put("source", "text")
        }
        ws.send(msg.toString())
    }

    fun abortSpeaking() {
        val ws = webSocket ?: return
        val msg = JSONObject().apply {
            if (sessionId.isNotBlank()) put("session_id", sessionId)
            put("type", "abort")
            put("reason", "user_interrupt")
        }
        ws.send(msg.toString())
    }

    private fun handleServerJson(ws: WebSocket, raw: String) {
        try {
            val json = JSONObject(raw)
            val type = json.optString("type", "")
            val sid = json.optString("session_id", "")
            if (sid.isNotBlank()) sessionId = sid

            when (type) {
                "hello" -> {
                    val audio = json.optJSONObject("audio_params")
                    serverSampleRate = audio?.optInt("sample_rate", 24000) ?: 24000
                    serverFrameDurationMs = audio?.optInt("frame_duration", 60) ?: 60
                    initPlayback(serverSampleRate)
                    onStateChanged(XiaozhiState.READY)
                }
                "stt" -> {
                    val text = json.optString("text", "").trim()
                    if (text.isNotBlank()) {
                        onTranscript(true, text, null)
                    }
                }
                "tts" -> {
                    val state = json.optString("state", "")
                    when (state) {
                        "start" -> onStateChanged(XiaozhiState.SPEAKING)
                        "sentence_start" -> {
                            onStateChanged(XiaozhiState.SPEAKING)
                            val text = json.optString("text", "").trim()
                            if (text.isNotBlank()) {
                                onTranscript(false, text, "XIAOZHI")
                            }
                        }
                        "stop" -> {
                            if (!isRecording.get()) {
                                onStateChanged(XiaozhiState.READY)
                                if (autoListenEnabled && webSocket != null) {
                                    Thread {
                                        try {
                                            Thread.sleep(350)
                                            if (autoListenEnabled && webSocket != null && !isRecording.get()) {
                                                startListening()
                                            }
                                        } catch (_: Exception) {
                                        }
                                    }.start()
                                }
                            }
                        }
                    }
                }
                "llm" -> {
                    val emotion = json.optString("emotion", "").trim()
                    if (emotion.isNotBlank()) onEmotionChanged(emotion)
                }
                "mcp" -> {
                    val payload = json.optJSONObject("payload") ?: return
                    val rpcResponse = XiaozhiMcpHandler.handleRpc(payload) { toolName, args ->
                        onExecuteMcpTool(toolName, args)
                    }
                    if (rpcResponse != null) {
                        val reply = JSONObject().apply {
                            if (sessionId.isNotBlank()) put("session_id", sessionId)
                            put("type", "mcp")
                            put("payload", rpcResponse)
                        }
                        ws.send(reply.toString())
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore malformed non-fatal server events.
        }
    }

    private fun initPlayback(sampleRate: Int) {
        synchronized(playbackLock) {
            releasePlaybackLocked()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val frameBytes = (sampleRate * serverFrameDurationMs / 1000) * 2
            val bufSize = maxOf(minBuf, frameBytes * 4)

            opusDecoder = OpusDecoder(sampleRate, 1)
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            audioTrack?.play()
        }
    }

    private fun playOpusPacket(opusBytes: ByteArray) {
        if (opusBytes.isEmpty()) return
        synchronized(playbackLock) {
            if (opusDecoder == null || audioTrack == null) {
                initPlayback(serverSampleRate)
            }
            val dec = opusDecoder ?: return
            val track = audioTrack ?: return
            try {
                // Allocate max 120ms PCM buffer so 20ms/40ms/60ms server frames all decode safely.
                val maxSamples = (serverSampleRate * 120) / 1000
                val pcmOut = ShortArray(maxSamples)
                val decodedSamples = dec.decode(opusBytes, 0, opusBytes.size, pcmOut, 0, maxSamples, false)
                if (decodedSamples > 0) {
                    track.write(pcmOut, 0, decodedSamples)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun stopAudioResources() {
        synchronized(playbackLock) {
            releasePlaybackLocked()
        }
    }

    private fun releasePlaybackLocked() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        opusDecoder = null
    }

    companion object {
        private const val CAPTURE_SAMPLE_RATE = 16000
        private const val CAPTURE_FRAME_MS = 60
    }
}
