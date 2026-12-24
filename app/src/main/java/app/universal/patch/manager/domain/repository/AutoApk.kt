package app.universal.patch.manager.domain.repository

import app.universal.patch.manager.patcher.patch.CompatiblePackage

internal data class AutoApk(
    val name: String,
    val version: String?,
    val choices: Set<String>,
    val targets: List<CompatiblePackage>,
    val conflict: Boolean
) {
    fun supportsInstalled(version: String, code: Long?): Boolean =
        !conflict && (choices.isEmpty() || version in choices) && (targets.isEmpty() || targets.any {
            (it.versions.isNullOrEmpty() || version in it.versions) &&
                it.versionCodes?.get(version)?.let { codes -> code in codes } != false
        })
}

internal fun autoApk(
    name: String,
    factor: String,
    patches: List<List<CompatiblePackage>>,
    explicit: Boolean,
    preferred: String?,
    recommend: (List<CompatiblePackage>) -> String?
): AutoApk {
    val groups = patches.map { rows ->
        rows.filter { it.packageName == name && (it.formFactor == null || it.formFactor == factor) }
    }
    val targets = groups.flatten()
    val restrictions = groups.filter { it.isNotEmpty() && it.none { row -> row.versions.isNullOrEmpty() } }
        .map { rows -> rows.flatMap { it.versions.orEmpty() }.toSet() }
    val common = if (explicit) restrictions.reduceOrNull { a, b -> a intersect b } else null
    val choices = common ?: targets.flatMap { it.versions.orEmpty() }.toSet()
    val conflict = common?.isEmpty() == true || explicit && groups.indices.any { i ->
        groups[i].isEmpty() && patches[i].any { it.packageName == name }
    }
    val exact = preferred ?: recommend(targets)
    return AutoApk(name, exact?.takeIf { !conflict && it in choices }, choices, targets, conflict)
}
