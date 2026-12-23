smaller engines and a clearer engines screen.

- engine apks are smaller: desktop tools and non-arm64 code are no longer packed in
- one new icon for every engine
- "import apk file" is a button on the add engines screen
- the engines screen says when only the support package is installed

install: take `latka-…-arm64-v8a.apk`, then import the engine apks (settings, engines, add engines). `shared-support-plugin.apk` is required by every engine.

limits: arm64 only. the smaller engines have not been run on a device yet. patched google apps need microg. the engine catalog and the update check do not work while this repository is private.
