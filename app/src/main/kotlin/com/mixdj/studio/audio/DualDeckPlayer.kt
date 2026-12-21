package com.mixdj.studio.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Real-time 2-deck DJ audio mixer:
 * - Independent PCM playback for Deck A & Deck B with pitch/varispeed resampling
 * - Independent volume fader + 3-band EQ (LOW / MID / HIGH) + kill switches
 * - Equal-power crossfader (0 = full Deck A, 0.5 = center, 1 = full Deck B)
 * - Live peak VU telemetry for Deck A, Deck B, and Master bus
 */
class DualDeckPlayer {
    private val mixSr = 44100

    class DeckChannel(private val mixSr: Int) {
        @Volatile var pcm: ShortArray = ShortArray(0)
        @Volatile var srcSr: Int = 44100
        @Volatile var pos: Double = 0.0
        @Volatile var playing: Boolean = false
        @Volatile var pitchRate: Float = 1.0f
        @Volatile var volume: Float = 0.9f
        @Volatile var lowDb: Float = 0f
        @Volatile var midDb: Float = 0f
        @Volatile var highDb: Float = 0f
        @Volatile var lowKill: Boolean = false
        @Volatile var midKill: Boolean = false
        @Volatile var highKill: Boolean = false
        @Volatile var cueFraction: Float = 0f
        @Volatile var peak: Float = 0f

        // 1-pole crossover states for zero-allocation real-time 3-band isolator
        private var lpL = 0f; private var lpR = 0f
        private var midLpL = 0f; private var midLpR = 0f
        private val cLow = (1.0 - kotlin.math.exp(-2.0 * PI * 220.0 / mixSr)).toFloat()
        private val cHigh = (1.0 - kotlin.math.exp(-2.0 * PI * 2800.0 / mixSr)).toFloat()

        val totalFrames: Int get() = pcm.size / 2
        val fraction: Float get() = if (totalFrames > 0) (pos / totalFrames).toFloat().coerceIn(0f, 1f) else 0f
        val currentMs: Long get() = if (srcSr > 0) ((pos * 1000.0) / srcSr).toLong() else 0L
        val totalMs: Long get() = if (srcSr > 0) (totalFrames * 1000L) / srcSr else 0L

        fun load(data: ShortArray, sr: Int) {
            playing = false
            pcm = data
            srcSr = sr.coerceAtLeast(8000)
            pos = 0.0
            cueFraction = 0f
            lpL = 0f; lpR = 0f; midLpL = 0f; midLpR = 0f
            peak = 0f
        }

        fun seekFraction(f: Float) {
            if (totalFrames > 0) pos = (f.coerceIn(0f, 1f) * totalFrames).toDouble()
        }

        fun jumpToCue() {
            seekFraction(cueFraction)
        }

        fun samplePair(out: FloatArray) {
            val data = pcm
            if (!playing || data.size < 4) {
                out[0] = 0f; out[1] = 0f
                peak *= 0.96f
                return
            }
            val total = data.size / 2
            val i = pos.toInt()
            if (i >= total - 1) {
                playing = false
                pos = 0.0
                out[0] = 0f; out[1] = 0f
                peak = 0f
                return
            }
            val f = (pos - i).toFloat()
            val idx0 = i * 2
            val idx1 = idx0 + 2
            val rawL = (data[idx0] + (data[idx1] - data[idx0]) * f) / 32768f
            val rawR = (data[idx0 + 1] + (data[idx1 + 1] - data[idx0 + 1]) * f) / 32768f

            // Split into Low (<220Hz), Mid (220-2800Hz), High (>2800Hz)
            lpL += cLow * (rawL - lpL)
            lpR += cLow * (rawR - lpR)
            midLpL += cHigh * (rawL - midLpL)
            midLpR += cHigh * (rawR - midLpR)
            val loL = lpL; val loR = lpR
            val mdL = midLpL - loL; val mdR = midLpR - loR
            val hiL = rawL - midLpL; val hiR = rawR - midLpR

            val gLo = if (lowKill) 0f else dbToLin(lowDb)
            val gMd = if (midKill) 0f else dbToLin(midDb)
            val gHi = if (highKill) 0f else dbToLin(highDb)

            val l = (loL * gLo + mdL * gMd + hiL * gHi) * volume
            val r = (loR * gLo + mdR * gMd + hiR * gHi) * volume
            out[0] = l; out[1] = r
            val pk = max(abs(l), abs(r))
            if (pk > peak) peak = pk else peak *= 0.9994f

            pos += (srcSr.toDouble() / mixSr.toDouble()) * pitchRate.toDouble().coerceIn(0.5, 1.8)
        }

        private fun dbToLin(db: Float): Float = 10.0.pow((db.coerceIn(-24f, 12f) / 20.0)).toFloat()
    }

    val deckA = DeckChannel(mixSr)
    val deckB = DeckChannel(mixSr)

    @Volatile var crossfader: Float = 0.5f // 0 = A, 0.5 = both, 1 = B
    @Volatile var masterGain: Float = 1.0f
    @Volatile var masterPeakL: Float = 0f
    @Volatile var masterPeakR: Float = 0f

    @Volatile private var running = false
    private var thread: Thread? = null

    fun ensureEngineStarted() {
        if (running) return
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            mixSr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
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
                    .setSampleRate(mixSr)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        thread = Thread {
            try {
                track.play()
                val frames = 512
                val outBuf = ShortArray(frames * 2)
                val pairA = FloatArray(2)
                val pairB = FloatArray(2)
                while (running) {
                    val xf = crossfader.coerceIn(0f, 1f)
                    val gA = cos(xf * (PI * 0.5)).toFloat() * masterGain
                    val gB = sin(xf * (PI * 0.5)).toFloat() * masterGain
                    var pL = 0f; var pR = 0f
                    var i = 0
                    while (i < frames) {
                        deckA.samplePair(pairA)
                        deckB.samplePair(pairB)
                        val l = softClip(pairA[0] * gA + pairB[0] * gB)
                        val r = softClip(pairA[1] * gA + pairB[1] * gB)
                        outBuf[2 * i] = (l * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                        outBuf[2 * i + 1] = (r * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                        val al = abs(l); val ar = abs(r)
                        if (al > pL) pL = al
                        if (ar > pR) pR = ar
                        i++
                    }
                    masterPeakL = pL
                    masterPeakR = pR
                    track.write(outBuf, 0, frames * 2)
                }
            } finally {
                masterPeakL = 0f; masterPeakR = 0f
                try { track.stop() } catch (_: Throwable) {}
                track.release()
            }
        }.apply {
            isDaemon = true
            name = "MixDj-DualDeckEngine"
            start()
        }
    }

    private fun softClip(x: Float): Float {
        val a = abs(x)
        return if (a < 0.9f) x else {
            val s = 0.9f + 0.1f * kotlin.math.tanh(((a - 0.9f) / 0.1f).toDouble()).toFloat()
            if (x >= 0f) s else -s
        }
    }

    fun release() {
        running = false
        thread?.join(400)
        thread = null
        deckA.playing = false; deckB.playing = false
        deckA.pcm = ShortArray(0); deckB.pcm = ShortArray(0)
    }
}
