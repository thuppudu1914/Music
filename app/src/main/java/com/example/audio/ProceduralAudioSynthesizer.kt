package com.example.audio

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates original, 100% royalty-free stereo WAV musical compositions tuned to
 * regional scales/ragas so every catalog song plays pleasant real music out of the box
 * without copyrighted audio or broken streaming links.
 */
object ProceduralAudioSynthesizer {
    private const val SAMPLE_RATE = 22050
    private const val DURATION_SECONDS = 52
    private const val NUM_CHANNELS = 2
    private const val BITS_PER_SAMPLE = 16

    fun getOrCreateTrackWav(context: Context, songId: String, preset: String): File {
        val dir = File(context.cacheDir, "audio_tracks").apply { mkdirs() }
        val file = File(dir, "${songId}_${preset}.wav")
        if (file.exists() && file.length() > 10_000L) return file

        val totalSamples = SAMPLE_RATE * DURATION_SECONDS
        val pcmBytes = ByteArray(totalSamples * NUM_CHANNELS * 2)
        val buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)

        val config = presetConfig(preset)
        val beatDur = 60.0 / config.bpm
        val totalBeats = (DURATION_SECONDS / beatDur).toInt()

        val melodyStep = DoubleArray(totalBeats) { i ->
            val idx = config.pattern[i % config.pattern.size]
            config.scaleHz[idx % config.scaleHz.size]
        }

        val samplePeriod = 1.0 / SAMPLE_RATE
        for (s in 0 until totalSamples) {
            val t = s * samplePeriod
            val beatFloat = t / beatDur
            val beatIdx = beatFloat.toInt().coerceIn(0, totalBeats - 1)
            val beatFrac = beatFloat - beatIdx

            // Chord root changes every 4 beats
            val chordSlot = (beatIdx / 4) % config.chordRootsHz.size
            val rootHz = config.chordRootsHz[chordSlot]
            val fifthHz = rootHz * 1.498
            val thirdHz = rootHz * config.chordThirdRatio

            // Warm ambient pad drone
            val padEnv = 0.22 * (0.85 + 0.15 * sin(2.0 * PI * 0.25 * t))
            val padL = padEnv * (sin(2.0 * PI * rootHz * t) * 0.45 +
                sin(2.0 * PI * fifthHz * t) * 0.25 +
                sin(2.0 * PI * thirdHz * t) * 0.20)
            val padR = padEnv * (sin(2.0 * PI * rootHz * t + 0.35) * 0.45 +
                sin(2.0 * PI * fifthHz * t - 0.25) * 0.25 +
                sin(2.0 * PI * thirdHz * t + 0.18) * 0.20)

            // Plucked melodic lead voice
            val leadHz = melodyStep[beatIdx]
            val noteTime = beatFrac * beatDur
            val leadEnv = exp(-noteTime * config.decay) * (1.0 - exp(-noteTime * 120.0))
            val leadTone = sin(2.0 * PI * leadHz * t) * 0.60 +
                sin(2.0 * PI * leadHz * 2.0 * t) * 0.22 +
                sin(2.0 * PI * leadHz * 3.0 * t) * 0.08
            val leadPan = 0.5 + 0.25 * sin(2.0 * PI * 0.12 * t)

            // Soft bass pulse on downbeats
            val bassBeatFrac = (beatFloat % 2.0) / 2.0
            val bassEnv = exp(-bassBeatFrac * 3.8) * 0.30
            val bassTone = sin(2.0 * PI * (rootHz * 0.5) * t) * bassEnv

            // Gentle percussive shimmer
            val percTime = ((beatFloat * 2.0) % 1.0) * (beatDur * 0.5)
            val kick = if (beatIdx % 2 == 0) exp(-noteTime * 22.0) * sin(2.0 * PI * (58.0 + 40.0 * exp(-noteTime * 35.0)) * noteTime) * 0.22 else 0.0
            val hiHatNoise = ((((s * 1103515245 + 12345) ushr 16) and 0x7FFF) / 32767.0 - 0.5)
            val shimmer = hiHatNoise * exp(-percTime * 45.0) * 0.055

            // Master fade-in & fade-out
            val masterEnv = when {
                t < 1.2 -> t / 1.2
                t > DURATION_SECONDS - 2.4 -> ((DURATION_SECONDS - t) / 2.4).coerceAtLeast(0.0)
                else -> 1.0
            }

            val left = ((padL + leadTone * leadEnv * 0.38 * (1.0 - leadPan * 0.5) + bassTone + kick + shimmer) * masterEnv)
                .coerceIn(-0.98, 0.98)
            val right = ((padR + leadTone * leadEnv * 0.38 * (0.5 + leadPan * 0.5) + bassTone + kick + shimmer * 0.9) * masterEnv)
                .coerceIn(-0.98, 0.98)

            buffer.putShort((left * Short.MAX_VALUE).toInt().toShort())
            buffer.putShort((right * Short.MAX_VALUE).toInt().toShort())
        }

        writeWav(file, pcmBytes)
        return file
    }

    private fun writeWav(file: File, pcmData: ByteArray) {
        val byteRate = SAMPLE_RATE * NUM_CHANNELS * (BITS_PER_SAMPLE / 8)
        val blockAlign = (NUM_CHANNELS * (BITS_PER_SAMPLE / 8)).toShort()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcmData.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1.toShort()) // PCM
            putShort(NUM_CHANNELS.toShort())
            putInt(SAMPLE_RATE)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(BITS_PER_SAMPLE.toShort())
            put("data".toByteArray())
            putInt(pcmData.size)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmData)
        }
    }

    private data class SynthConfig(
        val bpm: Double,
        val scaleHz: DoubleArray,
        val chordRootsHz: DoubleArray,
        val chordThirdRatio: Double,
        val pattern: IntArray,
        val decay: Double
    )

    private fun presetConfig(preset: String): SynthConfig = when (preset) {
        "telugu_raga" -> SynthConfig( // Hamsadhwani / Mohanam warm glow
            bpm = 84.0,
            scaleHz = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 587.33),
            chordRootsHz = doubleArrayOf(130.81, 146.83, 164.81, 196.00),
            chordThirdRatio = 1.26,
            pattern = intArrayOf(0, 2, 3, 4, 5, 4, 3, 2, 0, 3, 4, 6, 5, 4, 2, 1),
            decay = 3.2
        )
        "telugu_devotional" -> SynthConfig( // Serene Mayamalavagowla drone
            bpm = 70.0,
            scaleHz = doubleArrayOf(261.63, 277.18, 329.63, 349.23, 392.00, 415.30, 493.88, 523.25),
            chordRootsHz = doubleArrayOf(130.81, 130.81, 196.00, 174.61),
            chordThirdRatio = 1.26,
            pattern = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1, 0, 4, 5, 6, 7, 6, 4, 2),
            decay = 2.4
        )
        "hindi_sunset" -> SynthConfig( // Romantic Yaman vibe
            bpm = 88.0,
            scaleHz = doubleArrayOf(293.66, 329.63, 369.99, 415.30, 440.00, 493.88, 554.37),
            chordRootsHz = doubleArrayOf(146.83, 185.00, 164.81, 220.00),
            chordThirdRatio = 1.26,
            pattern = intArrayOf(0, 2, 4, 3, 5, 4, 2, 1, 0, 4, 6, 5, 4, 3, 2, 0),
            decay = 3.0
        )
        "global_synth" -> SynthConfig( // Modern electropop minor
            bpm = 108.0,
            scaleHz = doubleArrayOf(220.00, 261.63, 293.66, 329.63, 392.00, 440.00, 523.25),
            chordRootsHz = doubleArrayOf(110.00, 130.81, 146.83, 164.81),
            chordThirdRatio = 1.189,
            pattern = intArrayOf(0, 4, 3, 5, 2, 4, 1, 3, 0, 5, 4, 6, 3, 4, 2, 1),
            decay = 4.6
        )
        "east_asia_pentatonic" -> SynthConfig( // Korean / Japanese twilight
            bpm = 94.0,
            scaleHz = doubleArrayOf(293.66, 329.63, 392.00, 440.00, 493.88, 587.33),
            chordRootsHz = doubleArrayOf(146.83, 196.00, 164.81, 220.00),
            chordThirdRatio = 1.26,
            pattern = intArrayOf(0, 2, 3, 5, 4, 3, 2, 0, 1, 2, 4, 5, 3, 2, 1, 0),
            decay = 3.6
        )
        "arabic_spanish_phrygian" -> SynthConfig( // Hijaz / Phrygian Dominant
            bpm = 98.0,
            scaleHz = doubleArrayOf(246.94, 261.63, 311.13, 329.63, 369.99, 392.00, 466.16),
            chordRootsHz = doubleArrayOf(123.47, 130.81, 164.81, 123.47),
            chordThirdRatio = 1.26,
            pattern = intArrayOf(0, 1, 2, 3, 4, 2, 1, 0, 0, 3, 4, 5, 6, 4, 2, 1),
            decay = 4.0
        )
        else -> SynthConfig( // Warm Acoustic Ballad
            bpm = 78.0,
            scaleHz = doubleArrayOf(261.63, 293.66, 311.13, 349.23, 392.00, 466.16, 523.25),
            chordRootsHz = doubleArrayOf(130.81, 174.61, 196.00, 155.56),
            chordThirdRatio = 1.189,
            pattern = intArrayOf(0, 2, 4, 5, 4, 3, 2, 1, 0, 4, 6, 5, 3, 2, 0, 2),
            decay = 2.8
        )
    }
}
