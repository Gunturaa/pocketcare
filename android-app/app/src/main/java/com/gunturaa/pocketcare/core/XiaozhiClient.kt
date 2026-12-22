package com.gunturaa.pocketcare.core

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.SystemClock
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
import java.util.concurrent.atomic.AtomicLong

/**
 * Native Xiaozhi AI WebSocket + Pure-Java Opus Audio + Device-Side MCP Client.
 *
 * v1.5.1 fixes:
 * - Session-scoped recording ID prevents stale recordThread finally blocks from killing new recordings.
 * - Grace window after user-initiated startListening ignores in-flight TTS frames from prior turn so
 *   "Bicara Lagi" never snaps back to SPEAKING.
 * - Full AudioSource fallback chain (VOICE_RECOGNITION -> MIC -> DEFAULT -> VOICE_COMMUNICATION) so
 *   both physical Android phones and Waydroid initialize cleanly.
 * - Checks ws.send() return value and auto-reconnects on dead sockets instead of silently dropping taps.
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
        .dns(XiaozhiDnsResolver)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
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

    @Volatile
    private var helloTimeoutFuture: ScheduledFuture<*>? = null

    private val shouldStayConnected = AtomicBoolean(false)
    private val isHelloCompleted = AtomicBoolean(false)
    private val reconnectAttempt = AtomicInteger(0)

    private val recordLock = Any()
    private val isRecording = AtomicBoolean(false)
    private val recordingSessionCounter = AtomicLong(0L)
    private val listenStartedAtMs = AtomicLong(0L)
    private val dropIncomingAudioUntilMs = AtomicLong(0L)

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

    fun connect(
        config: XiaozhiConfig,
        startListeningOnReady: Boolean = false,
        sendTextOnReady: String? = null
    ) {
        cancelScheduledReconnect()
        cancelHelloTimeout()
        closeCurrentSocketOnly()
        try {
            http.connectionPool.evictAll()
        } catch (_: Exception) {
        }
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
                if (SystemClock.elapsedRealtime() < dropIncomingAudioUntilMs.get()) return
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
        scheduleHelloTimeout()
    }

    private fun scheduleHelloTimeout() {
        cancelHelloTimeout()
        helloTimeoutFuture = controlExecutor.schedule({
            val stuckWs = synchronized(socketLock) { webSocket }
            if (stuckWs != null && !isHelloCompleted.get()) {
                Log.w(TAG, "Hello handshake timeout (10s) - cancelling stuck socket")
                try {
                    http.connectionPool.evictAll()
                } catch (_: Exception) {
                }
                stuckWs.cancel()
                handleActiveSocketDrop(
                    ws = stuckWs,
                    reason = "Waktu sambung habis (cek koneksi / matikan Tailscale DNS)",
                    httpCode = null
                )
            }
        }, 10, TimeUnit.SECONDS)
    }

    private fun cancelHelloTimeout() {
        helloTimeoutFuture?.cancel(false)
        helloTimeoutFuture = null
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
        cancelHelloTimeout()
        pendingStartListeningAfterHello = false
        pendingTextAfterHello = null
        closeCurrentSocketOnly()
        try {
            http.connectionPool.evictAll()
        } catch (_: Exception) {
        }
        if (!silent) {
            onStateChanged(XiaozhiState.DISCONNECTED)
        }
    }

    fun prepareForExternalMedia() {
        audioQueue.clear()
        dropIncomingAudioUntilMs.set(SystemClock.elapsedRealtime() + 600L)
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

        // Wait cleanly for any previous recorder to release hardware mic before opening a new one.
        stopListeningSync(sendStopEvent = false)

        val now = SystemClock.elapsedRealtime()
        listenStartedAtMs.set(now)
        dropIncomingAudioUntilMs.set(now + 450L)
        audioQueue.clear()
        sendAbortToServer(ws)

        val startMsg = JSONObject().apply {
            if (sessionId.isNotBlank()) put("session_id", sessionId)
            put("type", "listen")
            put("state", "start")
            put("mode", if (autoListenEnabled) "auto" else "manual")
        }
        val sent = ws.send(startMsg.toString())
        if (!sent) {
            Log.w(TAG, "ws.send(listen/start) returned false; reconnecting immediately.")
            val cfg = lastConfig
            if (cfg != null && cfg.wsUrl.isNotBlank()) {
                connect(cfg, startListeningOnReady = true)
            } else {
                onError("Koneksi ke Xiaozhi terputus. Ketuk Hubungkan lagi.")
            }
            return
        }

        val mySessionId = recordingSessionCounter.incrementAndGet()
        isRecording.set(true)
        onStateChanged(XiaozhiState.LISTENING)

        val minBuf = AudioRecord.getMinBufferSize(
            CAPTURE_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val frameSamples = CAPTURE_SAMPLE_RATE * CAPTURE_FRAME_MS / 1000
        val bufferBytes = maxOf(minBuf, frameSamples * 4)

        val recorder = createAudioRecorder(bufferBytes)
        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            if (recordingSessionCounter.get() == mySessionId) {
                isRecording.set(false)
            }
            if (isHelloCompleted.get()) {
                onStateChanged(XiaozhiState.READY)
            }
            onError("Mikrofon tidak bisa dibuka. Pastikan izin mikrofon aktif dan tidak dipakai aplikasi lain.")
            return
        }

        synchronized(recordLock) {
            activeRecorder = recorder
            recordThread = Thread {
                try {
                    val encoder = OpusEncoder(CAPTURE_SAMPLE_RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP).apply {
                        bitrate = 24000
                    }
                    val pcmFrame = ShortArray(frameSamples)
                    val opusOut = ByteArray(1275)

                    recorder.startRecording()
                    while (isRecording.get() && recordingSessionCounter.get() == mySessionId && synchronized(socketLock) { webSocket === ws }) {
                        var offset = 0
                        while (offset < frameSamples && isRecording.get() && recordingSessionCounter.get() == mySessionId) {
                            val read = recorder.read(pcmFrame, offset, frameSamples - offset)
                            if (read <= 0) break
                            offset += read
                        }
                        if (offset == frameSamples && isRecording.get() && recordingSessionCounter.get() == mySessionId && synchronized(socketLock) { webSocket === ws }) {
                            val encodedLen = encoder.encode(pcmFrame, 0, frameSamples, opusOut, 0, opusOut.size)
                            if (encodedLen > 0) {
                                ws.send(opusOut.toByteString(0, encodedLen))
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (isRecording.get() && recordingSessionCounter.get() == mySessionId) {
                        onError("Gagal merekam suara: ${e.message ?: e.javaClass.simpleName}")
                    }
                } finally {
                    // Only touch shared flags if this thread still owns the current recording session.
                    if (recordingSessionCounter.get() == mySessionId) {
                        isRecording.set(false)
                        if (activeRecorder === recorder) {
                            activeRecorder = null
                        }
                    }
                    try {
                        recorder.stop()
                    } catch (_: Exception) {
                    }
                    try {
                        recorder.release()
                    } catch (_: Exception) {
                    }
                }
            }.apply {
                name = "PocketCare-Xiaozhi-Mic-$mySessionId"
                start()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecorder(bufferBytes: Int): AudioRecord? {
        // Prefer VOICE_RECOGNITION/MIC so Android keeps normal media audio for YouTube,
        // with DEFAULT and VOICE_COMMUNICATION as reliable fallbacks (including Waydroid).
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.DEFAULT,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION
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
                    Log.d(TAG, "AudioRecord initialized with source=$src")
                    return rec
                }
                rec.release()
            } catch (e: Exception) {
                Log.w(TAG, "AudioRecord source=$src failed: ${e.message}")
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
        recordingSessionCounter.incrementAndGet()
        isRecording.set(false)
        val rec = activeRecorder
        activeRecorder = null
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
                thread.join(800)
            } catch (_: Exception) {
            }
        }

        if (sendStopEvent) {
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
        if (!ws.send(msg.toString())) {
            val cfg = lastConfig
            if (cfg != null && cfg.wsUrl.isNotBlank()) {
                connect(cfg, sendTextOnReady = text)
            }
        }
    }

    fun abortSpeaking() {
        audioQueue.clear()
        dropIncomingAudioUntilMs.set(SystemClock.elapsedRealtime() + 450L)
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
                    cancelHelloTimeout()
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
                    val msSinceListenStart = SystemClock.elapsedRealtime() - listenStartedAtMs.get()
                    val inInterruptGrace = isRecording.get() && msSinceListenStart < INTERRUPT_GRACE_MS

                    when (state) {
                        "start" -> {
                            // Ignore late TTS frames from the previous turn right after tapping "Bicara Lagi".
                            if (inInterruptGrace) return
                            if (isRecording.get()) {
                                stopListening(sendStopEvent = false)
                            }
                            onStateChanged(XiaozhiState.SPEAKING)
                        }
                        "sentence_start" -> {
                            if (inInterruptGrace) return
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
        private const val INTERRUPT_GRACE_MS = 1200L
        private const val MAX_RECONNECT_ATTEMPTS = 5
        private val RECONNECT_DELAYS_MS = longArrayOf(1200L, 2500L, 4000L, 6000L, 8000L)
    }
}
