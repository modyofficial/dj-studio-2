// Stereo Ping-Pong Delay / Echo with feedback low-pass damping. Allocation-free in process().
#pragma once
#include <vector>
#include <cmath>
#include <algorithm>

namespace mixdj {

class PingPongDelay {
public:
    void prepare(double fs, double maxDelayMs = 1200.0) {
        fs_ = fs;
        const size_t cap = size_t(fs * maxDelayMs / 1000.0) + 4;
        bufL_.assign(cap, 0.f);
        bufR_.assign(cap, 0.f);
        idx_ = 0;
        lpL_ = lpR_ = 0.f;
    }

    void process(float* l, float* r, int n, float delayMs, float feedback, float wet, float damping = 0.35f) {
        if (wet <= 0.001f || bufL_.empty()) return;
        const int sz = int(bufL_.size());
        const int delaySmp = std::clamp(int(delayMs * fs_ / 1000.0), 1, sz - 2);
        const float fb = std::clamp(feedback, 0.f, 0.88f);
        const float d1 = std::clamp(damping, 0.f, 0.9f);
        const float d2 = 1.f - d1;
        const float w = std::clamp(wet, 0.f, 0.95f);

        for (int i = 0; i < n; ++i) {
            int rd = idx_ - delaySmp;
            if (rd < 0) rd += sz;
            const float dl = bufL_[rd];
            const float dr = bufR_[rd];
            lpL_ = dl * d2 + lpL_ * d1;
            lpR_ = dr * d2 + lpR_ * d1;

            // Ping-pong cross feedback
            const float inL = l[i], inR = r[i];
            bufL_[idx_] = inL + lpR_ * fb;
            bufR_[idx_] = inR + lpL_ * fb;
            if (++idx_ >= sz) idx_ = 0;

            l[i] = inL + dl * w;
            r[i] = inR + dr * w;
        }
    }

private:
    double fs_ = 44100.0;
    std::vector<float> bufL_, bufR_;
    int idx_ = 0;
    float lpL_ = 0.f, lpR_ = 0.f;
};

}  // namespace mixdj
