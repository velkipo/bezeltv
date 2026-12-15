package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.helper.HelperActionType
import dev.velkipo.bezeltv.data.helper.HelperBridgeClient
import dev.velkipo.bezeltv.data.helper.HelperButtonRule
import dev.velkipo.bezeltv.data.helper.HelperRemoteConfig
import dev.velkipo.bezeltv.data.helper.HelperRemoteStatus
import dev.velkipo.bezeltv.data.helper.HelperTriggerType
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelperBridgeTest {

    @Test
    fun helperDigestVerificationMatchesOfficialFingerprint() {
        val formatted =
            "A4:63:45:20:C5:78:01:72:E1:2C:2F:7E:F4:34:2C:54:45:1D:C1:F3:9E:9B:04:DC:19:65:37:E1:D2:9E:8B:AE"
        assertTrue(HelperBridgeClient.isDigestMatching(formatted, HelperBridgeClient.HELPER_RELEASE_SHA256))
        assertFalse(HelperBridgeClient.isDigestMatching("0000", HelperBridgeClient.HELPER_RELEASE_SHA256))
    }

    @Test
    fun helperDigestAllowlistSupportsMultipleTrustedFingerprints() {
        val secondaryStoreDigest =
            "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"
        val allowlist = setOf(HelperBridgeClient.HELPER_RELEASE_SHA256, secondaryStoreDigest)
        assertTrue(HelperBridgeClient.isAnyDigestTrusted(listOf(secondaryStoreDigest.lowercase()), allowlist))
        assertFalse(HelperBridgeClient.isAnyDigestTrusted(listOf("BADBAD"), allowlist))
    }

    @Test
    fun helperRemoteModelsSerializeCleanlyAcrossContract() {
        val config = HelperRemoteConfig(
            enabled = true,
            fireOsHomeOverride = true,
            buttonRules = listOf(
                HelperButtonRule(
                    id = "r1",
                    label = "Input",
                    keyCode = 178,
                    scanCode = 12,
                    trigger = HelperTriggerType.SHORT,
                    action = HelperActionType.INPUTS
                )
            )
        )
        val encoded = HelperBridgeClient.json.encodeToString(config)
        val decoded = HelperBridgeClient.json.decodeFromString<HelperRemoteConfig>(encoded)
        assertEquals(config, decoded)

        val statusJson = """{"versionName":"0.1.0-alpha01","versionCode":1,"accessibilitySettingEnabled":true,"accessibilityServiceRunning":true,"writeSecureSettingsGranted":false,"fireOsDetected":false}"""
        val status = HelperBridgeClient.json.decodeFromString<HelperRemoteStatus>(statusJson)
        assertTrue(status.accessibilityServiceRunning)
        assertEquals("0.1.0-alpha01", status.versionName)
    }
}
