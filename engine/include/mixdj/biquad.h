// RBJ-cookbook biquad filters + 10-band graphic EQ + 3-band DJ isolator. Allocation-free in process().
#pragma once
#include <cmath>
#include <algorithm>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

namespace mixdj {

enum class FilterType { LowPass, HighPass, Peaking, LowShelf, HighShelf };
struct BiquadCoeffs { double b0 = 1, b1 = 0, b2 = 0, a1 = 0, a2 = 0; };

inline BiquadCoeffs designBiquad(FilterType t, double fs, double freq, double q, double gainDb) {
    freq = std::clamp(freq, 15.0, fs * 0.45);
    q = std::max(q, 0.1);
    const double w0 = 2.0 * M_PI * freq / fs;
    const double c = std::cos(w0), s = std::sin(w0);
    const double alpha = s / (2.0 * q);
    const double A = std::pow(10.0, gainDb / 40.0);
    const double sA = 2.0 * std::sqrt(A) * alpha;
    double b0, b1, b2, a0, a1, a2;
    switch (t) {
    case FilterType::LowPass:
        b0 = (1 - c) / 2; b1 = 1 - c; b2 = b0;
        a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha;
        break;
    case FilterType::HighPass:
        b0 = (1 + c) / 2; b1 = -(1 + c); b2 = b0;
        a0 = 1 + alpha; a1 = -2 * c; a2 = 1 - alpha;
        break;
    case FilterType::Peaking:
        b0 = 1 + alpha * A; b1 = -2 * c; b2 = 1 - alpha * A;
        a0 = 1 + alpha / A; a1 = -2 * c; a2 = 1 - alpha / A;
        break;
    case FilterType::LowShelf:
        b0 = A * ((A + 1) - (A - 1) * c + sA);
        b1 = 2 * A * ((A - 1) - (A + 1) * c);
        b2 = A * ((A + 1) - (A - 1) * c - sA);
        a0 = (A + 1) + (A - 1) * c + sA;
        a1 = -2 * ((A - 1) + (A + 1) * c);
        a2 = (A + 1) + (A - 1) * c - sA;
        break;
    default: // HighShelf
        b0 = A * ((A + 1) + (A - 1) * c + sA);
        b1 = -2 * A * ((A - 1) + (A + 1) * c);
        b2 = A * ((A + 1) + (A - 1) * c - sA);
        a0 = (A + 1) - (A - 1) * c + sA;
        a1 = 2 * ((A - 1) - (A + 1) * c);
        a2 = (A + 1) - (A - 1) * c - sA;
        break;
    }
    return {b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0};
}

class Biquad {
public:
    void set(const BiquadCoeffs& c) { c_ = c; }
    void reset() { z1_ = z2_ = 0.0; }
    float process(float x) {
        const double y = c_.b0 * x + z1_;
        z1_ = c_.b1 * x - c_.a1 * y + z2_;
        z2_ = c_.b2 * x - c_.a2 * y;
        return static_cast<float>(y);
    }
private:
    BiquadCoeffs c_;
    double z1_ = 0.0, z2_ = 0.0;
};

class GraphicEq10 {
public:
    static constexpr int kBands = 10;
    static constexpr double kCenters[kBands] = {31.25, 62.5, 125, 250, 500, 1000, 2000, 4000, 8000, 16000};
    void prepare(double fs) {
        fs_ = fs;
        for (int i = 0; i < kBands; ++i) setGainDb(i, 0.0);
        reset();
    }
    void reset() {
        for (auto& b : l_) b.reset();
        for (auto& b : r_) b.reset();
    }
    void setGainDb(int band, double db) {
        if (band < 0 || band >= kBands) return;
        gain_[band] = std::clamp(db, -15.0, 15.0);
        const auto c = designBiquad(FilterType::Peaking, fs_, kCenters[band], 1.41, gain_[band]);
        l_[band].set(c); r_[band].set(c);
    }
    void process(float* l, float* r, int n) {
        for (int b = 0; b < kBands; ++b) {
            if (std::fabs(gain_[b]) < 0.01) continue;
            for (int i = 0; i < n; ++i) {
                l[i] = l_[b].process(l[i]);
                r[i] = r_[b].process(r[i]);
            }
        }
    }
private:
    double fs_ = 44100.0;
    double gain_[kBands] = {};
    Biquad l_[kBands], r_[kBands];
};

// DJ bipolar filter knob: -1.0 (LPF down to 220 Hz) .. 0.0 (bypass) .. +1.0 (HPF up to 3.8 kHz)
class DjFilter {
public:
    void prepare(double fs) { fs_ = fs; lpL_.reset(); lpR_.reset(); hpL_.reset(); hpR_.reset(); }
    void process(float* l, float* r, int n, float knob) {
        if (std::fabs(knob) < 0.02f) return;
        knob = std::clamp(knob, -1.f, 1.f);
        if (knob < 0.f) {
            // Exponential low-pass sweep: 0 -> 18kHz, -1 -> 220Hz
            const double t = 1.0 + knob; // 0..1
            const double freq = 220.0 * std::pow(18000.0 / 220.0, t);
            const auto c = designBiquad(FilterType::LowPass, fs_, freq, 0.95, 0.0);
            lpL_.set(c); lpR_.set(c);
            for (int i = 0; i < n; ++i) { l[i] = lpL_.process(l[i]); r[i] = lpR_.process(r[i]); }
        } else {
            // Exponential high-pass sweep: 0 -> 25Hz, +1 -> 3800Hz
            const double freq = 25.0 * std::pow(3800.0 / 25.0, knob);
            const auto c = designBiquad(FilterType::HighPass, fs_, freq, 0.95, 0.0);
            hpL_.set(c); hpR_.set(c);
            for (int i = 0; i < n; ++i) { l[i] = hpL_.process(l[i]); r[i] = hpR_.process(r[i]); }
        }
    }
private:
    double fs_ = 44100.0;
    Biquad lpL_, lpR_, hpL_, hpR_;
};

}  // namespace mixdj
