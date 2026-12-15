package dev.velkipo.bezeltv.ui.settings

import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.velkipo.bezeltv.BuildConfig
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.helper.HelperUpdateLevel
import dev.velkipo.bezeltv.data.helper.HelperVersionEvaluation
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputPolicy
import dev.velkipo.bezeltv.data.locale.LauncherLocaleManager
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import dev.velkipo.bezeltv.data.settings.ClockFormat
import dev.velkipo.bezeltv.data.settings.HomeLayoutMode
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.data.system.SystemActions
import dev.velkipo.bezeltv.ui.components.BezelExpressiveSwitch
import dev.velkipo.bezeltv.ui.icons.BezelIcons
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.focusBlockedWhen
import dev.velkipo.bezeltv.ui.theme.focusTrap
import dev.velkipo.bezeltv.ui.theme.isTouchInputMode

private enum class SettingsSubDialog {
    NONE,
    HOME_INPUTS_PICKER,
    TOP_BAR_BUTTONS,
    WALLPAPER_PICKER,
    VAULT_FILTERS,
    SCREENSAVER_CUSTOM_TIMEOUT,
    LANGUAGE_PICKER,
    WEBSITE_QR
}

private enum class SettingsChildReturnTarget {
    NONE,
    CUSTOMIZE_APPS,
    CUSTOMIZE_INPUTS,
    HELPER_SETTINGS
}

private enum class SettingsNavTab {
    HOME,
    APPEARANCE,
    APPS_INPUTS,
    SYSTEM
}

private enum class SegmentedPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM
}

/**
 * Full-screen Material 3 Expressive dual-pane OLED TV Settings experience for BezelTV.
 * Left rail houses the live Home preview Hero card and category tabs; right pane shows grouped controls.
 */
@Composable
fun SettingsOverlay(
    settings: LauncherSettings,
    currentLocaleTag: String,
    wallpaperBitmap: ImageBitmap?,
    availableWallpapers: List<String>,
    homeAppsCount: Int,
    tvInputsCount: Int,
    tvInputs: List<TvInputItem> = emptyList(),
    helperVerified: Boolean,
    helperServiceRunning: Boolean,
    helperVersionName: String?,
    helperUpdateEvaluation: HelperVersionEvaluation? = null,
    isChildOverlayOpen: Boolean = false,
    defaultLauncherSupported: Boolean? = null,
    canShowInputsButton: Boolean = true,
    canShowBluetoothButton: Boolean = true,
    canShowNetworkButton: Boolean = true,
    onStartReorder: () -> Unit,
    onSetColumns: (Int) -> Unit,
    onSetHomeLayoutMode: (HomeLayoutMode) -> Unit = {},
    onSetHomeSingleRowCount: (Int) -> Unit = {},
    onSetLibraryColumns: (Int) -> Unit,
    onSetShowVaultFilters: (Boolean) -> Unit = {},
    onToggleVaultFilter: (String, Boolean) -> Unit = { _, _ -> },
    onSetScreensaverEnabled: (Boolean) -> Unit = {},
    onSetScreensaverTimeoutMinutes: (Int) -> Unit = {},
    onSetClockFormat: (ClockFormat) -> Unit,
    onSetLocaleTag: (String) -> Unit,
    onSetFocusFirstApp: (Boolean) -> Unit,
    onSetShowAppsButton: (Boolean) -> Unit = {},
    onSetShowNetworkButton: (Boolean) -> Unit,
    onSetShowBluetoothButton: (Boolean) -> Unit = {},
    onSetShowInputsButton: (Boolean) -> Unit,
    onSetShowSystemStats: (Boolean) -> Unit = {},
    onSetShowInputsOnHome: (Boolean) -> Unit = {},
    onToggleHomeInput: (String, Boolean) -> Unit = { _, _ -> },
    onClearHomeInputs: () -> Unit = {},
    onOpenCustomizeApps: () -> Unit,
    onOpenCustomizeInputs: () -> Unit,
    onOpenHelperSettings: () -> Unit,
    onPickWallpaper: () -> Unit,
    onSelectWallpaper: (String?) -> Unit,
    isOfficialWallpaper: Boolean = false,
    onSetWallpaperDimmingPercent: (Int) -> Unit = {},
    onImportZipPack: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    developerModeEnabled: Boolean = false,
    developerPrivacyMode: Boolean = false,
    developerLogBytes: Long = 0L,
    onToggleDeveloperMode: (Boolean) -> Unit = {},
    onToggleDeveloperPrivacyMode: (Boolean) -> Unit = {},
    onSaveDeveloperLog: () -> Unit = {},
    onShareDeveloperLog: () -> Unit = {},
    onResetSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(SettingsNavTab.HOME) }
    var confirmingReset by remember { mutableStateOf(false) }
    var subDialog by remember { mutableStateOf(SettingsSubDialog.NONE) }
    var rightPaneHasFocus by remember { mutableStateOf(false) }

    val initialFocus = remember { FocusRequester() }
    val selectedRailFocus = remember { FocusRequester() }
    val rightPaneContentFocus = remember { FocusRequester() }
    val homeLayoutFocus = remember { FocusRequester() }
    val homeMoveFocus = remember { FocusRequester() }
    val homeInputsButtonFocus = remember { FocusRequester() }
    val topBarButtonFocus = remember { FocusRequester() }
    val wallpaperButtonFocus = remember { FocusRequester() }
    val screensaverCustomChipFocus = remember { FocusRequester() }
    val customizeAppsButtonFocus = remember { FocusRequester() }
    val customizeInputsButtonFocus = remember { FocusRequester() }
    val vaultFiltersButtonFocus = remember { FocusRequester() }
    val helperButtonFocus = remember { FocusRequester() }
    val languageButtonFocus = remember { FocusRequester() }
    val websiteButtonFocus = remember { FocusRequester() }
    val resetNoFocus = remember { FocusRequester() }
    val resetTriggerFocus = remember { FocusRequester() }
    var pendingFocusRightPane by remember { mutableStateOf(false) }
    var hadConfirmedReset by remember { mutableStateOf(false) }
    var lastSubDialog by remember { mutableStateOf(SettingsSubDialog.NONE) }
    var lastChildReturnTarget by remember { mutableStateOf(SettingsChildReturnTarget.NONE) }
    var wasChildOverlayOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val supportedLocaleTags = remember(context) {
        LauncherLocaleManager.getSupportedLocaleTags(context)
    }
    val canSetDefaultLauncher = defaultLauncherSupported ?: remember(context) {
        SystemActions.hasDefaultHomeSettings(context)
    }
    val effectiveInputsCount = maxOf(tvInputsCount, tvInputs.size)

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    LaunchedEffect(selectedTab, pendingFocusRightPane) {
        if (pendingFocusRightPane) {
            withFrameNanos { }
            val targetFocus = when (selectedTab) {
                SettingsNavTab.HOME -> homeLayoutFocus
                SettingsNavTab.APPEARANCE -> wallpaperButtonFocus
                SettingsNavTab.APPS_INPUTS -> customizeAppsButtonFocus
                SettingsNavTab.SYSTEM -> languageButtonFocus
            }
            runCatching { targetFocus.requestFocus() }
            pendingFocusRightPane = false
        }
    }

    LaunchedEffect(confirmingReset) {
        if (confirmingReset) {
            hadConfirmedReset = true
            runCatching { resetNoFocus.requestFocus() }
        } else if (hadConfirmedReset) {
            hadConfirmedReset = false
            runCatching { resetTriggerFocus.requestFocus() }
        }
    }

    LaunchedEffect(subDialog) {
        if (subDialog == SettingsSubDialog.NONE && lastSubDialog != SettingsSubDialog.NONE) {
            val target = when (lastSubDialog) {
                SettingsSubDialog.HOME_INPUTS_PICKER -> homeInputsButtonFocus
                SettingsSubDialog.TOP_BAR_BUTTONS -> topBarButtonFocus
                SettingsSubDialog.WALLPAPER_PICKER -> wallpaperButtonFocus
                SettingsSubDialog.VAULT_FILTERS -> vaultFiltersButtonFocus
                SettingsSubDialog.SCREENSAVER_CUSTOM_TIMEOUT -> screensaverCustomChipFocus
                SettingsSubDialog.LANGUAGE_PICKER -> languageButtonFocus
                SettingsSubDialog.WEBSITE_QR -> websiteButtonFocus
                SettingsSubDialog.NONE -> initialFocus
            }
            runCatching { target.requestFocus() }
        }
        lastSubDialog = subDialog
    }

    LaunchedEffect(isChildOverlayOpen) {
        if (wasChildOverlayOpen && !isChildOverlayOpen) {
            val target = when (lastChildReturnTarget) {
                SettingsChildReturnTarget.CUSTOMIZE_APPS -> customizeAppsButtonFocus
                SettingsChildReturnTarget.CUSTOMIZE_INPUTS -> customizeInputsButtonFocus
                SettingsChildReturnTarget.HELPER_SETTINGS -> helperButtonFocus
                SettingsChildReturnTarget.NONE -> rightPaneContentFocus
            }
            runCatching { target.requestFocus() }
        }
        wasChildOverlayOpen = isChildOverlayOpen
    }

    val tabTitle = when (selectedTab) {
        SettingsNavTab.HOME -> stringResource(R.string.settings_tab_home)
        SettingsNavTab.APPEARANCE -> stringResource(R.string.settings_tab_appearance)
        SettingsNavTab.APPS_INPUTS -> stringResource(R.string.settings_tab_apps)
        SettingsNavTab.SYSTEM -> stringResource(R.string.settings_tab_system)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isChildOverlayOpen || subDialog != SettingsSubDialog.NONE) {
                    Modifier.focusBlockedWhen(true)
                } else {
                    Modifier.focusTrap()
                }
            )
            .background(BezelColors.SurfaceTheme)
    ) {
        val compactLayout = maxWidth < 760.dp || maxHeight < 480.dp

        BackHandler(enabled = !isChildOverlayOpen && subDialog == SettingsSubDialog.NONE) {
            when {
                confirmingReset -> confirmingReset = false
                !compactLayout && rightPaneHasFocus -> runCatching { selectedRailFocus.requestFocus() }
                else -> onDismiss()
            }
        }

        val onTabFocused: (SettingsNavTab) -> Unit = { tab ->
            if (selectedTab != tab) {
                confirmingReset = false
            }
            selectedTab = tab
        }
        val onEnterPane: (SettingsNavTab) -> Unit = { tab ->
            if (selectedTab != tab) {
                confirmingReset = false
            }
            selectedTab = tab
            pendingFocusRightPane = true
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(
                    horizontal = if (compactLayout) 16.dp else 40.dp,
                    vertical = if (compactLayout) 16.dp else 28.dp
                )
        ) {
            if (compactLayout) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusBlockedWhen(subDialog != SettingsSubDialog.NONE),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tabTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = BezelColors.TextPrimary
                        )
                        BezelPillButton(
                            label = stringResource(R.string.action_close),
                            primary = false,
                            onClick = onDismiss
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .focusRestorer()
                            .focusGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsRailItems(
                            selectedTab = selectedTab,
                            compact = true,
                            systemWarningDot = helperUpdateEvaluation?.level == HelperUpdateLevel.INCOMPATIBLE,
                            initialFocus = initialFocus,
                            selectedRailFocus = selectedRailFocus,
                            onTabFocused = onTabFocused,
                            onEnterPane = onEnterPane
                        )
                    }

                    SettingsRightPane(
                        paneModifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        showTitleHeader = false,
                        tabTitle = tabTitle,
                        selectedTab = selectedTab,
                        settings = settings,
                        currentLocaleTag = currentLocaleTag,
                        availableWallpapers = availableWallpapers,
                        homeAppsCount = homeAppsCount,
                        tvInputsCount = effectiveInputsCount,
                        tvInputs = tvInputs,
                        helperVerified = helperVerified,
                        helperServiceRunning = helperServiceRunning,
                        helperVersionName = helperVersionName,
                        helperUpdateEvaluation = helperUpdateEvaluation,
                        canSetDefaultLauncher = canSetDefaultLauncher,
                        confirmingReset = confirmingReset,
                        railFocus = null,
                        rightPaneContentFocus = rightPaneContentFocus,
                        homeLayoutFocus = homeLayoutFocus,
                        homeMoveFocus = homeMoveFocus,
                        homeInputsButtonFocus = homeInputsButtonFocus,
                        topBarButtonFocus = topBarButtonFocus,
                        wallpaperButtonFocus = wallpaperButtonFocus,
                        screensaverCustomChipFocus = screensaverCustomChipFocus,
                        customizeAppsButtonFocus = customizeAppsButtonFocus,
                        customizeInputsButtonFocus = customizeInputsButtonFocus,
                        vaultFiltersButtonFocus = vaultFiltersButtonFocus,
                        helperButtonFocus = helperButtonFocus,
                        languageButtonFocus = languageButtonFocus,
                        websiteButtonFocus = websiteButtonFocus,
                        resetNoFocus = resetNoFocus,
                        resetTriggerFocus = resetTriggerFocus,
                        onRightPaneFocusChanged = { rightPaneHasFocus = it },
                        onStartReorder = onStartReorder,
                        onSetColumns = onSetColumns,
                        onSetHomeLayoutMode = onSetHomeLayoutMode,
                        onSetHomeSingleRowCount = onSetHomeSingleRowCount,
                        onSetLibraryColumns = onSetLibraryColumns,
                        onSetScreensaverEnabled = onSetScreensaverEnabled,
                        onSetScreensaverTimeoutMinutes = onSetScreensaverTimeoutMinutes,
                        onOpenCustomScreensaverTimeout = { subDialog = SettingsSubDialog.SCREENSAVER_CUSTOM_TIMEOUT },
                        onSetClockFormat = onSetClockFormat,
                        onSetFocusFirstApp = onSetFocusFirstApp,
                        onOpenHomeInputsPicker = { subDialog = SettingsSubDialog.HOME_INPUTS_PICKER },
                        onOpenWallpaperPicker = { subDialog = SettingsSubDialog.WALLPAPER_PICKER },
                        onClearWallpaper = { onSelectWallpaper(null) },
                        isOfficialWallpaper = isOfficialWallpaper,
                        onSetWallpaperDimmingPercent = onSetWallpaperDimmingPercent,
                        onOpenTopBarButtons = { subDialog = SettingsSubDialog.TOP_BAR_BUTTONS },
                        onOpenVaultFiltersPicker = { subDialog = SettingsSubDialog.VAULT_FILTERS },
                        onImportZipPack = onImportZipPack,
                        onOpenCustomizeApps = {
                            lastChildReturnTarget = SettingsChildReturnTarget.CUSTOMIZE_APPS
                            onOpenCustomizeApps()
                        },
                        onOpenCustomizeInputs = {
                            lastChildReturnTarget = SettingsChildReturnTarget.CUSTOMIZE_INPUTS
                            onOpenCustomizeInputs()
                        },
                        onOpenHelperSettings = {
                            lastChildReturnTarget = SettingsChildReturnTarget.HELPER_SETTINGS
                            onOpenHelperSettings()
                        },
                        onOpenLanguagePicker = { subDialog = SettingsSubDialog.LANGUAGE_PICKER },
                        onOpenWebsite = { subDialog = SettingsSubDialog.WEBSITE_QR },
                        onOpenDefaultHome = onOpenDefaultHome,
                        developerModeEnabled = developerModeEnabled,
                        developerPrivacyMode = developerPrivacyMode,
                        developerLogBytes = developerLogBytes,
                        onToggleDeveloperMode = onToggleDeveloperMode,
                        onToggleDeveloperPrivacyMode = onToggleDeveloperPrivacyMode,
                        onSaveDeveloperLog = onSaveDeveloperLog,
                        onShareDeveloperLog = onShareDeveloperLog,
                        onRequestResetConfirm = { confirmingReset = true },
                        onConfirmReset = {
                            confirmingReset = false
                            onResetSettings()
                        },
                        onCancelReset = { confirmingReset = false },
                        onDismiss = onDismiss
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusBlockedWhen(subDialog != SettingsSubDialog.NONE),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left Expressive Navigation Rail
                    Column(
                        modifier = Modifier
                            .width(330.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .background(BezelColors.SurfaceContainerLow)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsHeroRailCard(
                            settings = settings,
                            wallpaperBitmap = wallpaperBitmap
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .focusRestorer()
                                .focusGroup(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SettingsRailItems(
                                selectedTab = selectedTab,
                                compact = false,
                                systemWarningDot = helperUpdateEvaluation?.level == HelperUpdateLevel.INCOMPATIBLE,
                                initialFocus = initialFocus,
                                selectedRailFocus = selectedRailFocus,
                                onTabFocused = onTabFocused,
                                onEnterPane = onEnterPane
                            )
                        }

                        Text(
                            text = stringResource(R.string.footer_version_label, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = BezelColors.UiTextMuted,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }

                    // Right Expressive Content Pane
                    SettingsRightPane(
                        paneModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        showTitleHeader = true,
                        tabTitle = tabTitle,
                        selectedTab = selectedTab,
                        settings = settings,
                        currentLocaleTag = currentLocaleTag,
                        availableWallpapers = availableWallpapers,
                        homeAppsCount = homeAppsCount,
                        tvInputsCount = effectiveInputsCount,
                        tvInputs = tvInputs,
                        helperVerified = helperVerified,
                        helperServiceRunning = helperServiceRunning,
                        helperVersionName = helperVersionName,
                        helperUpdateEvaluation = helperUpdateEvaluation,
                        canSetDefaultLauncher = canSetDefaultLauncher,
                        confirmingReset = confirmingReset,
                        railFocus = selectedRailFocus,
                        rightPaneContentFocus = rightPaneContentFocus,
                        homeLayoutFocus = homeLayoutFocus,
                        homeMoveFocus = homeMoveFocus,
                        homeInputsButtonFocus = homeInputsButtonFocus,
                        topBarButtonFocus = topBarButtonFocus,
                        wallpaperButtonFocus = wallpaperButtonFocus,
                        screensaverCustomChipFocus = screensaverCustomChipFocus,
                        customizeAppsButtonFocus = customizeAppsButtonFocus,
                        customizeInputsButtonFocus = customizeInputsButtonFocus,
                        vaultFiltersButtonFocus = vaultFiltersButtonFocus,
                        helperButtonFocus = helperButtonFocus,
                        languageButtonFocus = languageButtonFocus,
                        websiteButtonFocus = websiteButtonFocus,
                        resetNoFocus = resetNoFocus,
                        resetTriggerFocus = resetTriggerFocus,
                        onRightPaneFocusChanged = { rightPaneHasFocus = it },
                        onStartReorder = onStartReorder,
                        onSetColumns = onSetColumns,
                        onSetHomeLayoutMode = onSetHomeLayoutMode,
                        onSetHomeSingleRowCount = onSetHomeSingleRowCount,
                        onSetLibraryColumns = onSetLibraryColumns,
                        onSetScreensaverEnabled = onSetScreensaverEnabled,
                        onSetScreensaverTimeoutMinutes = onSetScreensaverTimeoutMinutes,
                        onOpenCustomScreensaverTimeout = { subDialog = SettingsSubDialog.SCREENSAVER_CUSTOM_TIMEOUT },
                        onSetClockFormat = onSetClockFormat,
                        onSetFocusFirstApp = onSetFocusFirstApp,
                        onOpenHomeInputsPicker = { subDialog = SettingsSubDialog.HOME_INPUTS_PICKER },
                        onOpenWallpaperPicker = { subDialog = SettingsSubDialog.WALLPAPER_PICKER },
                        onClearWallpaper = { onSelectWallpaper(null) },
                        isOfficialWallpaper = isOfficialWallpaper,
                        onSetWallpaperDimmingPercent = onSetWallpaperDimmingPercent,
                        onOpenTopBarButtons = { subDialog = SettingsSubDialog.TOP_BAR_BUTTONS },
                        onOpenVaultFiltersPicker = { subDialog = SettingsSubDialog.VAULT_FILTERS },
                        onImportZipPack = onImportZipPack,
                        onOpenCustomizeApps = {
                            lastChildReturnTarget = SettingsChildReturnTarget.CUSTOMIZE_APPS
                            onOpenCustomizeApps()
                        },
                        onOpenCustomizeInputs = {
                            lastChildReturnTarget = SettingsChildReturnTarget.CUSTOMIZE_INPUTS
                            onOpenCustomizeInputs()
                        },
                        onOpenHelperSettings = {
                            lastChildReturnTarget = SettingsChildReturnTarget.HELPER_SETTINGS
                            onOpenHelperSettings()
                        },
                        onOpenLanguagePicker = { subDialog = SettingsSubDialog.LANGUAGE_PICKER },
                        onOpenWebsite = { subDialog = SettingsSubDialog.WEBSITE_QR },
                        onOpenDefaultHome = onOpenDefaultHome,
                        developerModeEnabled = developerModeEnabled,
                        developerPrivacyMode = developerPrivacyMode,
                        developerLogBytes = developerLogBytes,
                        onToggleDeveloperMode = onToggleDeveloperMode,
                        onToggleDeveloperPrivacyMode = onToggleDeveloperPrivacyMode,
                        onSaveDeveloperLog = onSaveDeveloperLog,
                        onShareDeveloperLog = onShareDeveloperLog,
                        onRequestResetConfirm = { confirmingReset = true },
                        onConfirmReset = {
                            confirmingReset = false
                            onResetSettings()
                        },
                        onCancelReset = { confirmingReset = false },
                        onDismiss = onDismiss
                    )
                }
            }
        }

        when (subDialog) {
            SettingsSubDialog.HOME_INPUTS_PICKER -> {
                HomeInputsPickerDialog(
                    allInputs = tvInputs,
                    settings = settings,
                    onToggleInput = onToggleHomeInput,
                    onClearAll = onClearHomeInputs,
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.TOP_BAR_BUTTONS -> {
                TopBarButtonsDialog(
                    showAppsButton = settings.showAppsButton,
                    showInputsButton = settings.showInputsButton,
                    showBluetoothButton = settings.showBluetoothButton,
                    showNetworkButton = settings.showNetworkButton,
                    showSystemStats = settings.showSystemStats,
                    canShowInputsButton = canShowInputsButton,
                    canShowBluetoothButton = canShowBluetoothButton,
                    canShowNetworkButton = canShowNetworkButton,
                    onToggleApps = onSetShowAppsButton,
                    onToggleInputs = onSetShowInputsButton,
                    onToggleBluetooth = onSetShowBluetoothButton,
                    onToggleNetwork = onSetShowNetworkButton,
                    onToggleSystemStats = onSetShowSystemStats,
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.WALLPAPER_PICKER -> {
                WallpaperPickerDialog(
                    selectedWallpaper = settings.wallpaperFile,
                    availableWallpapers = availableWallpapers,
                    currentWallpaperBitmap = wallpaperBitmap,
                    onSelectWallpaper = onSelectWallpaper,
                    onPickFromStorage = onPickWallpaper,
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.VAULT_FILTERS -> {
                VaultFiltersPickerDialog(
                    showVaultFilters = settings.showVaultFilters,
                    visibleVaultFilters = settings.visibleVaultFilters,
                    onToggleShowFilters = onSetShowVaultFilters,
                    onToggleFilterItem = onToggleVaultFilter,
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.SCREENSAVER_CUSTOM_TIMEOUT -> {
                ScreensaverCustomTimeoutDialog(
                    initialMinutes = settings.screensaverTimeoutMinutes,
                    onApplyMinutes = onSetScreensaverTimeoutMinutes,
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.LANGUAGE_PICKER -> {
                LanguagePickerDialog(
                    currentLocaleTag = currentLocaleTag,
                    supportedTags = supportedLocaleTags,
                    onSelectLocale = onSetLocaleTag,
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.WEBSITE_QR -> {
                val websiteUrl = stringResource(R.string.website_url)
                val websiteLabel = stringResource(R.string.settings_website_label)
                val cannotOpenMsg = stringResource(R.string.error_cannot_open, websiteLabel)
                WebsiteQrDialog(
                    url = websiteUrl,
                    onOpenInBrowser = {
                        if (!SystemActions.openWebUrl(context, websiteUrl)) {
                            Toast.makeText(context, cannotOpenMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDismiss = { subDialog = SettingsSubDialog.NONE }
                )
            }
            SettingsSubDialog.NONE -> Unit
        }
    }
}

@Composable
private fun SettingsRailItems(
    selectedTab: SettingsNavTab,
    compact: Boolean,
    systemWarningDot: Boolean = false,
    initialFocus: FocusRequester,
    selectedRailFocus: FocusRequester,
    onTabFocused: (SettingsNavTab) -> Unit,
    onEnterPane: (SettingsNavTab) -> Unit
) {
    fun railModifier(tab: SettingsNavTab, base: Modifier = Modifier): Modifier {
        return if (selectedTab == tab) base.focusRequester(selectedRailFocus) else base
    }
    BezelRailItem(
        icon = BezelIcons.TvInputs,
        label = stringResource(R.string.settings_tab_home),
        selected = selectedTab == SettingsNavTab.HOME,
        compact = compact,
        onFocused = { onTabFocused(SettingsNavTab.HOME) },
        onEnterPane = { onEnterPane(SettingsNavTab.HOME) },
        modifier = railModifier(SettingsNavTab.HOME, Modifier.focusRequester(initialFocus))
    )
    BezelRailItem(
        icon = BezelIcons.Palette,
        label = stringResource(R.string.settings_tab_appearance),
        selected = selectedTab == SettingsNavTab.APPEARANCE,
        compact = compact,
        onFocused = { onTabFocused(SettingsNavTab.APPEARANCE) },
        onEnterPane = { onEnterPane(SettingsNavTab.APPEARANCE) },
        modifier = railModifier(SettingsNavTab.APPEARANCE)
    )
    BezelRailItem(
        icon = BezelIcons.AppsGrid,
        label = stringResource(R.string.settings_tab_apps),
        selected = selectedTab == SettingsNavTab.APPS_INPUTS,
        compact = compact,
        onFocused = { onTabFocused(SettingsNavTab.APPS_INPUTS) },
        onEnterPane = { onEnterPane(SettingsNavTab.APPS_INPUTS) },
        modifier = railModifier(SettingsNavTab.APPS_INPUTS)
    )
    BezelRailItem(
        icon = BezelIcons.SettingsGear,
        label = stringResource(R.string.settings_tab_system),
        selected = selectedTab == SettingsNavTab.SYSTEM,
        compact = compact,
        warningDot = systemWarningDot,
        onFocused = { onTabFocused(SettingsNavTab.SYSTEM) },
        onEnterPane = { onEnterPane(SettingsNavTab.SYSTEM) },
        modifier = railModifier(SettingsNavTab.SYSTEM)
    )
}

@Composable
private fun SettingsRightPane(
    paneModifier: Modifier,
    showTitleHeader: Boolean,
    tabTitle: String,
    selectedTab: SettingsNavTab,
    settings: LauncherSettings,
    currentLocaleTag: String,
    availableWallpapers: List<String>,
    homeAppsCount: Int,
    tvInputsCount: Int,
    tvInputs: List<TvInputItem>,
    helperVerified: Boolean,
    helperServiceRunning: Boolean,
    helperVersionName: String?,
    helperUpdateEvaluation: HelperVersionEvaluation?,
    canSetDefaultLauncher: Boolean,
    confirmingReset: Boolean,
    railFocus: FocusRequester?,
    rightPaneContentFocus: FocusRequester,
    homeLayoutFocus: FocusRequester,
    homeMoveFocus: FocusRequester,
    homeInputsButtonFocus: FocusRequester,
    topBarButtonFocus: FocusRequester,
    wallpaperButtonFocus: FocusRequester,
    screensaverCustomChipFocus: FocusRequester,
    customizeAppsButtonFocus: FocusRequester,
    customizeInputsButtonFocus: FocusRequester,
    vaultFiltersButtonFocus: FocusRequester,
    helperButtonFocus: FocusRequester,
    languageButtonFocus: FocusRequester,
    websiteButtonFocus: FocusRequester,
    resetNoFocus: FocusRequester,
    resetTriggerFocus: FocusRequester,
    onRightPaneFocusChanged: (Boolean) -> Unit,
    onStartReorder: () -> Unit,
    onSetColumns: (Int) -> Unit,
    onSetHomeLayoutMode: (HomeLayoutMode) -> Unit,
    onSetHomeSingleRowCount: (Int) -> Unit,
    onSetLibraryColumns: (Int) -> Unit,
    onSetScreensaverEnabled: (Boolean) -> Unit,
    onSetScreensaverTimeoutMinutes: (Int) -> Unit,
    onOpenCustomScreensaverTimeout: () -> Unit,
    onSetClockFormat: (ClockFormat) -> Unit,
    onSetFocusFirstApp: (Boolean) -> Unit,
    onOpenHomeInputsPicker: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onClearWallpaper: () -> Unit,
    isOfficialWallpaper: Boolean,
    onSetWallpaperDimmingPercent: (Int) -> Unit,
    onOpenTopBarButtons: () -> Unit,
    onOpenVaultFiltersPicker: () -> Unit,
    onImportZipPack: () -> Unit,
    onOpenCustomizeApps: () -> Unit,
    onOpenCustomizeInputs: () -> Unit,
    onOpenHelperSettings: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenWebsite: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    developerModeEnabled: Boolean,
    developerPrivacyMode: Boolean,
    developerLogBytes: Long,
    onToggleDeveloperMode: (Boolean) -> Unit,
    onToggleDeveloperPrivacyMode: (Boolean) -> Unit,
    onSaveDeveloperLog: () -> Unit,
    onShareDeveloperLog: () -> Unit,
    onRequestResetConfirm: () -> Unit,
    onConfirmReset: () -> Unit,
    onCancelReset: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = paneModifier,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showTitleHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tabTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BezelColors.TextPrimary
                )
                BezelPillButton(
                    label = stringResource(R.string.action_close),
                    primary = false,
                    onClick = onDismiss
                )
            }
        }

        key(selectedTab) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .onFocusChanged { onRightPaneFocusChanged(it.hasFocus) }
                    .focusRequester(rightPaneContentFocus)
                    .focusGroup(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when (selectedTab) {
                    SettingsNavTab.HOME -> {
                        HomeSettingsPane(
                            settings = settings,
                            homeAppsCount = homeAppsCount,
                            tvInputs = tvInputs,
                            railFocus = railFocus,
                            layoutFocus = homeLayoutFocus,
                            moveButtonFocus = homeMoveFocus,
                            homeInputsButtonFocus = homeInputsButtonFocus,
                            onStartReorder = onStartReorder,
                            onSetColumns = onSetColumns,
                            onSetHomeLayoutMode = onSetHomeLayoutMode,
                            onSetHomeSingleRowCount = onSetHomeSingleRowCount,
                            onSetFocusFirstApp = onSetFocusFirstApp,
                            onOpenHomeInputsPicker = onOpenHomeInputsPicker
                        )
                    }

                    SettingsNavTab.APPEARANCE -> {
                        AppearanceSettingsPane(
                            settings = settings,
                            isOfficialWallpaper = isOfficialWallpaper,
                            railFocus = railFocus,
                            wallpaperButtonFocus = wallpaperButtonFocus,
                            topBarButtonFocus = topBarButtonFocus,
                            screensaverCustomChipFocus = screensaverCustomChipFocus,
                            onOpenWallpaperPicker = onOpenWallpaperPicker,
                            onClearWallpaper = onClearWallpaper,
                            onSetWallpaperDimmingPercent = onSetWallpaperDimmingPercent,
                            onOpenTopBarButtons = onOpenTopBarButtons,
                            onSetClockFormat = onSetClockFormat,
                            onSetScreensaverEnabled = onSetScreensaverEnabled,
                            onSetScreensaverTimeoutMinutes = onSetScreensaverTimeoutMinutes,
                            onOpenCustomScreensaverTimeout = onOpenCustomScreensaverTimeout
                        )
                    }

                    SettingsNavTab.APPS_INPUTS -> {
                        AppsAndInputsPane(
                            settings = settings,
                            tvInputsCount = tvInputsCount,
                            railFocus = railFocus,
                            customizeAppsButtonFocus = customizeAppsButtonFocus,
                            customizeInputsButtonFocus = customizeInputsButtonFocus,
                            vaultFiltersButtonFocus = vaultFiltersButtonFocus,
                            onSetLibraryColumns = onSetLibraryColumns,
                            onOpenVaultFiltersPicker = onOpenVaultFiltersPicker,
                            onOpenCustomizeApps = onOpenCustomizeApps,
                            onOpenCustomizeInputs = onOpenCustomizeInputs,
                            onImportZipPack = onImportZipPack
                        )
                    }

                    SettingsNavTab.SYSTEM -> {
                        SystemSettingsPane(
                            currentLocaleTag = currentLocaleTag,
                            helperVerified = helperVerified,
                            helperServiceRunning = helperServiceRunning,
                            helperVersionName = helperVersionName,
                            helperUpdateEvaluation = helperUpdateEvaluation,
                            canSetDefaultLauncher = canSetDefaultLauncher,
                            confirmingReset = confirmingReset,
                            developerModeEnabled = developerModeEnabled,
                            developerPrivacyMode = developerPrivacyMode,
                            developerLogBytes = developerLogBytes,
                            railFocus = railFocus,
                            languageButtonFocus = languageButtonFocus,
                            helperButtonFocus = helperButtonFocus,
                            websiteButtonFocus = websiteButtonFocus,
                            resetNoFocus = resetNoFocus,
                            resetTriggerFocus = resetTriggerFocus,
                            onOpenLanguagePicker = onOpenLanguagePicker,
                            onOpenHelperSettings = onOpenHelperSettings,
                            onOpenWebsite = onOpenWebsite,
                            onOpenDefaultHome = onOpenDefaultHome,
                            onToggleDeveloperMode = onToggleDeveloperMode,
                            onToggleDeveloperPrivacyMode = onToggleDeveloperPrivacyMode,
                            onSaveDeveloperLog = onSaveDeveloperLog,
                            onShareDeveloperLog = onShareDeveloperLog,
                            onRequestResetConfirm = onRequestResetConfirm,
                            onConfirmReset = onConfirmReset,
                            onCancelReset = onCancelReset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeroRailCard(
    settings: LauncherSettings,
    wallpaperBitmap: ImageBitmap?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(BezelColors.SurfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BezelColors.UiAccent)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.UiTextPrimary
                )
            }
            Text(
                text = stringResource(R.string.settings_preview_label),
                style = MaterialTheme.typography.labelSmall,
                color = BezelColors.UiTextSecondary
            )
        }

        MiniHomePreviewFrame(
            columns = settings.columns,
            layoutMode = settings.homeLayoutMode,
            singleRowCount = settings.homeSingleRowCount,
            showAppsButton = settings.showAppsButton,
            showInputsButton = settings.showInputsButton,
            showBluetoothButton = settings.showBluetoothButton,
            showNetworkButton = settings.showNetworkButton,
            showSystemStats = settings.showSystemStats,
            wallpaperBitmap = wallpaperBitmap
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeSettingsPane(
    settings: LauncherSettings,
    homeAppsCount: Int,
    tvInputs: List<TvInputItem>,
    railFocus: FocusRequester?,
    layoutFocus: FocusRequester,
    moveButtonFocus: FocusRequester,
    homeInputsButtonFocus: FocusRequester,
    onStartReorder: () -> Unit,
    onSetColumns: (Int) -> Unit,
    onSetHomeLayoutMode: (HomeLayoutMode) -> Unit,
    onSetHomeSingleRowCount: (Int) -> Unit,
    onSetFocusFirstApp: (Boolean) -> Unit,
    onOpenHomeInputsPicker: () -> Unit
) {
    val isSingleRow = settings.homeLayoutMode == HomeLayoutMode.SINGLE_ROW
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = BezelColors.SurfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_home_layout_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BezelChoiceChip(
                        label = stringResource(R.string.settings_home_layout_grid),
                        selected = !isSingleRow,
                        onClick = { onSetHomeLayoutMode(HomeLayoutMode.GRID) },
                        modifier = Modifier
                            .focusRequester(layoutFocus)
                            .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
                    )
                    BezelChoiceChip(
                        label = stringResource(R.string.settings_home_layout_single_row),
                        selected = isSingleRow,
                        onClick = { onSetHomeLayoutMode(HomeLayoutMode.SINGLE_ROW) }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        if (isSingleRow) R.string.settings_single_row_count_label else R.string.settings_columns_label
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.TextPrimary
                )
                Text(
                    text = stringResource(
                        if (isSingleRow) R.string.settings_single_row_count_hint else R.string.settings_columns_hint
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = BezelColors.UiTextSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isSingleRow) {
                    (LauncherSettings.MIN_SINGLE_ROW_COUNT..LauncherSettings.MAX_SINGLE_ROW_COUNT).forEachIndexed { index, count ->
                        BezelChoiceChip(
                            label = count.toString(),
                            selected = settings.homeSingleRowCount == count,
                            onClick = { onSetHomeSingleRowCount(count) },
                            modifier = if (index == 0 && railFocus != null) {
                                Modifier.focusProperties { left = railFocus }
                            } else {
                                Modifier
                            }
                        )
                    }
                } else {
                    BezelChoiceChip(
                        label = stringResource(R.string.settings_library_columns_auto),
                        selected = settings.columns == LauncherSettings.HOME_COLUMNS_AUTO,
                        onClick = { onSetColumns(LauncherSettings.HOME_COLUMNS_AUTO) },
                        modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier
                    )
                    (LauncherSettings.MIN_COLUMNS..LauncherSettings.MAX_COLUMNS).forEach { cols ->
                        BezelChoiceChip(
                            label = cols.toString(),
                            selected = settings.columns == cols,
                            onClick = { onSetColumns(cols) }
                        )
                    }
                }
            }
        }
    }

    val activeHomeInputsCount = remember(
        tvInputs,
        settings.homeInputIds,
        settings.hiddenInputs,
        settings.showInputsOnHome
    ) {
        TvInputPolicy.resolveHomeInputs(
            inputs = tvInputs,
            homeInputIds = settings.homeInputIds,
            hiddenInputs = settings.hiddenInputs,
            legacyShowAllOnHome = settings.showInputsOnHome
        ).size
    }
    val homeInputsSummary = when {
        tvInputs.isEmpty() -> stringResource(R.string.inputs_empty)
        activeHomeInputsCount == 0 -> stringResource(R.string.settings_inputs_on_home_none)
        else -> pluralStringResource(
            R.plurals.settings_inputs_on_home_count,
            activeHomeInputsCount,
            activeHomeInputsCount
        )
    }

    val showReorderRow = (homeAppsCount + activeHomeInputsCount) > 1
    val showInputsRow = tvInputs.isNotEmpty()
    val touchMode = isTouchInputMode()
    BezelSegmentedGroup {
        if (showReorderRow) {
            BezelActionRow(
                icon = BezelIcons.AppsGrid,
                title = stringResource(R.string.settings_reorder_label),
                subtitle = if (touchMode) null else stringResource(R.string.settings_reorder_hint),
                position = SegmentedPosition.TOP,
                railFocus = railFocus,
                onClick = onStartReorder,
                modifier = Modifier.focusRequester(moveButtonFocus)
            )
        }
        val focusRowPosition = when {
            showReorderRow && showInputsRow -> SegmentedPosition.MIDDLE
            showReorderRow -> SegmentedPosition.BOTTOM
            showInputsRow -> SegmentedPosition.TOP
            else -> SegmentedPosition.SINGLE
        }
        BezelToggleRow(
            icon = BezelIcons.Sliders,
            title = stringResource(R.string.settings_initial_focus_label),
            subtitle = stringResource(R.string.settings_initial_focus_hint),
            checked = settings.focusFirstAppOnStart,
            position = focusRowPosition,
            railFocus = railFocus,
            onToggle = { onSetFocusFirstApp(!settings.focusFirstAppOnStart) }
        )
        if (showInputsRow) {
            BezelActionRow(
                icon = BezelIcons.TvInputs,
                title = stringResource(R.string.settings_inputs_on_home_label),
                subtitle = "${stringResource(R.string.settings_inputs_on_home_hint)} ($homeInputsSummary)",
                position = SegmentedPosition.BOTTOM,
                railFocus = railFocus,
                onClick = onOpenHomeInputsPicker,
                modifier = Modifier.focusRequester(homeInputsButtonFocus)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsPane(
    settings: LauncherSettings,
    isOfficialWallpaper: Boolean,
    railFocus: FocusRequester?,
    wallpaperButtonFocus: FocusRequester,
    topBarButtonFocus: FocusRequester,
    screensaverCustomChipFocus: FocusRequester,
    onOpenWallpaperPicker: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimmingPercent: (Int) -> Unit,
    onOpenTopBarButtons: () -> Unit,
    onSetClockFormat: (ClockFormat) -> Unit,
    onSetScreensaverEnabled: (Boolean) -> Unit,
    onSetScreensaverTimeoutMinutes: (Int) -> Unit,
    onOpenCustomScreensaverTimeout: () -> Unit
) {
    val topBarSummary = buildList {
        if (settings.showSystemStats) add("${stringResource(R.string.stats_ram_label)}/${stringResource(R.string.stats_disk_label)}")
        if (settings.showAppsButton) add(stringResource(R.string.action_apps))
        if (settings.showInputsButton) add(stringResource(R.string.action_inputs))
        if (settings.showBluetoothButton) add(stringResource(R.string.action_bluetooth))
        if (settings.showNetworkButton) add(stringResource(R.string.action_network))
        add(stringResource(R.string.action_settings))
    }.joinToString(" • ")

    BezelSegmentedGroup {
        BezelActionRow(
            icon = BezelIcons.Palette,
            title = stringResource(R.string.settings_wallpaper_label),
            subtitle = settings.wallpaperFile ?: stringResource(R.string.settings_wallpaper_none),
            position = SegmentedPosition.TOP,
            railFocus = railFocus,
            onClick = onOpenWallpaperPicker,
            modifier = Modifier.focusRequester(wallpaperButtonFocus)
        )
        if (settings.wallpaperFile != null) {
            BezelActionRow(
                icon = BezelIcons.ResetIcon,
                title = stringResource(R.string.settings_wallpaper_clear),
                subtitle = stringResource(R.string.settings_wallpaper_none),
                position = SegmentedPosition.MIDDLE,
                railFocus = railFocus,
                onClick = onClearWallpaper
            )
        }
        BezelActionRow(
            icon = BezelIcons.Sliders,
            title = stringResource(R.string.settings_top_bar_buttons_label),
            subtitle = topBarSummary,
            position = SegmentedPosition.BOTTOM,
            railFocus = railFocus,
            onClick = onOpenTopBarButtons,
            modifier = Modifier.focusRequester(topBarButtonFocus)
        )
    }

    if (settings.wallpaperFile != null && !isOfficialWallpaper) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = BezelColors.SurfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = BezelIcons.Palette,
                        contentDescription = null,
                        tint = BezelColors.UiTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_wallpaper_dimming_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = BezelColors.TextPrimary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LauncherSettings.WALLPAPER_DIMMING_OPTIONS.forEachIndexed { idx, percent ->
                        BezelChoiceChip(
                            label = stringResource(R.string.settings_wallpaper_dimming_percent, percent),
                            selected = settings.wallpaperDimmingPercent == percent,
                            onClick = { onSetWallpaperDimmingPercent(percent) },
                            modifier = if (idx == 0 && railFocus != null) {
                                Modifier.focusProperties { left = railFocus }
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = BezelColors.SurfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = BezelIcons.ClockIcon,
                    contentDescription = null,
                    tint = BezelColors.UiTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.settings_clock_format_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.TextPrimary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BezelChoiceChip(
                    label = stringResource(R.string.settings_clock_system),
                    selected = settings.clockFormat == ClockFormat.SYSTEM,
                    onClick = { onSetClockFormat(ClockFormat.SYSTEM) },
                    modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier
                )
                BezelChoiceChip(
                    label = stringResource(R.string.settings_clock_12),
                    selected = settings.clockFormat == ClockFormat.H12,
                    onClick = { onSetClockFormat(ClockFormat.H12) }
                )
                BezelChoiceChip(
                    label = stringResource(R.string.settings_clock_24),
                    selected = settings.clockFormat == ClockFormat.H24,
                    onClick = { onSetClockFormat(ClockFormat.H24) }
                )
            }
        }
    }

    val isCustomTimeout = settings.screensaverTimeoutMinutes !in LauncherSettings.SCREENSAVER_TIMEOUT_OPTIONS_MINUTES

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = BezelColors.SurfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BezelToggleRow(
                icon = BezelIcons.ClockIcon,
                title = stringResource(R.string.settings_screensaver_label),
                subtitle = stringResource(R.string.settings_screensaver_hint),
                checked = settings.screensaverEnabled,
                position = SegmentedPosition.SINGLE,
                railFocus = railFocus,
                onToggle = { onSetScreensaverEnabled(!settings.screensaverEnabled) }
            )
            if (settings.screensaverEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_screensaver_timeout_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = BezelColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LauncherSettings.SCREENSAVER_TIMEOUT_OPTIONS_MINUTES.forEachIndexed { idx, minutes ->
                            BezelChoiceChip(
                                label = stringResource(R.string.settings_screensaver_minutes, minutes),
                                selected = settings.screensaverTimeoutMinutes == minutes,
                                onClick = { onSetScreensaverTimeoutMinutes(minutes) },
                                modifier = if (idx == 0 && railFocus != null) {
                                    Modifier.focusProperties { left = railFocus }
                                } else {
                                    Modifier
                                }
                            )
                        }
                        BezelChoiceChip(
                            label = if (isCustomTimeout) {
                                stringResource(
                                    R.string.settings_screensaver_custom_value,
                                    settings.screensaverTimeoutMinutes
                                )
                            } else {
                                stringResource(R.string.settings_screensaver_custom)
                            },
                            selected = isCustomTimeout,
                            onClick = onOpenCustomScreensaverTimeout,
                            modifier = Modifier.focusRequester(screensaverCustomChipFocus)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnsSelectorCard(
    title: String,
    subtitle: String,
    range: IntRange,
    selectedColumns: Int,
    onSelectColumns: (Int) -> Unit,
    railFocus: FocusRequester? = null,
    autoValue: Int? = null,
    autoLabel: String? = null
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = BezelColors.SurfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BezelColors.UiTextSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (autoValue != null && autoLabel != null) {
                    BezelChoiceChip(
                        label = autoLabel,
                        selected = selectedColumns == autoValue,
                        onClick = { onSelectColumns(autoValue) },
                        modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier
                    )
                }
                range.forEachIndexed { index, cols ->
                    BezelChoiceChip(
                        label = cols.toString(),
                        selected = selectedColumns == cols,
                        onClick = { onSelectColumns(cols) },
                        modifier = if (autoValue == null && index == 0 && railFocus != null) {
                            Modifier.focusProperties { left = railFocus }
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppsAndInputsPane(
    settings: LauncherSettings,
    tvInputsCount: Int,
    railFocus: FocusRequester?,
    customizeAppsButtonFocus: FocusRequester,
    customizeInputsButtonFocus: FocusRequester,
    vaultFiltersButtonFocus: FocusRequester,
    onSetLibraryColumns: (Int) -> Unit,
    onOpenVaultFiltersPicker: () -> Unit,
    onOpenCustomizeApps: () -> Unit,
    onOpenCustomizeInputs: () -> Unit,
    onImportZipPack: () -> Unit
) {
    val customizedCount = (
        settings.customAppLabels.keys +
            settings.customAppBanners.keys +
            settings.customAppBannerPackages.keys
        ).distinct().size
    val appsSummary = stringResource(
        R.string.settings_apps_summary,
        customizedCount,
        settings.hiddenPackages.size
    )
    val filtersSummary = if (!settings.showVaultFilters) {
        stringResource(R.string.settings_vault_filters_off)
    } else {
        val activeCount = settings.visibleVaultFilters.size
        pluralStringResource(R.plurals.settings_vault_filters_active_count, activeCount, activeCount)
    }

    BezelSegmentedGroup {
        val hasInputs = tvInputsCount > 0
        BezelActionRow(
            icon = BezelIcons.AppsGrid,
            title = stringResource(R.string.settings_apps_customize_label),
            subtitle = "${stringResource(R.string.settings_apps_customize_hint)} ($appsSummary)",
            position = SegmentedPosition.TOP,
            railFocus = railFocus,
            onClick = onOpenCustomizeApps,
            modifier = Modifier.focusRequester(customizeAppsButtonFocus)
        )
        if (hasInputs) {
            BezelActionRow(
                icon = BezelIcons.TvInputs,
                title = stringResource(R.string.settings_inputs_customize_label),
                subtitle = stringResource(R.string.settings_inputs_customize_hint),
                position = SegmentedPosition.MIDDLE,
                railFocus = railFocus,
                onClick = onOpenCustomizeInputs,
                modifier = Modifier.focusRequester(customizeInputsButtonFocus)
            )
        }
        BezelActionRow(
            icon = BezelIcons.Sliders,
            title = stringResource(R.string.settings_vault_filters_label),
            subtitle = filtersSummary,
            position = SegmentedPosition.MIDDLE,
            railFocus = railFocus,
            onClick = onOpenVaultFiltersPicker,
            modifier = Modifier.focusRequester(vaultFiltersButtonFocus)
        )
        BezelActionRow(
            icon = BezelIcons.PackZip,
            title = stringResource(R.string.settings_import_zip_label),
            subtitle = stringResource(R.string.settings_import_zip_hint),
            position = SegmentedPosition.BOTTOM,
            railFocus = railFocus,
            onClick = onImportZipPack
        )
    }

    ColumnsSelectorCard(
        title = stringResource(R.string.settings_library_columns_label),
        subtitle = stringResource(R.string.settings_library_columns_hint),
        range = LauncherSettings.MIN_LIBRARY_COLUMNS..LauncherSettings.MAX_LIBRARY_COLUMNS,
        selectedColumns = settings.libraryColumns,
        onSelectColumns = onSetLibraryColumns,
        railFocus = railFocus,
        autoValue = LauncherSettings.LIBRARY_COLUMNS_AUTO,
        autoLabel = stringResource(R.string.settings_library_columns_auto)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SystemSettingsPane(
    currentLocaleTag: String,
    helperVerified: Boolean,
    helperServiceRunning: Boolean,
    helperVersionName: String?,
    helperUpdateEvaluation: HelperVersionEvaluation?,
    canSetDefaultLauncher: Boolean,
    confirmingReset: Boolean,
    developerModeEnabled: Boolean,
    developerPrivacyMode: Boolean,
    developerLogBytes: Long,
    railFocus: FocusRequester?,
    languageButtonFocus: FocusRequester,
    helperButtonFocus: FocusRequester,
    websiteButtonFocus: FocusRequester,
    resetNoFocus: FocusRequester,
    resetTriggerFocus: FocusRequester,
    onOpenLanguagePicker: () -> Unit,
    onOpenHelperSettings: () -> Unit,
    onOpenWebsite: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    onToggleDeveloperMode: (Boolean) -> Unit,
    onToggleDeveloperPrivacyMode: (Boolean) -> Unit,
    onSaveDeveloperLog: () -> Unit,
    onShareDeveloperLog: () -> Unit,
    onRequestResetConfirm: () -> Unit,
    onConfirmReset: () -> Unit,
    onCancelReset: () -> Unit
) {
    val currentLanguageLabel = if (currentLocaleTag.isBlank()) {
        stringResource(R.string.settings_language_system)
    } else {
        LauncherLocaleManager.formatLocaleDisplayName(currentLocaleTag)
            .ifEmpty { stringResource(R.string.settings_language_system) }
    }

    BezelSegmentedGroup {
        BezelActionRow(
            icon = BezelIcons.Globe,
            title = stringResource(R.string.settings_language_label),
            subtitle = currentLanguageLabel,
            position = SegmentedPosition.SINGLE,
            railFocus = railFocus,
            onClick = onOpenLanguagePicker,
            modifier = Modifier.focusRequester(languageButtonFocus)
        )
    }

    val helperUpdateLevel = helperUpdateEvaluation?.level ?: HelperUpdateLevel.UP_TO_DATE
    val helperNeedsAttention = helperVerified && helperUpdateLevel != HelperUpdateLevel.UP_TO_DATE
    val helperIsIncompatible = helperVerified && helperUpdateLevel == HelperUpdateLevel.INCOMPATIBLE
    val displayInstalledVersion = helperUpdateEvaluation?.installedVersionName
        ?: helperVersionName.orEmpty()
    val displayKnownVersion = helperUpdateEvaluation?.knownVersionName.orEmpty()

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = if (helperVerified) BezelColors.SurfaceContainer else BezelColors.SurfaceContainerLow,
        border = if (helperIsIncompatible) {
            BorderStroke(1.5.dp, BezelColors.UiStatusWarn.copy(alpha = 0.72f))
        } else {
            null
        },
        modifier = if (helperVerified) Modifier else Modifier.alpha(0.48f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A2430)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = BezelIcons.RemoteControl,
                    contentDescription = null,
                    tint = when {
                        helperIsIncompatible -> BezelColors.UiStatusWarn
                        helperVerified -> Color(0xFF82A6CC)
                        else -> Color(0xFF546E8A)
                    },
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_helper_label),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (helperVerified) BezelColors.TextPrimary else BezelColors.UiTextSecondary
                    )
                    if (helperNeedsAttention) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (helperIsIncompatible) {
                                        BezelColors.UiStatusWarn.copy(alpha = 0.18f)
                                    } else {
                                        Color(0xFF1A2430)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (helperIsIncompatible) {
                                        R.string.settings_helper_badge_incompatible
                                    } else {
                                        R.string.settings_helper_badge_update
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (helperIsIncompatible) {
                                    BezelColors.UiStatusWarn
                                } else {
                                    Color(0xFF9AB9DB)
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = when {
                        !helperVerified -> stringResource(R.string.settings_helper_hint_not_installed)
                        helperIsIncompatible -> stringResource(
                            R.string.settings_helper_hint_incompatible,
                            displayInstalledVersion,
                            displayKnownVersion
                        )
                        helperUpdateLevel == HelperUpdateLevel.UPDATE_AVAILABLE && helperServiceRunning ->
                            stringResource(
                                R.string.settings_helper_hint_active_update,
                                displayInstalledVersion,
                                displayKnownVersion
                            )
                        helperUpdateLevel == HelperUpdateLevel.UPDATE_AVAILABLE ->
                            stringResource(
                                R.string.settings_helper_hint_inactive_update,
                                displayInstalledVersion,
                                displayKnownVersion
                            )
                        helperServiceRunning -> stringResource(
                            R.string.settings_helper_hint_active,
                            displayInstalledVersion
                        )
                        else -> stringResource(R.string.settings_helper_hint_inactive)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (helperIsIncompatible) {
                        BezelColors.UiStatusWarn
                    } else {
                        BezelColors.UiTextSecondary
                    }
                )
            }
            BezelPillButton(
                label = stringResource(
                    if (helperVerified) R.string.settings_section_helper else R.string.settings_helper_badge_inactive
                ),
                primary = false,
                enabled = helperVerified,
                onClick = onOpenHelperSettings,
                modifier = if (helperVerified) {
                    Modifier
                        .focusRequester(helperButtonFocus)
                        .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
                } else {
                    Modifier
                }
            )
        }
    }

    BezelSegmentedGroup {
        if (canSetDefaultLauncher) {
            BezelActionRow(
                icon = BezelIcons.TvInputs,
                title = stringResource(R.string.settings_default_launcher_label),
                subtitle = stringResource(R.string.settings_default_launcher_hint),
                position = SegmentedPosition.TOP,
                railFocus = railFocus,
                onClick = onOpenDefaultHome
            )
        }
        BezelActionRow(
            icon = BezelIcons.Globe,
            title = stringResource(R.string.settings_website_label),
            subtitle = stringResource(R.string.settings_website_hint),
            position = if (canSetDefaultLauncher) SegmentedPosition.MIDDLE else SegmentedPosition.TOP,
            railFocus = railFocus,
            onClick = onOpenWebsite,
            modifier = Modifier.focusRequester(websiteButtonFocus)
        )
        if (confirmingReset) {
            Surface(
                shape = animatedSegmentedShape(SegmentedPosition.BOTTOM, focused = false),
                color = BezelColors.HeroActiveContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_confirm),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BezelColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BezelPillButton(
                            label = stringResource(R.string.action_confirm_yes),
                            primary = true,
                            destructive = true,
                            onClick = onConfirmReset
                        )
                        BezelPillButton(
                            label = stringResource(R.string.action_confirm_no),
                            primary = false,
                            onClick = onCancelReset,
                            modifier = Modifier.focusRequester(resetNoFocus)
                        )
                    }
                }
            }
        } else {
            BezelActionRow(
                icon = BezelIcons.ResetIcon,
                title = stringResource(R.string.settings_reset_label),
                subtitle = stringResource(R.string.settings_reset_hint),
                position = SegmentedPosition.BOTTOM,
                railFocus = railFocus,
                onClick = onRequestResetConfirm,
                modifier = Modifier.focusRequester(resetTriggerFocus)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = BezelColors.SurfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BezelToggleRow(
                icon = BezelIcons.Sliders,
                title = stringResource(R.string.settings_developer_title),
                subtitle = stringResource(R.string.settings_developer_desc),
                checked = developerModeEnabled,
                position = SegmentedPosition.SINGLE,
                railFocus = railFocus,
                onToggle = { onToggleDeveloperMode(!developerModeEnabled) }
            )
            if (developerModeEnabled) {
                BezelToggleRow(
                    icon = BezelIcons.Sliders,
                    title = stringResource(R.string.settings_developer_privacy_title),
                    subtitle = stringResource(R.string.settings_developer_privacy_desc),
                    checked = developerPrivacyMode,
                    position = SegmentedPosition.SINGLE,
                    railFocus = railFocus,
                    onToggle = { onToggleDeveloperPrivacyMode(!developerPrivacyMode) }
                )
                Text(
                    text = stringResource(
                        R.string.settings_developer_size,
                        BezelDebugLogger.formatSize(developerLogBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = BezelColors.UiTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BezelPillButton(
                        label = stringResource(R.string.settings_developer_save_btn),
                        primary = true,
                        enabled = developerLogBytes > 0L,
                        onClick = onSaveDeveloperLog,
                        modifier = if (railFocus != null) {
                            Modifier.focusProperties { left = railFocus }
                        } else {
                            Modifier
                        }
                    )
                    BezelPillButton(
                        label = stringResource(R.string.settings_developer_share_btn),
                        primary = false,
                        enabled = developerLogBytes > 0L,
                        onClick = onShareDeveloperLog
                    )
                }
            }
        }
    }
}

@Composable
private fun BezelRailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onFocused: () -> Unit,
    onEnterPane: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    warningDot: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelRailScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            focused -> BezelColors.UiSurfaceElevated
            selected -> BezelColors.UiAccentContainer
            else -> if (compact) BezelColors.SurfaceContainerLow else Color.Transparent
        },
        label = "bezelRailBg"
    )
    Surface(
        onClick = onEnterPane,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (focused) BorderStroke(2.dp, BezelColors.UiAccentFocusRing) else null,
        modifier = modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .scale(scale)
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .onPreviewKeyEvent { keyEvent ->
                if (!compact &&
                    keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                ) {
                    onEnterPane()
                    true
                } else {
                    false
                }
            }
    ) {
        Row(
            modifier = Modifier
                .then(if (compact) Modifier else Modifier.fillMaxWidth())
                .padding(
                    horizontal = if (compact) 14.dp else 16.dp,
                    vertical = if (compact) 10.dp else 13.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    focused -> BezelColors.UiAccentFocusRing
                    selected -> BezelColors.UiAccent
                    else -> BezelColors.UiTextSecondary
                },
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    focused -> BezelColors.UiTextPrimary
                    selected -> BezelColors.UiOnAccentContainer
                    else -> BezelColors.UiTextSecondary
                },
                modifier = if (compact) Modifier else Modifier.weight(1f)
            )
            if (warningDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BezelColors.UiStatusWarn)
                )
            }
        }
    }
}

@Composable
private fun BezelSegmentedGroup(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
private fun BezelToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    position: SegmentedPosition,
    onToggle: () -> Unit,
    railFocus: FocusRequester? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = animatedSegmentedShape(position, focused)
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.012f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelToggleScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (focused) BezelColors.SurfaceContainerHighest else BezelColors.UiSurfaceElevated,
        label = "bezelToggleBg"
    )

    Surface(
        onClick = onToggle,
        shape = shape,
        color = bgColor,
        border = if (focused) BorderStroke(2.dp, BezelColors.UiAccentFocusRing) else null,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked || focused) BezelColors.UiAccent else BezelColors.UiTextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.UiTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BezelColors.UiTextSecondary
                )
            }
            BezelExpressiveSwitch(checked = checked)
        }
    }
}

@Composable
private fun BezelActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    position: SegmentedPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: String? = null,
    railFocus: FocusRequester? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = animatedSegmentedShape(position, focused && enabled)
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) 1.012f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelActionScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> BezelColors.SurfaceContainerLow
            focused -> BezelColors.SurfaceContainerHighest
            else -> BezelColors.UiSurfaceElevated
        },
        label = "bezelActionBg"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = bgColor,
        border = if (focused && enabled) BorderStroke(2.dp, BezelColors.UiAccentFocusRing) else null,
        modifier = modifier
            .fillMaxWidth()
            .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> BezelColors.UiTextMuted
                    focused -> BezelColors.UiAccent
                    else -> BezelColors.UiTextSecondary
                },
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) BezelColors.UiTextPrimary else BezelColors.UiTextSecondary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled) BezelColors.UiTextSecondary else BezelColors.UiTextMuted
                    )
                }
            }
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BezelColors.SurfaceContainerHigh,
                    contentColor = BezelColors.UiTextSecondary
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BezelPillButton(
    label: String,
    primary: Boolean,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelPillScale"
    )
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(50),
            border = if (focused && enabled) BorderStroke(2.dp, BezelColors.UiOnAccentContainer) else null,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (destructive) BezelColors.UiStatusError else BezelColors.UiAccent,
                contentColor = BezelColors.UiOnAccent
            ),
            modifier = modifier
                .scale(scale)
                .onFocusChanged { focused = it.isFocused }
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(50),
            border = BorderStroke(
                width = if (focused && enabled) 2.dp else 1.dp,
                color = if (focused && enabled) BezelColors.UiAccentFocusRing else BezelColors.UiBorderSubtle
            ),
            modifier = modifier
                .scale(scale)
                .onFocusChanged { focused = it.isFocused }
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    !enabled -> BezelColors.UiTextMuted
                    focused -> BezelColors.UiAccent
                    else -> BezelColors.UiTextPrimary
                }
            )
        }
    }
}

@Composable
private fun BezelChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelChipMorph"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = when {
            focused -> BezelColors.SurfaceContainerHighest
            selected -> BezelColors.UiAccentContainer
            else -> BezelColors.UiSurfaceElevated
        },
        border = BorderStroke(
            width = when {
                focused -> 2.dp
                selected -> 1.5.dp
                else -> 1.dp
            },
            color = when {
                focused -> BezelColors.UiAccentFocusRing
                selected -> BezelColors.UiAccentMuted
                else -> BezelColors.UiBorderSubtle
            }
        ),
        modifier = modifier.onFocusChanged { focused = it.isFocused }
    ) {
        Text(
            text = label,
            style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            color = when {
                focused -> BezelColors.UiTextPrimary
                selected -> BezelColors.UiOnAccentContainer
                else -> BezelColors.UiTextPrimary
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun animatedSegmentedShape(
    position: SegmentedPosition,
    focused: Boolean
): RoundedCornerShape {
    val topTarget = when {
        focused -> 22.dp
        position == SegmentedPosition.SINGLE || position == SegmentedPosition.TOP -> 24.dp
        else -> 6.dp
    }
    val bottomTarget = when {
        focused -> 22.dp
        position == SegmentedPosition.SINGLE || position == SegmentedPosition.BOTTOM -> 24.dp
        else -> 6.dp
    }
    val top by animateDpAsState(
        targetValue = topTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSegTop"
    )
    val bottom by animateDpAsState(
        targetValue = bottomTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSegBottom"
    )
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
