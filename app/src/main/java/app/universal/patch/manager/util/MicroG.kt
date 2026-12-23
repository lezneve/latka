package app.universal.patch.manager.util

/**
 * The GmsCore (MicroG) package a patched app will not start without, read from the meta-data
 * that the GmsCore support patch writes into its manifest. Null when the app needs none.
 */
internal fun requiredMicroG(metaData: Map<String, String?>): String? {
    metaData.entries.firstOrNull { it.key.endsWith(".MICROG_PACKAGE_NAME") }
        ?.value
        ?.takeIf { it.isNotBlank() }
        ?.let { return it }
    // Older patches only mark the spoofed identity; the key prefix is the GmsCore package.
    return metaData.keys
        .firstOrNull { it.endsWith(".android.gms.SPOOFED_PACKAGE_NAME") }
        ?.removeSuffix(".SPOOFED_PACKAGE_NAME")
}
