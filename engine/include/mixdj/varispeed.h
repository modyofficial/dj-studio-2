// Varispeed (tape-style): speed and pitch change together. 4-point Hermite interpolation.
#pragma once
#include <vector>
#include <cmath>
#include <algorithm>
#include <cstddef>

namespace mixdj {

inline float hermiteAt(const float* x, long n, double pos) {
    const long i = long(std::floor(pos));
    const float f = float(pos - double(i));
    auto s = [&](long k) { return (k < 0 || k >= n) ? 0.f : x[k]; };
    const float y0 = s(i - 1), y1 = s(i), y2 = s(i + 1), y3 = s(i + 2);
    const float c1 = 0.5f * (y2 - y0);
    const float c2 = y0 - 2.5f * y1 + 2.f * y2 - 0.5f * y3;
    const float c3 = 0.5f * (y3 - y0) + 1.5f * (y1 - y2);
    return ((c3 * f + c2) * f + c1) * f + y1;
}

inline std::vector<float> varispeed(const std::vector<float>& in, double rate) {
    rate = std::clamp(rate, 0.4, 2.5);
    const size_t outLen = size_t(std::max(1.0, double(in.size()) / rate));
    std::vector<float> out(outLen);
    for (size_t k = 0; k < out.size(); ++k) {
        out[k] = hermiteAt(in.data(), long(in.size()), double(k) * rate);
    }
    return out;
}

}  // namespace mixdj
