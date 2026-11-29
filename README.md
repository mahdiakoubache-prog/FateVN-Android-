# FateVN Android

FateVN is an Android-first visual novel launcher prototype, targeting **Fate/stay night Realta Nua Ultimate** on touch devices.

## Current build

The current app is a French-language launcher prototype with:
- A redesigned, landscape-first library screen.
- Android Storage Access Framework folder selection with persisted access.
- A bounded, read-only recursive scan for `data.xp3`, XP3 archives, TJS and KS scripts.
- Automatic reporting of patch archive names and sizes.
- No renaming, moving, extracting, deleting, or uploading of game files.
- A GitHub Actions workflow that builds a debug APK and publishes it as a workflow artifact.

## Important: engine status

**The KiriKiri runtime is not yet integrated into this app.** The previous Gradle configuration referenced an engine checkout that is not present in this repository. This has been removed from the standalone launcher build so that the launcher can be built and tested independently. The app deliberately does not pretend that the game can already be launched.

The selected engine candidate remains [krkrsdl3](https://github.com/krkrsdl3/krkrsdl3), with Android build project [krkrsdl3_build](https://github.com/krkrsdl3/krkrsdl3_build). Integration still requires a pinned, reproducible upstream checkout, native dependency build, SDL Android bridge, activity/lifecycle integration, and device validation.

See [ENGINE_INTEGRATION.md](docs/ENGINE_INTEGRATION.md).

## Patch compatibility

Detecting an XP3 filename is not proof that its contents are compatible. True patch support requires the engine's archive search order to be tested with two archives that contain the same resource, followed by Realta Nua Ultimate and HD patch validation. No game archives, proprietary assets, or patch contents belong in this repository.

## Build

A push to `main` or a manual `workflow_dispatch` starts **Android debug build**. The workflow installs JDK 17, Gradle 8.9 and the Android SDK, then runs:

```sh
gradle --no-daemon :app:assembleDebug
```

The APK is uploaded as the `FateVN-debug` workflow artifact for 14 days. This workflow has been added but its first run has not yet been verified.

## Target device

Initial validation target: Samsung Galaxy S23 FE (Exynos 2200, arm64).
