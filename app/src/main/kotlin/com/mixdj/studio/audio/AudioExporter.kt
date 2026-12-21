package com.mixdj.studio.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.mixdj.studio.core.ExportFormat
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

object AudioExporter {

    fun writeWav(out: OutputStream, pcm: ShortArray, sampleRate: Int, channels: Int = 2) {
        val dataBytes = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataBytes)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * 2)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray())
            putInt(dataBytes)
        }
        out.write(header.array())
        val buf = ByteBuffer.allocate(16384).order(ByteOrder.LITTLE_ENDIAN)
        var i = 0
        while (i < pcm.size) {
            val n = min(8192, pcm.size - i)
            buf.clear()
            for (k in 0 until n) buf.putShort(pcm[i + k])
            out.write(buf.array(), 0, n * 2)
            i += n
        }
        out.flush()
    }

    /**
     * Encodes stereo 16-bit PCM directly into an M4A (AAC-LC 256 kbps) file using Android's
     * hardware/software MediaCodec + MediaMuxer — zero FFmpeg dependency.
     */
    fun writeM4aFile(destFile: File, pcm: ShortArray, sampleRate: Int, bitrate: Int = 256_000, onProgress: (Float) -> Unit = {}) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32768)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerTrack = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()

        val totalSamples = pcm.size
        var sampleCursor = 0
        var inputDone = false
        var outputDone = false
        val framesTotal = (pcm.size / 2).coerceAtLeast(1)

        try {
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = encoder.getInputBuffer(inIdx)!!
                        buf.clear()
                        if (sampleCursor >= totalSamples) {
                            val pts = (sampleCursor / 2).toLong() * 1_000_000L / sampleRate
                            encoder.queueInputBuffer(inIdx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val maxShorts = min(buf.remaining() / 2, totalSamples - sampleCursor)
                            val chunkShorts = maxShorts - (maxShorts % 2)
                            val bb = buf.order(ByteOrder.LITTLE_ENDIAN)
                            for (k in 0 until chunkShorts) bb.putShort(pcm[sampleCursor + k])
                            val pts = (sampleCursor / 2).toLong() * 1_000_000L / sampleRate
                            encoder.queueInputBuffer(inIdx, 0, chunkShorts * 2, pts, 0)
                            sampleCursor += chunkShorts
                            onProgress((sampleCursor / 2).toFloat() / framesTotal.toFloat())
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        muxerTrack = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIdx >= 0 -> {
                        val encoded = encoder.getOutputBuffer(outIdx)!!
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                        if (info.size > 0 && muxerStarted) {
                            encoded.position(info.offset)
                            encoded.limit(info.offset + info.size)
                            muxer.writeSampleData(muxerTrack, encoded, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
            }
        } finally {
            try { encoder.stop() } catch (_: Throwable) {}
            try { encoder.release() } catch (_: Throwable) {}
            if (muxerStarted) {
                try { muxer.stop() } catch (_: Throwable) {}
            }
            try { muxer.release() } catch (_: Throwable) {}
        }
        onProgress(1f)
    }

    /**
     * Saves directly into public Music/MIX DJ STUDIO/ via MediaStore (appears in phone music players).
     * Returns the saved Uri and display filename.
     */
    fun saveToMusicLibrary(
        context: Context,
        pcm: ShortArray,
        sampleRate: Int,
        baseName: String,
        format: ExportFormat,
        onProgress: (Float) -> Unit = {},
    ): Pair<Uri, String> {
        val cleanName = baseName.replace(Regex("""[\/:*?"<>|]"""), "_").trim().ifBlank { "MIX_DJ_EXPORT" }
        val fileName = "$cleanName.${format.ext}"

        val tempFile = createExportCacheFile(context, fileName)
        if (format == ExportFormat.WAV) {
            FileOutputStream(tempFile).use { writeWav(it, pcm, sampleRate) }
            onProgress(1f)
        } else {
            writeM4aFile(tempFile, pcm, sampleRate, onProgress = onProgress)
        }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.MIME_TYPE, format.mime)
            put(MediaStore.Audio.Media.IS_MUSIC, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/MIX DJ STUDIO")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("MediaStore refused to create export entry")

        resolver.openOutputStream(uri)?.use { dst ->
            tempFile.inputStream().use { src -> src.copyTo(dst) }
        } ?: throw IllegalStateException("Could not open MediaStore output stream")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        return uri to fileName
    }

    fun exportToUri(
        context: Context,
        destUri: Uri,
        pcm: ShortArray,
        sampleRate: Int,
        format: ExportFormat,
        onProgress: (Float) -> Unit = {},
    ) {
        if (format == ExportFormat.WAV) {
            context.contentResolver.openOutputStream(destUri)?.use { writeWav(it, pcm, sampleRate) }
                ?: throw IllegalStateException("Unable to open chosen export location")
            onProgress(1f)
        } else {
            val tmp = createExportCacheFile(context, "tmp_export.m4a")
            writeM4aFile(tmp, pcm, sampleRate, onProgress = onProgress)
            context.contentResolver.openOutputStream(destUri)?.use { dst ->
                tmp.inputStream().use { src -> src.copyTo(dst) }
            } ?: throw IllegalStateException("Unable to open chosen export location")
        }
    }

    fun createShareUri(
        context: Context,
        pcm: ShortArray,
        sampleRate: Int,
        baseName: String,
        format: ExportFormat,
        onProgress: (Float) -> Unit = {},
    ): Uri {
        val cleanName = baseName.replace(Regex("""[\/:*?"<>|]"""), "_").trim().ifBlank { "MIX_DJ_EXPORT" }
        val file = createExportCacheFile(context, "$cleanName.${format.ext}")
        if (format == ExportFormat.WAV) {
            FileOutputStream(file).use { writeWav(it, pcm, sampleRate) }
            onProgress(1f)
        } else {
            writeM4aFile(file, pcm, sampleRate, onProgress = onProgress)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun createExportCacheFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        return File(dir, fileName)
    }
}
