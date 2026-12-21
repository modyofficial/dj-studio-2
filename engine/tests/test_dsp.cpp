#include "mixdj/biquad.h"
#include "mixdj/reverb.h"
#include "mixdj/varispeed.h"
#include "mixdj/bpm.h"
#include "mixdj/autodj.h"
#include "mixdj/analysis.h"
#include "mixdj/delay.h"
#include "mixdj/stereo.h"
#include "mixdj/saturation.h"
#include "mixdj/compressor.h"
#include "mixdj/fft_spectrum.h"
#include <cstdio>
#include <cstdlib>

using namespace mixdj;
static int fails = 0, total = 0;
#define CHECK(c, msg, ...) do { ++total; if (!(c)) { ++fails; printf("FAIL: " msg "\n", ##__VA_ARGS__); } else printf("ok:   " msg "\n", ##__VA_ARGS__); } while (0)
static const double FS = 44100;

static std::vector<float> sine(double f, double sec, double amp = 0.5) {
    std::vector<float> v(size_t(FS * sec));
    for (size_t i = 0; i < v.size(); ++i) v[i] = float(amp * std::sin(2 * M_PI * f * i / FS));
    return v;
}
static double rms(const float* x, size_t a, size_t b) {
    double s = 0;
    for (size_t i = a; i < b; ++i) s += double(x[i]) * x[i];
    return std::sqrt(s / double(b - a));
}
static double gainDb(Biquad& bq, double f) {
    bq.reset(); auto x = sine(f, 1.0);
    for (auto& s : x) s = bq.process(s);
    return 20 * std::log10(rms(x.data(), x.size() / 2, x.size()) / rms(sine(f, 1.0).data(), 22050, 44100));
}
static std::vector<float> clicks(double bpm, double sec) {
    std::vector<float> v(size_t(FS * sec), 0.f);
    const double step = FS * 60 / bpm;
    for (double p = 0; p < v.size() - 300; p += step)
        for (int i = 0; i < 220; ++i)
            v[size_t(p) + i] += float(0.8 * std::sin(2 * M_PI * 1000 * i / FS) * std::exp(-i / 40.0));
    return v;
}

int main() {
    // Biquad + DJ Filter
    Biquad b; b.set(designBiquad(FilterType::LowPass, FS, 1000, 0.707, 0));
    CHECK(std::fabs(gainDb(b, 100)) < 0.2, "LPF 1k passes 100 Hz");
    CHECK(gainDb(b, 10000) < -30, "LPF 1k attenuates 10 kHz");
    b.set(designBiquad(FilterType::HighPass, FS, 1000, 0.707, 0));
    CHECK(gainDb(b, 100) < -30 && std::fabs(gainDb(b, 10000)) < 0.2, "HPF 1k works");
    b.set(designBiquad(FilterType::Peaking, FS, 1000, 1.41, 12));
    CHECK(std::fabs(gainDb(b, 1000) - 12) < 0.3, "Peaking +12 dB @1k");
    b.set(designBiquad(FilterType::LowShelf, FS, 120, 0.707, 9));
    CHECK(std::fabs(gainDb(b, 40) - 9) < 0.7 && std::fabs(gainDb(b, 5000)) < 0.3, "LowShelf +9 dB");

    {
        DjFilter df; df.prepare(FS);
        auto l = sine(5000, 0.5), r = l;
        df.process(l.data(), r.data(), int(l.size()), -0.85f);
        CHECK(rms(l.data(), 10000, 20000) < rms(r.data(), 0, 1000) * 0.5 || rms(l.data(), 10000, 20000) < 0.1, "DJ LPF cuts highs");
        auto hl = sine(80, 0.5), hr = hl;
        df.process(hl.data(), hr.data(), int(hl.size()), +0.85f);
        CHECK(rms(hl.data(), 10000, 20000) < 0.1, "DJ HPF cuts lows");
    }

    // 10-band EQ
    GraphicEq10 eq; eq.prepare(FS); eq.setGainDb(5, 12);
    auto xl = sine(1000, 1.0), xr = xl; eq.process(xl.data(), xr.data(), int(xl.size()));
    double eg = 20 * std::log10(rms(xl.data(), 22050, 44100) / rms(sine(1000, 1).data(), 22050, 44100));
    CHECK(std::fabs(eg - 12) < 0.3, "10-band EQ band 6 +12 dB (%.2f dB)", eg);

    // Reverb
    {
        Reverb rv; rv.prepare(FS); rv.setParams(0.9f, 0.3f, 1.f, 0.f, 1.f, 0.f);
        const int n = int(FS * 4); std::vector<float> l(n, 0.f), r(n, 0.f); l[0] = r[0] = 1.f;
        rv.process(l.data(), r.data(), n);
        CHECK(std::isfinite(l[n/2]) && rms(l.data(), 22050, 33075) > 1e-5, "Reverb finite + audible tail");
    }

    // Ping-Pong Delay
    {
        PingPongDelay dl; dl.prepare(FS, 1000.0);
        const int n = int(FS * 1.2);
        std::vector<float> l(n, 0.f), r(n, 0.f);
        l[0] = 1.f;
        dl.process(l.data(), r.data(), n, 250.f, 0.5f, 0.6f);
        const size_t echoIdx = size_t(FS * 0.25);
        CHECK(std::fabs(l[echoIdx]) > 0.2f || std::fabs(r[echoIdx]) > 0.2f, "PingPong Delay echo appears at 250 ms");
        const size_t echo2 = size_t(FS * 0.50);
        CHECK(std::fabs(r[echo2]) > 0.1f, "PingPong Delay cross-feeds to R at 500 ms");
    }

    // Stereo Width + 8D Audio Spatializer
    {
        std::vector<float> l(1024, 0.5f), r(1024, -0.2f);
        applyStereoWidth(l.data(), r.data(), 1024, 0.0f);
        CHECK(std::fabs(l[100] - r[100]) < 1e-5, "Stereo width=0 collapses to mono");

        auto s8l = sine(440, 4.0, 0.4), s8r = s8l;
        Spatial8D s8; s8.prepare(FS);
        s8.process(s8l.data(), s8r.data(), int(s8l.size()), 1.0f, 0.25f);
        // At 1 second (quarter orbit @ 0.25 Hz), L and R should clearly differ
        double rl = rms(s8l.data(), size_t(FS * 0.8), size_t(FS * 1.2));
        double rr = rms(s8r.data(), size_t(FS * 0.8), size_t(FS * 1.2));
        CHECK(std::fabs(rl - rr) > 0.08, "8D Audio orbits L/R (rl=%.3f rr=%.3f)", rl, rr);
    }

    // Tape Saturation + Bus Compressor
    {
        auto l = sine(220, 0.2, 0.5), r = l, orig = l;
        applyTapeSaturation(l.data(), r.data(), int(l.size()), 0.8f);
        double diff = 0;
        for (size_t i = 0; i < l.size(); ++i) diff = std::max(diff, double(std::fabs(l[i] - orig[i])));
        CHECK(diff > 0.01 && std::isfinite(l[100]), "Tape saturation adds harmonic shaping");

        auto cl = sine(440, 0.5, 0.9), cr = cl;
        applyBusCompressor(cl.data(), cr.data(), int(cl.size()), FS, 0.9f);
        CHECK(std::isfinite(cl[10000]) && rms(cl.data(), 10000, 20000) > 0.1, "Bus compressor stable & finite");
    }

    // FFT Spectrum Analyzer
    {
        auto s = sine(1000, 0.1, 0.8);
        auto spec = computeSpectrumBands(s.data(), s.size(), FS, 32);
        int peakBand = int(std::max_element(spec.begin(), spec.end()) - spec.begin());
        CHECK(spec.size() == 32 && spec[peakBand] > 0.7f && peakBand > 10 && peakBand < 25,
              "FFT spectrum detects 1 kHz peak (band %d val %.2f)", peakBand, spec[peakBand]);
    }

    // Varispeed
    {
        auto x = sine(440, 2.0); auto y = varispeed(x, 0.8);
        CHECK(std::abs(double(y.size()) - 110250.0) < 2, "Varispeed 0.8x length");
    }

    // BPM
    for (double bpm : {90.0, 120.0, 140.0}) {
        auto c = clicks(bpm, 20); auto r = detectBpm(c.data(), c.size(), FS);
        CHECK(std::fabs(r.bpm - bpm) < 1.5, "BPM %.0f detected as %.2f", bpm, r.bpm);
    }

    // Key detection
    {
        auto chord = [&](std::initializer_list<double> fr, double sec) {
            std::vector<float> v(size_t(FS * sec), 0.f);
            for (double f : fr) for (int h = 1; h <= 3; ++h) for (size_t i = 0; i < v.size(); ++i)
                v[i] += float(0.2 / h * std::sin(2 * M_PI * f * h * i / FS));
            return v;
        };
        auto k = detectKey(chord({261.63, 329.63, 392.00}, 6).data(), size_t(FS * 6), FS);
        CHECK(k.tonic == 0 && !k.minor, "Key C major");
        auto k2 = detectKey(chord({220.0, 261.63, 329.63}, 6).data(), size_t(FS * 6), FS);
        CHECK(k2.tonic == 9 && k2.minor, "Key A minor");
    }

    // Full Pro render + Crossfade mix
    {
        auto m = sine(220, 2.0, 0.5);
        std::vector<int16_t> st(m.size() * 2);
        for (size_t i = 0; i < m.size(); ++i) st[2 * i] = st[2 * i + 1] = int16_t(m[i] * 32767);
        ProFxParams pr;
        pr.rate = 0.85; pr.wet = 0.35f; pr.delayWet = 0.25f; pr.delayMs = 240.f;
        pr.spatial8dAmount = 0.6f; pr.drive = 0.3f; pr.compAmount = 0.4f;
        pr.eq[1] = 3.0; pr.bassDb = 2.0; pr.trebleDb = -1.0;
        auto out = renderProInt16(st.data(), m.size(), FS, pr);
        CHECK(!out.empty() && out.size() > st.size(), "renderProInt16 produces slowed+tail output");
        int pk = 0; for (auto v : out) pk = std::max(pk, std::abs(int(v)));
        CHECK(pk > 2000 && pk <= 32767, "renderProInt16 peak %d in safe range", pk);

        auto xfade = renderCrossfadeMix(st.data(), m.size(), st.data(), m.size(), FS, 1.0);
        CHECK(xfade.size() / 2 == m.size() * 2 - size_t(FS * 1.0), "renderCrossfadeMix exact length");
    }

    // Track analysis
    {
        auto toSt = [&](const std::vector<float>& m) {
            std::vector<int16_t> s(m.size() * 2);
            for (size_t i = 0; i < m.size(); ++i) s[2*i] = s[2*i+1] = int16_t(m[i] * 32767);
            return s;
        };
        auto lo = toSt(sine(60, 6, 0.5)); auto pl = analyzeTrack(lo.data(), lo.size() / 2, FS);
        CHECK(pl.bassRatio > 0.9 && pl.brightRatio < 0.01, "60 Hz analysis bass=%.2f", pl.bassRatio);
    }

    printf("\n%d/%d checks passed\n", total - fails, total);
    return fails ? 1 : 0;
}
