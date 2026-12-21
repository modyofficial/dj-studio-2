// Mid/Side Stereo Widener + smooth 8D Audio Auto-Panner (ITD Haas offset + equal-power pan LFO).
#pragma once
#include <vector>
#include <cmath>
#include <algorithm>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

namespace mixdj {

inline void applyStereoWidth(float* l, float* r, int n, float width) {
    width = std::clamp(width, 0.f, 2.5f);
    if (std::fabs(width - 1.f) < 0.01f) return;
    for (int i = 0; i < n; ++i) {
        const float mid = 0.5f * (l[i] + r[i]);
        const float side = 0.5f * (l[i] - r[i]) * width;
        l[i] = mid + side;
        r[i] = mid - side;
    }
}

class Spatial8D {
public:
    void prepare(double fs) {
        fs_ = fs;
        // Max ~0.6 ms ITD delay line for binaural feel
        maxItd_ = std::max(8, int(fs * 0.0007) + 2);
        dL_.assign(size_t(maxItd_ + 4), 0.f);
        dR_.assign(size_t(maxItd_ + 4), 0.f);
        idx_ = 0;
    }

    // amount: 0..1, speedHz: typically 0.08 .. 0.40 Hz (1 orbit every 2.5 .. 12.5 s)
    void process(float* l, float* r, int n, float amount, float speedHz) {
        if (amount <= 0.01f || dL_.empty()) return;
        amount = std::clamp(amount, 0.f, 1.f);
        speedHz = std::clamp(speedHz, 0.04f, 1.5f);
        const int sz = int(dL_.size());
        const double dPhase = 2.0 * M_PI * double(speedHz) / fs_;
        double phase = 0.0;

        for (int i = 0; i < n; ++i) {
            const float inL = l[i], inR = r[i];
            dL_[idx_] = inL; dR_[idx_] = inR;

            const float pan = float(std::sin(phase)); // -1 (left) .. +1 (right)
            const float normPan = 0.5f * (pan + 1.f); // 0..1
            const float angle = normPan * float(M_PI * 0.5);
            const float gL = std::cos(angle);
            const float gR = std::sin(angle);

            // Subtle Haas delay on the far ear
            const int itdSamples = int(std::fabs(pan) * amount * float(maxItd_ - 2));
            int rdL = idx_ - (pan > 0 ? itdSamples : 0); if (rdL < 0) rdL += sz;
            int rdR = idx_ - (pan < 0 ? itdSamples : 0); if (rdR < 0) rdR += sz;

            const float pannedL = dL_[rdL] * (0.18f + 1.15f * gL);
            const float pannedR = dR_[rdR] * (0.18f + 1.15f * gR);

            // Gentle spatial depth shimmer as it orbits behind the head
            const float back = 0.90f + 0.10f * float(std::cos(phase));
            l[i] = inL * (1.f - amount) + (pannedL * back) * amount;
            r[i] = inR * (1.f - amount) + (pannedR * back) * amount;

            if (++idx_ >= sz) idx_ = 0;
            phase += dPhase;
        }
    }

private:
    double fs_ = 44100.0;
    int maxItd_ = 32, idx_ = 0;
    std::vector<float> dL_, dR_;
};

}  // namespace mixdj
