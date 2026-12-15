package dev.velkipo.bezeltv.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.bezelDataStore: DataStore<Preferences> by preferencesDataStore(name = "bezeltv_settings")

/**
 * Persistent local settings repository backed by Jetpack DataStore.
 */
class LauncherPreferencesRepository(private val context: Context) {

    val settings: Flow<LauncherSettings> = context.bezelDataStore.data.map { prefs ->
        val rawPresets = decodeStringMap(prefs[KEY_CUSTOM_INPUT_PRESETS])
        LauncherSettings(
            columns = LauncherSettings.clampColumns(prefs[KEY_COLUMNS] ?: LauncherSettings.DEFAULT_COLUMNS),
            homeLayoutMode = HomeLayoutMode.fromKey(prefs[KEY_HOME_LAYOUT_MODE]),
            homeSingleRowCount = LauncherSettings.clampSingleRowCount(
                prefs[KEY_HOME_SINGLE_ROW_COUNT] ?: LauncherSettings.DEFAULT_SINGLE_ROW_COUNT
            ),
            libraryColumns = LauncherSettings.clampLibraryColumns(
                prefs[KEY_LIBRARY_COLUMNS] ?: LauncherSettings.DEFAULT_LIBRARY_COLUMNS
            ),
            showVaultFilters = prefs[KEY_SHOW_VAULT_FILTERS] ?: false,
            visibleVaultFilters = prefs[KEY_VISIBLE_VAULT_FILTERS]?.let(::decodeStringList)?.toSet()
                ?: LauncherSettings.DEFAULT_VISIBLE_VAULT_FILTERS,
            clockFormat = ClockFormat.fromKey(prefs[KEY_CLOCK_FORMAT]),
            focusFirstAppOnStart = prefs[KEY_FOCUS_FIRST_APP] ?: false,
            screensaverEnabled = prefs[KEY_SCREENSAVER_ENABLED] ?: false,
            screensaverTimeoutMinutes = LauncherSettings.clampScreensaverTimeoutMinutes(
                prefs[KEY_SCREENSAVER_TIMEOUT_MINUTES] ?: LauncherSettings.DEFAULT_SCREENSAVER_TIMEOUT_MINUTES
            ),
            showAppsButton = prefs[KEY_SHOW_APPS] ?: true,
            showNetworkButton = prefs[KEY_SHOW_NETWORK] ?: false,
            showBluetoothButton = prefs[KEY_SHOW_BLUETOOTH] ?: false,
            showInputsButton = prefs[KEY_SHOW_INPUTS] ?: false,
            showSystemStats = prefs[KEY_SHOW_SYSTEM_STATS] ?: false,
            showInputsOnHome = prefs[KEY_SHOW_INPUTS_ON_HOME] ?: false,
            homeInputIds = prefs[KEY_HOME_INPUT_IDS]?.let(::decodeStringList)?.distinct() ?: emptyList(),
            homeItemOrder = prefs[KEY_HOME_ITEM_ORDER]?.let(::decodeStringList)?.distinct() ?: emptyList(),
            pinnedPackages = prefs[KEY_PINNED_PACKAGES]?.let(::decodeStringList),
            customAppLabels = decodeStringMap(prefs[KEY_CUSTOM_APP_LABELS]),
            customAppBanners = decodeStringMap(prefs[KEY_CUSTOM_APP_BANNERS]),
            customAppBannerPackages = decodeStringMap(prefs[KEY_CUSTOM_APP_BANNER_PACKAGES]),
            hiddenPackages = prefs[KEY_HIDDEN_PACKAGES]?.let(::decodeStringList)?.toSet() ?: emptySet(),
            customInputLabels = decodeStringMap(prefs[KEY_CUSTOM_INPUT_LABELS]),
            customInputBanners = decodeStringMap(prefs[KEY_CUSTOM_INPUT_BANNERS]),
            customInputBannerPackages = decodeStringMap(prefs[KEY_CUSTOM_INPUT_BANNER_PACKAGES]),
            customInputPresets = rawPresets.mapValues { (_, v) -> InputPreset.fromKey(v) },
            hiddenInputs = prefs[KEY_HIDDEN_INPUTS]?.let(::decodeStringList)?.toSet() ?: emptySet(),
            wallpaperFile = prefs[KEY_WALLPAPER_FILE]?.trim()?.takeIf { it.isNotEmpty() },
            wallpaperDimmingPercent = LauncherSettings.clampWallpaperDimmingPercent(
                prefs[KEY_WALLPAPER_DIMMING_PERCENT] ?: LauncherSettings.DEFAULT_WALLPAPER_DIMMING_PERCENT
            )
        )
    }

    suspend fun setColumns(columns: Int) {
        context.bezelDataStore.edit { it[KEY_COLUMNS] = LauncherSettings.clampColumns(columns) }
    }

    suspend fun setHomeLayoutMode(mode: HomeLayoutMode) {
        context.bezelDataStore.edit { it[KEY_HOME_LAYOUT_MODE] = mode.key }
    }

    suspend fun setHomeSingleRowCount(count: Int) {
        context.bezelDataStore.edit {
            it[KEY_HOME_SINGLE_ROW_COUNT] = LauncherSettings.clampSingleRowCount(count)
        }
    }

    suspend fun setLibraryColumns(columns: Int) {
        context.bezelDataStore.edit { it[KEY_LIBRARY_COLUMNS] = LauncherSettings.clampLibraryColumns(columns) }
    }

    suspend fun setShowVaultFilters(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_VAULT_FILTERS] = visible }
    }

    suspend fun setVaultFilterVisible(filterKey: String, visible: Boolean) {
        context.bezelDataStore.edit { prefs ->
            val current = prefs[KEY_VISIBLE_VAULT_FILTERS]?.let(::decodeStringList)?.toMutableSet()
                ?: LauncherSettings.DEFAULT_VISIBLE_VAULT_FILTERS.toMutableSet()
            if (visible) {
                current.add(filterKey)
            } else if (current.size > 1) {
                current.remove(filterKey)
            }
            prefs[KEY_VISIBLE_VAULT_FILTERS] = encodeStringList(current.sorted())
        }
    }

    suspend fun setScreensaverEnabled(enabled: Boolean) {
        context.bezelDataStore.edit { it[KEY_SCREENSAVER_ENABLED] = enabled }
    }

    suspend fun setScreensaverTimeoutMinutes(minutes: Int) {
        context.bezelDataStore.edit {
            it[KEY_SCREENSAVER_TIMEOUT_MINUTES] = LauncherSettings.clampScreensaverTimeoutMinutes(minutes)
        }
    }

    suspend fun setClockFormat(format: ClockFormat) {
        context.bezelDataStore.edit { it[KEY_CLOCK_FORMAT] = format.key }
    }

    suspend fun setFocusFirstAppOnStart(enabled: Boolean) {
        context.bezelDataStore.edit { it[KEY_FOCUS_FIRST_APP] = enabled }
    }

    suspend fun setShowAppsButton(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_APPS] = visible }
    }

    suspend fun setShowNetworkButton(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_NETWORK] = visible }
    }

    suspend fun setShowBluetoothButton(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_BLUETOOTH] = visible }
    }

    suspend fun setShowInputsButton(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_INPUTS] = visible }
    }

    suspend fun setShowSystemStats(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_SYSTEM_STATS] = visible }
    }

    suspend fun setShowInputsOnHome(visible: Boolean) {
        context.bezelDataStore.edit { it[KEY_SHOW_INPUTS_ON_HOME] = visible }
    }

    suspend fun setHomeInputVisible(
        inputId: String,
        visible: Boolean,
        allInputIds: List<String> = emptyList()
    ) {
        context.bezelDataStore.edit { prefs ->
            val hasExplicitSet = prefs[KEY_HOME_INPUT_IDS] != null
            val current = when {
                hasExplicitSet -> prefs[KEY_HOME_INPUT_IDS]?.let(::decodeStringList)?.toMutableSet() ?: mutableSetOf()
                prefs[KEY_SHOW_INPUTS_ON_HOME] == true -> allInputIds.toMutableSet()
                else -> mutableSetOf()
            }
            if (visible) {
                current.add(inputId)
                updateSetEntry(prefs, KEY_HIDDEN_INPUTS, inputId, present = false)
            } else {
                current.remove(inputId)
                pruneHomeItemOrder(prefs) { it == HomeOrderPolicy.inputTileKey(inputId) }
            }
            prefs[KEY_HOME_INPUT_IDS] = encodeStringList(current.toList())
            prefs[KEY_SHOW_INPUTS_ON_HOME] = false
        }
    }

    suspend fun setHomeInputOrder(inputIds: List<String>) {
        context.bezelDataStore.edit { prefs ->
            prefs[KEY_HOME_INPUT_IDS] = encodeStringList(inputIds.distinct())
            prefs[KEY_SHOW_INPUTS_ON_HOME] = false
        }
    }

    suspend fun setHomeItemOrder(tileKeys: List<String>) {
        context.bezelDataStore.edit { prefs ->
            prefs[KEY_HOME_ITEM_ORDER] = encodeStringList(tileKeys.distinct())
        }
    }

    suspend fun clearHomeInputs() {
        context.bezelDataStore.edit { prefs ->
            prefs[KEY_HOME_INPUT_IDS] = encodeStringList(emptyList())
            prefs[KEY_SHOW_INPUTS_ON_HOME] = false
            pruneHomeItemOrder(prefs) { it.startsWith("input:") }
        }
    }

    suspend fun setPinnedPackages(packages: List<String>) {
        context.bezelDataStore.edit { prefs ->
            prefs[KEY_PINNED_PACKAGES] = encodeStringList(packages)
            val pinnedKeys = packages.mapTo(HashSet()) { HomeOrderPolicy.appTileKey(it) }
            pruneHomeItemOrder(prefs) { it.startsWith("app:") && it !in pinnedKeys }
        }
    }

    suspend fun setCustomAppLabel(packageName: String, label: String?) {
        context.bezelDataStore.edit { updateMapEntry(it, KEY_CUSTOM_APP_LABELS, packageName, label) }
    }

    suspend fun setCustomAppBanner(packageName: String, fileName: String?) {
        context.bezelDataStore.edit { prefs ->
            updateMapEntry(prefs, KEY_CUSTOM_APP_BANNERS, packageName, fileName)
            if (!fileName.isNullOrBlank()) {
                updateMapEntry(prefs, KEY_CUSTOM_APP_BANNER_PACKAGES, packageName, null)
            }
        }
    }

    suspend fun setCustomAppBannerPackage(packageName: String, sourcePackageName: String?) {
        context.bezelDataStore.edit { prefs ->
            updateMapEntry(prefs, KEY_CUSTOM_APP_BANNER_PACKAGES, packageName, sourcePackageName)
            if (!sourcePackageName.isNullOrBlank()) {
                updateMapEntry(prefs, KEY_CUSTOM_APP_BANNERS, packageName, null)
            }
        }
    }

    suspend fun setAppHidden(packageName: String, hidden: Boolean) {
        context.bezelDataStore.edit { prefs ->
            updateSetEntry(prefs, KEY_HIDDEN_PACKAGES, packageName, hidden)
            if (hidden) {
                pruneHomeItemOrder(prefs) { it == HomeOrderPolicy.appTileKey(packageName) }
            }
        }
    }

    suspend fun resetAppCustomization(packageName: String) {
        context.bezelDataStore.edit { prefs ->
            updateMapEntry(prefs, KEY_CUSTOM_APP_LABELS, packageName, null)
            updateMapEntry(prefs, KEY_CUSTOM_APP_BANNERS, packageName, null)
            updateMapEntry(prefs, KEY_CUSTOM_APP_BANNER_PACKAGES, packageName, null)
            updateSetEntry(prefs, KEY_HIDDEN_PACKAGES, packageName, present = false)
        }
    }

    suspend fun setCustomInputLabel(inputId: String, label: String?) {
        context.bezelDataStore.edit { updateMapEntry(it, KEY_CUSTOM_INPUT_LABELS, inputId, label) }
    }

    suspend fun setCustomInputBanner(inputId: String, fileName: String?) {
        context.bezelDataStore.edit { prefs ->
            updateMapEntry(prefs, KEY_CUSTOM_INPUT_BANNERS, inputId, fileName)
            if (!fileName.isNullOrBlank()) {
                updateMapEntry(prefs, KEY_CUSTOM_INPUT_BANNER_PACKAGES, inputId, null)
            }
        }
    }

    suspend fun setCustomInputBannerPackage(inputId: String, sourcePackageName: String?) {
        context.bezelDataStore.edit { prefs ->
            updateMapEntry(prefs, KEY_CUSTOM_INPUT_BANNER_PACKAGES, inputId, sourcePackageName)
            if (!sourcePackageName.isNullOrBlank()) {
                updateMapEntry(prefs, KEY_CUSTOM_INPUT_BANNERS, inputId, null)
            }
        }
    }

    suspend fun setCustomInputPreset(inputId: String, preset: InputPreset) {
        val value = if (preset == InputPreset.AUTO) null else preset.key
        context.bezelDataStore.edit { updateMapEntry(it, KEY_CUSTOM_INPUT_PRESETS, inputId, value) }
    }

    suspend fun setInputHidden(inputId: String, hidden: Boolean) {
        context.bezelDataStore.edit { prefs ->
            updateSetEntry(prefs, KEY_HIDDEN_INPUTS, inputId, hidden)
            if (hidden) {
                updateSetEntry(prefs, KEY_HOME_INPUT_IDS, inputId, present = false)
                pruneHomeItemOrder(prefs) { it == HomeOrderPolicy.inputTileKey(inputId) }
            }
        }
    }

    suspend fun resetInputCustomization(inputId: String) {
        context.bezelDataStore.edit { prefs ->
            updateMapEntry(prefs, KEY_CUSTOM_INPUT_LABELS, inputId, null)
            updateMapEntry(prefs, KEY_CUSTOM_INPUT_BANNERS, inputId, null)
            updateMapEntry(prefs, KEY_CUSTOM_INPUT_BANNER_PACKAGES, inputId, null)
            updateMapEntry(prefs, KEY_CUSTOM_INPUT_PRESETS, inputId, null)
            updateSetEntry(prefs, KEY_HIDDEN_INPUTS, inputId, present = false)
        }
    }

    suspend fun mergeImportedZipArt(
        appIcons: Map<String, String>,
        inputIcons: Map<String, String> = emptyMap(),
        selectedWallpaper: String?
    ) {
        context.bezelDataStore.edit { prefs ->
            mergeMapEntries(prefs, KEY_CUSTOM_APP_BANNERS, appIcons)
            mergeMapEntries(prefs, KEY_CUSTOM_INPUT_BANNERS, inputIcons)
            if (!selectedWallpaper.isNullOrBlank()) {
                prefs[KEY_WALLPAPER_FILE] = selectedWallpaper
            }
        }
    }

    suspend fun setWallpaperFile(fileName: String?) {
        context.bezelDataStore.edit { prefs ->
            if (fileName.isNullOrBlank()) {
                prefs.remove(KEY_WALLPAPER_FILE)
            } else {
                prefs[KEY_WALLPAPER_FILE] = fileName
            }
        }
    }

    suspend fun setWallpaperDimmingPercent(percent: Int) {
        context.bezelDataStore.edit {
            it[KEY_WALLPAPER_DIMMING_PERCENT] = LauncherSettings.clampWallpaperDimmingPercent(percent)
        }
    }

    suspend fun resetToDefaults() {
        context.bezelDataStore.edit { it.clear() }
    }

    private fun updateMapEntry(
        prefs: MutablePreferences,
        key: Preferences.Key<String>,
        entryKey: String,
        entryValue: String?
    ) {
        val map = decodeStringMap(prefs[key]).toMutableMap()
        val cleaned = entryValue?.trim().orEmpty()
        if (cleaned.isEmpty()) map.remove(entryKey) else map[entryKey] = cleaned
        prefs[key] = encodeStringMap(map)
    }

    private fun mergeMapEntries(
        prefs: MutablePreferences,
        key: Preferences.Key<String>,
        entries: Map<String, String>
    ) {
        if (entries.isEmpty()) return
        val map = decodeStringMap(prefs[key]).toMutableMap()
        map.putAll(entries)
        prefs[key] = encodeStringMap(map)
    }

    private fun pruneHomeItemOrder(
        prefs: MutablePreferences,
        shouldRemove: (String) -> Boolean
    ) {
        val raw = prefs[KEY_HOME_ITEM_ORDER] ?: return
        val current = decodeStringList(raw) ?: return
        val filtered = current.filterNot(shouldRemove)
        if (filtered.size != current.size) {
            prefs[KEY_HOME_ITEM_ORDER] = encodeStringList(filtered)
        }
    }

    private fun updateSetEntry(
        prefs: MutablePreferences,
        key: Preferences.Key<String>,
        item: String,
        present: Boolean
    ) {
        val current = prefs[key]?.let(::decodeStringList)?.toMutableSet() ?: mutableSetOf()
        if (present) current.add(item) else current.remove(item)
        prefs[key] = encodeStringList(current.sorted())
    }

    private fun encodeStringList(values: List<String>): String {
        val array = JSONArray()
        values.forEach(array::put)
        return array.toString()
    }

    private fun decodeStringList(raw: String): List<String>? {
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val value = array.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.onFailure { err ->
            BezelDebugLogger.log(context, "Prefs", "decodeStringList JSON parse failed", err)
        }.getOrNull()
    }

    private fun encodeStringMap(values: Map<String, String>): String {
        val obj = JSONObject()
        values.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key).trim()
                if (key.isNotBlank() && value.isNotEmpty()) {
                    result[key] = value
                }
            }
            result
        }.onFailure { err ->
            BezelDebugLogger.log(context, "Prefs", "decodeStringMap JSON parse failed", err)
        }.getOrDefault(emptyMap())
    }

    private companion object {
        val KEY_COLUMNS = intPreferencesKey("columns")
        val KEY_HOME_LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val KEY_HOME_SINGLE_ROW_COUNT = intPreferencesKey("home_single_row_count")
        val KEY_LIBRARY_COLUMNS = intPreferencesKey("library_columns")
        val KEY_SHOW_VAULT_FILTERS = booleanPreferencesKey("show_vault_filters")
        val KEY_VISIBLE_VAULT_FILTERS = stringPreferencesKey("visible_vault_filters_json")
        val KEY_CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val KEY_FOCUS_FIRST_APP = booleanPreferencesKey("focus_first_app_on_start")
        val KEY_SCREENSAVER_ENABLED = booleanPreferencesKey("screensaver_enabled")
        val KEY_SCREENSAVER_TIMEOUT_MINUTES = intPreferencesKey("screensaver_timeout_minutes")
        val KEY_SHOW_APPS = booleanPreferencesKey("show_apps_button")
        val KEY_SHOW_NETWORK = booleanPreferencesKey("show_network_button")
        val KEY_SHOW_BLUETOOTH = booleanPreferencesKey("show_bluetooth_button")
        val KEY_SHOW_INPUTS = booleanPreferencesKey("show_inputs_button")
        val KEY_SHOW_SYSTEM_STATS = booleanPreferencesKey("show_system_stats")
        val KEY_SHOW_INPUTS_ON_HOME = booleanPreferencesKey("show_inputs_on_home")
        val KEY_HOME_INPUT_IDS = stringPreferencesKey("home_input_ids_json")
        val KEY_HOME_ITEM_ORDER = stringPreferencesKey("home_item_order_json")
        val KEY_PINNED_PACKAGES = stringPreferencesKey("pinned_packages_json")
        val KEY_CUSTOM_APP_LABELS = stringPreferencesKey("custom_app_labels_json")
        val KEY_CUSTOM_APP_BANNERS = stringPreferencesKey("custom_app_banners_json")
        val KEY_CUSTOM_APP_BANNER_PACKAGES = stringPreferencesKey("custom_app_banner_packages_json")
        val KEY_HIDDEN_PACKAGES = stringPreferencesKey("hidden_packages_json")
        val KEY_CUSTOM_INPUT_LABELS = stringPreferencesKey("custom_input_labels_json")
        val KEY_CUSTOM_INPUT_BANNERS = stringPreferencesKey("custom_input_banners_json")
        val KEY_CUSTOM_INPUT_BANNER_PACKAGES = stringPreferencesKey("custom_input_banner_packages_json")
        val KEY_CUSTOM_INPUT_PRESETS = stringPreferencesKey("custom_input_presets_json")
        val KEY_HIDDEN_INPUTS = stringPreferencesKey("hidden_inputs_json")
        val KEY_WALLPAPER_FILE = stringPreferencesKey("wallpaper_file")
        val KEY_WALLPAPER_DIMMING_PERCENT = intPreferencesKey("wallpaper_dimming_percent")
    }
}
