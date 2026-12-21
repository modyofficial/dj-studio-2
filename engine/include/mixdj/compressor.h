// Stereo-linked soft-knee bus compressor. Allocation-free.
#pragma once
#include <cmath>
#include <algorithm>

namespace mixdj {

// amount: 0.0 (bypass) .. 1.0 (punchy glue compression)
inline void applyBusCompressor(float* l, float* r, int n, double fs, float amount) {
    if (amount <= 0.01f) return;
    amount = std::clamp(amount, 0.f, 1.f);
    const float threshDb = -6.f - amount * 16.f;   // -6 dB .. -22 dB
    const float ratio = 1.f + amount * 5.f;        // 1:1 .. 6:1
    const float attackCoef = float(std::exp(-1.0 / (fs * 0.008)));  // 8 ms
    const float releaseCoef = float(std::exp(-1.0 / (fs * 0.140))); // 140 ms
    const float makeup = std::pow(10.f, (amount * 4.5f) / 20.f);

    float env = 0.f;
    for (int i = 0; i < n; ++i) {
        const float peak = std::max(std::fabs(l[i]), std::fabs(r[i]));
        env = peak > env ? attackCoef * env + (1.f - attackCoef) * peak
                         : releaseCoef * env + (1.f - releaseCoef) * peak;
        const float envDb = 20.f * std::log10(env + 1e-9f);
        float gainDb = 0.f;
        const float over = envDb - threshDb;
        if (over > 0.f) {
            gainDb = -over * (1.f - 1.f / ratio);
        }
        const float g = std::pow(10.f, gainDb / 20.f) * makeup;
        l[i] *= g;
        r[i] *= g;
    }
}

}  // namespace mixdj
