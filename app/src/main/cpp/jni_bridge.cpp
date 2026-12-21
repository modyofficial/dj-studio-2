#include <jni.h>
#include <algorithm>
#include <vector>
#include <cmath>
#include "mixdj/analysis.h"
#include "mixdj/autodj.h"
#include "mixdj/fft_spectrum.h"

extern "C" {

// Returns [bpm, bpmConfidence, keyTonic, keyMinor(0/1), keyScore, bassRatio, brightRatio, rmsDb, peakDb, crestDb, durationSec]
JNIEXPORT jdoubleArray JNICALL
Java_com_mixdj_studio_core_NativeDsp_analyze(JNIEnv* env, jobject, jshortArray pcm, jint sampleRate) {
    const jsize n = env->GetArrayLength(pcm);
    const jsize frames = n / 2;
    jshort* p = env->GetShortArrayElements(pcm, nullptr);
    mixdj::TrackProfile r = mixdj::analyzeTrack(reinterpret_cast<const int16_t*>(p), size_t(frames), double(sampleRate));
    env->ReleaseShortArrayElements(pcm, p, JNI_ABORT);
    const jdouble vals[11] = {
        r.bpm, r.bpmConfidence, double(r.keyTonic), r.keyMinor ? 1.0 : 0.0,
        r.keyScore, r.bassRatio, r.brightRatio, r.rmsDb, r.peakDb, r.crestDb, r.durationSec
    };
    jdoubleArray out = env->NewDoubleArray(11);
    env->SetDoubleArrayRegion(out, 0, 11, vals);
    return out;
}

// Full 24-param pro render chain
JNIEXPORT jshortArray JNICALL
Java_com_mixdj_studio_core_NativeDsp_renderPro(
    JNIEnv* env, jobject,
    jshortArray pcm, jint sampleRate,
    jdouble rate, jfloat room, jfloat damping, jfloat wet, jfloat preDelayMs,
    jdouble bassDb, jdouble trebleDb, jfloat filterKnob,
    jdoubleArray eqBands,
    jfloat delayMs, jfloat delayFeedback, jfloat delayWet,
    jfloat stereoWidth, jfloat spatial8dAmount, jfloat spatial8dSpeedHz,
    jfloat drive, jfloat compAmount, jboolean loudnessMatch
) {
    const jsize n = env->GetArrayLength(pcm);
    const jsize frames = n / 2;
    jshort* p = env->GetShortArrayElements(pcm, nullptr);

    mixdj::ProFxParams fx;
    fx.rate = rate;
    fx.room = room;
    fx.damping = damping;
    fx.wet = wet;
    fx.preDelayMs = preDelayMs;
    fx.bassDb = bassDb;
    fx.trebleDb = trebleDb;
    fx.filterKnob = filterKnob;
    fx.delayMs = delayMs;
    fx.delayFeedback = delayFeedback;
    fx.delayWet = delayWet;
    fx.stereoWidth = stereoWidth;
    fx.spatial8dAmount = spatial8dAmount;
    fx.spatial8dSpeedHz = spatial8dSpeedHz;
    fx.drive = drive;
    fx.compAmount = compAmount;
    fx.loudnessMatch = (loudnessMatch == JNI_TRUE);

    if (eqBands != nullptr && env->GetArrayLength(eqBands) >= 10) {
        jdouble tmp[10];
        env->GetDoubleArrayRegion(eqBands, 0, 10, tmp);
        for (int i = 0; i < 10; ++i) fx.eq[i] = tmp[i];
    }

    auto y = mixdj::renderProInt16(reinterpret_cast<const int16_t*>(p), size_t(frames), double(sampleRate), fx);
    env->ReleaseShortArrayElements(pcm, p, JNI_ABORT);

    jshortArray out = env->NewShortArray(jsize(y.size()));
    env->SetShortArrayRegion(out, 0, jsize(y.size()), reinterpret_cast<const jshort*>(y.data()));
    return out;
}

// Compute FFT spectrum magnitudes (0..1) from an interleaved stereo PCM window
JNIEXPORT jfloatArray JNICALL
Java_com_mixdj_studio_core_NativeDsp_computeSpectrum(
    JNIEnv* env, jobject,
    jshortArray windowStereo, jint sampleRate, jint bands
) {
    const jsize n = env->GetArrayLength(windowStereo);
    const size_t frames = size_t(n / 2);
    jshort* p = env->GetShortArrayElements(windowStereo, nullptr);
    std::vector<float> mono(frames);
    for (size_t i = 0; i < frames; ++i) {
        mono[i] = (float(p[2 * i]) + float(p[2 * i + 1])) * (0.5f / 32768.f);
    }
    env->ReleaseShortArrayElements(windowStereo, p, JNI_ABORT);

    const int safeBands = std::clamp(int(bands), 8, 64);
    auto spec = mixdj::computeSpectrumBands(mono.data(), mono.size(), double(sampleRate), safeBands);
    jfloatArray out = env->NewFloatArray(jsize(spec.size()));
    env->SetFloatArrayRegion(out, 0, jsize(spec.size()), spec.data());
    return out;
}

// Blend two stereo PCM tracks with an equal-power crossfade transition
JNIEXPORT jshortArray JNICALL
Java_com_mixdj_studio_core_NativeDsp_renderCrossfadeMix(
    JNIEnv* env, jobject,
    jshortArray pcmA, jshortArray pcmB, jint sampleRate, jdouble xfadeSec
) {
    const jsize nA = env->GetArrayLength(pcmA);
    const jsize nB = env->GetArrayLength(pcmB);
    jshort* pA = env->GetShortArrayElements(pcmA, nullptr);
    jshort* pB = env->GetShortArrayElements(pcmB, nullptr);

    auto mixed = mixdj::renderCrossfadeMix(
        reinterpret_cast<const int16_t*>(pA), size_t(nA / 2),
        reinterpret_cast<const int16_t*>(pB), size_t(nB / 2),
        double(sampleRate), xfadeSec
    );

    env->ReleaseShortArrayElements(pcmA, pA, JNI_ABORT);
    env->ReleaseShortArrayElements(pcmB, pB, JNI_ABORT);

    jshortArray out = env->NewShortArray(jsize(mixed.size()));
    env->SetShortArrayRegion(out, 0, jsize(mixed.size()), reinterpret_cast<const jshort*>(mixed.data()));
    return out;
}

}  // extern "C"
