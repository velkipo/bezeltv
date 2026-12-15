package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.apps.InstalledAppsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstalledAppsMergeTest {

    @Test
    fun mergePrefersLeanbackExcludesSelfAndSortsAlphabetically() {
        val leanback = listOf(
            InstalledApp("org.example.zeta", "TvMain", "Zeta TV", isLeanback = true),
            InstalledApp("dev.velkipo.bezeltv", "MainActivity", "BezelTV", isLeanback = true),
            InstalledApp("dev.velkipo.bezeltv.helper", "MainActivity", "BezelTV Helper", isLeanback = true)
        )
        val standard = listOf(
            InstalledApp("org.example.zeta", "PhoneMain", "Zeta Phone", isLeanback = false),
            InstalledApp("org.example.alpha", "Main", "Alpha", isLeanback = false),
            InstalledApp("dev.velkipo.bezeltv.helper.debug", "MainActivity", "BezelTV Helper Debug", isLeanback = false)
        )

        val merged = InstalledAppsRepository.mergeAndSortApps(
            leanbackApps = leanback,
            standardApps = standard,
            excludedPackage = "dev.velkipo.bezeltv"
        )

        assertEquals(2, merged.size)
        assertEquals("org.example.alpha", merged[0].packageName)
        assertEquals("org.example.zeta", merged[1].packageName)
        assertTrue(merged[1].isLeanback)
        assertEquals("TvMain", merged[1].activityName)
    }
}
