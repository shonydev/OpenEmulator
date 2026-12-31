# Third-party notices

## LibretroDroid 0.14.0

- Project: https://github.com/Swordfish90/LibretroDroid
- Version: 0.14.0
- Author attribution: Copyright (C) 2022 Filippo Scognamiglio
- License: GNU General Public License version 3 (GPL-3.0)
- Integration: Android frontend library consumed as the JitPack artifact `com.github.Swordfish90:LibretroDroid:0.14.0`.

LibretroDroid is responsible for Libretro core lifecycle, rendering, audio, and input integration in this prototype. Its upstream license is included in this repository's LICENSE file.

## mGBA Libretro core

- Project: https://github.com/mgba-emu/mgba
- Distribution source: https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/
- The CI workflow downloads the Android ARM64 Libretro core at build time and packages it as `libmgba_libretro_android.so`.

The mGBA core is a separate third-party component. Consult the upstream mGBA and Libretro buildbot licensing and notices for the exact terms applicable to the distributed binary.
