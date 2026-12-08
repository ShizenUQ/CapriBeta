package com.caprichooms.capricore.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

enum class MouthShape {
    CLOSED,
    SMALL,
    ROUND,
    WIDE,
}

data class LipSyncState(
    val isPlaying: Boolean = false,
    val amplitude: Float = 0f,
    val mouthShape: MouthShape = MouthShape.CLOSED,
    val progress: Float = 0f,
)

/**
 * Real-time PCM-driven lip sync engine backed by [AudioTrack].
 *
 * Strictly guarantees Capri's mouth ONLY moves while voice audio is actively playing in
 * [AudioTrack], reading RMS energy aligned to [AudioTrack.getPlaybackHeadPosition] and
 * snapping immediately to [MouthShape.CLOSED] on pause, stop, or completion.
 */
class LipSyncController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val stateLock = Any()

    private val _state = MutableStateFlow(LipSyncState())
    val state: StateFlow<LipSyncState> = _state.asStateFlow()

    private var activeTrack: AudioTrack? = null
    private var playbackJob: Job? = null

    fun playTestSpeechCadence() {
        val sampleRate = 24_000
        val pcm = synthesizeSpeechCadencePcm(sampleRate = sampleRate)
        playPcmBuffer(pcm = pcm, sampleRate = sampleRate)
    }

    /**
     * Plays a 16-bit mono PCM buffer through [AudioTrack] and continuously computes real-time
     * RMS loudness strictly synchronized with the active playback head position.
     */
    fun playPcmBuffer(pcm: ShortArray, sampleRate: Int = 24_000) {
        stop()
        if (pcm.isEmpty()) return

        val totalFrames = pcm.size
        val windowFrames = (sampleRate / 45).coerceAtLeast(256) // ~22ms RMS analysis window
        val frameRms = computeWindowedRms(pcm = pcm, windowFrames = windowFrames)

        val job = scope.launch {
            val minBufferBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(windowFrames * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBufferBytes)
                    .build()
            }.getOrNull()

            if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track?.release() }
                resetMouth()
                return@launch
            }

            synchronized(stateLock) {
                activeTrack = track
            }

            val writerJob = launch(Dispatchers.IO) {
                var offset = 0
                val chunkFrames = (minBufferBytes / 2).coerceIn(512, 2048)
                try {
                    track.play()
                    while (isActive && offset < totalFrames) {
                        if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                            break
                        }
                        val count = minOf(chunkFrames, totalFrames - offset)
                        val written = track.write(pcm, offset, count)
                        if (written <= 0) {
                            break
                        }
                        offset += written
                    }
                } catch (_: IllegalStateException) {
                    // Track stopped/released externally
                }
            }

            var smoothedRms = 0f
            try {
                while (isActive) {
                    val isPlaying = track.playState == AudioTrack.PLAYSTATE_PLAYING
                    val headFrame = track.playbackHeadPosition.coerceAtLeast(0)

                    if (!isPlaying && headFrame > 0) {
                        break
                    }
                    if (headFrame >= totalFrames) {
                        break
                    }

                    if (isPlaying) {
                        val windowIndex = (headFrame / windowFrames).coerceIn(0, frameRms.lastIndex)
                        val rawRms = frameRms[windowIndex]
                        // Fast attack, controlled release envelope
                        smoothedRms = if (rawRms > smoothedRms) {
                            smoothedRms + (rawRms - smoothedRms) * 0.58f
                        } else {
                            smoothedRms + (rawRms - smoothedRms) * 0.36f
                        }

                        val shape = mapRmsToMouthShape(smoothedRms)
                        _state.value = LipSyncState(
                            isPlaying = true,
                            amplitude = smoothedRms.coerceIn(0f, 1f),
                            mouthShape = shape,
                            progress = (headFrame.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f),
                        )
                    } else {
                        resetMouth()
                    }

                    delay(16L) // ~60fps alignment with UI frame rate
                }
            } finally {
                writerJob.cancel()
                synchronized(stateLock) {
                    if (activeTrack === track) {
                        activeTrack = null
                    }
                }
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause()
                        track.flush()
                    }
                    track.stop()
                }
                runCatching { track.release() }
                resetMouth()
            }
        }

        synchronized(stateLock) {
            playbackJob = job
        }
    }

    fun stop() {
        val trackToStop: AudioTrack?
        val jobToCancel: Job?
        synchronized(stateLock) {
            trackToStop = activeTrack
            activeTrack = null
            jobToCancel = playbackJob
            playbackJob = null
        }

        runCatching {
            trackToStop?.pause()
            trackToStop?.flush()
            trackToStop?.stop()
        }
        jobToCancel?.cancel()
        resetMouth()
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun resetMouth() {
        _state.value = LipSyncState(
            isPlaying = false,
            amplitude = 0f,
            mouthShape = MouthShape.CLOSED,
            progress = 0f,
        )
    }

    private fun computeWindowedRms(pcm: ShortArray, windowFrames: Int): FloatArray {
        val count = ((pcm.size + windowFrames - 1) / windowFrames).coerceAtLeast(1)
        val out = FloatArray(count)
        for (w in 0 until count) {
            val start = w * windowFrames
            val end = minOf(pcm.size, start + windowFrames)
            var sumSq = 0.0
            for (i in start until end) {
                val norm = pcm[i].toDouble() / Short.MAX_VALUE.toDouble()
                sumSq += norm * norm
            }
            val rms = sqrt(sumSq / (end - start).coerceAtLeast(1)).toFloat()
            // Normalize conversational speech RMS (~0.02..0.28) cleanly into 0..1
            out[w] = ((rms - 0.015f) / 0.22f).coerceIn(0f, 1f)
        }
        return out
    }

    private fun mapRmsToMouthShape(rms: Float): MouthShape {
        return when {
            rms < 0.09f -> MouthShape.CLOSED
            rms < 0.30f -> MouthShape.SMALL
            rms < 0.58f -> MouthShape.ROUND
            else -> MouthShape.WIDE
        }
    }

    /**
     * Generates ~3.2 seconds of realistic speech-cadence PCM audio with clear voiced vowel
     * formants, consonant dips, and two phrase pauses so mouth transitions (closed -> small ->
     * round -> wide -> closed) match the heard audio directly.
     */
    private fun synthesizeSpeechCadencePcm(sampleRate: Int): ShortArray {
        data class SyllableSegment(val durationMs: Int, val pitchHz: Double, val peakGain: Double)

        val segments = listOf(
            SyllableSegment(140, 228.0, 0.42), // "Hey"
            SyllableSegment(55, 0.0, 0.0),
            SyllableSegment(160, 246.0, 0.78), // "choom"
            SyllableSegment(70, 0.0, 0.0),
            SyllableSegment(130, 215.0, 0.48), // "lip"
            SyllableSegment(175, 258.0, 0.88), // "sync"
            SyllableSegment(260, 0.0, 0.0),    // breath pause (mouth must close)
            SyllableSegment(135, 234.0, 0.56), // "sig-"
            SyllableSegment(195, 266.0, 0.92), // "nal"
            SyllableSegment(85, 205.0, 0.30),  // soft trailing syllable
            SyllableSegment(210, 0.0, 0.0),    // pause
            SyllableSegment(155, 242.0, 0.72), // "on-"
            SyllableSegment(225, 252.0, 0.84), // "line"
            SyllableSegment(190, 0.0, 0.0),    // closing silence
        )

        val totalSamples = segments.sumOf { (it.durationMs * sampleRate) / 1000 }
        val pcm = ShortArray(totalSamples)
        var cursor = 0
        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0

        for (seg in segments) {
            val len = (seg.durationMs * sampleRate) / 1000
            for (i in 0 until len) {
                val t = i.toDouble() / len.toDouble()
                val env = if (seg.peakGain <= 0.0) {
                    0.0
                } else {
                    // Smooth bell-shaped syllable envelope with gentle pitch vibrato
                    val attack = (t / 0.16).coerceAtMost(1.0)
                    val release = ((1.0 - t) / 0.24).coerceAtMost(1.0)
                    val syllabicMod = 0.72 + 0.28 * sin(PI * t)
                    seg.peakGain * attack * release * syllabicMod
                }

                if (env > 0.0001) {
                    val f0 = seg.pitchHz * (1.0 + 0.015 * sin(2.0 * PI * 4.5 * t))
                    phase1 += 2.0 * PI * f0 / sampleRate
                    phase2 += 2.0 * PI * (f0 * 2.15) / sampleRate
                    phase3 += 2.0 * PI * (f0 * 3.4) / sampleRate

                    val voiced = 0.62 * sin(phase1) + 0.27 * sin(phase2) + 0.11 * sin(phase3)
                    val sample = (voiced * env * 0.45 * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[cursor] = sample.toShort()
                } else {
                    pcm[cursor] = 0
                }
                cursor++
            }
        }
        // Subtle tail clamp to avoid clicks
        for (i in (pcm.size - 120).coerceAtLeast(0) until pcm.size) {
            val fade = (pcm.size - 1 - i) / 120.0
            pcm[i] = (abs(fade) * pcm[i]).toInt().toShort()
        }
        return pcm
    }
}
