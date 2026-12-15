package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class PinoyAudioEngine(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sfxSemaphore = Semaphore(permits = 3)
    private var musicJob: Job? = null
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var voiceEnabled: Boolean = true

    private val sampleRate = 22050

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val filResult = tts?.setLanguage(Locale.forLanguageTag("fil-PH"))
                    if (filResult == TextToSpeech.LANG_MISSING_DATA ||
                        filResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        tts?.setLanguage(Locale.US)
                    }
                    tts?.setPitch(1.08f)
                    tts?.setSpeechRate(1.12f)
                    ttsReady = true
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    fun startRondallaMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            } ?: return@launch

            try {
                track.play()
                // Upbeat 90s Pinoy Rondalla / OPM arcade chord progression (C - G - Am - F)
                val bandurriaNotes = doubleArrayOf(
                    523.25, 659.25, 783.99, 659.25, 1046.50, 783.99, 659.25, 523.25,
                    392.00, 493.88, 587.33, 783.99, 587.33, 493.88, 587.33, 783.99,
                    440.00, 523.25, 659.25, 880.00, 659.25, 523.25, 659.25, 880.00,
                    349.23, 440.00, 523.25, 698.46, 523.25, 440.00, 587.33, 659.25
                )
                val bassNotes = doubleArrayOf(
                    130.81, 130.81, 196.00, 196.00,
                    98.00, 98.00, 146.83, 146.83,
                    110.00, 110.00, 164.81, 164.81,
                    87.31, 87.31, 130.81, 130.81
                )

                val stepSamples = (sampleRate * 0.145).toInt()
                val buffer = ShortArray(stepSamples)
                var stepIndex = 0

                while (isActive && musicEnabled) {
                    val melodyFreq = bandurriaNotes[stepIndex % bandurriaNotes.size]
                    val bassFreq = bassNotes[(stepIndex / 2) % bassNotes.size]
                    val isTremolo = stepIndex % 4 == 0

                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-t * if (isTremolo) 9.0 else 13.0)
                        // Bandurria plucked harmonic timbre
                        val pluck = (sin(2.0 * PI * melodyFreq * t) +
                            0.45 * sin(2.0 * PI * melodyFreq * 2.0 * t) +
                            0.20 * sin(2.0 * PI * melodyFreq * 3.0 * t)) * env
                        // Guitarron / Laud warm bass
                        val bassEnv = exp(-t * 5.0)
                        val bass = sin(2.0 * PI * bassFreq * t) * bassEnv * 0.55
                        val sample = ((pluck * 0.20 + bass * 0.16) * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = sample.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                    stepIndex++
                }
            } catch (_: Exception) {
                // Ignore audio hardware interruptions gracefully
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stopRondallaMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playCoinSfx() {
        if (!sfxEnabled) return
        playSweepTone(startFreq = 880.0, endFreq = 1320.0, durationMs = 75, volume = 0.25)
    }

    fun playJumpSfx() {
        if (!sfxEnabled) return
        playSweepTone(startFreq = 260.0, endFreq = 580.0, durationMs = 110, volume = 0.28)
    }

    fun playSlideSfx() {
        if (!sfxEnabled) return
        playSweepTone(startFreq = 420.0, endFreq = 190.0, durationMs = 110, volume = 0.22)
    }

    fun playPowerUpSfx() {
        if (!sfxEnabled) return
        scope.launch {
            playToneBlocking(523.25, 70, 0.28)
            playToneBlocking(659.25, 70, 0.28)
            playToneBlocking(783.99, 110, 0.30)
        }
    }

    fun playTsinelasThrowSfx() {
        if (!sfxEnabled) return
        playSweepTone(startFreq = 680.0, endFreq = 320.0, durationMs = 95, volume = 0.28)
    }

    fun playAgikSfx() {
        if (!sfxEnabled) return
        scope.launch {
            playSweepBlocking(startFreq = 740.0, endFreq = 290.0, durationMs = 150, volume = 0.36)
            playToneBlocking(440.0, 90, 0.28)
        }
        speakLine("Agik!", interrupt = true)
    }

    fun playGameOverAgikSfx() {
        if (sfxEnabled) {
            scope.launch {
                playSweepBlocking(startFreq = 780.0, endFreq = 220.0, durationMs = 180, volume = 0.40)
                playToneBlocking(330.0, 120, 0.32)
            }
        }
        speakLine("Agik! Ginagawa moooh!", interrupt = true)
    }

    fun playStumbleSfx() {
        if (!sfxEnabled) return
        playSweepTone(startFreq = 240.0, endFreq = 110.0, durationMs = 210, volume = 0.34)
    }

    fun playBossDefeatedSfx() {
        if (!sfxEnabled) return
        scope.launch {
            playToneBlocking(523.25, 90, 0.32)
            playToneBlocking(659.25, 90, 0.32)
            playToneBlocking(783.99, 90, 0.32)
            playToneBlocking(1046.50, 200, 0.35)
        }
    }

    fun speakLine(line: String, interrupt: Boolean = false) {
        if (!voiceEnabled || !ttsReady) return
        try {
            val mode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(line, mode, null, "bayani_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    private fun playSweepTone(startFreq: Double, endFreq: Double, durationMs: Int, volume: Double) {
        scope.launch {
            playSweepBlocking(startFreq, endFreq, durationMs, volume)
        }
    }

    private fun playToneBlocking(freq: Double, durationMs: Int, volume: Double) {
        playSweepBlocking(freq, freq, durationMs, volume)
    }

    private fun playSweepBlocking(startFreq: Double, endFreq: Double, durationMs: Int, volume: Double) {
        if (!sfxSemaphore.tryAcquire()) return
        try {
            val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(256)
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val progress = i.toDouble() / count
                val freq = startFreq + (endFreq - startFreq) * progress
                phase += 2.0 * PI * freq / sampleRate
                val env = 1.0 - progress * 0.75
                val v = (sin(phase) * env * volume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = v.toShort()
            }
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(pcm.size * 2)
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (_: Exception) {
                null
            } ?: return

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 25L)
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        } finally {
            sfxSemaphore.release()
        }
    }

    fun release() {
        stopRondallaMusic()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        scope.cancel()
    }
}
