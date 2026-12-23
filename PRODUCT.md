# latka

a small android patch manager. a fork of universal patch manager.

## users

people who patch apps on their own phone, without root, and today keep
several managers installed for morphe, revanced and reseam.

## purpose

pick an app, pick a source, pick patches, patch, sign, install. later: update it.

## non-goals

- root mount and module management
- lsposed module management
- custom youtube icon and header builder
- custom backgrounds, live resource graphs
- accounts, telemetry, ads
- our own patch engine or dex editor
- breaking compatibility with existing patch bundles

## rules

- engines stay separate downloadable plugins. nothing loads until it is used.
- no background work unless the user turned it on.
- every number comes from a release build and is one machine, not a guarantee.
- license stays gpl-3.0. upstream notices stay.
