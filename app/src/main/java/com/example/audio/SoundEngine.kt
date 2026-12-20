package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM audio synthesizer: dynamic engine RPM, resonant tire screech
 * scaled by drift intensity, nitro swoosh, drift mini-turbo release chirp,
 * coin chime, boost pad zap, countdown beeps, crash burst, and finish fanfare.
 */
class SoundEngine {
    private val sampleRate = 22050
    @Volatile var enabled: Boolean = true
    @Volatile private var running = false
    private var audioThread: Thread? = null
    private var track: AudioTrack? = null

    @Volatile private var targetSpeedRatio = 0f
    @Volatile private var engineActive = false
    @Volatile private var drifting = false
    @Volatile private var driftIntensity = 0f
    @Volatile private var nitroActive = false

    @Volatile private var beepFreq = 0f
    @Volatile private var beepSamplesLeft = 0
    @Volatile private var coinSamplesLeft = 0
    @Volatile private var boostSamplesLeft = 0
    @Volatile private var chirpSamplesLeft = 0
    @Volatile private var crashSamplesLeft = 0
    @Volatile private var fanfareSamplesLeft = 0

    fun start() {
        if (running) return
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val audioTrack = try {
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
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            running = false
            return
        }

        track = audioTrack
        try {
            audioTrack.play()
        } catch (_: Exception) {
            release()
            return
        }

        audioThread = Thread({
            val bufSize = 512
            val buffer = ShortArray(bufSize)
            var phase1 = 0.0
            var phase2 = 0.0
            var screechPhase1 = 0.0
            var screechPhase2 = 0.0
            var beepPhase = 0.0
            var coinPhase = 0.0
            var boostPhase = 0.0
            var chirpPhase = 0.0
            var smoothedSpeed = 0f
            var smoothedDrift = 0f
            var prevNoise = 0f
            val rng = Random(42)

            while (running) {
                if (!enabled) {
                    buffer.fill(0)
                    try { audioTrack.write(buffer, 0, bufSize) } catch (_: Exception) { break }
                    continue
                }

                for (i in 0 until bufSize) {
                    var sample = 0f
                    smoothedSpeed += (targetSpeedRatio - smoothedSpeed) * 0.0022f
                    val targetD = if (drifting && engineActive) driftIntensity.coerceIn(0.3f, 1.0f) else 0f
                    smoothedDrift += (targetD - smoothedDrift) * 0.0045f

                    if (engineActive) {
                        val gearRatio = (smoothedSpeed * 3.4f) % 1.0f
                        val baseFreq = 56.0 + smoothedSpeed * 102.0 + gearRatio * 52.0 +
                            (if (nitroActive) 28.0 else 0.0) + (if (drifting) 16.0 else 0.0)
                        phase1 += (2.0 * PI * baseFreq) / sampleRate
                        phase2 += (2.0 * PI * baseFreq * 2.01) / sampleRate
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI
                        val engine = (sin(phase1) * 0.55 + sin(phase2) * 0.30 + sin(phase1 * 3.0) * 0.15).toFloat()
                        sample += engine * (0.075f + smoothedSpeed * 0.075f)
                    }

                    // Realistic resonant tire screech + rubber hiss during power-slides
                    if (smoothedDrift > 0.02f) {
                        val wobble = sin(screechPhase2 * 0.013) * 110.0
                        val sFreq = 1120.0 + smoothedSpeed * 420.0 + wobble
                        screechPhase1 += (2.0 * PI * sFreq) / sampleRate
                        screechPhase2 += (2.0 * PI * (sFreq * 1.49)) / sampleRate
                        if (screechPhase1 > 2.0 * PI) screechPhase1 -= 2.0 * PI
                        if (screechPhase2 > 2.0 * PI) screechPhase2 -= 2.0 * PI
                        val harmonic = (sin(screechPhase1) * 0.52 + sin(screechPhase2) * 0.28).toFloat()
                        val n = (rng.nextFloat() * 2f - 1f)
                        val hp = n - prevNoise * 0.78f
                        prevNoise = n
                        sample += (harmonic * 0.11f + hp * 0.065f) * smoothedDrift
                    }

                    if (nitroActive && engineActive) {
                        val n = (rng.nextFloat() * 2f - 1f)
                        prevNoise = prevNoise * 0.85f + n * 0.15f
                        sample += prevNoise * 0.14f
                    }

                    if (beepSamplesLeft > 0) {
                        val env = (beepSamplesLeft.toFloat() / (sampleRate * 0.22f)).coerceIn(0f, 1f)
                        beepPhase += (2.0 * PI * beepFreq) / sampleRate
                        sample += sin(beepPhase).toFloat() * 0.22f * env
                        beepSamplesLeft--
                    }

                    if (coinSamplesLeft > 0) {
                        val p = 1f - coinSamplesLeft.toFloat() / (sampleRate * 0.18f)
                        val freq = if (p < 0.4f) 880.0 else 1320.0
                        coinPhase += (2.0 * PI * freq) / sampleRate
                        sample += sin(coinPhase).toFloat() * 0.20f * (1f - p * 0.8f)
                        coinSamplesLeft--
                    }

                    if (boostSamplesLeft > 0) {
                        val p = 1f - boostSamplesLeft.toFloat() / (sampleRate * 0.28f)
                        val freq = 320.0 + p * 900.0
                        boostPhase += (2.0 * PI * freq) / sampleRate
                        sample += sin(boostPhase).toFloat() * 0.18f * (1f - p)
                        boostSamplesLeft--
                    }

                    if (chirpSamplesLeft > 0) {
                        val p = 1f - chirpSamplesLeft.toFloat() / (sampleRate * 0.16f)
                        val freq = 740.0 + p * 680.0
                        chirpPhase += (2.0 * PI * freq) / sampleRate
                        sample += sin(chirpPhase).toFloat() * 0.16f * (1f - p)
                        chirpSamplesLeft--
                    }

                    if (crashSamplesLeft > 0) {
                        val env = crashSamplesLeft.toFloat() / (sampleRate * 0.14f)
                        val n = (rng.nextFloat() * 2f - 1f)
                        sample += n * 0.22f * env
                        crashSamplesLeft--
                    }

                    if (fanfareSamplesLeft > 0) {
                        val total = sampleRate * 0.72f
                        val p = 1f - fanfareSamplesLeft.toFloat() / total
                        val freq = when {
                            p < 0.25f -> 523.25
                            p < 0.50f -> 659.25
                            p < 0.75f -> 783.99
                            else -> 1046.50
                        }
                        beepPhase += (2.0 * PI * freq) / sampleRate
                        sample += sin(beepPhase).toFloat() * 0.20f * (1f - p * 0.35f)
                        fanfareSamplesLeft--
                    }

                    val clamped = sample.coerceIn(-0.9f, 0.9f)
                    buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                try { audioTrack.write(buffer, 0, bufSize) } catch (_: Exception) { break }
            }
        }, "Apex3DSound").apply {
            isDaemon = true
            start()
        }
    }

    fun updateTelemetry(
        speedRatio: Float,
        active: Boolean,
        isDrifting: Boolean,
        isNitro: Boolean,
        driftPower: Float = if (isDrifting) 0.75f else 0f
    ) {
        targetSpeedRatio = speedRatio.coerceIn(0f, 1.4f)
        engineActive = active
        drifting = isDrifting
        driftIntensity = driftPower.coerceIn(0f, 1f)
        nitroActive = isNitro
    }

    fun playCountdownBeep(go: Boolean) {
        beepFreq = if (go) 987.77f else 523.25f
        beepSamplesLeft = (sampleRate * if (go) 0.26f else 0.16f).toInt()
    }

    fun playCoin() { coinSamplesLeft = (sampleRate * 0.18f).toInt() }
    fun playBoost() { boostSamplesLeft = (sampleRate * 0.28f).toInt() }
    fun playDriftTurbo() { chirpSamplesLeft = (sampleRate * 0.16f).toInt() }
    fun playCrash() { crashSamplesLeft = (sampleRate * 0.14f).toInt() }
    fun playFanfare() { fanfareSamplesLeft = (sampleRate * 0.72f).toInt() }

    fun release() {
        running = false
        try { audioThread?.join(200) } catch (_: InterruptedException) {}
        audioThread = null
        try { track?.stop(); track?.release() } catch (_: Exception) {}
        track = null
    }
}
