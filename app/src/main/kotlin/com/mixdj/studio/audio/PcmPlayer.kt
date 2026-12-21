package com.mixdj.studio.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class PcmPlayer {
    @Volatile private var pcm: ShortArray = ShortArray(0)
    @Volatile private var sampleRate = 44100
    @Volatile private var frameCursor = 0
    @Volatile private var playing = false
    @Volatile private var loopEnabled = false
    @Volatile private var loopStartFrac = 0f
    @Volatile private var loopEndFrac = 1f
    @Volatile private var volume = 1f
    @Volatile private var peakL = 0f
    @Volatile private var peakR = 0f
    private var thread: Thread? = null

    val isPlaying: Boolean get() = playing
    val totalFrames: Int get() = pcm.size / 2
    val totalMs: Long get() = if (sampleRate > 0) (totalFrames * 1000L) / sampleRate else 0L
    val currentMs: Long get() = if (sampleRate > 0) (frameCursor * 1000L) / sampleRate else 0L
    val positionFraction: Float
        get() = if (totalFrames > 0) frameCursor.toFloat() / totalFrames.toFloat() else 0f
    val currentPeakL: Float get() = peakL
    val currentPeakR: Float get() = peakR
    val currentSampleRate: Int get() = sampleRate

    fun load(data: ShortArray, sr: Int, keepFraction: Float? = null) {
        val wasPlaying = playing
        val frac = keepFraction ?: positionFraction
        stop()
        pcm = data
        sampleRate = sr.coerceAtLeast(8000)
        frameCursor = (frac.coerceIn(0f, 1f) * totalFrames).toInt().coerceIn(0, max(0, totalFrames - 1))
        if (wasPlaying && data.isNotEmpty()) play()
    }

    fun setLoop(enabled: Boolean, startFrac: Float, endFrac: Float) {
        loopEnabled = enabled
        loopStartFrac = min(startFrac, endFrac).coerceIn(0f, 0.98f)
        loopEndFrac = max(startFrac, endFrac).coerceIn(loopStartFrac + 0.02f, 1f)
    }

    fun setVolume(v: Float) {
        volume = v.coerceIn(0f, 1.25f)
    }

    fun readWindowStereo(targetFrames: Int = 1024): ShortArray {
        val data = pcm
        if (data.isEmpty()) return ShortArray(0)
        val total = data.size / 2
        val start = frameCursor.coerceIn(0, max(0, total - 1))
        val len = min(targetFrames, total - start)
        if (len <= 0) return ShortArray(0)
        val out = ShortArray(len * 2)
        System.arraycopy(data, start * 2, out, 0, len * 2)
        return out
    }

    fun play() {
        val data = pcm
        if (playing || data.isEmpty()) return
        if (frameCursor >= totalFrames - 1) frameCursor = 0
        playing = true
        val sr = sampleRate
        val minBuf = AudioTrack.getMinBufferSize(
            sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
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
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        thread = Thread {
            try {
                track.play()
                val chunk = 1024
                val buf = ShortArray(chunk * 2)
                while (playing) {
                    val total = data.size / 2
                    val startLoop = if (loopEnabled) (loopStartFrac * total).toInt().coerceIn(0, max(0, total - 1)) else 0
                    val endLoop = if (loopEnabled) (loopEndFrac * total).toInt().coerceIn(startLoop + 1, total) else total
                    if (frameCursor >= endLoop) {
                        if (loopEnabled) {
                            frameCursor = startLoop
                        } else {
                            playing = false
                            frameCursor = 0
                            peakL = 0f; peakR = 0f
                            break
                        }
                    }
                    val n = min(chunk, endLoop - frameCursor)
                    val vol = volume
                    var pkL = 0
                    var pkR = 0
                    var i = 0
                    while (i < n) {
                        val sIdx = (frameCursor + i) * 2
                        val l = (data[sIdx] * vol).toInt().coerceIn(-32768, 32767)
                        val r = (data[sIdx + 1] * vol).toInt().coerceIn(-32768, 32767)
                        buf[2 * i] = l.toShort()
                        buf[2 * i + 1] = r.toShort()
                        val al = abs(l); val ar = abs(r)
                        if (al > pkL) pkL = al
                        if (ar > pkR) pkR = ar
                        i++
                    }
                    peakL = pkL / 32768f
                    peakR = pkR / 32768f
                    track.write(buf, 0, n * 2)
                    frameCursor += n
                }
            } finally {
                peakL = 0f; peakR = 0f
                try { track.stop() } catch (_: Throwable) {}
                track.release()
            }
        }.apply {
            isDaemon = true
            name = "MixDj-StudioPlayer"
            start()
        }
    }

    fun pause() {
        playing = false
        thread?.join(350)
        thread = null
    }

    fun seekFraction(fraction: Float) {
        if (totalFrames > 0) {
            frameCursor = (fraction.coerceIn(0f, 1f) * totalFrames).toInt().coerceIn(0, totalFrames - 1)
        }
    }

    fun seekDeltaMs(deltaMs: Long) {
        if (sampleRate > 0 && totalFrames > 0) {
            val deltaFrames = ((deltaMs * sampleRate) / 1000L).toInt()
            frameCursor = (frameCursor + deltaFrames).coerceIn(0, totalFrames - 1)
        }
    }

    fun stop() {
        pause()
        frameCursor = 0
        peakL = 0f; peakR = 0f
    }

    fun release() {
        stop()
        pcm = ShortArray(0)
    }
}
