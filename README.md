# FateVN Android

FateVN is an Android-first, touch-oriented KiriKiri visual-novel launcher, initially targeting **Fate/stay night Realta Nua Ultimate**.

## Current architecture

- Kotlin launcher in French, with a landscape-first interface.
- KiriKiri SDL3 engine integrated through the `engine/krkrsdl3` Git submodule.
- Android engine activity, SDL bridge, native CMake build, and Android resources are combined into the FateVN app module.
- Initial target ABI: `arm64-v8a` (Samsung Galaxy S23 FE / Exynos 2200).
- Android folder selection scans for `data.xp3`, scripts, and patch archives.
- The app does not upload game archives or proprietary patch contents.

## Automatic patch mounting

The native engine override mounts supported optional archives automatically at startup:
- One HD resolution archive is selected (prefers `patch_hd_1600.xp3`, then falls back to available supported names).
- `patch_vita_ost.xp3` and `patch_op.xp3` are mounted when present.
- The English retranscription archive is preferred when present; otherwise the standard English archive is used.
- After the game's startup hooks finish, FateVN reinserts its mounted search paths so their resources receive the intended precedence.

This is filename-based compatibility logic, not a guarantee that every archive or game revision works. Realta Nua Ultimate, HD assets, opening movies, audio, and save behavior still require device testing.

## Android build

The authoritative build is **Build FateVN Android app with KiriKiri engine** in `.github/workflows/fatevn-app-build.yml`.

It:
1. Checks out the pinned engine submodule.
2. checks out the configured KiriKiri core revision.
3. Installs JDK 17, Android SDK/NDK, CMake, and vcpkg dependencies.
4. Applies FateVN's Android and native source overrides, including the XP3 patch-mounting code.
5. Runs `:app:assembleDebug` and uploads the `fatevn-engine-alpha` APK artifact.

The workflow is currently configured, but a successful build and a physical-device test must be confirmed before calling the APK usable. Check the repository's Actions tab for the latest run and artifact.

## Legal / data handling

Keep game archives, proprietary assets, and copyrighted patch contents on your own device. Do not commit them to this repository.
