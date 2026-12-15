package dev.velkipo.bezeltv.ui.customize

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.art.LibraryArtEntry
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.components.ArtLibraryPickerList
import dev.velkipo.bezeltv.ui.components.ArtSlotSection
import dev.velkipo.bezeltv.ui.components.BezelExpressiveSwitch
import dev.velkipo.bezeltv.ui.components.BezelRightDrawer
import dev.velkipo.bezeltv.ui.components.InstalledAppArtPickerList
import dev.velkipo.bezeltv.ui.components.RenameSection
import dev.velkipo.bezeltv.ui.components.SlotActionButton
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

private enum class AppArtPickerMode {
    APP_BANNER,
    LIBRARY_BANNER
}

/**
 * Right-side drawer dialog to customize a single application's display name,
 * 16:9 banner (gallery, another installed app, or local import), and visibility.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppCustomizeDialog(
    app: InstalledApp,
    installedApps: List<InstalledApp> = emptyList(),
    libraryBanners: List<LibraryArtEntry> = emptyList(),
    artLoader: AppArtLoader? = null,
    settings: LauncherSettings? = null,
    customArtManager: CustomArtManager? = null,
    customLabel: String?,
    hasCustomBanner: Boolean,
    customBannerSourceLabel: String? = null,
    isHidden: Boolean,
    onSaveLabel: (String?) -> Unit,
    onPickBanner: () -> Unit,
    onPickBannerFromApp: (String) -> Unit = {},
    onPickBannerFromLibrary: (String) -> Unit = {},
    onClearBanner: () -> Unit,
    onToggleHidden: () -> Unit,
    onResetApp: () -> Unit,
    onDismiss: () -> Unit
) {
    var editingName by remember(app.packageName) { mutableStateOf(false) }
    var pickerMode by remember(app.packageName) { mutableStateOf<AppArtPickerMode?>(null) }

    val initialFocus = remember { FocusRequester() }
    val pickerFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }

    LaunchedEffect(pickerMode) {
        withFrameNanos { }
        val mode = pickerMode
        if (mode != null) {
            val hasItems = when (mode) {
                AppArtPickerMode.APP_BANNER -> installedApps.isNotEmpty()
                AppArtPickerMode.LIBRARY_BANNER -> true
            }
            if (hasItems) {
                runCatching { pickerFocus.requestFocus() }
            } else {
                runCatching { cancelFocus.requestFocus() }
            }
        } else {
            runCatching { initialFocus.requestFocus() }
        }
    }

    val activeMode = pickerMode
    val drawerTitle = when (activeMode) {
        AppArtPickerMode.APP_BANNER -> stringResource(R.string.app_pick_banner_from_app_title)
        AppArtPickerMode.LIBRARY_BANNER -> stringResource(R.string.app_pick_banner_from_library_title)
        null -> stringResource(R.string.app_customize_title, app.label)
    }

    BezelRightDrawer(
        title = drawerTitle,
        subtitle = if (activeMode != null) app.label else null,
        dismissActionLabel = stringResource(
            if (activeMode != null) R.string.action_cancel else R.string.action_close
        ),
        closeFocusRequester = cancelFocus,
        onDismiss = {
            when {
                activeMode != null -> pickerMode = null
                editingName -> editingName = false
                else -> onDismiss()
            }
        }
    ) {
        BackHandler(enabled = activeMode != null || editingName) {
            if (activeMode != null) {
                pickerMode = null
            } else {
                editingName = false
            }
        }

        if (activeMode == AppArtPickerMode.LIBRARY_BANNER) {
            ArtLibraryPickerList(
                entries = libraryBanners,
                isBanner = true,
                artLoader = artLoader,
                initialFocusRequester = pickerFocus,
                onImportImage = {
                    pickerMode = null
                    onPickBanner()
                },
                onSelectEntry = { entry ->
                    onPickBannerFromLibrary(entry.fileName)
                    pickerMode = null
                }
            )
        } else if (activeMode == AppArtPickerMode.APP_BANNER) {
            InstalledAppArtPickerList(
                installedApps = installedApps,
                artLoader = artLoader,
                initialFocusRequester = pickerFocus,
                settings = settings,
                customArtManager = customArtManager,
                onSelectApp = { candidate ->
                    onPickBannerFromApp(candidate.packageName)
                    pickerMode = null
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RenameSection(
                    defaultLabel = app.label,
                    customLabel = customLabel,
                    editingName = editingName,
                    onEditingChange = { editingName = it },
                    onSaveLabel = onSaveLabel,
                    triggerModifier = Modifier.focusRequester(initialFocus)
                )

                // 16:9 Banner section (single artwork slot; takes precedence over system fallback icon)
                ArtSlotSection(
                    title = stringResource(R.string.app_custom_banner_label),
                    statusText = when {
                        customBannerSourceLabel != null ->
                            stringResource(R.string.app_custom_art_from_app, customBannerSourceLabel)
                        hasCustomBanner -> stringResource(R.string.app_custom_art_set)
                        else -> stringResource(R.string.app_custom_art_default)
                    },
                    isCustomSet = hasCustomBanner || customBannerSourceLabel != null,
                    canPickFromApp = installedApps.isNotEmpty(),
                    onPickFromLibrary = { pickerMode = AppArtPickerMode.LIBRARY_BANNER },
                    onPickFromApp = { pickerMode = AppArtPickerMode.APP_BANNER },
                    onClear = onClearBanner
                )

                // Hide switch + Reset
                Surface(
                    onClick = onToggleHidden,
                    shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(18.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = BezelColors.SurfaceContainerHigh,
                        contentColor = BezelColors.TextPrimary,
                        focusedContainerColor = BezelColors.SurfaceContainerHighest,
                        focusedContentColor = BezelColors.TextPrimary
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(BorderStroke(2.dp, BezelColors.UiAccentFocusRing))
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvTouchClick(onClick = onToggleHidden)
                        .semantics {
                            role = Role.Switch
                            toggleableState = ToggleableState(isHidden)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.app_hide_short),
                            style = MaterialTheme.typography.titleMedium,
                            color = BezelColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        BezelExpressiveSwitch(checked = isHidden)
                    }
                }

                SlotActionButton(
                    label = stringResource(R.string.app_reset_one),
                    onClick = {
                        editingName = false
                        onResetApp()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
