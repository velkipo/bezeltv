package dev.velkipo.bezeltv.data.apps

/**
 * Represents a launchable application installed on the device.
 */
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isLeanback: Boolean
)
