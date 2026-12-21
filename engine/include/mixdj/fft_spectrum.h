// Lightweight radix-2 Cooley-Tukey FFT to compute log-spaced spectrum bands for live visualizer.
#pragma once
#include <vector>
#include <complex>
#include <cmath>
#include <algorithm>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

namespace mixdj {

inline void fftRadix2(std::vector<std::complex<double>>& a) {
    const size_t n = a.size();
    for (size_t i = 1, j = 0; i < n; ++i) {
        size_t bit = n >> 1;
        for (; j & bit; bit >>= 1) j ^= bit;
        j ^= bit;
        if (i < j) std::swap(a[i], a[j]);
    }
    for (size_t len = 2; len <= n; len <<= 1) {
        const double ang = -2.0 * M_PI / double(len);
        const std::complex<double> wlen(std::cos(ang), std::sin(ang));
        for (size_t i = 0; i < n; i += len) {
            std::complex<double> w(1.0, 0.0);
            for (size_t j = 0; j < len / 2; ++j) {
                const auto u = a[i + j];
                const auto v = a[i + j + len / 2] * w;
                a[i + j] = u + v;
                a[i + j + len / 2] = u - v;
                w *= wlen;
            }
        }
    }
}

inline std::vector<float> computeSpectrumBands(const float* mono, size_t len, double fs, int bands = 32) {
    const size_t N = 1024;
    std::vector<float> out(size_t(bands), 0.f);
    if (len < 64) return out;
    std::vector<std::complex<double>> buf(N, {0.0, 0.0});
    const size_t use = std::min(len, N);
    for (size_t i = 0; i < use; ++i) {
        const double w = 0.5 - 0.5 * std::cos(2.0 * M_PI * double(i) / double(std::max<size_t>(1, use - 1)));
        buf[i] = {double(mono[i]) * w, 0.0};
    }
    fftRadix2(buf);
    const size_t half = N / 2;
    const double minF = 35.0, maxF = std::min(16000.0, fs * 0.48);
    for (int b = 0; b < bands; ++b) {
        const double f0 = minF * std::pow(maxF / minF, double(b) / bands);
        const double f1 = minF * std::pow(maxF / minF, double(b + 1) / bands);
        const size_t k0 = std::clamp(size_t(f0 * N / fs), size_t(1), half - 1);
        const size_t k1 = std::clamp(size_t(std::ceil(f1 * N / fs)), k0 + 1, half);
        double mx = 0.0;
        for (size_t k = k0; k < k1; ++k) {
            mx = std::max(mx, std::abs(buf[k]) / (double(N) * 0.25));
        }
        const double db = 20.0 * std::log10(mx + 1e-6);
        out[size_t(b)] = float(std::clamp((db + 54.0) / 54.0, 0.0, 1.0));
    }
    return out;
}

}  // namespace mixdj
