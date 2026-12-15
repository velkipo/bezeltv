package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.inputs.TvInputConnectionState
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputKind
import dev.velkipo.bezeltv.data.settings.ClockFormat
import dev.velkipo.bezeltv.data.settings.HomeLayoutMode
import dev.velkipo.bezeltv.data.settings.HomeOrderPolicy
import dev.velkipo.bezeltv.data.settings.HomeTileItem
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.data.settings.VaultFilterPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeOrderPolicyTest {

    private val alpha = InstalledApp("org.example.alpha", "Main", "Alpha", isLeanback = true)
    private val beta = InstalledApp("org.example.beta", "Main", "Beta", isLeanback = true)
    private val gamma = InstalledApp("org.example.gamma", "Main", "Gamma", isLeanback = false)
    private val installed = listOf(alpha, beta, gamma)

    @Test
    fun resolveHomeAppsUsesAllInstalledWhenNeverCustomized() {
        val resolved = HomeOrderPolicy.resolveHomeApps(installed, pinnedPackages = null)
        assertEquals(listOf(alpha, beta, gamma), resolved)
    }

    @Test
    fun resolveHomeAppsFollowsPinnedOrderSkipsUninstalledAndExcludesHidden() {
        val resolved = HomeOrderPolicy.resolveHomeApps(
            installedApps = installed,
            pinnedPackages = listOf("org.example.gamma", "org.example.missing", "org.example.alpha"),
            hiddenPackages = setOf("org.example.gamma")
        )
        assertEquals(listOf(alpha), resolved)

        val visible = HomeOrderPolicy.resolveVisibleApps(installed, setOf("org.example.beta"))
        assertEquals(listOf(alpha, gamma), visible)
    }

    @Test
    fun resolveDisplayLabelUsesCustomNameOrFallsBackToSystemLabel() {
        val labels = mapOf("org.example.alpha" to "  My Stream  ", "org.example.beta" to "   ")
        assertEquals("My Stream", HomeOrderPolicy.resolveDisplayLabel(alpha, labels))
        assertEquals("Beta", HomeOrderPolicy.resolveDisplayLabel(beta, labels))
    }

    @Test
    fun sortAppsByDisplayLabelSortsAlphabeticallyByCustomNameThenSystemName() {
        val sorted = HomeOrderPolicy.sortAppsByDisplayLabel(
            apps = listOf(alpha, beta, gamma),
            customLabels = mapOf(
                alpha.packageName to "Zebra",
                gamma.packageName to "Árbol"
            )
        )
        assertEquals(listOf(gamma, beta, alpha), sorted)
    }

    @Test
    fun vaultFilterPolicySupportsToggleableHiddenChipWithoutAllTab() {
        val hiddenOnly = setOf(LauncherSettings.VAULT_FILTER_HIDDEN)
        assertEquals(
            LauncherSettings.VAULT_FILTER_ALL,
            VaultFilterPolicy.resolveActiveFilter(
                currentFilterKey = LauncherSettings.VAULT_FILTER_ALL,
                showVaultFilters = true,
                enabledFilterKeys = hiddenOnly
            )
        )
        assertEquals(
            LauncherSettings.VAULT_FILTER_HIDDEN,
            VaultFilterPolicy.selectOrToggleFilter(
                currentFilterKey = LauncherSettings.VAULT_FILTER_ALL,
                clickedFilterKey = LauncherSettings.VAULT_FILTER_HIDDEN,
                enabledFilterKeys = hiddenOnly
            )
        )
        assertEquals(
            LauncherSettings.VAULT_FILTER_ALL,
            VaultFilterPolicy.selectOrToggleFilter(
                currentFilterKey = LauncherSettings.VAULT_FILTER_HIDDEN,
                clickedFilterKey = LauncherSettings.VAULT_FILTER_HIDDEN,
                enabledFilterKeys = hiddenOnly
            )
        )
        val withAll = setOf(LauncherSettings.VAULT_FILTER_ALL, LauncherSettings.VAULT_FILTER_HIDDEN)
        assertEquals(
            LauncherSettings.VAULT_FILTER_HIDDEN,
            VaultFilterPolicy.selectOrToggleFilter(
                currentFilterKey = LauncherSettings.VAULT_FILTER_HIDDEN,
                clickedFilterKey = LauncherSettings.VAULT_FILTER_HIDDEN,
                enabledFilterKeys = withAll
            )
        )
    }

    @Test
    fun togglePinRemovesAndReAddsAtEnd() {
        val afterRemove = HomeOrderPolicy.togglePin(
            currentPinned = null,
            installedApps = installed,
            packageName = "org.example.beta"
        )
        assertEquals(listOf("org.example.alpha", "org.example.gamma"), afterRemove)
        assertFalse(HomeOrderPolicy.isPinnedOnHome(installed, afterRemove, "org.example.beta"))

        val afterAdd = HomeOrderPolicy.togglePin(
            currentPinned = afterRemove,
            installedApps = installed,
            packageName = "org.example.beta"
        )
        assertEquals(listOf("org.example.alpha", "org.example.gamma", "org.example.beta"), afterAdd)
        assertTrue(HomeOrderPolicy.isPinnedOnHome(installed, afterAdd, "org.example.beta"))
    }

    @Test
    fun moveItemShiftsWithinBounds() {
        val movedLeft = HomeOrderPolicy.moveItem(
            currentPinned = null,
            installedApps = installed,
            packageName = "org.example.gamma",
            delta = -1
        )
        assertEquals(listOf("org.example.alpha", "org.example.gamma", "org.example.beta"), movedLeft)

        val clamped = HomeOrderPolicy.moveItem(
            currentPinned = movedLeft,
            installedApps = installed,
            packageName = "org.example.alpha",
            delta = -1
        )
        assertEquals(movedLeft, clamped)
    }

    @Test
    fun columnsAndClockFormatClampAndParseSafely() {
        assertEquals(LauncherSettings.HOME_COLUMNS_AUTO, LauncherSettings.clampColumns(0))
        assertEquals(3, LauncherSettings.clampColumns(-2))
        assertEquals(3, LauncherSettings.clampColumns(1))
        assertEquals(3, LauncherSettings.clampColumns(3))
        assertEquals(5, LauncherSettings.clampColumns(5))
        assertEquals(5, LauncherSettings.clampColumns(12))
        assertEquals(4, LauncherSettings.DEFAULT_COLUMNS)
        assertEquals(5, LauncherSettings.resolveEffectiveHomeColumns(LauncherSettings.HOME_COLUMNS_AUTO, 0))
        assertEquals(4, LauncherSettings.resolveEffectiveHomeColumns(LauncherSettings.HOME_COLUMNS_AUTO, 8))
        assertEquals(3, LauncherSettings.resolveEffectiveHomeColumns(LauncherSettings.HOME_COLUMNS_AUTO, 3))
        assertEquals(5, LauncherSettings.resolveEffectiveHomeColumns(LauncherSettings.HOME_COLUMNS_AUTO, 10))
        assertEquals(LauncherSettings.LIBRARY_COLUMNS_AUTO, LauncherSettings.DEFAULT_LIBRARY_COLUMNS)
        assertEquals(LauncherSettings.LIBRARY_COLUMNS_AUTO, LauncherSettings.clampLibraryColumns(0))
        assertEquals(4, LauncherSettings.clampLibraryColumns(1))
        assertEquals(5, LauncherSettings.clampLibraryColumns(5))
        assertEquals(7, LauncherSettings.clampLibraryColumns(10))
        assertEquals(3, LauncherSettings.resolveEffectiveVaultColumns(5, 3))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(5, 12))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(5, 0))
        assertEquals(ClockFormat.H24, ClockFormat.fromKey("24"))
        assertEquals(ClockFormat.SYSTEM, ClockFormat.fromKey("unknown"))

        val defaults = LauncherSettings()
        assertTrue(defaults.showAppsButton)
        assertFalse(defaults.showInputsButton)
        assertFalse(defaults.showBluetoothButton)
        assertFalse(defaults.showNetworkButton)
        assertFalse(defaults.showSystemStats)
        assertFalse(defaults.showVaultFilters)
        assertFalse(defaults.screensaverEnabled)
        assertEquals(5, defaults.screensaverTimeoutMinutes)
        assertEquals(listOf(1, 2, 5, 10, 15, 30), LauncherSettings.SCREENSAVER_TIMEOUT_OPTIONS_MINUTES)
        assertEquals(5, LauncherSettings.clampScreensaverTimeoutMinutes(0))
        assertEquals(5, LauncherSettings.clampScreensaverTimeoutMinutes(-3))
        assertEquals(1, LauncherSettings.clampScreensaverTimeoutMinutes(1))
        assertEquals(42, LauncherSettings.clampScreensaverTimeoutMinutes(42))
        assertEquals(120, LauncherSettings.clampScreensaverTimeoutMinutes(240))
        assertEquals(0, defaults.wallpaperDimmingPercent)
        assertEquals(listOf(0, 25, 50, 75), LauncherSettings.WALLPAPER_DIMMING_OPTIONS)
        assertEquals(25, LauncherSettings.clampWallpaperDimmingPercent(25))
        assertEquals(0, LauncherSettings.clampWallpaperDimmingPercent(37))
    }

    @Test
    fun autoVaultColumnsPicksLargestFullRowDivisorOrMinimizesEmptySlots() {
        val auto = LauncherSettings.LIBRARY_COLUMNS_AUTO
        assertEquals(1, LauncherSettings.resolveEffectiveVaultColumns(auto, 1))
        assertEquals(2, LauncherSettings.resolveEffectiveVaultColumns(auto, 2))
        assertEquals(3, LauncherSettings.resolveEffectiveVaultColumns(auto, 3))
        assertEquals(4, LauncherSettings.resolveEffectiveVaultColumns(auto, 4))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(auto, 5))
        assertEquals(6, LauncherSettings.resolveEffectiveVaultColumns(auto, 6))
        assertEquals(4, LauncherSettings.resolveEffectiveVaultColumns(auto, 7))
        assertEquals(4, LauncherSettings.resolveEffectiveVaultColumns(auto, 8))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(auto, 9))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(auto, 10))
        assertEquals(6, LauncherSettings.resolveEffectiveVaultColumns(auto, 12))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(auto, 15))
        assertEquals(4, LauncherSettings.resolveEffectiveVaultColumns(auto, 16))
        assertEquals(6, LauncherSettings.resolveEffectiveVaultColumns(auto, 18))
        assertEquals(5, LauncherSettings.resolveEffectiveVaultColumns(auto, 19))

        assertEquals(HomeLayoutMode.GRID, LauncherSettings().homeLayoutMode)
        assertEquals(HomeLayoutMode.SINGLE_ROW, HomeLayoutMode.fromKey("single_row"))
        assertEquals(HomeLayoutMode.GRID, HomeLayoutMode.fromKey("invalid"))
        assertEquals(4, LauncherSettings.DEFAULT_SINGLE_ROW_COUNT)
        assertEquals(3, LauncherSettings.clampSingleRowCount(1))
        assertEquals(5, LauncherSettings.clampSingleRowCount(9))
    }

    @Test
    fun mixedHomeTilesInterleaveAppsAndInputsAndMoveFreelyAcrossBoundary() {
        val hdmi = TvInputItem(
            id = "hdmi/2",
            label = "Fire TV",
            kind = TvInputKind.HDMI,
            connectionState = TvInputConnectionState.CONNECTED,
            isPassthrough = true,
            packageName = null
        )
        val tuner = TvInputItem(
            id = "tuner/0",
            label = "TV digital (TDT)",
            kind = TvInputKind.TUNER,
            connectionState = TvInputConnectionState.CONNECTED,
            isPassthrough = false,
            packageName = null
        )

        val defaultOrder = HomeOrderPolicy.resolveHomeTiles(
            homeApps = listOf(alpha, beta),
            homeInputs = listOf(hdmi, tuner),
            homeItemOrder = emptyList()
        )
        assertEquals(
            listOf(
                HomeTileItem.App(alpha),
                HomeTileItem.App(beta),
                HomeTileItem.Input(hdmi),
                HomeTileItem.Input(tuner)
            ),
            defaultOrder
        )

        val movedLeftAcrossBoundary = HomeOrderPolicy.moveHomeTile(
            currentTiles = defaultOrder,
            tileKey = HomeOrderPolicy.inputTileKey(hdmi.id),
            delta = -1
        )
        assertEquals(
            listOf(
                HomeOrderPolicy.appTileKey(alpha.packageName),
                HomeOrderPolicy.inputTileKey(hdmi.id),
                HomeOrderPolicy.appTileKey(beta.packageName),
                HomeOrderPolicy.inputTileKey(tuner.id)
            ),
            movedLeftAcrossBoundary
        )
        assertNotEquals(
            LauncherSettings(homeItemOrder = defaultOrder.map { it.tileKey }),
            LauncherSettings(homeItemOrder = movedLeftAcrossBoundary)
        )

        val resolvedMixedWithNewApp = HomeOrderPolicy.resolveHomeTiles(
            homeApps = listOf(alpha, beta, gamma),
            homeInputs = listOf(hdmi),
            homeItemOrder = movedLeftAcrossBoundary + listOf("app:org.example.missing", HomeOrderPolicy.appTileKey(alpha.packageName))
        )
        assertEquals(
            listOf(
                HomeTileItem.App(alpha),
                HomeTileItem.Input(hdmi),
                HomeTileItem.App(beta),
                HomeTileItem.App(gamma)
            ),
            resolvedMixedWithNewApp
        )
    }
}
