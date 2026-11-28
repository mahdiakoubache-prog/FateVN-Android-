# KiriKiri engine integration notes

## Selected upstream candidate

- Core engine: https://github.com/krkrsdl3/krkrsdl3
- Android build project: https://github.com/krkrsdl3/krkrsdl3_build
- Build-system revision inspected: `23be2f0b20810824744dbf3ec8f2f1859b52e33f` (2026-11-16)
- Android module: `android/app`
- Android Gradle Plugin: 8.7.3
- NDK: 28.0.13004108
- CMake: 3.31.1
- Native ABI filters in upstream app: `arm64-v8a`, `armeabi-v7a`

The upstream build project declares Android support and builds the engine through CMake + Android NDK. Its CMake configuration uses vcpkg for native dependencies. The upstream Android app contains its own launcher and engine activity, and compiles native code as part of its own application module.

## Why this is not a one-line dependency

The upstream Android project is an application, not a published Android library/AAR. Its Gradle configuration points to the upstream CMake project and its source/resource layout. FateVN currently has a separate Kotlin launcher and a separate Android manifest. Simply adding a Maven dependency or copying a JNI library name would not connect the two.

The integration must deliberately combine:
1. The upstream native CMake build and its vcpkg dependency setup.
2. The SDL Android Java bridge and the KiriKiri engine activity.
3. The required Android resources, manifest entries, and native libraries.
4. FateVN's folder selection with a real local filesystem path or a supported SAF bridge.
5. Engine startup arguments, touch input, orientation, lifecycle, and save-data paths.

## Important compatibility questions

- Whether Realta Nua Ultimate's exact KiriKiri generation and scripts run correctly on this engine.
- Whether all native plugins expected by the game/patch are present or can be built for Android arm64.
- Whether its video and audio formats are supported by the selected engine build.
- Whether the HD patch changes scripts or plugin expectations in ways the engine does not implement.

An engine that can open XP3 archives is not automatically compatible with every KiriKiri game. These points require a real test with the user's own game copy. No game assets should be added to this repository.

## Next engineering steps

1. Pin the upstream build project and core source to explicit commits.
2. Reproduce the upstream Android build unmodified before merging it into FateVN.
3. Verify the upstream engine launches a small known-compatible test project.
4. Port the upstream Android activity/SDL bridge and native build into the FateVN application module.
5. Connect FateVN's game-folder selection to engine startup.
6. Test Realta Nua Ultimate, then test its HD patch and opening/movie playback separately.

## Current honesty boundary

This repository currently contains only the FateVN launcher prototype. The upstream engine has been researched, but it has not yet been vendored, compiled, linked, or tested in this repository. There is no working FateVN APK at this stage.
