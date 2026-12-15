package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.locale.LauncherLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LauncherLocaleTest {

    @Test
    fun parseLocaleTagHandlesSystemEnglishAndSpanishSpain() {
        assertNull(LauncherLocaleManager.parseLocaleTag(""))
        assertNull(LauncherLocaleManager.parseLocaleTag("   "))

        val en = LauncherLocaleManager.parseLocaleTag("en")
        assertEquals("en", en?.language)

        val esEs = LauncherLocaleManager.parseLocaleTag("es-ES")
        assertEquals("es", esEs?.language)
        assertEquals("ES", esEs?.country)
    }

    @Test
    fun normalizeSupportedTagAcceptsKnownTagsAndFallsBackToSystem() {
        assertEquals("", LauncherLocaleManager.normalizeSupportedTag(""))
        assertEquals("en", LauncherLocaleManager.normalizeSupportedTag("en"))
        assertEquals("es-ES", LauncherLocaleManager.normalizeSupportedTag("es-ES"))
        assertEquals("", LauncherLocaleManager.normalizeSupportedTag("unknown-XX"))
        assertEquals(
            "fr",
            LauncherLocaleManager.normalizeSupportedTag("fr", listOf("", "en", "es-ES", "fr"))
        )
    }

    @Test
    fun formatLocaleDisplayNameCapitalizesNativeLanguageName() {
        assertEquals("", LauncherLocaleManager.formatLocaleDisplayName(""))
        assertEquals("English", LauncherLocaleManager.formatLocaleDisplayName("en"))
        assertEquals("Español (España)", LauncherLocaleManager.formatLocaleDisplayName("es-ES"))
    }
}
