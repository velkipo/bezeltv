package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.helper.CompanionUpdateInfoPayload
import dev.velkipo.bezeltv.data.helper.HelperBridgeClient
import dev.velkipo.bezeltv.data.helper.HelperUpdateLevel
import dev.velkipo.bezeltv.data.helper.HelperVersionPolicy
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Test

class HelperVersionPolicyTest {

    @Test
    fun sameVersionIsUpToDate() {
        val result = HelperVersionPolicy.evaluate(
            installedVersionCode = 10000L,
            installedVersionName = "1.0.0",
            knownVersionCode = 10000L,
            knownVersionName = "1.0.0",
            minCompatibleVersionCode = 10000L
        )
        assertEquals(HelperUpdateLevel.UP_TO_DATE, result.level)
        assertEquals("1.0.0", result.installedVersionName)
        assertEquals("1.0.0", result.knownVersionName)
    }

    @Test
    fun newerInstalledHelperNeverShowsFalseWarning() {
        val result = HelperVersionPolicy.evaluate(
            installedVersionCode = 10100L,
            installedVersionName = "1.1.0",
            knownVersionCode = 10000L,
            knownVersionName = "1.0.0",
            minCompatibleVersionCode = 10000L
        )
        assertEquals(HelperUpdateLevel.UP_TO_DATE, result.level)
    }

    @Test
    fun olderCompatibleHelperReportsUpdateAvailable() {
        val result = HelperVersionPolicy.evaluate(
            installedVersionCode = 10000L,
            installedVersionName = "1.0.0",
            knownVersionCode = 10100L,
            knownVersionName = "1.1.0",
            minCompatibleVersionCode = 10000L
        )
        assertEquals(HelperUpdateLevel.UPDATE_AVAILABLE, result.level)
    }

    @Test
    fun belowMinCompatibleReportsIncompatible() {
        val result = HelperVersionPolicy.evaluate(
            installedVersionCode = 10000L,
            installedVersionName = "1.0.0",
            knownVersionCode = 20000L,
            knownVersionName = "2.0.0",
            minCompatibleVersionCode = 10200L
        )
        assertEquals(HelperUpdateLevel.INCOMPATIBLE, result.level)
    }

    @Test
    fun blankVersionNamesFallBackToNumericCodes() {
        val result = HelperVersionPolicy.evaluate(
            installedVersionCode = 10000L,
            installedVersionName = "   ",
            knownVersionCode = 10100L,
            knownVersionName = "",
            minCompatibleVersionCode = 10000L
        )
        assertEquals("10000", result.installedVersionName)
        assertEquals("10100", result.knownVersionName)
        assertEquals(HelperUpdateLevel.UPDATE_AVAILABLE, result.level)
    }

    @Test
    fun companionPayloadSerializesCleanly() {
        val payload = CompanionUpdateInfoPayload(
            bezelVersionCode = 10100L,
            bezelVersionName = "1.1.0",
            knownHelperVersionCode = 10100L,
            knownHelperVersionName = "1.1.0",
            minCompatibleHelperVersionCode = 10000L
        )
        val encoded = HelperBridgeClient.json.encodeToString(payload)
        val decoded = HelperBridgeClient.json.decodeFromString<CompanionUpdateInfoPayload>(encoded)
        assertEquals(payload, decoded)
    }
}
