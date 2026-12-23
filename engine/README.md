# latka engines

patcher engines and shared jvm support for latka. each one is a separate apk, signed with the same key as the manager.

## Available plugins

| Plugin | Module | Purpose |
| --- | --- | --- |
| ReVanced v21 | `revanced.v21-runtime-plugin` | Supports ReVanced v21 and legacy class-based patch bundles. |
| ReVanced v22 | `revanced.v22-runtime-plugin` | Supports ReVanced v22 patch bundles. |
| Morphe | `morphe-runtime` | Supports Morphe patch bundles (.mpp). |
| ReSeam | `reseam-runtime` | Supports ReSeam patch bundles (.reseam). |
| Shared support | `shared-support` | Provides shared components required by runtime plugins. |

## using them

import the apks in latka, under settings, engines. the shared support apk is required by all engines.

## License and attribution

See [LICENSE](LICENSE), [source attribution](SOURCE.md), and [third-party notices](third-party/NOTICE.txt). Original copyright headers and upstream references are retained in the source.
