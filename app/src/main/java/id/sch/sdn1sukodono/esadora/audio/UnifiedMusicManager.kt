package id.sch.sdn1sukodono.esadora.audio

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import id.sch.sdn1sukodono.esadora.data.MusicCatalog
import id.sch.sdn1sukodono.esadora.data.MusicSourceType
import id.sch.sdn1sukodono.esadora.data.MusicTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/**
 * Mengelola pemutaran musik latar secara ringan:
 * - Streaming YouTube resmi melalui kotak mini 16:9 terisolasi (yt_player.html ~2.5 KB)
 * - Mode 100% Offline: Ambient Piano/Jazz & scan MP3 lokal di /Music/ESADORA/
 * - Fade-out halus tepat 3 detik lalu berhenti otomatis saat bel berbunyi
 */
class UnifiedMusicManager(
    private val context: Context,
    private val webView: WebView,
    private val scope: CoroutineScope,
    private val lastOpeningId: String,
    private val onStateChanged: (track: MusicTrack?, isPlaying: Boolean, statusText: String, isYouTube: Boolean) -> Unit,
    private val onTrackEnded: () -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var allYoutubeTracks: List<MusicTrack> = emptyList()
    private var offlineTracks: List<MusicTrack> = emptyList()
    private var activeCategory: String = "pop"
    private var visibleQueue: List<MusicTrack> = emptyList()

    private var currentTrack: MusicTrack? = null
    private var volumePct: Int = 65
    private var currentGain: Float = 0.65f

    private var ytPlaying: Boolean = false
    private var offlinePlaying: Boolean = false
    private var consecutiveYtErrors: Int = 0
    private var ytFadeDeferred: CompletableDeferred<Boolean>? = null

    private var mediaPlayer: MediaPlayer? = null
    private var ambientJob: Job? = null
    private var ambientTrack: AudioTrack? = null

    init {
        initCatalog()
        setupMiniYouTubeWebView()
    }

    private fun initCatalog() {
        val shuffled = MusicCatalog.youtubeTracks.shuffled().toMutableList()
        if (shuffled.size > 1 && shuffled[0].id == lastOpeningId) {
            val swap = 1 + (Math.random() * (shuffled.size - 1)).toInt()
            val tmp = shuffled[0]
            shuffled[0] = shuffled[swap]
            shuffled[swap] = tmp
        }
        allYoutubeTracks = shuffled

        val off = mutableListOf(
            MusicTrack(
                id = "ambient_piano",
                title = "Warm Office Piano & Pad",
                subtitle = "Instrumental santai ruang guru",
                badge = "OFFLINE",
                category = "offline",
                sourceType = MusicSourceType.OFFLINE_AMBIENT,
                ambientProfile = 0
            ),
            MusicTrack(
                id = "ambient_jazz",
                title = "Cozy Cafe Chord Ambience",
                subtitle = "Nuansa jazz lembut fokus kerja",
                badge = "OFFLINE",
                category = "offline",
                sourceType = MusicSourceType.OFFLINE_AMBIENT,
                ambientProfile = 1
            )
        )

        try {
            val musicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                "ESADORA"
            )
            if (musicDir.exists() && musicDir.isDirectory) {
                musicDir.listFiles { f ->
                    f.isFile && (f.name.endsWith(".mp3", true) || f.name.endsWith(".m4a", true))
                }?.sortedBy { it.name }?.forEach { file ->
                    off.add(
                        MusicTrack(
                            id = "local_${file.name}",
                            title = file.nameWithoutExtension,
                            subtitle = "Lagu Lokal (/Music/ESADORA)",
                            badge = "LOKAL",
                            category = "offline",
                            sourceType = MusicSourceType.LOCAL_FILE,
                            uriOrId = file.absolutePath
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
        offlineTracks = off
        setCategory("pop")
        currentTrack = visibleQueue.firstOrNull() ?: allYoutubeTracks.firstOrNull()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupMiniYouTubeWebView() {
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()

        webView.setBackgroundColor(Color.parseColor("#040711"))
        webView.isFocusable = false
        webView.isFocusableInTouchMode = false

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        webView.addJavascriptInterface(YtJsBridge(), "AndroidYT")
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }
        }
        webView.webChromeClient = WebChromeClient()
        webView.loadUrl("https://appassets.androidplatform.net/assets/yt_player.html")
    }

    fun setCategory(cat: String): List<MusicTrack> {
        activeCategory = cat
        visibleQueue = when (cat) {
            "all" -> allYoutubeTracks
            "offline" -> offlineTracks
            else -> allYoutubeTracks.filter { it.category == cat }
        }
        return visibleQueue
    }

    fun getActiveCategory(): String = activeCategory
    fun getVisibleQueue(): List<MusicTrack> = visibleQueue
    fun getCurrentTrack(): MusicTrack? = currentTrack
    fun getCurrentIndexInVisible(): Int = visibleQueue.indexOfFirst { it.id == currentTrack?.id }
    fun isPlaying(): Boolean = ytPlaying || offlinePlaying
    fun getVolumePct(): Int = volumePct

    fun reshuffleVisible(): List<MusicTrack> {
        if (activeCategory == "offline") return visibleQueue
        allYoutubeTracks = allYoutubeTracks.shuffled()
        return setCategory(activeCategory)
    }

    fun setVolumePct(pct: Int) {
        volumePct = pct.coerceIn(0, 100)
        applyOfflineGain(volumePct / 100f)
        evalJs("window.ytSetVolume && window.ytSetVolume($volumePct);")
    }

    fun cueInitialTrack() {
        val first = currentTrack ?: return
        if (first.sourceType == MusicSourceType.YOUTUBE_VIDEO || first.sourceType == MusicSourceType.YOUTUBE_PLAYLIST) {
            val typeStr = if (first.sourceType == MusicSourceType.YOUTUBE_PLAYLIST) "playlist" else "video"
            evalJs("window.ytLoad && window.ytLoad(${JSONObject.quote(first.uriOrId)}, '$typeStr', false, $volumePct);")
            onStateChanged(first, false, "SIAP (TEKAN ▶)", true)
        }
    }

    fun playTrack(track: MusicTrack) {
        currentTrack = track
        consecutiveYtErrors = 0
        when (track.sourceType) {
            MusicSourceType.YOUTUBE_VIDEO, MusicSourceType.YOUTUBE_PLAYLIST -> {
                stopOfflineInternal()
                val typeStr = if (track.sourceType == MusicSourceType.YOUTUBE_PLAYLIST) "playlist" else "video"
                onStateChanged(track, true, "MEMUAT YT...", true)
                evalJs("window.ytLoad && window.ytLoad(${JSONObject.quote(track.uriOrId)}, '$typeStr', true, $volumePct);")
            }
            MusicSourceType.OFFLINE_AMBIENT -> {
                stopYouTubeInternal()
                startOfflineAmbient(track)
            }
            MusicSourceType.LOCAL_FILE -> {
                stopYouTubeInternal()
                startLocalMediaPlayer(track)
            }
        }
    }

    fun playVisibleIndex(index: Int) {
        if (visibleQueue.isEmpty()) return
        val safeIdx = ((index % visibleQueue.size) + visibleQueue.size) % visibleQueue.size
        playTrack(visibleQueue[safeIdx])
    }

    fun togglePlayPause() {
        val tr = currentTrack ?: visibleQueue.firstOrNull() ?: return
        if (tr.sourceType == MusicSourceType.YOUTUBE_VIDEO || tr.sourceType == MusicSourceType.YOUTUBE_PLAYLIST) {
            if (ytPlaying) {
                evalJs("window.ytPause && window.ytPause();")
                ytPlaying = false
                onStateChanged(tr, false, "JEDA", true)
            } else {
                playTrack(tr)
            }
        } else {
            if (offlinePlaying) {
                stopOfflineInternal()
                onStateChanged(tr, false, "JEDA", false)
            } else {
                playTrack(tr)
            }
        }
    }

    fun next() {
        if (visibleQueue.isEmpty()) return
        val idx = getCurrentIndexInVisible()
        val nextIdx = if (idx < 0) 0 else (idx + 1) % visibleQueue.size
        playTrack(visibleQueue[nextIdx])
    }

    fun prev() {
        if (visibleQueue.isEmpty()) return
        val idx = getCurrentIndexInVisible()
        val prevIdx = if (idx <= 0) visibleQueue.lastIndex else idx - 1
        playTrack(visibleQueue[prevIdx])
    }

    suspend fun fadeOutAndStop(durationMs: Long = 3000L): Boolean {
        if (ytPlaying) {
            val deferred = CompletableDeferred<Boolean>()
            ytFadeDeferred = deferred
            evalJs("window.ytFadeOutAndStop && window.ytFadeOutAndStop($durationMs);")
            val faded = withTimeoutOrNull(durationMs + 700L) { deferred.await() } ?: true
            ytFadeDeferred = null
            ytPlaying = false
            withContext(Dispatchers.Main) {
                onStateChanged(currentTrack, false, "BERHENTI", true)
            }
            return faded
        }
        if (offlinePlaying) {
            val startGain = currentGain
            val steps = 30
            val stepDelay = (durationMs / steps).coerceAtLeast(20L)
            for (i in 1..steps) {
                val ratio = 1f - (i.toFloat() / steps.toFloat())
                applyOfflineGain(startGain * ratio)
                delay(stepDelay)
            }
            withContext(Dispatchers.Main) {
                stopOfflineInternal()
                applyOfflineGain(volumePct / 100f)
                onStateChanged(currentTrack, false, "BERHENTI", false)
            }
            return true
        }
        return false
    }

    private fun stopYouTubeInternal() {
        ytPlaying = false
        evalJs("window.ytStop && window.ytStop();")
    }

    private fun evalJs(js: String) {
        mainHandler.post {
            try {
                webView.evaluateJavascript(js, null)
            } catch (_: Exception) {
            }
        }
    }

    private fun applyOfflineGain(gain: Float) {
        currentGain = gain.coerceIn(0f, 1f)
        try { mediaPlayer?.setVolume(currentGain, currentGain) } catch (_: Exception) {}
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                ambientTrack?.setVolume(currentGain)
            }
        } catch (_: Exception) {}
    }

    private fun startLocalMediaPlayer(track: MusicTrack) {
        onStateChanged(track, false, "MEMUAT...", false)
        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
            }
            mp.setDataSource(track.uriOrId)
            mp.setOnPreparedListener {
                it.setVolume(currentGain, currentGain)
                it.start()
                offlinePlaying = true
                onStateChanged(track, true, "DIPUTAR (LOKAL)", false)
            }
            mp.setOnCompletionListener {
                offlinePlaying = false
                onTrackEnded()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopOfflineInternal()
                onStateChanged(track, false, "GAGAL", false)
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            stopOfflineInternal()
            onStateChanged(track, false, "GAGAL", false)
        }
    }

    private fun startOfflineAmbient(track: MusicTrack) {
        offlinePlaying = true
        onStateChanged(track, true, "DIPUTAR (OFFLINE)", false)
        ambientJob = scope.launch(Dispatchers.IO) {
            val sr = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val at = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    AudioManager.STREAM_MUSIC, sr,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2, AudioTrack.MODE_STREAM
                )
            }

            ambientTrack = at
            applyOfflineGain(volumePct / 100f)

            val chords = if (track.ambientProfile == 0) {
                listOf(
                    doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                    doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                    doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                    doubleArrayOf(196.00, 246.94, 293.66, 392.00)
                )
            } else {
                listOf(
                    doubleArrayOf(293.66, 349.23, 440.00, 523.25),
                    doubleArrayOf(196.00, 246.94, 349.23, 440.00),
                    doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                    doubleArrayOf(220.00, 261.63, 329.63, 493.88)
                )
            }

            val chunkSamples = 2048
            val buf = ShortArray(chunkSamples)
            var cursor = 0L
            val chordSec = 5.5

            try {
                at.play()
                while (isActive && offlinePlaying) {
                    for (i in 0 until chunkSamples) {
                        val t = (cursor + i).toDouble() / sr
                        val idx = ((t / chordSec).toInt()) % chords.size
                        val localT = t % chordSec
                        val env = sin(PI * (localT / chordSec)).coerceIn(0.0, 1.0)
                        val notes = chords[idx]
                        var sum = 0.0
                        for (n in notes) sum += sin(2.0 * PI * n * t)
                        val sample = (sum / notes.size) * env * 0.24 * currentGain
                        buf[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                    }
                    cursor += chunkSamples
                    at.write(buf, 0, buf.size)
                }
            } catch (_: Exception) {
            } finally {
                try { at.stop(); at.release() } catch (_: Exception) {}
                if (ambientTrack === at) ambientTrack = null
            }
        }
    }

    private fun stopOfflineInternal() {
        offlinePlaying = false
        ambientJob?.cancel()
        ambientJob = null
        try { ambientTrack?.stop(); ambientTrack?.release() } catch (_: Exception) {}
        ambientTrack = null
        try { mediaPlayer?.stop(); mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
    }

    fun release() {
        stopOfflineInternal()
        stopYouTubeInternal()
    }

    inner class YtJsBridge {
        @JavascriptInterface
        fun onReady() {
            mainHandler.post { cueInitialTrack() }
        }

        @JavascriptInterface
        fun onStateChange(stateCode: Int) {
            mainHandler.post {
                when (stateCode) {
                    1 -> { // PLAYING
                        ytPlaying = true
                        consecutiveYtErrors = 0
                        onStateChanged(currentTrack, true, "YOUTUBE LIVE", true)
                    }
                    2 -> { // PAUSED
                        ytPlaying = false
                        onStateChanged(currentTrack, false, "JEDA", true)
                    }
                    3 -> { // BUFFERING
                        onStateChanged(currentTrack, true, "BUFFERING...", true)
                    }
                    0 -> { // ENDED
                        ytPlaying = false
                        onTrackEnded()
                    }
                }
            }
        }

        @JavascriptInterface
        fun onError(errorCode: Int) {
            mainHandler.post {
                ytPlaying = false
                consecutiveYtErrors++
                if (consecutiveYtErrors <= 3 && visibleQueue.size > 1 && activeCategory != "offline") {
                    onStateChanged(currentTrack, false, "GANTI TRACK...", true)
                    next()
                } else {
                    onStateChanged(currentTrack, false, "OFFLINE / ERR $errorCode", true)
                }
            }
        }

        @JavascriptInterface
        fun onFadeDone(wasPlaying: Boolean) {
            ytFadeDeferred?.complete(wasPlaying)
        }
    }
}
