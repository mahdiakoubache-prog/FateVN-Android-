# FateVN Android

An Android-first visual novel player prototype, initially targeting **Fate/stay night Realta Nua Ultimate**.

## Current status

This repository currently contains an Android Studio starter app, not a working KiriKiri emulator. The KiriKiri runtime still needs to be integrated and tested against a legally obtained copy of the game.

### Implemented in this starter
- Landscape orientation and immersive full-screen mode.
- Android Storage Access Framework folder picker.
- Persisted access to the selected game folder.
- Basic recursive inventory of files, including XP3 archive detection.

### Not implemented yet
- KiriKiri / krkrsdl3 runtime integration.
- XP3 script execution.
- HD patch compatibility.
- Video and audio playback validation.
- Tested APK release.

## Build
Open this project in Android Studio (recent version with Android Gradle Plugin 8.7.3 support), allow Gradle sync, then build the `app` configuration.

## Legal note
Do not commit game archives, proprietary assets, executable game data, or copyrighted patch contents. Keep those files on your own device.

## Target device
Initial testing target: Samsung Galaxy S23 FE (Exynos 2200, arm64).
