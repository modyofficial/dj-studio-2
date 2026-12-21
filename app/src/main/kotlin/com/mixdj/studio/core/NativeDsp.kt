package com.mixdj.studio.core

object NativeDsp {
    init {
        System.loadLibrary("mixdj_dsp")
    }

    external fun analyze(pcm: ShortArray, sampleRate: Int): DoubleArray

    external fun renderPro(
        pcm: ShortArray,
        sampleRate: Int,
        rate: Double,
        room: Float,
        damping: Float,
        wet: Float,
        preDelayMs: Float,
        bassDb: Double,
        trebleDb: Double,
        filterKnob: Float,
        eqBands: DoubleArray,
        delayMs: Float,
        delayFeedback: Float,
        delayWet: Float,
        stereoWidth: Float,
        spatial8dAmount: Float,
        spatial8dSpeedHz: Float,
        drive: Float,
        compAmount: Float,
        loudnessMatch: Boolean,
    ): ShortArray

    external fun computeSpectrum(windowStereo: ShortArray, sampleRate: Int, bands: Int): FloatArray

    external fun renderCrossfadeMix(
        pcmA: ShortArray,
        pcmB: ShortArray,
        sampleRate: Int,
        xfadeSec: Double,
    ): ShortArray
}

fun TrackAnalysis.Companion.fromNative(a: DoubleArray): TrackAnalysis = TrackAnalysis(
    bpm = a[0],
    bpmConfidence = a[1],
    keyTonic = a[2].toInt().coerceIn(0, 11),
    keyMinor = a[3] > 0.5,
    keyScore = a[4],
    bassRatio = a[5],
    brightRatio = a[6],
    rmsDb = a[7],
    peakDb = a[8],
    crestDb = a[9],
    durationSec = a[10],
)

fun renderWithProFx(pcm: ShortArray, sampleRate: Int, fx: ProFxParams): ShortArray =
    NativeDsp.renderPro(
        pcm = pcm,
        sampleRate = sampleRate,
        rate = fx.rate,
        room = fx.room,
        damping = fx.damping,
        wet = fx.wet,
        preDelayMs = fx.preDelayMs,
        bassDb = fx.bassDb,
        trebleDb = fx.trebleDb,
        filterKnob = fx.filterKnob,
        eqBands = fx.safeEqArray(),
        delayMs = fx.delayMs,
        delayFeedback = fx.delayFeedback,
        delayWet = fx.delayWet,
        stereoWidth = fx.stereoWidth,
        spatial8dAmount = fx.spatial8dAmount,
        spatial8dSpeedHz = fx.spatial8dSpeedHz,
        drive = fx.drive,
        compAmount = fx.compAmount,
        loudnessMatch = fx.loudnessMatch,
    )
