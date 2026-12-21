package com.mixdj.studio.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class DecodedAudio(val pcm: ShortArray, val sampleRate: Int, val title: String)

object AudioDecoder {

    /**
     * Decodes any Android-supported audio file (MP3, WAV, M4A, AAC, FLAC, OGG, OPUS)
     * into interleaved stereo 16-bit PCM. Supports up to maxSeconds (default 8 min)
     * to keep mobile RAM safe even when processing 2 tracks in DJ Mixer.
     */
    fun decode(
        context: Context,
        uri: Uri,
        title: String,
        maxSeconds: Int = 480,
        onProgress: (Float) -> Unit = {},
    ): DecodedAudio {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            if (f.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                trackIndex = i
                format = f
                break
            }
        }
        require(trackIndex >= 0 && format != null) { "No audio track found in selected file" }
        extractor.selectTrack(trackIndex)

        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
            format.getLong(MediaFormat.KEY_DURATION)
        } else 0L
        var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var pcmEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else AudioFormat.ENCODING_PCM_16BIT

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val outBytes = ByteArrayOutputStream(1024 * 1024)
        val info = MediaCodec.BufferInfo()
        var maxFrames = sampleRate.toLong() * maxSeconds.toLong()
        var totalFrames = 0L
        var inputDone = false
        var outputDone = false
        var lastPct = -1

        try {
            while (!outputDone && totalFrames < maxFrames) {
                if (!inputDone) {
                    val idx = codec.dequeueInputBuffer(10_000)
                    if (idx >= 0) {
                        val buf = codec.getInputBuffer(idx)!!
                        val sz = extractor.readSampleData(buf, 0)
                        if (sz < 0) {
                            codec.queueInputBuffer(idx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(idx, 0, sz, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx >= 0 -> {
                        val buf = codec.getOutputBuffer(outIdx)!!
                        if (info.size > 0) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val bb = buf.slice().order(ByteOrder.LITTLE_ENDIAN)
                            val bytesPerSample = when (pcmEncoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> 4
                                AudioFormat.ENCODING_PCM_8BIT -> 1
                                else -> 2
                            }
                            val frameBytes = max(1, channels * bytesPerSample)
                            val chunkFrames = info.size / frameBytes
                            val useFrames = min(chunkFrames.toLong(), maxFrames - totalFrames).toInt()
                            for (f in 0 until useFrames) {
                                val lSample: Short
                                val rSample: Short
                                if (channels == 1) {
                                    val s = readSampleAsShort(bb, pcmEncoding)
                                    lSample = s; rSample = s
                                } else {
                                    lSample = readSampleAsShort(bb, pcmEncoding)
                                    rSample = readSampleAsShort(bb, pcmEncoding)
                                    // Skip extra surround channels if present
                                    for (c in 2 until channels) {
                                        readSampleAsShort(bb, pcmEncoding)
                                    }
                                }
                                outBytes.write(lSample.toInt() and 0xFF)
                                outBytes.write((lSample.toInt() ushr 8) and 0xFF)
                                outBytes.write(rSample.toInt() and 0xFF)
                                outBytes.write((rSample.toInt() ushr 8) and 0xFF)
                            }
                            totalFrames += useFrames
                            if (durationUs > 0) {
                                val pct = ((info.presentationTimeUs * 100L) / durationUs).toInt().coerceIn(0, 99)
                                if (pct != lastPct) { lastPct = pct; onProgress(pct / 100f) }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val nf = codec.outputFormat
                        sampleRate = nf.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && nf.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = nf.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                        maxFrames = sampleRate.toLong() * maxSeconds.toLong()
                    }
                }
            }
        } finally {
            try { codec.stop() } catch (_: Throwable) {}
            try { codec.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }

        val raw = outBytes.toByteArray()
        val samples = ShortArray(raw.size / 2)
        java.nio.ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples)
        onProgress(1f)
        return DecodedAudio(samples, sampleRate, title)
    }

    private fun readSampleAsShort(bb: java.nio.ByteBuffer, encoding: Int): Short = when (encoding) {
        AudioFormat.ENCODING_PCM_FLOAT -> {
            val v = bb.float.coerceIn(-1f, 1f)
            (v * 32767f).toInt().toShort()
        }
        AudioFormat.ENCODING_PCM_8BIT -> {
            val u = bb.get().toInt() and 0xFF
            ((u - 128) * 256).coerceIn(-32768, 32767).toShort()
        }
        else -> bb.short
    }

    fun buildPeaks(pcm: ShortArray, bars: Int = 200): FloatArray {
        val frames = pcm.size / 2
        if (frames == 0) return FloatArray(bars)
        val out = FloatArray(bars)
        val step = max(1, frames / bars)
        var maxV = 1
        val raw = IntArray(bars)
        for (b in 0 until bars) {
            val start = b * step
            val end = min(frames, start + step)
            var pk = 0
            val stride = max(1, (end - start) / 64)
            var i = start
            while (i < end) {
                val v = max(abs(pcm[2 * i].toInt()), abs(pcm[2 * i + 1].toInt()))
                if (v > pk) pk = v
                i += stride
            }
            raw[b] = pk
            if (pk > maxV) maxV = pk
        }
        for (b in 0 until bars) out[b] = (raw[b].toFloat() / maxV.toFloat()).coerceIn(0.06f, 1f)
        return out
    }
}
