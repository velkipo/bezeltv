package dev.velkipo.bezeltv.data.settings

import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import java.text.Collator

/**
 * Clock display format shown on the launcher top bar.
 */
enum class ClockFormat(val key: String) {
    SYSTEM("system"),
    H12("12"),
    H24("24");

    companion object {
        fun fromKey(value: String?): ClockFormat =
            entries.firstOrNull { it.key == value } ?: SYSTEM
    }
}

enum class HomeLayoutMode(val key: String) {
    GRID("grid"),
    SINGLE_ROW("single_row");

    companion object {
        fun fromKey(value: String?): HomeLayoutMode =
            entries.firstOrNull { it.key == value } ?: GRID
    }
}

/**
 * Immutable user configuration for BezelTV.
 * [pinnedPackages] is `null` until the user customizes Home tiles, in which case all visible
 * installed apps are displayed in their default alphabetical order.
 */
data class LauncherSettings(
    val columns: Int = DEFAULT_COLUMNS,
    val homeLayoutMode: HomeLayoutMode = HomeLayoutMode.GRID,
    val homeSingleRowCount: Int = DEFAULT_SINGLE_ROW_COUNT,
    val libraryColumns: Int = DEFAULT_LIBRARY_COLUMNS,
    val showVaultFilters: Boolean = false,
    val visibleVaultFilters: Set<String> = DEFAULT_VISIBLE_VAULT_FILTERS,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val focusFirstAppOnStart: Boolean = false,
    val screensaverEnabled: Boolean = false,
    val screensaverTimeoutMinutes: Int = DEFAULT_SCREENSAVER_TIMEOUT_MINUTES,
    val showAppsButton: Boolean = true,
    val showNetworkButton: Boolean = false,
    val showBluetoothButton: Boolean = false,
    val showInputsButton: Boolean = false,
    val showSystemStats: Boolean = false,
    val showInputsOnHome: Boolean = false,
    val homeInputIds: List<String> = emptyList(),
    val homeItemOrder: List<String> = emptyList(),
    val pinnedPackages: List<String>? = null,
    val customAppLabels: Map<String, String> = emptyMap(),
    val customAppBanners: Map<String, String> = emptyMap(),
    val customAppBannerPackages: Map<String, String> = emptyMap(),
    val hiddenPackages: Set<String> = emptySet(),
    val customInputLabels: Map<String, String> = emptyMap(),
    val customInputBanners: Map<String, String> = emptyMap(),
    val customInputBannerPackages: Map<String, String> = emptyMap(),
    val customInputPresets: Map<String, InputPreset> = emptyMap(),
    val hiddenInputs: Set<String> = emptySet(),
    val wallpaperFile: String? = null,
    val wallpaperDimmingPercent: Int = DEFAULT_WALLPAPER_DIMMING_PERCENT
) {
    companion object {
        const val HOME_COLUMNS_AUTO = 0
        const val MIN_COLUMNS = 3
        const val MAX_COLUMNS = 5
        const val DEFAULT_COLUMNS = 4
        const val MIN_AUTO_HOME_COLUMNS = 3
        const val MAX_AUTO_HOME_COLUMNS = 5

        const val MIN_SINGLE_ROW_COUNT = 3
        const val MAX_SINGLE_ROW_COUNT = 5
        const val DEFAULT_SINGLE_ROW_COUNT = 4

        const val LIBRARY_COLUMNS_AUTO = 0
        const val MIN_LIBRARY_COLUMNS = 4
        const val MAX_LIBRARY_COLUMNS = 7
        const val MIN_AUTO_LIBRARY_COLUMNS = 4
        const val MAX_AUTO_LIBRARY_COLUMNS = 6
        const val DEFAULT_LIBRARY_COLUMNS = LIBRARY_COLUMNS_AUTO

        const val VAULT_FILTER_ALL = "all"
        const val VAULT_FILTER_PINNED = "pinned"
        const val VAULT_FILTER_UNPINNED = "unpinned"
        const val VAULT_FILTER_HIDDEN = "hidden"
        val DEFAULT_VISIBLE_VAULT_FILTERS: Set<String> = setOf(
            VAULT_FILTER_ALL,
            VAULT_FILTER_PINNED,
            VAULT_FILTER_UNPINNED,
            VAULT_FILTER_HIDDEN
        )

        val SCREENSAVER_TIMEOUT_OPTIONS_MINUTES: List<Int> = listOf(1, 2, 5, 10, 15, 30)
        const val MIN_SCREENSAVER_TIMEOUT_MINUTES = 1
        const val MAX_SCREENSAVER_TIMEOUT_MINUTES = 120
        const val DEFAULT_SCREENSAVER_TIMEOUT_MINUTES = 5

        val WALLPAPER_DIMMING_OPTIONS: List<Int> = listOf(0, 25, 50, 75)
        const val DEFAULT_WALLPAPER_DIMMING_PERCENT = 0

        fun clampWallpaperDimmingPercent(value: Int): Int =
            if (value in WALLPAPER_DIMMING_OPTIONS) value else DEFAULT_WALLPAPER_DIMMING_PERCENT

        fun clampScreensaverTimeoutMinutes(value: Int): Int =
            if (value <= 0) DEFAULT_SCREENSAVER_TIMEOUT_MINUTES
            else value.coerceIn(MIN_SCREENSAVER_TIMEOUT_MINUTES, MAX_SCREENSAVER_TIMEOUT_MINUTES)

        fun clampSingleRowCount(value: Int): Int =
            value.coerceIn(MIN_SINGLE_ROW_COUNT, MAX_SINGLE_ROW_COUNT)

        fun clampColumns(value: Int): Int =
            if (value == HOME_COLUMNS_AUTO) HOME_COLUMNS_AUTO
            else value.coerceIn(MIN_COLUMNS, MAX_COLUMNS)

        fun resolveEffectiveHomeColumns(configuredColumns: Int, itemCount: Int): Int {
            val clamped = clampColumns(configuredColumns)
            if (clamped != HOME_COLUMNS_AUTO) return clamped
            if (itemCount <= 0) return MAX_AUTO_HOME_COLUMNS
            if (itemCount < MIN_AUTO_HOME_COLUMNS) return itemCount
            return (MAX_AUTO_HOME_COLUMNS downTo MIN_AUTO_HOME_COLUMNS).minBy { cols ->
                val remainder = itemCount % cols
                if (remainder == 0) 0 else cols - remainder
            }
        }

        fun clampLibraryColumns(value: Int): Int =
            if (value == LIBRARY_COLUMNS_AUTO) LIBRARY_COLUMNS_AUTO
            else value.coerceIn(MIN_LIBRARY_COLUMNS, MAX_LIBRARY_COLUMNS)

        fun resolveEffectiveVaultColumns(configuredColumns: Int, itemCount: Int): Int {
            val clamped = clampLibraryColumns(configuredColumns)
            if (itemCount <= 0) {
                return if (clamped == LIBRARY_COLUMNS_AUTO) 5 else clamped
            }
            if (clamped == LIBRARY_COLUMNS_AUTO) {
                if (itemCount < MIN_AUTO_LIBRARY_COLUMNS) return itemCount
                return (MAX_AUTO_LIBRARY_COLUMNS downTo MIN_AUTO_LIBRARY_COLUMNS).minBy { cols ->
                    val remainder = itemCount % cols
                    if (remainder == 0) 0 else cols - remainder
                }
            }
            return minOf(clamped, itemCount)
        }
    }
}

/**
 * Unified Home item representing either a pinned app or a pinned TV input in mixed Home order.
 */
sealed interface HomeTileItem {
    val tileKey: String

    data class App(val app: InstalledApp) : HomeTileItem {
        override val tileKey: String = HomeOrderPolicy.appTileKey(app.packageName)
    }

    data class Input(val input: TvInputItem) : HomeTileItem {
        override val tileKey: String = HomeOrderPolicy.inputTileKey(input.id)
    }
}

/**
 * Pure domain policy for resolving visible/Home apps, mixed Home tiles, custom labels, pinning, and reordering.
 */
object HomeOrderPolicy {

    fun appTileKey(packageName: String): String = "app:$packageName"

    fun inputTileKey(inputId: String): String = "input:$inputId"

    fun resolveHomeTiles(
        homeApps: List<InstalledApp>,
        homeInputs: List<TvInputItem>,
        homeItemOrder: List<String> = emptyList()
    ): List<HomeTileItem> {
        val appItems = homeApps.map(HomeTileItem::App)
        val inputItems = homeInputs.map(HomeTileItem::Input)
        if (homeItemOrder.isEmpty()) return appItems + inputItems

        val byKey = LinkedHashMap<String, HomeTileItem>(appItems.size + inputItems.size)
        appItems.forEach { byKey[it.tileKey] = it }
        inputItems.forEach { byKey[it.tileKey] = it }

        val resolved = ArrayList<HomeTileItem>(byKey.size)
        val seen = HashSet<String>(byKey.size)
        homeItemOrder.forEach { key ->
            val item = byKey[key]
            if (item != null && seen.add(key)) {
                resolved.add(item)
            }
        }
        appItems.forEach { item ->
            if (seen.add(item.tileKey)) resolved.add(item)
        }
        inputItems.forEach { item ->
            if (seen.add(item.tileKey)) resolved.add(item)
        }
        return resolved
    }

    fun moveHomeTile(
        currentTiles: List<HomeTileItem>,
        tileKey: String,
        delta: Int
    ): List<String> {
        val keys = currentTiles.map { it.tileKey }.toMutableList()
        val index = keys.indexOf(tileKey)
        if (index == -1) return keys

        val target = (index + delta).coerceIn(0, keys.lastIndex)
        if (target == index) return keys

        val moved = keys.removeAt(index)
        keys.add(target, moved)
        return keys
    }

    fun resolveDisplayLabel(app: InstalledApp, customLabels: Map<String, String>): String {
        val custom = customLabels[app.packageName]?.trim().orEmpty()
        return custom.ifEmpty { app.label }
    }

    fun sortAppsByDisplayLabel(
        apps: List<InstalledApp>,
        customLabels: Map<String, String>
    ): List<InstalledApp> {
        if (apps.size <= 1) return apps
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        return apps.sortedWith { a, b ->
            val cmp = collator.compare(
                resolveDisplayLabel(a, customLabels),
                resolveDisplayLabel(b, customLabels)
            )
            if (cmp != 0) cmp else a.packageName.compareTo(b.packageName)
        }
    }

    fun resolveVisibleApps(
        installedApps: List<InstalledApp>,
        hiddenPackages: Set<String>
    ): List<InstalledApp> {
        if (hiddenPackages.isEmpty()) return installedApps
        return installedApps.filterNot { it.packageName in hiddenPackages }
    }

    fun resolveHomeApps(
        installedApps: List<InstalledApp>,
        pinnedPackages: List<String>?,
        hiddenPackages: Set<String> = emptySet()
    ): List<InstalledApp> {
        val visible = resolveVisibleApps(installedApps, hiddenPackages)
        if (pinnedPackages == null) return visible
        if (pinnedPackages.isEmpty()) return emptyList()

        val byPackage = visible.associateBy { it.packageName }
        return pinnedPackages.mapNotNull { pkg -> byPackage[pkg] }
    }

    fun isPinnedOnHome(
        installedApps: List<InstalledApp>,
        pinnedPackages: List<String>?,
        packageName: String,
        hiddenPackages: Set<String> = emptySet()
    ): Boolean {
        if (packageName in hiddenPackages) return false
        if (pinnedPackages == null) {
            return installedApps.any { it.packageName == packageName }
        }
        return packageName in pinnedPackages
    }

    fun togglePin(
        currentPinned: List<String>?,
        installedApps: List<InstalledApp>,
        packageName: String,
        hiddenPackages: Set<String> = emptySet()
    ): List<String> {
        val base = currentPinned?.toMutableList()
            ?: resolveVisibleApps(installedApps, hiddenPackages).map { it.packageName }.toMutableList()
        if (packageName in base) {
            base.removeAll { it == packageName }
        } else {
            base.add(packageName)
        }
        return base.distinct()
    }

    fun moveItem(
        currentPinned: List<String>?,
        installedApps: List<InstalledApp>,
        packageName: String,
        delta: Int,
        hiddenPackages: Set<String> = emptySet()
    ): List<String> {
        val visiblePackages = resolveHomeApps(installedApps, currentPinned, hiddenPackages)
            .map { it.packageName }
            .toMutableList()
        val index = visiblePackages.indexOf(packageName)
        if (index == -1) return visiblePackages

        val target = (index + delta).coerceIn(0, visiblePackages.lastIndex)
        if (target == index) return visiblePackages

        val item = visiblePackages.removeAt(index)
        visiblePackages.add(target, item)
        return visiblePackages
    }
}

/**
 * Pure policy for App Vault filter selection, supporting toggleable chips when "All" is hidden.
 */
object VaultFilterPolicy {

    fun resolveActiveFilter(
        currentFilterKey: String,
        showVaultFilters: Boolean,
        enabledFilterKeys: Set<String>
    ): String {
        if (!showVaultFilters || enabledFilterKeys.isEmpty()) {
            return LauncherSettings.VAULT_FILTER_ALL
        }
        if (currentFilterKey == LauncherSettings.VAULT_FILTER_ALL) {
            return LauncherSettings.VAULT_FILTER_ALL
        }
        return if (currentFilterKey in enabledFilterKeys) {
            currentFilterKey
        } else {
            LauncherSettings.VAULT_FILTER_ALL
        }
    }

    fun selectOrToggleFilter(
        currentFilterKey: String,
        clickedFilterKey: String,
        enabledFilterKeys: Set<String>
    ): String {
        if (clickedFilterKey == LauncherSettings.VAULT_FILTER_ALL) {
            return LauncherSettings.VAULT_FILTER_ALL
        }
        val hasAllTab = LauncherSettings.VAULT_FILTER_ALL in enabledFilterKeys
        return if (!hasAllTab && currentFilterKey == clickedFilterKey) {
            LauncherSettings.VAULT_FILTER_ALL
        } else {
            clickedFilterKey
        }
    }
}
