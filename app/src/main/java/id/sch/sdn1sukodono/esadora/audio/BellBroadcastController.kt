package id.sch.sdn1sukodono.esadora.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import id.sch.sdn1sukodono.esadora.data.BellAnnouncement
import id.sch.sdn1sukodono.esadora.data.BellType
import id.sch.sdn1sukodono.esadora.data.ScriptRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

interface BroadcastListener {
    fun onBroadcastStart(type: BellType, announcement: BellAnnouncement)
    fun onBroadcastPhaseText(phaseText: String)
    fun onEnterKineticPhase(words: List<String>)
    fun onKineticWordIndex(wordIndex: Int)
    fun onEnterOutroPhase()
    fun onBroadcastFinished(type: BellType, musicWasPlaying: Boolean)
}

class BellBroadcastController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val musicManager: UnifiedMusicManager,
    private val listener: BroadcastListener
) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var mp3Player: MediaPlayer? = null
    private var activeJob: Job? = null

    val isBroadcasting: Boolean
        get() = activeJob?.isActive == true

    fun start(type: BellType, dayOfWeek1To6: Int) {
        if (isBroadcasting) return
        val announcement = ScriptRepository.get(type, dayOfWeek1To6)

        activeJob = scope.launch {
            var musicWasPlaying = false
            requestTransientAudioFocus()
            try {
                listener.onBroadcastStart(type, announcement)

                if (musicManager.isPlaying()) {
                    listener.onBroadcastPhaseText("Meredupkan musik latar (3 detik)...")
                    musicWasPlaying = musicManager.fadeOutAndStop(3000L)
                }

                listener.onBroadcastPhaseText("Fase 1: Nada pembuka ESADORA...")
                ChimeSynthesizer.playOpeningChime()
                if (!isActive) return@launch

                val words = announcement.scriptText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                listener.onEnterKineticPhase(words)
                listener.onBroadcastPhaseText("Fase 2: Pengumuman Suara & Kinetic Typography...")

                playRawMp3WithKinetic(announcement, words)
            } finally {
                stopMp3Player()
                abandonAudioFocus()
                listener.onBroadcastFinished(type, musicWasPlaying)
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        stopMp3Player()
    }

    private suspend fun playRawMp3WithKinetic(
        announcement: BellAnnouncement,
        words: List<String>
    ) = suspendCancellableCoroutine<Unit> { cont ->
        val mp = MediaPlayer.create(context, announcement.mp3ResId)
        if (mp == null) {
            if (cont.isActive) cont.resume(Unit)
            return@suspendCancellableCoroutine
        }
        mp3Player = mp

        val mp3DurationMs = mp.duration.toLong().coerceAtLeast(10_000L)
        val voDurMs = announcement.voDurationMs
            .takeIf { it in 4_000L until mp3DurationMs }
            ?: (mp3DurationMs - 13_000L).coerceAtLeast(4_000L)

        val kineticJob = scope.launch {
            delay(700L)
            val perWordMs = (voDurMs / words.size.coerceAtLeast(1)).coerceAtLeast(160L)
            for (i in words.indices) {
                if (!isActive) break
                listener.onKineticWordIndex(i)
                delay(perWordMs)
            }
            if (isActive) {
                listener.onKineticWordIndex(words.size)
                listener.onEnterOutroPhase()
                listener.onBroadcastPhaseText("Fase 3: Musik penutup & apresiasi...")
            }
        }

        mp.setOnCompletionListener {
            kineticJob.cancel()
            if (cont.isActive) cont.resume(Unit)
        }
        mp.setOnErrorListener { _, _, _ ->
            kineticJob.cancel()
            if (cont.isActive) cont.resume(Unit)
            true
        }
        cont.invokeOnCancellation {
            kineticJob.cancel()
            stopMp3Player()
        }

        mp.setVolume(1.0f, 1.0f)
        mp.start()
    }

    private fun stopMp3Player() {
        try { mp3Player?.stop(); mp3Player?.release() } catch (_: Exception) {}
        mp3Player = null
    }

    private fun requestTransientAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        } catch (_: Exception) {}
    }

    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {}
    }
}
