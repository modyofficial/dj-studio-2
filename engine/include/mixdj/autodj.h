// Full Pro DSP Render Chain for MIX DJ STUDIO PRO v2.0.
// Chain: Varispeed -> 10-Band EQ -> Low/High Shelf -> DJ Filter -> Tape Saturation
//        -> Ping-Pong Delay -> Freeverb Reverb -> Stereo Width -> 8D Auto-Panner
//        -> Bus Compressor -> Loudness Match -> Soft Limiter.
#pragma once
#include "biquad.h"
#include "reverb.h"
#include "varispeed.h"
#include "delay.h"
#include "stereo.h"
#include "saturation.h"
#include "compressor.h"
#include <cstdint>
#include <vector>
#include <algorithm>
#include <cmath>

namespace mixdj {

struct ProFxParams {
    double rate = 0.85;
    // Reverb
    float room = 0.8f;
    float damping = 0.5f;
    float wet = 0.35f;
    float preDelayMs = 20.f;
    // Tone shelves + DJ filter
    double bassDb = 0.0;
    double trebleDb = 0.0;
    float filterKnob = 0.f;     // -1 LPF .. 0 off .. +1 HPF
    // 10-Band Graphic EQ
    double eq[10] = {0,0,0,0,0,0,0,0,0,0};
    // Delay / Echo
    float delayMs = 280.f;
    float delayFeedback = 0.35f;
    float delayWet = 0.f;
    // Spatial / 8D
    float stereoWidth = 1.f;    // 0 mono .. 1 normal .. 2 wide
    float spatial8dAmount = 0.f;// 0..1
    float spatial8dSpeedHz = 0.14f;
    // Analog Character & Dynamics
    float drive = 0.f;          // 0..1 tape saturation
    float compAmount = 0.f;     // 0..1 bus glue compressor
    bool loudnessMatch = true;
};

// Backwards-compatible wrapper
struct SlowedReverbParams {
    double rate = 0.85;
    float room = 0.8f, damping = 0.5f, wet = 0.35f, preDelayMs = 20.f;
    double bassDb = 0.0, trebleDb = 0.0;
};

inline float softLimit(float x) {
    const float a = std::fabs(x);
    return a < 0.9f ? x : std::copysign(0.9f + 0.1f * std::tanh((a - 0.9f) / 0.1f), x);
}

inline std::vector<int16_t> renderProInt16(const int16_t* in, size_t frames, double fs, const ProFxParams& p) {
    double eIn = 0;
    for (size_t i = 0; i < frames * 2; ++i) eIn += double(in[i]) * double(in[i]);
    const double rmsIn = frames ? std::sqrt(eIn / double(frames * 2)) / 32768.0 : 0.0;

    auto chan = [&](int c) {
        std::vector<float> v(frames);
        for (size_t i = 0; i < frames; ++i) v[i] = float(in[2 * i + c]) * (1.f / 32768.f);
        return std::fabs(p.rate - 1.0) < 1e-6 ? v : varispeed(v, p.rate);
    };

    std::vector<float> L = chan(0), R = chan(1);
    const size_t minLen = std::min(L.size(), R.size());
    L.resize(minLen); R.resize(minLen);

    // Extra tail for reverb / delay so nothing cuts off abruptly
    double tailSec = 0.0;
    if (p.wet > 0.01f) tailSec = std::max(tailSec, 2.5);
    if (p.delayWet > 0.01f) tailSec = std::max(tailSec, std::min(3.5, double(p.delayMs) * 0.001 * (2.0 + p.delayFeedback * 6.0)));
    const size_t tail = size_t(fs * tailSec);
    L.resize(L.size() + tail, 0.f);
    R.resize(L.size(), 0.f);
    const int n = int(L.size());

    // 1. 10-band Graphic EQ
    bool anyEq = false;
    for (int i = 0; i < 10; ++i) if (std::fabs(p.eq[i]) > 0.01) anyEq = true;
    if (anyEq) {
        GraphicEq10 geq;
        geq.prepare(fs);
        for (int i = 0; i < 10; ++i) geq.setGainDb(i, p.eq[i]);
        geq.process(L.data(), R.data(), n);
    }

    // 2. Low/High Shelves
    if (std::fabs(p.bassDb) > 0.01) {
        Biquad a, b;
        const auto c = designBiquad(FilterType::LowShelf, fs, 120.0, 0.707, p.bassDb);
        a.set(c); b.set(c);
        for (int i = 0; i < n; ++i) { L[i] = a.process(L[i]); R[i] = b.process(R[i]); }
    }
    if (std::fabs(p.trebleDb) > 0.01) {
        Biquad a, b;
        const auto c = designBiquad(FilterType::HighShelf, fs, 8000.0, 0.707, p.trebleDb);
        a.set(c); b.set(c);
        for (int i = 0; i < n; ++i) { L[i] = a.process(L[i]); R[i] = b.process(R[i]); }
    }

    // 3. DJ Filter (HPF / LPF)
    if (std::fabs(p.filterKnob) >= 0.02f) {
        DjFilter df; df.prepare(fs);
        df.process(L.data(), R.data(), n, p.filterKnob);
    }

    // 4. Analog Tape Saturation
    if (p.drive > 0.01f) {
        applyTapeSaturation(L.data(), R.data(), n, p.drive);
    }

    // 5. Stereo Ping-Pong Delay
    if (p.delayWet > 0.005f) {
        PingPongDelay dl; dl.prepare(fs, 1500.0);
        dl.process(L.data(), R.data(), n, p.delayMs, p.delayFeedback, p.delayWet, 0.35f);
    }

    // 6. Freeverb Stereo Reverb
    if (p.wet > 0.001f) {
        Reverb rv; rv.prepare(fs);
        rv.setParams(p.room, p.damping, p.wet, 1.f, 1.f, p.preDelayMs);
        rv.process(L.data(), R.data(), n);
    }

    // 7. Stereo Widener
    applyStereoWidth(L.data(), R.data(), n, p.stereoWidth);

    // 8. 8D Audio Spatial Orbit
    if (p.spatial8dAmount > 0.01f) {
        Spatial8D s8; s8.prepare(fs);
        s8.process(L.data(), R.data(), n, p.spatial8dAmount, p.spatial8dSpeedHz);
    }

    // 9. Bus Glue Compressor
    if (p.compAmount > 0.01f) {
        applyBusCompressor(L.data(), R.data(), n, fs, p.compAmount);
    }

    // 10. Loudness Match + Soft Limiter
    float gain = 1.f;
    if (p.loudnessMatch) {
        double eOut = 0;
        for (int i = 0; i < n; ++i) eOut += double(L[i]) * L[i] + double(R[i]) * R[i];
        const double rmsOut = n ? std::sqrt(eOut / (2.0 * n)) : 0.0;
        gain = rmsOut > 1e-6 ? float(std::min(2.2, std::max(0.35, rmsIn / rmsOut))) : 1.f;
    }

    std::vector<int16_t> out(size_t(n) * 2);
    for (int i = 0; i < n; ++i) {
        out[2 * i]     = int16_t(std::lrint(std::clamp(softLimit(L[i] * gain), -1.f, 1.f) * 32767.f));
        out[2 * i + 1] = int16_t(std::lrint(std::clamp(softLimit(R[i] * gain), -1.f, 1.f) * 32767.f));
    }
    return out;
}

inline std::vector<int16_t> renderInt16(const int16_t* in, size_t frames, double fs, const SlowedReverbParams& p) {
    ProFxParams pr;
    pr.rate = p.rate; pr.room = p.room; pr.damping = p.damping; pr.wet = p.wet;
    pr.preDelayMs = p.preDelayMs; pr.bassDb = p.bassDb; pr.trebleDb = p.trebleDb;
    return renderProInt16(in, frames, fs, pr);
}

// Blend two stereo PCM tracks with an equal-power crossfade transition (for DJ Mixer export).
inline std::vector<int16_t> renderCrossfadeMix(
    const int16_t* a, size_t framesA,
    const int16_t* b, size_t framesB,
    double fs, double xfadeSec
) {
    const size_t xfadeFrames = std::min({framesA, framesB, size_t(std::max(0.5, xfadeSec) * fs)});
    const size_t totalFrames = framesA + framesB - xfadeFrames;
    std::vector<int16_t> out(totalFrames * 2, 0);
    const size_t bStart = framesA - xfadeFrames;
    for (size_t i = 0; i < totalFrames; ++i) {
        float l = 0.f, r = 0.f;
        if (i < bStart) {
            l = float(a[2 * i]) / 32768.f;
            r = float(a[2 * i + 1]) / 32768.f;
        } else if (i < framesA) {
            const float t = float(i - bStart) / float(std::max<size_t>(1, xfadeFrames));
            const float ga = std::cos(t * float(M_PI * 0.5));
            const float gb = std::sin(t * float(M_PI * 0.5));
            const size_t bi = i - bStart;
            l = (float(a[2 * i]) * ga + float(b[2 * bi]) * gb) / 32768.f;
            r = (float(a[2 * i + 1]) * ga + float(b[2 * bi + 1]) * gb) / 32768.f;
        } else {
            const size_t bi = i - bStart;
            l = float(b[2 * bi]) / 32768.f;
            r = float(b[2 * bi + 1]) / 32768.f;
        }
        out[2 * i]     = int16_t(std::lrint(std::clamp(softLimit(l), -1.f, 1.f) * 32767.f));
        out[2 * i + 1] = int16_t(std::lrint(std::clamp(softLimit(r), -1.f, 1.f) * 32767.f));
    }
    return out;
}

}  // namespace mixdj
