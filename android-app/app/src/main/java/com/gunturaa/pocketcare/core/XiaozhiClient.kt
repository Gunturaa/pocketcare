package com.gunturaa.pocketcare.core

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import com.gunturaa.pocketcare.data.XiaozhiConfig
import com.gunturaa.pocketcare.data.XiaozhiState
import io.github.jaredmdobson.concentus.OpusApplication
import io.github.jaredmdobson.concentus.OpusDecoder
import io.github.jaredmdobson.concentus.OpusEncoder
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native Xiaozhi AI WebSocket + Pure-Java Opus Audio + Device-Side MCP Client.
 * Uses a dedicated audio playback queue thread so AudioTrack.write never blocks OkHttp ping/pong.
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
        .pingInterval(45, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var lastConfig: XiaozhiConfig? = null

    @Volatile
    private var sessionId: String = ""

    @Volatile
    var autoListenEnabled: Boolean = false

    @Volatile
    private var pendingStartListeningAfterHello: Boolean = false

    @Volatile
    private var pendingTextAfterHello: String? = null

    private val isRecording = AtomicBoolean(false)
    private var recordThread: Thread? = null

    private val audioQueue = LinkedBlockingQueue<ByteArray>(256)
    private val isPlaybackRunning = AtomicBoolean(false)
    private var playbackThread: Thread? = null

    @Volatile
    private var serverSampleRate: Int = 24000

    @Volatile
    private var serverFrameDurationMs: Int = 60

    fun isConnected(): Boolean = webSocket != null

    fun connect(
        config: XiaozhiConfig,
        startListeningOnReady: Boolean = false,
        sendTextOnReady: String? = null
    ) {
        disconnect(silent = true)
        lastConfig = config
        pendingStartListeningAfterHello = startListeningOnReady
        pendingTextAfterHello = sendTextOnReady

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
                Log.d(TAG, "WebSocket opened: $targetUrl")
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
                // Non-blocking enqueue so OkHttp's reader thread stays responsive for pong/JSON.
                val packet = bytes.toByteArray()
                if (packet.isNotEmpty() && !audioQueue.offer(packet)) {
                    audioQueue.poll()
                    audioQueue.offer(packet)
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "WebSocket failure: ${t.message}")
                stopListening(sendStopEvent = false)
                stopPlaybackThread()
                webSocket = null
                onStateChanged(XiaozhiState.DISCONNECTED)
                val msg = t.message.orEmpty()
                val isIdleDrop = msg.contains("pong", ignoreCase = true) ||
                    msg.contains("EOF", ignoreCase = true) ||
                    msg.contains("reset", ignoreCase = true)
                if (isIdleDrop) {
                    onError("Sesi Xiaozhi masuk mode istirahat. Ketuk Mulai Bicara atau Hubungkan untuk lanjut.")
                } else {
                    val codeInfo = response?.code?.let { " (HTTP $it)" } ?: ""
                    onError("Koneksi Xiaozhi terputus$codeInfo: ${msg.ifBlank { t.javaClass.simpleName }}")
                }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closed ($code): $reason")
                stopListening(sendStopEvent = false)
                stopPlaybackThread()
                webSocket = null
                onStateChanged(XiaozhiState.DISCONNECTED)
            }
        })
    }

    fun disconnect(silent: Boolean = false) {
        pendingStartListeningAfterHello = false
        pendingTextAfterHello = null
        stopListening(sendStopEvent = false)
        stopPlaybackThread()
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        sessionId = ""
        if (!silent) {
            onStateChanged(XiaozhiState.DISCONNECTED)
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening() {
        val ws = webSocket
        if (ws == null) {
            val cfg = lastConfig
            if (cfg != null && cfg.wsUrl.isNotBlank()) {
                connect(cfg, startListeningOnReady = true)
            } else {
                onError("Xiaozhi belum terhubung. Ketuk Hubungkan Xiaozhi terlebih dahulu.")
            }
            return
        }
        if (isRecording.get()) return

        audioQueue.clear()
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
                val frameSamples = CAPTURE_SAMPLE_RATE * CAPTURE_FRAME_MS / 1000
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
        val ws = webSocket
        if (ws == null) {
            val cfg = lastConfig
            if (cfg != null && cfg.wsUrl.isNotBlank()) {
                connect(cfg, sendTextOnReady = text)
            }
            return
        }
        audioQueue.clear()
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
        audioQueue.clear()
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
                    Log.d(TAG, "Server hello OK: rate=$serverSampleRate frameMs=$serverFrameDurationMs sid=$sessionId")
                    startPlaybackThread(serverSampleRate, serverFrameDurationMs)
                    onStateChanged(XiaozhiState.READY)

                    val queuedText = pendingTextAfterHello
                    pendingTextAfterHello = null
                    val shouldListen = pendingStartListeningAfterHello
                    pendingStartListeningAfterHello = false

                    if (!queuedText.isNullOrBlank()) {
                        sendTextUtterance(queuedText)
                    } else if (shouldListen) {
                        startListening()
                    }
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
                                onTranscript(false, text, "Xiaozhi")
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
        } catch (e: Exception) {
            Log.w(TAG, "Failed handling server JSON: ${e.message}")
        }
    }

    private fun startPlaybackThread(sampleRate: Int, frameDurationMs: Int) {
        stopPlaybackThread()
        audioQueue.clear()
        isPlaybackRunning.set(true)

        playbackThread = Thread {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val frameBytes = (sampleRate * frameDurationMs / 1000) * 2
                val bufSize = maxOf(minBuf, frameBytes * 4)

                val decoder = OpusDecoder(sampleRate, 1)
                val maxSamples = (sampleRate * 120) / 1000
                val pcmOut = ShortArray(maxSamples)

                track = AudioTrack.Builder()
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
                track.play()

                while (isPlaybackRunning.get()) {
                    val packet = audioQueue.poll(150, TimeUnit.MILLISECONDS) ?: continue
                    try {
                        val decodedSamples = decoder.decode(packet, 0, packet.size, pcmOut, 0, maxSamples, false)
                        if (decodedSamples > 0) {
                            track.write(pcmOut, 0, decodedSamples)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Opus decode error: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio playback init failed: ${e.message}")
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }.apply {
            name = "PocketCare-Xiaozhi-Speaker"
            start()
        }
    }

    private fun stopPlaybackThread() {
        isPlaybackRunning.set(false)
        audioQueue.clear()
        try {
            playbackThread?.join(500)
        } catch (_: Exception) {
        }
        playbackThread = null
    }

    companion object {
        private const val TAG = "PocketCareXiaozhi"
        private const val CAPTURE_SAMPLE_RATE = 16000
        private const val CAPTURE_FRAME_MS = 60
    }
}
