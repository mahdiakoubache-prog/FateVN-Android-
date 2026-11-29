# KiriKiri engine integration

## Integrated upstream components

- Engine build repository: https://github.com/krkrsdl3/krkrsdl3_build
- KiriKiri core repository: https://github.com/krkrsdl3/krkrsdl3
- FateVN submodule path: `engine/krkrsdl3`
- Android module: FateVN's `:app`
- Android Gradle Plugin: 8.7.3
- JDK: 17
- Android NDK: 28.0.13004108
- CMake: 3.31.1
- Initial ABI: `arm64-v8a`

The engine is integrated through the upstream Android project layout, SDL Java bridge, Android resources, CMake native build, and vcpkg dependencies. FateVN's Gradle source sets include the engine's Android Java, Android native bridge, and resource directories.

## Reproducible build

The authoritative workflow is `.github/workflows/fatevn-app-build.yml`. It checks out the engine submodule recursively, checks out the configured core revision, installs the Android native toolchain and vcpkg dependencies, applies FateVN overrides, and builds `:app:assembleDebug`.

The workflow must complete successfully and produce its `fatevn-engine-alpha` artifact before the build can be considered compile-verified. A CI build still does not prove compatibility on a physical phone.

## Automatic XP3 overlays

FateVN's `app/engine-overrides/cpp/script/TVPScript.cpp` is based on the selected upstream core source with a focused FateVN patch-mounting addition. The build workflow copies it into `engine/krkrsdl3/cpp/core/script/TVPScript.cpp` before CMake compiles the engine.

The override:
1. Detects supported optional XP3 archives beside the selected game project.
2. Selects one HD archive rather than stacking alternative HD resolutions.
3. Mounts the supported OST, opening, and English-language add-ons when present.
4. Reorders FateVN's mounted auto-search paths after `startup.tjs`, `System/Initialize.tjs`, and `AfterStartup.tjs` have run.

KiriKiri's storage implementation stores auto-search paths in order and rebuilds a filename-to-path table. The hash table replaces a value when the same key is added again. Removing and re-adding FateVN's paths therefore gives the overlays final precedence for duplicate resource names. This is an implementation-level rationale; the exact Realta Nua Ultimate patch combination still needs runtime testing.

## Known unverified areas

- Realta Nua Ultimate's exact scripts and engine generation.
- Native plugins expected by the game or optional patches.
- Video and audio codec behavior, including opening movies.
- HD texture memory/performance on arm64 Android.
- Save-data and resume behavior.
- Correctness of each supported patch archive revision.

## Validation sequence

1. Confirm the GitHub Actions build succeeds and download the engine-enabled APK artifact.
2. Install it on the target Android device and confirm the launcher and SDL activity start.
3. Test a known-compatible KiriKiri project before Realta Nua.
4. Test Realta Nua Ultimate without optional overlays.
5. Add one HD archive and verify a duplicated resource resolves from the HD archive.
6. Add OST, opening, and language archives separately, then together.
7. Validate movies, audio, touch input, save data, and resume behavior.

No proprietary game data or patch contents should be committed to this repository.
