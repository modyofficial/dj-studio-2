# MIX DJ STUDIO PRO v2.0

A full-featured Android audio remixing studio and dual-deck DJ mixer built with **Kotlin + Jetpack Compose + Material 3** and a native **C++17 DSP engine**.

## Key Features (Upgraded from v0.2)
- **Full Storage Permissions Flow**: Runtime permission requests for `READ_MEDIA_AUDIO` (Android 13+) and `READ_EXTERNAL_STORAGE` (Android 12-), with a clear in-app banner, status dashboard, and Android App Settings shortcut.
- **Built-in Audio Library Browser & System File Picker**: Browse, search, and sort every audio file on the phone via `MediaStore`, or open any file from Downloads / WhatsApp / Telegram via SAF (`OpenDocument`) with persistent URI access.
- **C++17 Native DSP Studio Engine (`engine/include/mixdj/`)**:
  - Varispeed / Tape Pitch (`0.55×` – `1.50×`, 4-pt Hermite interpolation)
  - **8D Spatial Orbit** (ITD Haas delay + equal-power LFO auto-panner) + **Mid/Side Stereo Width**
  - **Freeverb Stereo Reverb** (pre-delay, room size, damping, wet mix, full tail)
  - **Ping-Pong Stereo Delay / Echo** (time ms, feedback, damping, wet mix)
  - **10-Band Graphic EQ** (`31 Hz` – `16 kHz`) with live smooth bezier frequency response curve
  - **DJ Bipolar Filter** (`LPF ◀ 0 ▶ HPF`) + Low/High Shelf tone controls
  - **Tape Saturation** (soft `tanh` harmonic warmth) + **Bus Glue Compressor** + Loudness Match + Soft Limiter
  - **Radix-2 FFT Spectrum Analyzer** (real-time 32-band visualizer)
  - **BPM & Musical Key + Camelot Wheel Code** detection
- **16 Curated Studio Presets + Custom Saved Presets**: Includes `Slowed + Reverb`, `8D Spatial Orbit`, `8D Slowed Dream`, `Alexandria Trap`, `Night Drive`, `Phonk Drift`, `Deep Slowed`, `Ultra Slowed`, `Speed Up`, `Nightcore`, `Ping-Pong Echo`, `Vintage Lo-Fi`, `Dreamy`, `Cinematic`, `Vocal Focus`, and `Clean Master`.
- **Dual-Deck DJ Mixer (Live)**: Two spinning turntables featuring `MIX DJ` artwork, independent Play/Pause/Seek/Cue/Pitch/Volume, **SYNC BPM**, **3-Band Isolator EQ + KILL switches**, **Equal-Power Crossfader** with smooth **Auto-Fade**, live Master VU meter, and **Crossfade Mix Export** (C++ `renderCrossfadeMix`).
- **Studio Export**: Export **WAV (16-bit Lossless)** or **M4A / AAC (256 kbps)** directly into `Music/MIX DJ STUDIO/` via `MediaStore`, choose any folder (SAF), or share immediately via `FileProvider`.
- **Bilingual Arabic / English UI** + 3 Obsidian Dark Accent Themes (`Crimson × Ice`, `Cyber Ice`, `Violet Pulse`).

## Build via GitHub Actions
Push this repository to GitHub — `.github/workflows/main.yml` automatically:
1. Compiles and runs all 26 C++17 DSP unit tests (`make -C engine test`).
2. Runs Kotlin unit tests (`gradle testDebugUnitTest`).
3. Builds both **Debug** and **Release** APKs and uploads them as downloadable artifacts.

```bash
# Run DSP tests locally
make -C engine test
```

*Think Beyond. Build Different. — MIX • Mohamed Hasan*
