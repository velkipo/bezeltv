package dev.velkipo.bezeltv.data.helper

import kotlinx.serialization.Serializable

@Serializable
enum class HelperTriggerType {
    SHORT,
    LONG
}

@Serializable
enum class HelperActionType {
    HOME,
    BACK,
    RECENTS,
    SLEEP,
    MUTE,
    SETTINGS,
    WIFI,
    INPUTS,
    LIBRARY,
    LAUNCH_APP,
    LAUNCH_TV_INPUT,
    IGNORE
}

@Serializable
data class HelperButtonRule(
    val id: String,
    val label: String = "",
    val keyCode: Int,
    val scanCode: Int = 0,
    val trigger: HelperTriggerType = HelperTriggerType.SHORT,
    val action: HelperActionType = HelperActionType.IGNORE,
    val targetPackage: String? = null,
    val targetActivity: String? = null,
    val targetInputId: String? = null,
    val enabled: Boolean = true
)

@Serializable
data class HelperWindowRedirectRule(
    val id: String,
    val sourcePackage: String,
    val sourceClassPattern: String = "",
    val action: HelperActionType = HelperActionType.HOME,
    val targetPackage: String? = null,
    val targetActivity: String? = null,
    val enabled: Boolean = true
)

@Serializable
data class HelperRemoteConfig(
    val schemaVersion: Int = 1,
    val enabled: Boolean = true,
    val fireOsHomeOverride: Boolean = true,
    val powerOnHome: Boolean = false,
    val preventVolumeDoubleStep: Boolean = true,
    val gamepadPassthrough: Boolean = true,
    val blePowerSync: Boolean = false,
    val longPressTimeoutMs: Long = 550L,
    val buttonRules: List<HelperButtonRule> = emptyList(),
    val windowRedirects: List<HelperWindowRedirectRule> = emptyList()
)

@Serializable
data class HelperRemoteStatus(
    val versionName: String,
    val versionCode: Int,
    val accessibilitySettingEnabled: Boolean,
    val accessibilityServiceRunning: Boolean,
    val writeSecureSettingsGranted: Boolean,
    val fireOsDetected: Boolean
)

@Serializable
data class HelperCapturedKey(
    val keyCode: Int,
    val scanCode: Int,
    val keyName: String,
    val timestampMs: Long
)

@Serializable
data class HelperCapturePoll(
    val capturing: Boolean,
    val capturedKey: HelperCapturedKey? = null
)

@Serializable
data class CompanionUpdateInfoPayload(
    val bezelVersionCode: Long,
    val bezelVersionName: String,
    val knownHelperVersionCode: Long,
    val knownHelperVersionName: String,
    val minCompatibleHelperVersionCode: Long
)
