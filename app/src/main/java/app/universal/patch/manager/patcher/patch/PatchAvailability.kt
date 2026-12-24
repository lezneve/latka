/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-manager
 */

package app.universal.patch.manager.patcher.patch

import app.universal.patch.manager.util.PatchSelection

// Code adapted from Morphe, see third-party/NOTICE for more information.
// https://github.com/MorpheApp/morphe-manager/pull/747

/** UI-facing state for patches whose availability cannot be changed by the user. */
enum class PatchLockState {
    NONE,
    LOCKED_ON,
    LOCKED_OFF,
}

enum class PatchInstallerType {
    STANDARD,
    MOUNT,
    SHIZUKU,
}

enum class PatchAvailabilityState {
    ENABLED,
    DISABLED,
    REQUIRED,
    UNAVAILABLE,
}

const val GMSCORE_SUPPORT_PATCH_NAME = "GmsCore support"

private val morpheGmsCoreKey = Regex(Regex.escape(GMSCORE_SUPPORT_PATCH_NAME) + " \\[morphe:[0-9a-f]{32}\\]")
internal fun String.isGmsCoreSupportKey() = this == GMSCORE_SUPPORT_PATCH_NAME || morpheGmsCoreKey.matches(this)

/**
 * Enforce REQUIRED and UNAVAILABLE declarations within the bundles in a selection.
 * An explicit empty bundle still receives required patches; an absent bundle stays unselected.
 * ENABLED and DISABLED remain user choices once their initial default has been established.
 */
fun PatchSelection.applyAvailability(
    installerType: PatchInstallerType,
    eligibleBundlePatches: Map<Int, Map<String, PatchInfo>>,
    enabled: Boolean = true,
): PatchSelection {
    if (!enabled) return this

    val result = mapValuesTo(mutableMapOf()) { (_, patches) -> patches.toMutableSet() }

    eligibleBundlePatches.forEach { (bundleUid, patchesInBundle) ->
        val current = result[bundleUid] ?: return@forEach

        patchesInBundle.values.forEach { patch ->
            when (patch.availability?.get(installerType)) {
                PatchAvailabilityState.REQUIRED -> current.add(patch.name)
                PatchAvailabilityState.UNAVAILABLE -> current.remove(patch.name)
                PatchAvailabilityState.ENABLED,
                PatchAvailabilityState.DISABLED,
                null -> Unit
            }
        }

        if (current.isEmpty()) result.remove(bundleUid) else result[bundleUid] = current
    }

    return result
}

/**
 * Returns whether a completed patch selection already satisfies another installer's selection
 * rules without adding or removing patches. This is used for safe post-patch installer switching.
 */
fun PatchSelection.isCompatibleWithInstallerRules(
    installerType: PatchInstallerType,
    eligibleBundlePatches: Map<Int, Map<String, PatchInfo>>,
    availabilityEnabled: Boolean,
): Boolean {
    val current = filterValues { it.isNotEmpty() }
    if (availabilityEnabled) {
        val selectedPatchesAreKnown = current.all { (bundleUid, selected) ->
            val known = eligibleBundlePatches[bundleUid] ?: return@all false
            selected.all(known::containsKey)
        }
        if (!selectedPatchesAreKnown) return false
    }

    val adjusted = current
        .applyAvailability(installerType, eligibleBundlePatches, availabilityEnabled)
        .filterValues { it.isNotEmpty() }
    return adjusted == current
}
