package app.universal.patch.manager.util

/** A latka release asset: latka-v<version>-<abi>.apk. Engines share the releases, so match strictly. */
private val ASSET_PATTERN = Regex(
    "^latka-v?\\d+\\.\\d+\\.\\d+(?:-[a-z0-9.]+?)??(?:-(arm64-v8a|x86_64))?\\.apk$",
    RegexOption.IGNORE_CASE
)

internal fun isManagerReleaseAssetName(fileName: String): Boolean = ASSET_PATTERN.matches(fileName)

/** The APK for the first ABI the device supports, else one without an ABI in its name. */
internal fun pickManagerReleaseAssetName(fileNames: List<String>, supportedAbis: List<String>): String? {
    val byAbi = fileNames.mapNotNull { name ->
        ASSET_PATTERN.matchEntire(name)?.let { it.groupValues[1].lowercase() to name }
    }.toMap()
    return supportedAbis.firstNotNullOfOrNull { byAbi[it.lowercase()] } ?: byAbi[""]
}

internal fun managerUpdateDownloadIdentity(version: String, downloadUrl: String): String =
    "$version\n$downloadUrl"
