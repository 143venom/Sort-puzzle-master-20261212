package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.example.model.GameSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.cancel
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    CLICK,
    BALL_SELECT,
    BALL_MOVE,
    BALL_DROP,
    INVALID_MOVE,
    TUBE_COMPLETE,
    STAR,
    COIN,
    GEM,
    BOOSTER,
    HINT,
    UNLOCK,
    MYSTERY_REVEAL,
    VICTORY,
    LEVEL_UP,
    ACHIEVEMENT,
    CHEST_OPEN
}

class SoundEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<SoundEffect, Int>()
    @Volatile
    private var initialized = false
    @Volatile
    private var settings = GameSettings()
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    @Volatile
    private var isForeground = true

    fun initAsync() {
        if (initialized) return
        initialized = true
        scope.launch {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(attrs)
                    .build()
                soundPool = pool

                val cacheDir = File(context.cacheDir, "sfx_synth").apply { mkdirs() }
                SoundEffect.entries.forEach { effect ->
                    val wavFile = File(cacheDir, "${effect.name.lowercase()}.wav")
                    if (!wavFile.exists()) {
                        val pcm = synthesizeEffect(effect)
                        writeWav(wavFile, pcm, SAMPLE_RATE)
                    }
                    val id = pool.load(wavFile.absolutePath, 1)
                    soundIds[effect] = id
                }
            } catch (_: Throwable) {
                // Ignore audio hardware failures in headless/test environments
            }
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        if (!settings.musicEnabled || !isForeground) {
            stopMusic()
        } else {
            startMusicIfNeeded()
            runCatching { musicTrack?.setVolume(settings.musicVolume * 0.25f) }
        }
    }

    fun onForegroundChanged(foreground: Boolean) {
        isForeground = foreground
        if (foreground && settings.musicEnabled) {
            startMusicIfNeeded()
        } else {
            stopMusic()
        }
    }

    fun startMusicIfNeeded() {
        if (!settings.musicEnabled || !isForeground || musicJob?.isActive == true) return
        musicJob = scope.launch {
            var localTrack: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    MUSIC_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(MUSIC_SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                localTrack = track
                musicTrack = track
                track.setVolume(settings.musicVolume * 0.25f)
                track.play()

                // Gentle relaxing cosmic ambient chord progression (Am9 -> Fmaj7 -> Cmaj7 -> G6)
                val chords = listOf(
                    doubleArrayOf(220.0, 261.63, 329.63, 493.88),
                    doubleArrayOf(174.61, 220.0, 261.63, 329.63),
                    doubleArrayOf(261.63, 329.63, 392.0, 493.88),
                    doubleArrayOf(196.0, 246.94, 293.66, 329.63)
                )
                val chordDurationSamples = MUSIC_SAMPLE_RATE * 2
                val chunkSamples = MUSIC_SAMPLE_RATE / 4 // 0.25s chunks for responsive stop/pause & zero clicks
                val buffer = ShortArray(chunkSamples)
                var sampleCursor = 0L
                while (isActive && settings.musicEnabled && isForeground) {
                    val chordIdx = ((sampleCursor / chordDurationSamples) % chords.size).toInt()
                    val chord = chords[chordIdx]
                    for (i in 0 until chunkSamples) {
                        val globalSample = sampleCursor + i
                        val posInChord = (globalSample % chordDurationSamples).toDouble()
                        val t = posInChord / MUSIC_SAMPLE_RATE
                        val env = sin(PI * (posInChord / chordDurationSamples)).coerceAtLeast(0.0)
                        var sample = 0.0
                        for (n in chord.indices) {
                            sample += sin(2.0 * PI * chord[n] * t) * (0.20 / (n + 1))
                        }
                        val shimmer = sin(2.0 * PI * chord[3] * 2.0 * t) *
                            exp(-3.0 * (t % 1.0)) * 0.08
                        val mixed = ((sample * env + shimmer) * Short.MAX_VALUE * 0.45).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = mixed.toShort()
                    }
                    if (!isActive || !settings.musicEnabled || !isForeground) break
                    track.write(buffer, 0, buffer.size)
                    sampleCursor += chunkSamples
                }
            } catch (_: Throwable) {
                // Safe no-op on environments without audio output
            } finally {
                if (musicTrack === localTrack) {
                    musicTrack = null
                }
                runCatching {
                    localTrack?.pause()
                    localTrack?.flush()
                    localTrack?.release()
                }
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        runCatching {
            musicTrack?.pause()
        }
    }

    fun play(effect: SoundEffect) {
        if (!settings.sfxEnabled) return
        val pool = soundPool ?: return
        val id = soundIds[effect] ?: return
        val vol = settings.sfxVolume.coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        runCatching {
            pool.play(id, vol, vol, 1, 0, 1.0f)
        }
    }

    fun release() {
        stopMusic()
        runCatching { soundPool?.release() }
        soundPool = null
        scope.cancel()
    }

    private fun synthesizeEffect(effect: SoundEffect): ShortArray {
        return when (effect) {
            SoundEffect.CLICK -> toneSequence(listOf(620.0 to 0.045), decay = 38.0, gain = 0.45)
            SoundEffect.BALL_SELECT -> toneSequence(listOf(520.0 to 0.05, 760.0 to 0.06), decay = 28.0, gain = 0.55)
            SoundEffect.BALL_MOVE -> glideTone(380.0, 680.0, 0.14, gain = 0.38)
            SoundEffect.BALL_DROP -> glideTone(480.0, 290.0, 0.11, gain = 0.62)
            SoundEffect.INVALID_MOVE -> toneSequence(listOf(185.0 to 0.09, 145.0 to 0.12), decay = 18.0, gain = 0.6)
            SoundEffect.TUBE_COMPLETE -> toneSequence(
                listOf(523.25 to 0.08, 659.25 to 0.08, 783.99 to 0.09, 1046.50 to 0.22),
                decay = 10.0,
                gain = 0.65
            )
            SoundEffect.STAR -> toneSequence(listOf(880.0 to 0.07, 1174.66 to 0.16), decay = 14.0, gain = 0.6)
            SoundEffect.COIN -> toneSequence(listOf(987.77 to 0.055, 1318.51 to 0.14), decay = 18.0, gain = 0.55)
            SoundEffect.GEM -> toneSequence(listOf(1174.66 to 0.06, 1567.98 to 0.06, 2093.0 to 0.16), decay = 15.0, gain = 0.55)
            SoundEffect.BOOSTER -> glideTone(420.0, 1140.0, 0.22, gain = 0.55)
            SoundEffect.HINT -> toneSequence(listOf(659.25 to 0.08, 987.77 to 0.15), decay = 14.0, gain = 0.55)
            SoundEffect.UNLOCK -> toneSequence(listOf(440.0 to 0.07, 659.25 to 0.07, 880.0 to 0.15), decay = 14.0, gain = 0.6)
            SoundEffect.MYSTERY_REVEAL -> glideTone(540.0, 960.0, 0.18, gain = 0.55)
            SoundEffect.VICTORY -> toneSequence(
                listOf(523.25 to 0.09, 659.25 to 0.09, 783.99 to 0.09, 1046.5 to 0.13, 1318.51 to 0.28),
                decay = 7.0,
                gain = 0.72
            )
            SoundEffect.LEVEL_UP -> toneSequence(
                listOf(440.0 to 0.08, 554.37 to 0.08, 659.25 to 0.08, 880.0 to 0.26),
                decay = 8.0,
                gain = 0.68
            )
            SoundEffect.ACHIEVEMENT -> toneSequence(
                listOf(587.33 to 0.08, 783.99 to 0.08, 1174.66 to 0.24),
                decay = 9.0,
                gain = 0.64
            )
            SoundEffect.CHEST_OPEN -> glideTone(260.0, 920.0, 0.28, gain = 0.64)
        }
    }

    private fun toneSequence(notes: List<Pair<Double, Double>>, decay: Double, gain: Double): ShortArray {
        val totalSamples = notes.sumOf { (it.second * SAMPLE_RATE).toInt() }
        val out = ShortArray(totalSamples)
        var offset = 0
        for ((freq, dur) in notes) {
            val count = (dur * SAMPLE_RATE).toInt()
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
                val env = attack * exp(-decay * t)
                val wave = sin(2.0 * PI * freq * t) * 0.75 + sin(4.0 * PI * freq * t) * 0.25
                out[offset + i] = (wave * env * gain * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            offset += count
        }
        return out
    }

    private fun glideTone(startFreq: Double, endFreq: Double, durationSec: Double, gain: Double): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.01)).coerceAtMost(1.0)
            val env = attack * (1.0 - progress)
            val wave = sin(phase) * 0.8 + sin(phase * 2.0) * 0.2
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        FileOutputStream(file).use { fos ->
            fos.write(header)
            val dataBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            pcm.forEach { dataBytes.putShort(it) }
            fos.write(dataBytes.array())
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val MUSIC_SAMPLE_RATE = 16000
    }
}
