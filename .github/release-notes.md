latka can now update itself, and shows what a patch run did to the apk.

- update check: on launch and from settings, against this repository's releases. the download is checked against the sha-256 github publishes, then android asks before installing. the launch check can be turned off
- after patching, an apk map compares the original with the result by part, and lists the five patches with the longest own time
- fixed: the "update" button on a patched app did nothing but fail
- fixed: the "installing" dialog stayed under the success dialog
- root mount and lsposed module management are removed. installs go through the system installer or shizuku; records of mounted apps become ordinary saved apps

install: take `latka-…-arm64-v8a.apk`. v0.1.2 has no working updater, so install this one by hand. engines already imported stay as they are; on a new install, import the engine apks (settings, engines, add engines). `shared-support-plugin.apk` is required by every engine. the engine apks are the same as in v0.1.2.

limits: arm64 only. patched google apps need microg. an update from one released build to a newer one has not been tried yet. the batch queue, shizuku and external installers were not exercised for this release.
