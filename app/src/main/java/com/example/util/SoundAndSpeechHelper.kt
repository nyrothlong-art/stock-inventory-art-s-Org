package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

class SoundAndSpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val scope = CoroutineScope(Dispatchers.Default)

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    ttsReady = true
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    fun playSuccessBeep(muted: Boolean) {
        if (muted) return
        scope.launch {
            playDualTone(freq1 = 960.0, freq2 = 1380.0, durationMs = 75)
        }
    }

    fun playErrorBeep(muted: Boolean) {
        if (muted) return
        scope.launch {
            playDualTone(freq1 = 300.0, freq2 = 220.0, durationMs = 140)
        }
    }

    fun speakTracking(trackingCode: String, prefix: String, muted: Boolean) {
        if (muted || !ttsReady) return
        try {
            val spaced = trackingCode.takeLast(8).toCharArray().joinToString(" ")
            tts?.speak("$prefix $spaced", TextToSpeech.QUEUE_FLUSH, null, "scan_${System.currentTimeMillis()}")
        } catch (_: Exception) {
            // Ignore TTS hardware errors
        }
    }

    private fun playDualTone(freq1: Double, freq2: Double, durationMs: Int) {
        try {
            val sampleRate = 22050
            val samplesPerSegment = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(samplesPerSegment * 2)
            for (i in 0 until samplesPerSegment) {
                val env = if (i < 120) i / 120.0 else if (i > samplesPerSegment - 120) (samplesPerSegment - i) / 120.0 else 1.0
                buffer[i] = (sin(2.0 * PI * i * freq1 / sampleRate) * 12000 * env).toInt().toShort()
            }
            for (i in 0 until samplesPerSegment) {
                val env = if (i < 120) i / 120.0 else if (i > samplesPerSegment - 120) (samplesPerSegment - i) / 120.0 else 1.0
                buffer[samplesPerSegment + i] = (sin(2.0 * PI * i * freq2 / sampleRate) * 14000 * env).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((durationMs * 2 + 40).toLong())
            track.release()
        } catch (_: Exception) {
            // Safe fallback if audio device unavailable
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
