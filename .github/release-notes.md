the first version of latka, a small android patch manager. for testing.

- pick an app, pick patches, patch, sign, install
- morphe, revanced and reseam engines, each a separate apk
- warns before patching when microg is missing or storage is low
- reruns without the patch that failed
- updates a patched app in one tap

install: take `latka-…-arm64-v8a.apk`, then import the engine apks (settings, engines). `shared-support-plugin.apk` is required by every engine.

limits: arm64 only. tested on one android 14 emulator only. patched google apps need microg. the engine catalog and the update check do not work while this repository is private.
