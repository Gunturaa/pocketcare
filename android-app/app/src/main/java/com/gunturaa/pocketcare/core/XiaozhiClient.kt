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
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Native Xiaozhi AI WebSocket + Pure-Java Opus Audio + Device-Side MCP Client.
 *
 * Key audio & UX guarantees:
 * - Uses VOICE_RECOGNITION / MIC (never VOICE_COMMUNICATION) so Android stays in normal media mode
 *   and never mutes YouTube/Spotify audio.
 * - Automatically pauses AudioTrack when idle so external music apps have clean audio output.
 * - Immediately stops recording when server starts TTS so "Mulai Bicara" and "Bicara Lagi" never
 *   get stuck behind a stale isRecording flag.
 * - Runs recorder start/stop and MCP tools off the UI and OkHttp reader threads.
 */
class XiaozhiClient(
    private val onStateChanged: (XiaozhiState) -> Unit,
    private val onEmotionChanged: (String) -> Unit,
    private val onTranscript: (isUser: Boolean, text: String, tag: String?) -> Unit,
    private val onError: (String) -> Unit,
    private val onExecuteMcpTool: (name: String, args: JSONObject) -> Pair<Boolean, String>,
    private val onRefreshConfig: (() -> XiaozhiConfig?)? = null
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val controlExecutor = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "PocketCare-Xiaozhi-Ctrl").apply { isDaemon = true }
    }
    private val mcpExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "PocketCare-Xiaozhi-MCP").apply { isDaemon = true }
    }

    private val socketLock = Any()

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

    @Volatile
    private var reconnectFuture: ScheduledFuture<*>? = null

    private val shouldStayConnected = AtomicBoolean(false)
    private val isHelloCompleted = AtomicBoolean(false)
    private val reconnectAttempt = AtomicInteger(0)

    private val recordLock = Any()
    private val isRecording = AtomicBoolean(false)

    @Volatile
    private var activeRecorder: AudioRecord? = null

    @Volatile
    private var recordThread: Thread? = null

    private val audioQueue = LinkedBlockingQueue<ByteArray>(256)
    private val isPlaybackRunning = AtomicBoolean(false)
    private var playbackThread: Thread? = null

    @Volatile
    private var serverSampleRate: Int = 24000

    @Volatile
    private var serverFrameDurationMs: Int = 60

    fun isConnected(): Boolean = synchronized(socketLock) { webSocket != null } && isHelloCompleted.get()

    fun isRecordingNow(): Boolean = isRecording.get()

    fun connect(
        config: XiaozhiConfig,
        startListeningOnReady: Boolean = false,
        sendTextOnReady: String? = null
    ) {
        cancelScheduledReconnect()
        closeCurrentSocketOnly()
        lastConfig = config
        shouldStayConnected.set(true)
        reconnectAttempt.set(0)
        pendingStartListeningAfterHello = startListeningOnReady
        pendingTextAfterHello = sendTextOnReady
        openSocket(config)
    }

    private fun openSocket(config: XiaozhiConfig) {
        isHelloCompleted.set(false)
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

        val listener = object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val isCurrent = synchronized(socketLock) { ws === webSocket }
                if (!isCurrent) {
                    ws.close(1000, "Stale socket")
                    return
                }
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
                if (!synchronized(socketLock) { ws === webSocket }) return
                handleServerJson(ws, text)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                if (!synchronized(socketLock) { ws === webSocket }) return
                val packet = bytes.toByteArray()
                if (packet.isNotEmpty() && !audioQueue.offer(packet)) {
                    audioQueue.poll()
                    audioQueue.offer(packet)
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                val isCurrent = synchronized(socketLock) { ws === webSocket }
                if (!isCurrent) return
                Log.w(TAG, "WebSocket failure: ${t.message} (http=${response?.code})")
                handleActiveSocketDrop(
                    ws = ws,
                    reason = t.message.orEmpty().ifBlank { t.javaClass.simpleName },
                    httpCode = response?.code
                )
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                val isCurrent = synchronized(socketLock) { ws === webSocket }
                if (!isCurrent) return
                Log.d(TAG, "WebSocket closed ($code): $reason")
                handleActiveSocketDrop(ws = ws, reason = reason.ifBlank { "closed($code)" }, httpCode = null)
            }
        }

        synchronized(socketLock) {
            webSocket = http.newWebSocket(builder.build(), listener)
        }
    }

    private fun handleActiveSocketDrop(ws: WebSocket, reason: String, httpCode: Int?) {
        val cleared = synchronized(socketLock) {
            if (ws !== webSocket) {
                false
            } else {
                webSocket = null
                true
            }
        }
        if (!cleared) return
        stopListeningSync(sendStopEvent = false)
        stopPlaybackThread()
        isHelloCompleted.set(false)
        sessionId = ""

        if (!shouldStayConnected.get()) {
            onStateChanged(XiaozhiState.DISCONNECTED)
            return
        }

        val attempt = reconnectAttempt.incrementAndGet()
        if (attempt > MAX_RECONNECT_ATTEMPTS) {
            shouldStayConnected.set(false)
            onStateChanged(XiaozhiState.DISCONNECTED)
            val codeInfo = httpCode?.let { " (HTTP $it)" } ?: ""
            onError("Koneksi Xiaozhi terputus$codeInfo: $reason. Ketuk Hubungkan untuk mencoba lagi.")
            return
        }

        val delayMs = RECONNECT_DELAYS_MS[(attempt - 1).coerceAtMost(RECONNECT_DELAYS_MS.lastIndex)]
        Log.d(TAG, "Scheduling auto-reconnect #$attempt in ${delayMs}ms (reason=$reason)")
        onStateChanged(XiaozhiState.CONNECTING)

        cancelScheduledReconnect()
        val shouldRefreshOta = (httpCode == 401 || httpCode == 403) || attempt >= 2
        reconnectFuture = controlExecutor.schedule({
            if (!shouldStayConnected.get()) return@schedule
            var cfg = lastConfig
            if (shouldRefreshOta && onRefreshConfig != null) {
                val refreshed = try {
                    onRefreshConfig.invoke()
                } catch (_: Exception) {
                    null
                }
                if (refreshed != null && refreshed.wsUrl.isNotBlank()) {
                    cfg = refreshed
                    lastConfig = refreshed
                }
            }
            if (cfg != null && cfg.wsUrl.isNotBlank() && shouldStayConnected.get()) {
                openSocket(cfg)
            } else {
                shouldStayConnected.set(false)
                onStateChanged(XiaozhiState.DISCONNECTED)
            }
        }, delayMs, TimeUnit.MILLISECONDS)
    }

    private fun closeCurrentSocketOnly() {
        stopListeningSync(sendStopEvent = false)
        stopPlaybackThread()
        val oldWs = synchronized(socketLock) {
            val prev = webSocket
            webSocket = null
            prev
        }
        isHelloCompleted.set(false)
        sessionId = ""
        oldWs?.close(1000, "Replacing socket")
    }

    private fun cancelScheduledReconnect() {
        reconnectFuture?.cancel(false)
        reconnectFuture = null
    }

    fun disconnect(silent: Boolean = false) {
        shouldStayConnected.set(false)
        cancelScheduledReconnect()
        pendingStartListeningAfterHello = false
        pendingTextAfterHello = null
        closeCurrentSocketOnly()
        if (!silent) {
            onStateChanged(XiaozhiState.DISCONNECTED)
        }
    }

    fun prepareForExternalMedia() {
        audioQueue.clear()
        stopListening(sendStopEvent = false)
        abortSpeaking()
    }

    fun shutdown() {
        disconnect(silent = true)
        controlExecutor.shutdownNow()
        mcpExecutor.shutdownNow()
    }

    @SuppressLint("MissingPermission")
    fun startListening() {
        controlExecutor.execute {
            startListeningInternal()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startListeningInternal() {
        val ws = synchronized(socketLock) { webSocket }
        if (ws == null || !isHelloCompleted.get()) {
            pendingStartListeningAfterHello = true
            if (ws == null) {
                val cfg = lastConfig
                if (cfg != null && cfg.wsUrl.isNotBlank()) {
                    connect(cfg, startListeningOnReady = true)
                } else {
                    pendingStartListeningAfterHello = false
                    onError("Xiaozhi belum terhubung. Ketuk Hubungkan Xiaozhi terlebih dahulu.")
                }
            }
            return
        }

        // Always cleanly tear down any lingering recorder so Mulai Bicara / Bicara Lagi never gets stuck.
        if (isRecording.get() || recordThread?.isAlive == true) {
            stopListeningSync(sendStopEvent = false)
        }

        audioQueue.clear()
        sendAbortToServer(ws)

        val startMsg = JSONObject().apply {
            if (sessionId.isNotBlank()) put("session_id", sessionId)
            put("type", "listen")
            put("state", "start")
            put("mode", if (autoListenEnabled) "auto" else "manual")
        }
        ws.send(startMsg.toString())
        onStateChanged(XiaozhiState.LISTENING)

        synchronized(recordLock) {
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

                    recorder = createAudioRecorder(bufferBytes)
                    if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                        onError("Mikrofon tidak dapat diinisialisasi. Pastikan izin mikrofon aktif.")
                        isRecording.set(false)
                        if (isHelloCompleted.get()) onStateChanged(XiaozhiState.READY)
                        return@Thread
                    }
                    activeRecorder = recorder

                    val encoder = OpusEncoder(CAPTURE_SAMPLE_RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP).apply {
                        bitrate = 24000
                    }
                    val pcmFrame = ShortArray(frameSamples)
                    val opusOut = ByteArray(1275)

                    recorder.startRecording()
                    while (isRecording.get() && synchronized(socketLock) { webSocket === ws }) {
                        var offset = 0
                        while (offset < frameSamples && isRecording.get()) {
                            val read = recorder.read(pcmFrame, offset, frameSamples - offset)
                            if (read <= 0) break
                            offset += read
                        }
                        if (offset == frameSamples && isRecording.get() && synchronized(socketLock) { webSocket === ws }) {
                            val encodedLen = encoder.encode(pcmFrame, 0, frameSamples, opusOut, 0, opusOut.size)
                            if (encodedLen > 0) {
                                ws.send(opusOut.toByteString(0, encodedLen))
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (isRecording.get()) {
                        onError("Gagal streaming suara: ${e.message ?: e.javaClass.simpleName}")
                    }
                } finally {
                    isRecording.set(false)
                    activeRecorder = null
                    try {
                        recorder?.stop()
                    } catch (_: Exception) {
                    }
                    try {
                        recorder?.release()
                    } catch (_: Exception) {
                    }
                }
            }.apply {
                name = "PocketCare-Xiaozhi-Mic"
                start()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecorder(bufferBytes: Int): AudioRecord? {
        // VOICE_RECOGNITION and MIC keep Android in normal media audio mode so YouTube/Spotify audio plays cleanly.
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (src in sources) {
            try {
                val rec = AudioRecord(
                    src,
                    CAPTURE_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
                if (rec.state == AudioRecord.STATE_INITIALIZED) {
                    return rec
                }
                rec.release()
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun stopListening(sendStopEvent: Boolean = true) {
        controlExecutor.execute {
            stopListeningSync(sendStopEvent)
        }
    }

    private fun stopListeningSync(sendStopEvent: Boolean) {
        val wasRecording = isRecording.getAndSet(false)
        val rec = activeRecorder
        if (rec != null) {
            try {
                rec.stop()
            } catch (_: Exception) {
            }
        }
        val thread = synchronized(recordLock) {
            val t = recordThread
            recordThread = null
            t
        }
        if (thread != null && thread !== Thread.currentThread()) {
            try {
                thread.join(350)
            } catch (_: Exception) {
            }
        }

        if (sendStopEvent && wasRecording) {
            val stopMsg = JSONObject().apply {
                if (sessionId.isNotBlank()) put("session_id", sessionId)
                put("type", "listen")
                put("state", "stop")
            }
            synchronized(socketLock) { webSocket }?.send(stopMsg.toString())
            if (isHelloCompleted.get()) {
                onStateChanged(XiaozhiState.READY)
            }
        }
    }

    fun sendTextUtterance(text: String) {
        val ws = synchronized(socketLock) { webSocket }
        if (ws == null || !isHelloCompleted.get()) {
            pendingTextAfterHello = text
            if (ws == null) {
                val cfg = lastConfig
                if (cfg != null && cfg.wsUrl.isNotBlank()) {
                    connect(cfg, sendTextOnReady = text)
                }
            }
            return
        }
        audioQueue.clear()
        stopListening(sendStopEvent = false)
        sendAbortToServer(ws)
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
        stopListening(sendStopEvent = false)
        val ws = synchronized(socketLock) { webSocket } ?: return
        sendAbortToServer(ws)
    }

    private fun sendAbortToServer(ws: WebSocket) {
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
                    reconnectAttempt.set(0)
                    isHelloCompleted.set(true)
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
                        "start" -> {
                            // Server started replying: always stop mic so isRecording never blocks future taps.
                            if (isRecording.get()) {
                                stopListening(sendStopEvent = false)
                            }
                            onStateChanged(XiaozhiState.SPEAKING)
                        }
                        "sentence_start" -> {
                            if (isRecording.get()) {
                                stopListening(sendStopEvent = false)
                            }
                            onStateChanged(XiaozhiState.SPEAKING)
                            val text = json.optString("text", "").trim()
                            if (text.isNotBlank()) {
                                onTranscript(false, text, "Xiaozhi")
                            }
                        }
                        "stop" -> {
                            if (!isRecording.get()) {
                                onStateChanged(XiaozhiState.READY)
                                if (autoListenEnabled && synchronized(socketLock) { webSocket === ws }) {
                                    controlExecutor.schedule({
                                        if (autoListenEnabled && synchronized(socketLock) { webSocket === ws } && isHelloCompleted.get() && !isRecording.get()) {
                                            startListeningInternal()
                                        }
                                    }, 350, TimeUnit.MILLISECONDS)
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
                    val activeSid = sessionId
                    mcpExecutor.execute {
                        try {
                            val rpcResponse = XiaozhiMcpHandler.handleRpc(payload) { toolName, args ->
                                onExecuteMcpTool(toolName, args)
                            }
                            if (rpcResponse != null && synchronized(socketLock) { webSocket === ws }) {
                                val reply = JSONObject().apply {
                                    if (activeSid.isNotBlank()) put("session_id", activeSid)
                                    put("type", "mcp")
                                    put("payload", rpcResponse)
                                }
                                ws.send(reply.toString())
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "MCP execution failed: ${e.message}")
                        }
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
            var isTrackPlaying = false
            var idlePolls = 0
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

                while (isPlaybackRunning.get()) {
                    val packet = audioQueue.poll(150, TimeUnit.MILLISECONDS)
                    if (packet == null) {
                        if (isTrackPlaying) {
                            idlePolls++
                            // Pause AudioTrack after ~750ms of silence so YouTube/Spotify audio stays clean.
                            if (idlePolls >= 5) {
                                try {
                                    track.pause()
                                    track.flush()
                                } catch (_: Exception) {
                                }
                                isTrackPlaying = false
                                idlePolls = 0
                            }
                        }
                        continue
                    }
                    idlePolls = 0
                    if (!isTrackPlaying) {
                        track.play()
                        isTrackPlaying = true
                    }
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
                    track?.pause()
                    track?.flush()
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
        private const val MAX_RECONNECT_ATTEMPTS = 5
        private val RECONNECT_DELAYS_MS = longArrayOf(1200L, 2500L, 4000L, 6000L, 8000L)
    }
}
