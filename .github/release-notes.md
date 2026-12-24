smaller patched apks, "sources" instead of "bundles", and quieter screens.

- "slim apk" is on by default: a patched app keeps native libraries for this phone's processor and translations for its languages and english. the switch is in the patch settings
- a slimmed apk may not install on a phone with a different processor, and cannot switch to a removed language
- ukrainian says "джерела" where it said bundles; more strings are translated
- the install screen no longer repeats toasts or shows a second success dialog
- bundle info and the add source dialog are simpler; sources show their icons
- the patch selection warning has a button to allow changes, and settings has the same switch
- app lists hide resource overlays

install: take `latka-…-arm64-v8a.apk`, then import the engine apks (settings, engines, add engines). `shared-support-plugin.apk` is required by every engine. the engine apks are the same as in v0.1.1.

limits: arm64 only. slimming was measured on one patched youtube apk on a pc (216 to 100 MB); patching with it has not been verified on a phone yet. patched google apps need microg. the engine catalog and the update check do not work while this repository is private.
