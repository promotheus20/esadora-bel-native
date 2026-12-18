package id.sch.sdn1sukodono.esadora.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object ChimeSynthesizer {

    private const val SAMPLE_RATE = 44100

    suspend fun playOpeningChime() = withContext(Dispatchers.IO) {
        val notes = listOf(
            Pair(659.25, 0.00), // E5
            Pair(523.25, 0.42), // C5
            Pair(587.33, 0.84), // D5
            Pair(392.00, 1.28)  // G4
        )
        val totalSeconds = 2.95
        val totalSamples = (SAMPLE_RATE * totalSeconds).toInt()
        val pcm = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            if (!isActive) return@withContext
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((freq, startSec) in notes) {
                val dt = t - startSec
                if (dt >= 0.0 && dt < 1.65) {
                    val attack = if (dt < 0.018) dt / 0.018 else 1.0
                    val decay = exp(-2.8 * dt)
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val harmonic2 = 0.22 * sin(2.0 * PI * (freq * 2.0) * dt) * exp(-4.5 * dt)
                    val harmonic3 = 0.06 * sin(2.0 * PI * (freq * 3.0) * dt) * exp(-7.0 * dt)
                    mix += (fundamental + harmonic2 + harmonic3) * attack * decay * 0.42
                }
            }
            pcm[i] = (mix.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }

        val byteSize = pcm.size * 2
        val track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        } else {
            @Suppress("DEPRECATION")
            AudioTrack(
                AudioManager.STREAM_MUSIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                byteSize,
                AudioTrack.MODE_STATIC
            )
        }

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val startMs = System.currentTimeMillis()
            val durMs = (totalSeconds * 1000).toLong()
            while (isActive && System.currentTimeMillis() - startMs < durMs) {
                Thread.sleep(50)
            }
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
