package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import dev.velkipo.bezeltv.data.logging.LogAnonymizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BezelDebugLoggerTest {

    @Test
    fun formatSizeAndSuggestedNameWorkCleanly() {
        assertEquals("0 B", BezelDebugLogger.formatSize(0L))
        assertEquals("512 B", BezelDebugLogger.formatSize(512L))
        assertEquals("1.5 KB", BezelDebugLogger.formatSize(1536L))
        assertEquals("2.50 MB", BezelDebugLogger.formatSize(2_621_440L))
        val standard = BezelDebugLogger.suggestedExportFileName(privacyMode = false)
        assertTrue(standard.startsWith("bezeltv_debug_"))
        assertFalse(standard.contains("_anon_"))
        assertTrue(standard.endsWith(".txt"))

        val anon = BezelDebugLogger.suggestedExportFileName(privacyMode = true)
        assertTrue(anon.startsWith("bezeltv_debug_anon_"))
        assertTrue(anon.endsWith(".txt"))
    }

    @Test
    fun appendLineBoundedTruncatesOlderHalfWhenExceedingMax() {
        val temp = File.createTempFile("bezeltv_log_test", ".txt")
        try {
            val line = "0123456789ABCDEF"
            repeat(8) {
                BezelDebugLogger.appendLineBounded(temp, line, maxBytes = 64)
            }
            val text = temp.readText(Charsets.UTF_8)
            assertTrue(text.contains("[truncated older logs]"))
            assertTrue(text.endsWith("$line\n"))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun anonymizerScrubsThirdPartyPackagesLabelsPathsAndNetworkIdsConsistently() {
        val sample = buildString {
            appendLine("Device: Amazon AFTMA2857F | IP=192.168.1.44 MAC=AA:BB:CC:DD:EE:FF email=user@example.com")
            appendLine("Opened explicit com.netflix.ninja/com.netflix.ninja.MainActivity label=Netflix Salon")
            appendLine("Failed app com.netflix.ninja at /storage/emulated/0/Download/my_icon.png")
            appendLine("System window com.amazon.tv.launcher -> dev.velkipo.bezeltv")
            appendLine("InputDevices (1): id=3 devName=Mando de Juan vid=0x1234 pid=0x5678 src=0x301 kbd=nonAlpha ext=true virt=false hasOk=true")
        }
        val salt = ByteArray(16) { 0x2A }
        val result = LogAnonymizer.anonymize(sample, saltBytes = salt)

        assertTrue(result.contains("[PRIVACY MODE:"))
        assertFalse(result.contains("192.168.1.44"))
        assertFalse(result.contains("AA:BB:CC:DD:EE:FF"))
        assertFalse(result.contains("user@example.com"))
        assertFalse(result.contains("com.netflix.ninja"))
        assertFalse(result.contains("Netflix Salon"))
        assertFalse(result.contains("my_icon.png"))
        assertFalse(result.contains("/storage/emulated/0"))
        assertFalse(result.contains("Mando de Juan"))
        assertTrue(result.contains("dev_"))
        assertTrue(result.contains("vid=0x1234"))
        assertTrue(result.contains("com.amazon.tv.launcher"))
        assertTrue(result.contains("dev.velkipo.bezeltv"))
        assertTrue(result.contains("<ip>"))
        assertTrue(result.contains("<mac>"))
        assertTrue(result.contains("<email>"))

        // Token consistency within same export for com.netflix.ninja
        val line1Token = Regex("app_[0-9a-f]{6}").findAll(result).map { it.value }.toList()
        assertTrue(line1Token.size >= 2)
        assertEquals(line1Token[0], line1Token[1])

        // Different salt yields different token (prevents cross-user correlation)
        val diffSaltResult = LogAnonymizer.anonymize(sample, saltBytes = ByteArray(16) { 0x7F })
        val diffToken = Regex("app_[0-9a-f]{6}").find(diffSaltResult)?.value
        assertNotEquals(line1Token[0], diffToken)
    }
}
