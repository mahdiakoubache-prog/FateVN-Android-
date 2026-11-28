# FateVN Android

An Android-first visual novel player prototype, initially targeting **Fate/stay night Realta Nua Ultimate**.

## Current status

This is an early Android Studio prototype. It is **not yet a working KiriKiri player** and no APK has been validated on a physical device.

### Implemented
- Landscape orientation and immersive full-screen mode.
- Android Storage Access Framework folder picker.
- Persisted access to the selected game folder.
- Basic recursive inventory of XP3/TJS/KS files.

### Engine integration research
The selected engine candidate is [krkrsdl3](https://github.com/krkrsdl3/krkrsdl3), with its Android build project in [krkrsdl3_build](https://github.com/krkrsdl3/krkrsdl3_build). The build project contains an Android application module and CMake/NDK build configuration; it is not currently packaged as a drop-in Android library.

See [ENGINE_INTEGRATION.md](docs/ENGINE_INTEGRATION.md) for the pinned upstream revision, required integration work, and known unknowns.

### Not implemented or verified yet
- KiriKiri runtime integrated into this app.
- XP3/TJS execution from the selected folder.
- Fate/Realta Nua Ultimate compatibility.
- HD patch compatibility.
- Opening/movie/audio playback validation.
- A working APK or on-device performance test.

## Build

Open the project in Android Studio with Android Gradle Plugin 8.7.3 support and JDK 17. Allow Gradle sync, then build the `app` configuration. The engine itself is not part of this app build yet.

## Legal note

Do not commit game archives, proprietary assets, executable game data, or copyrighted patch contents. Keep those files on your own device.

## Target device

Initial test target: Samsung Galaxy S23 FE (Exynos 2200, arm64).
