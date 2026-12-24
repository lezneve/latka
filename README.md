# latka

a small android patch manager: pick an app, pick patches, patch, sign, install.

it grew out of [universal patch manager](https://github.com/Jman-Github/Universal-Patch-Manager) and is kept as its own repository with less in it.

## what it does

- takes the apk from an installed app, a local file or apkmirror. split packages are merged into one apk.
- patches with morphe, revanced and reseam patch bundles. each patcher engine is a separate apk that is loaded only when used.
- slims the patched apk before signing (on by default, switch in settings): keeps the native libraries for this phone's processor and the translations for its languages and english. a removed language cannot be chosen until you patch again. on one patched youtube 21.35.448 apk this took it from 216 to 100 MiB; one file, not a guarantee.
- shows an apk map after patching: code, native libraries, resources and translations, assets and the rest, original against result, and the slowest patches. sizes are bytes inside the file, not the space the installed app takes.
- installs through the system installer or shizuku.
- checks this repository's releases for a newer version on launch (switch in settings) and from settings. the download is checked against its sha-256.

apkmirror is read with one request at a time. a refusal or a human check stops the download; latka does not solve or bypass checks.

## layout

- `app/`: the manager (kotlin, compose)
- `api/`: plugin api
- `engine/`: patcher engines, a separate gradle build
- `libs/APKEditor-1.4.7.jar`: merges split packages and edits apk manifests and resources

## build

jdk 17 and the android sdk. some dependencies come from github packages, so set `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`).

    ./gradlew :app:testDebugUnitTest :app:assembleRelease
    cd engine && ./gradlew assembleRelease -PsignAsDebug

## limits

- arm64 only.
- tested on one android 14 emulator only.
- patched google apps need microg to sign in and may not start without it.
- apkmirror's pages can change and break the download.
- the built-in engine catalog and the update check need a public repository; until then import engine apks from the release by hand.

## upstream

useful changes are taken from upstream by hand. remote `upstream` in this repository and in the history of `engine/`.

## license

gpl-3.0, see `LICENSE` and `third-party/`. upstream notices stay.
