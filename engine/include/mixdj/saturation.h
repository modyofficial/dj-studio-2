// Warm tape/tube soft saturation + subtle vinyl warmth. Allocation-free.
#pragma once
#include <cmath>
#include <algorithm>

namespace mixdj {

// drive: 0.0 (bypass) .. 1.0 (heavy warm analog saturation)
inline void applyTapeSaturation(float* l, float* r, int n, float drive) {
    if (drive <= 0.01f) return;
    drive = std::clamp(drive, 0.f, 1.f);
    const float k = 1.f + drive * 4.5f;
    const float norm = 1.f / std::tanh(k);
    const float wet = 0.35f + 0.65f * drive;
    const float dry = 1.f - wet;

    for (int i = 0; i < n; ++i) {
        const float sl = std::tanh(l[i] * k) * norm;
        const float sr = std::tanh(r[i] * k) * norm;
        l[i] = dry * l[i] + wet * sl;
        r[i] = dry * r[i] + wet * sr;
    }
}

}  // namespace mixdj
