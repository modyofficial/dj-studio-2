package com.mixdj.studio.core

import androidx.compose.runtime.Immutable

enum class StudioTab { HOME, LIBRARY, STUDIO, MIXER, SETTINGS }
enum class StudioSubTab { PRESETS, FX_RACK, EQ, EXPORT }
enum class AppAccent(val label: String, val labelAr: String, val primaryHex: Long, val secondaryHex: Long) {
    CYBER_CRIMSON("Crimson × Ice", "أحمر × ثلجي", 0xFFFF2A36, 0xFF00D4FF),
    ICE_ELECTRIC("Cyber Ice", "أزرق نيون", 0xFF00D4FF, 0xFF6366F1),
    OBSIDIAN_VIOLET("Violet Pulse", "بنفسجي داكن", 0xFFA855F7, 0xFF00D4FF),
}
enum class AppLanguage { AR, EN }
enum class ExportFormat(val ext: String, val mime: String, val label: String) {
    WAV("wav", "audio/wav", "WAV 16-bit (Lossless)"),
    M4A("m4a", "audio/mp4", "M4A / AAC 256 kbps"),
}
enum class LibrarySort { RECENT, NAME, DURATION, ARTIST }

@Immutable
data class TrackAnalysis(
    val bpm: Double,
    val bpmConfidence: Double,
    val keyTonic: Int,
    val keyMinor: Boolean,
    val keyScore: Double,
    val bassRatio: Double,
    val brightRatio: Double,
    val rmsDb: Double,
    val peakDb: Double,
    val crestDb: Double,
    val durationSec: Double,
) {
    val keyName: String
        get() = "${NOTE_NAMES.getOrElse(keyTonic) { "C" }} ${if (keyMinor) "minor" else "major"}"

    val camelotCode: String
        get() = if (keyMinor) CAMELOT_MINOR.getOrElse(keyTonic) { "—" }
                else CAMELOT_MAJOR.getOrElse(keyTonic) { "—" }

    companion object {
        private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        private val CAMELOT_MAJOR = listOf("8B", "3B", "10B", "5B", "12B", "7B", "2B", "9B", "4B", "11B", "6B", "1B")
        private val CAMELOT_MINOR = listOf("5A", "12A", "7A", "2A", "9A", "4A", "11A", "6A", "1A", "8A", "3A", "10A")
    }
}

@Immutable
data class ProFxParams(
    val rate: Double = 0.85,
    val room: Float = 0.82f,
    val damping: Float = 0.50f,
    val wet: Float = 0.36f,
    val preDelayMs: Float = 24f,
    val bassDb: Double = 0.0,
    val trebleDb: Double = 0.0,
    val filterKnob: Float = 0f,
    val eqBands: List<Float> = List(10) { 0f },
    val delayMs: Float = 280f,
    val delayFeedback: Float = 0.34f,
    val delayWet: Float = 0f,
    val stereoWidth: Float = 1.0f,
    val spatial8dAmount: Float = 0f,
    val spatial8dSpeedHz: Float = 0.14f,
    val drive: Float = 0f,
    val compAmount: Float = 0.15f,
    val loudnessMatch: Boolean = true,
) {
    val speedPercent: Int get() = kotlin.math.round(rate * 100.0).toInt()
    val semitonesShift: Double get() = 12.0 * kotlin.math.ln(rate.coerceAtLeast(0.1)) / kotlin.math.ln(2.0)

    fun safeEqArray(): DoubleArray = DoubleArray(10) { i ->
        eqBands.getOrElse(i) { 0f }.coerceIn(-15f, 15f).toDouble()
    }
}

@Immutable
data class StudioPreset(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val tag: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val params: ProFxParams,
    val isCustom: Boolean = false,
)

@Immutable
data class AudioTrackItem(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val dateAddedSec: Long,
) {
    val sizeMb: String get() = "%.1f MB".format(sizeBytes / (1024.0 * 1024.0))
    val durationLabel: String
        get() {
            val s = (durationMs / 1000L).coerceAtLeast(0L)
            return "%d:%02d".format(s / 60, s % 60)
        }
}

@Immutable
data class RecentProject(
    val uri: String,
    val title: String,
    val presetName: String,
    val bpm: Double,
    val keyName: String,
    val durationSec: Double,
    val timestampMs: Long,
)

@Immutable
data class DeckState(
    val label: String,
    val trackTitle: String = "",
    val uri: String = "",
    val loaded: Boolean = false,
    val playing: Boolean = false,
    val positionFraction: Float = 0f,
    val currentMs: Long = 0L,
    val totalMs: Long = 0L,
    val detectedBpm: Double = 0.0,
    val pitchRate: Float = 1.0f,
    val volume: Float = 0.9f,
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val lowKill: Boolean = false,
    val midKill: Boolean = false,
    val highKill: Boolean = false,
    val cueFraction: Float = 0f,
    val peakLevel: Float = 0f,
) {
    val effectiveBpm: Double get() = if (detectedBpm > 0) detectedBpm * pitchRate else 0.0
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

fun formatSec(sec: Double): String {
    val totalSec = sec.toLong().coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

fun t(lang: AppLanguage, ar: String, en: String): String = if (lang == AppLanguage.AR) ar else en
