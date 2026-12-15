package dev.velkipo.bezeltv.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.inputs.TvInputConnectionState
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputPolicy
import dev.velkipo.bezeltv.data.locale.LauncherLocaleManager
import dev.velkipo.bezeltv.data.qr.QrMatrixGenerator
import dev.velkipo.bezeltv.data.settings.HomeLayoutMode
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.components.BezelExpressiveSwitch
import dev.velkipo.bezeltv.ui.components.BezelRightDrawer
import dev.velkipo.bezeltv.ui.icons.BezelIcons
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.BezelTechMonoStyle
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Non-focusable left sidebar helper displaying a live miniature preview of Home
 * alongside the BezelTV brand card and version badge.
 */
@Composable
fun SettingsSidebar(
    settings: LauncherSettings,
    currentLocaleTag: String,
    wallpaperBitmap: ImageBitmap?,
    versionName: String,
    modifier: Modifier = Modifier
) {
    val languageLabel = if (currentLocaleTag.isBlank()) {
        stringResource(R.string.settings_language_system)
    } else {
        LauncherLocaleManager.formatLocaleDisplayName(currentLocaleTag)
            .ifEmpty { stringResource(R.string.settings_language_system) }
    }

    Column(
        modifier = modifier.width(276.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BezelColors.SurfaceContainer, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_preview_label),
                style = MaterialTheme.typography.labelLarge,
                color = BezelColors.TextSecondary
            )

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

            Text(
                text = settings.wallpaperFile ?: stringResource(R.string.settings_wallpaper_none),
                style = MaterialTheme.typography.titleSmall,
                color = BezelColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = languageLabel,
                style = MaterialTheme.typography.bodySmall,
                color = BezelColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BezelColors.SurfaceContainer, RoundedCornerShape(24.dp))
                .padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.tv_banner_foreground),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(156.dp)
                    .aspectRatio(16f / 9f)
            )
            Text(
                text = "BEZELTV",
                style = MaterialTheme.typography.titleMedium.copy(
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = BezelColors.TextPrimary
            )
            Box(
                modifier = Modifier
                    .background(BezelColors.SurfaceContainerHigh, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.footer_version_label, versionName),
                    style = MaterialTheme.typography.labelMedium,
                    color = BezelColors.TextSecondary
                )
            }
        }
    }
}

@Composable
internal fun MiniHomePreviewFrame(
    columns: Int,
    layoutMode: HomeLayoutMode = HomeLayoutMode.GRID,
    singleRowCount: Int = LauncherSettings.DEFAULT_SINGLE_ROW_COUNT,
    showAppsButton: Boolean = true,
    showInputsButton: Boolean,
    showBluetoothButton: Boolean = true,
    showNetworkButton: Boolean,
    showSystemStats: Boolean = false,
    wallpaperBitmap: ImageBitmap?,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val previewCols = if (layoutMode == HomeLayoutMode.SINGLE_ROW) {
        LauncherSettings.clampSingleRowCount(singleRowCount)
    } else if (columns == LauncherSettings.HOME_COLUMNS_AUTO) {
        4
    } else {
        columns.coerceIn(LauncherSettings.MIN_COLUMNS, LauncherSettings.MAX_COLUMNS)
    }
    val previewShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(previewShape)
            .background(BezelColors.SurfaceTheme)
            .border(1.dp, Color.White.copy(alpha = 0.10f), previewShape)
    ) {
        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(8.dp)
                            .background(Color.White.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(7.dp)
                            .background(Color.White.copy(alpha = 0.30f))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .background(Color.White.copy(alpha = 0.50f), RoundedCornerShape(1.dp))
                        )
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(2.dp)
                                .background(Color.White.copy(alpha = 0.50f), RoundedCornerShape(1.dp))
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (showSystemStats) {
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(7.dp)
                                .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                        )
                    }
                    val count = 1 +
                        (if (showAppsButton) 1 else 0) +
                        (if (showInputsButton) 1 else 0) +
                        (if (showBluetoothButton) 1 else 0) +
                        (if (showNetworkButton) 1 else 0)
                    repeat(count) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color.White.copy(alpha = 0.35f), CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val rowsToRender = if (layoutMode == HomeLayoutMode.SINGLE_ROW) 1 else 2
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(bottom = if (rowsToRender == 1) 18.dp else 8.dp)
            ) {
                repeat(rowsToRender) { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        repeat(previewCols) { colIdx ->
                            val highlighted = rowIdx == 0 && colIdx == 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(16f / 9f)
                                    .background(
                                        if (highlighted) Color.White.copy(alpha = 0.28f)
                                        else BezelColors.ChassisGraphite.copy(alpha = 0.85f),
                                        RoundedCornerShape(3.dp)
                                    )
                                    .border(
                                        width = if (highlighted) 1.dp else 0.5.dp,
                                        color = if (highlighted) BezelColors.TextPrimary else Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(3.dp)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Right-side drawer configuring which top-bar action icons appear beside Apps and Settings.
 */
@Composable
fun TopBarButtonsDialog(
    showAppsButton: Boolean,
    showInputsButton: Boolean,
    showBluetoothButton: Boolean,
    showNetworkButton: Boolean,
    showSystemStats: Boolean,
    canShowInputsButton: Boolean = true,
    canShowBluetoothButton: Boolean = true,
    canShowNetworkButton: Boolean = true,
    onToggleApps: (Boolean) -> Unit,
    onToggleInputs: (Boolean) -> Unit,
    onToggleBluetooth: (Boolean) -> Unit,
    onToggleNetwork: (Boolean) -> Unit,
    onToggleSystemStats: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { firstFocus.requestFocus() }
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_top_bar_buttons_label),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DrawerSwitchRow(
                label = stringResource(R.string.settings_top_bar_apps_label),
                subtitle = null,
                checked = showAppsButton,
                onClick = { onToggleApps(!showAppsButton) },
                modifier = Modifier.focusRequester(firstFocus)
            )

            if (canShowInputsButton) {
                DrawerSwitchRow(
                    label = stringResource(R.string.settings_top_bar_inputs_label),
                    subtitle = null,
                    checked = showInputsButton,
                    onClick = { onToggleInputs(!showInputsButton) }
                )
            }

            if (canShowBluetoothButton) {
                DrawerSwitchRow(
                    label = stringResource(R.string.settings_top_bar_bluetooth_label),
                    subtitle = null,
                    checked = showBluetoothButton,
                    onClick = { onToggleBluetooth(!showBluetoothButton) }
                )
            }

            if (canShowNetworkButton) {
                DrawerSwitchRow(
                    label = stringResource(R.string.settings_top_bar_network_label),
                    subtitle = null,
                    checked = showNetworkButton,
                    onClick = { onToggleNetwork(!showNetworkButton) }
                )
            }

            DrawerSwitchRow(
                label = stringResource(R.string.settings_top_bar_stats_label),
                subtitle = stringResource(R.string.settings_top_bar_stats_hint),
                checked = showSystemStats,
                onClick = { onToggleSystemStats(!showSystemStats) }
            )
        }
    }
}

/**
 * Right-side drawer wallpaper selector with live thumbnail preview and sections for
 * default, built-in app wallpapers, and locally imported images.
 */
@Composable
fun WallpaperPickerDialog(
    selectedWallpaper: String?,
    availableWallpapers: List<String>,
    currentWallpaperBitmap: ImageBitmap?,
    builtInWallpapers: List<String> = emptyList(),
    onSelectWallpaper: (String?) -> Unit,
    onPickFromStorage: () -> Unit,
    onDismiss: () -> Unit
) {
    val initialFocus = remember { FocusRequester() }
    var focusedName by remember(selectedWallpaper) { mutableStateOf(selectedWallpaper) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocus.requestFocus() }
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_wallpaper_label),
        onDismiss = onDismiss
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            MiniHomePreviewFrame(
                columns = 5,
                showInputsButton = true,
                showNetworkButton = false,
                wallpaperBitmap = if (focusedName == selectedWallpaper) currentWallpaperBitmap else null,
                modifier = Modifier.width(220.dp)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            item(key = "sec_default") {
                DrawerSectionLabel(stringResource(R.string.settings_wallpaper_section_default))
            }
            item(key = "wall_default") {
                WallpaperChoiceRow(
                    label = stringResource(R.string.settings_wallpaper_none),
                    selected = selectedWallpaper == null,
                    onClick = {
                        onSelectWallpaper(null)
                        onDismiss()
                    },
                    onFocused = { focusedName = null },
                    modifier = Modifier.focusRequester(initialFocus)
                )
            }

            item(key = "sec_builtin") {
                DrawerSectionLabel(stringResource(R.string.settings_wallpaper_section_builtin))
            }
            if (builtInWallpapers.isEmpty()) {
                item(key = "builtin_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BezelColors.SurfaceContainerLow, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_wallpaper_builtin_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = BezelColors.UiTextMuted
                        )
                    }
                }
            } else {
                itemsIndexed(builtInWallpapers, key = { _, name -> "builtin_$name" }) { _, name ->
                    WallpaperChoiceRow(
                        label = name,
                        selected = selectedWallpaper == name,
                        onClick = {
                            onSelectWallpaper(name)
                            onDismiss()
                        },
                        onFocused = { focusedName = name }
                    )
                }
            }

            if (availableWallpapers.isNotEmpty()) {
                item(key = "sec_local") {
                    DrawerSectionLabel(stringResource(R.string.settings_wallpaper_section_local))
                }
                itemsIndexed(availableWallpapers, key = { _, fileName -> "local_$fileName" }) { _, fileName ->
                    WallpaperChoiceRow(
                        label = fileName,
                        selected = selectedWallpaper == fileName,
                        onClick = {
                            onSelectWallpaper(fileName)
                            onDismiss()
                        },
                        onFocused = { focusedName = fileName }
                    )
                }
            }
        }

        Button(
            onClick = {
                onDismiss()
                onPickFromStorage()
            },
            modifier = Modifier
                .fillMaxWidth()
                .tvTouchClick(
                    onClick = {
                        onDismiss()
                        onPickFromStorage()
                    }
                ),
            scale = ButtonDefaults.scale(focusedScale = 1.015f),
            colors = ButtonDefaults.colors(
                containerColor = BezelColors.UiAccent,
                contentColor = BezelColors.UiOnAccent,
                focusedContainerColor = BezelColors.UiAccentFocusRing,
                focusedContentColor = BezelColors.UiOnAccent
            )
        ) {
            Text(text = stringResource(R.string.settings_wallpaper_pick))
        }
    }
}

@Composable
private fun DrawerSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = BezelColors.UiTextSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun WallpaperChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) BezelColors.UiAccentContainer else BezelColors.UiSurfaceElevated,
            contentColor = if (selected) BezelColors.UiOnAccentContainer else BezelColors.UiTextPrimary,
            focusedContainerColor = BezelColors.TextPrimary,
            focusedContentColor = BezelColors.SurfaceTheme
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (selected) Border(BorderStroke(1.5.dp, BezelColors.UiAccentMuted)) else Border.None,
            focusedBorder = Border(BorderStroke(2.dp, BezelColors.TextPrimary))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
        modifier = modifier
            .fillMaxWidth()
            .tvTouchClick(onClick = onClick)
            .onFocusChanged { if (it.isFocused) onFocused() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun DrawerSwitchRow(
    label: String,
    subtitle: String?,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(18.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = BezelColors.SurfaceContainerHigh,
            contentColor = BezelColors.UiTextPrimary,
            focusedContainerColor = BezelColors.SurfaceContainerHighest,
            focusedContentColor = BezelColors.UiTextPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(2.dp, BezelColors.UiAccentFocusRing))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.012f),
        modifier = modifier
            .fillMaxWidth()
            .tvTouchClick(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Image(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        if (checked || focused) BezelColors.UiAccent else LocalContentColor.current
                    ),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (checked || focused) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = BezelColors.UiTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BezelExpressiveSwitch(checked = checked)
        }
    }
}

/**
 * Right-side drawer picker for choosing the app language in place without restarting.
 */
@Composable
fun LanguagePickerDialog(
    currentLocaleTag: String,
    supportedTags: List<String>,
    onSelectLocale: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialFocus = remember { FocusRequester() }
    val selectedIndex = remember(currentLocaleTag, supportedTags) {
        supportedTags.indexOf(currentLocaleTag).takeIf { it >= 0 } ?: 0
    }

    LaunchedEffect(selectedIndex) {
        withFrameNanos { }
        runCatching { initialFocus.requestFocus() }
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_language_label),
        onDismiss = onDismiss
    ) {
        LazyColumn(
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = supportedTags,
                key = { _, tag -> tag.ifEmpty { "system" } }
            ) { index, tag ->
                val selected = tag == currentLocaleTag
                val label = if (tag.isEmpty()) {
                    stringResource(R.string.settings_language_system)
                } else {
                    LauncherLocaleManager.formatLocaleDisplayName(tag).ifEmpty { tag }
                }
                LanguageChoiceRow(
                    label = label,
                    selected = selected,
                    onClick = {
                        onSelectLocale(tag)
                        onDismiss()
                    },
                    modifier = if (index == selectedIndex) {
                        Modifier.focusRequester(initialFocus)
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}

@Composable
private fun LanguageChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = BezelColors.SurfaceContainerHigh,
            contentColor = BezelColors.UiTextPrimary,
            focusedContainerColor = BezelColors.SurfaceContainerHighest,
            focusedContentColor = BezelColors.UiTextPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (selected) Border(BorderStroke(1.5.dp, BezelColors.UiAccentMuted)) else Border.None,
            focusedBorder = Border(BorderStroke(2.dp, BezelColors.UiAccentFocusRing))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
        modifier = modifier
            .fillMaxWidth()
            .tvTouchClick(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .border(
                        width = 1.5.dp,
                        color = when {
                            selected -> BezelColors.UiAccent
                            focused -> BezelColors.UiTextPrimary
                            else -> BezelColors.UiBorderSubtle
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(BezelColors.UiAccent)
                    )
                }
            }
        }
    }
}

/**
 * Right-side drawer picker to individually toggle which TV inputs appear on Home,
 * grouped into Physical inputs and Virtual app inputs with neutral cards and expressive switches.
 */
@Composable
fun HomeInputsPickerDialog(
    allInputs: List<TvInputItem>,
    settings: LauncherSettings,
    onToggleInput: (String, Boolean) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val initialFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }

    val firstInputId = allInputs.firstOrNull()?.id

    LaunchedEffect(allInputs.isEmpty()) {
        withFrameNanos { }
        if (allInputs.isNotEmpty()) {
            runCatching { initialFocus.requestFocus() }
        } else {
            runCatching { closeFocus.requestFocus() }
        }
    }

    val activeIds = remember(allInputs, settings.homeInputIds, settings.hiddenInputs, settings.showInputsOnHome) {
        TvInputPolicy.resolveHomeInputs(
            inputs = allInputs,
            homeInputIds = settings.homeInputIds,
            hiddenInputs = settings.hiddenInputs,
            legacyShowAllOnHome = settings.showInputsOnHome
        ).map { it.id }.toSet()
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_inputs_on_home_label),
        subtitle = stringResource(R.string.settings_inputs_on_home_dialog_hint),
        onDismiss = onDismiss,
        closeFocusRequester = closeFocus
    ) {
        if (allInputs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.inputs_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BezelColors.TextSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(allInputs, key = { _, input -> input.id }) { _, input ->
                    val enabled = input.id in activeIds
                    val displayLabel = TvInputPolicy.resolveDisplayLabel(input, settings.customInputLabels)
                    val preset = TvInputPolicy.resolveEffectivePreset(input, settings.customInputPresets)
                    val statusLabel = when (input.connectionState) {
                        TvInputConnectionState.CONNECTED -> stringResource(R.string.input_state_connected)
                        TvInputConnectionState.STANDBY -> stringResource(R.string.input_state_standby)
                        TvInputConnectionState.AVAILABLE -> stringResource(R.string.input_state_available)
                    }
                    DrawerSwitchRow(
                        label = displayLabel,
                        subtitle = statusLabel,
                        checked = enabled,
                        leadingIcon = BezelIcons.forInputPreset(preset),
                        onClick = { onToggleInput(input.id, !enabled) },
                        modifier = if (input.id == firstInputId) Modifier.focusRequester(initialFocus) else Modifier
                    )
                }
            }
        }

        if (activeIds.isNotEmpty()) {
            Button(
                onClick = onClearAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .tvTouchClick(onClick = onClearAll),
                scale = ButtonDefaults.scale(focusedScale = 1.015f),
                colors = ButtonDefaults.colors(
                    containerColor = BezelColors.SurfaceContainerHigh,
                    contentColor = BezelColors.TextPrimary,
                    focusedContainerColor = BezelColors.TextPrimary,
                    focusedContentColor = BezelColors.SurfaceTheme
                )
            ) {
                Text(
                    text = stringResource(R.string.settings_inputs_on_home_clear_all),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Right-side drawer presenting an offline-generated QR code for https://bezeltv.app/.
 */
@Composable
fun WebsiteQrDialog(
    url: String,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    val qrMatrix = remember(url) { QrMatrixGenerator.encode(url) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_website_label),
        subtitle = stringResource(R.string.settings_website_qr_hint),
        onDismiss = onDismiss,
        closeFocusRequester = closeFocus
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = qrMatrix.size
                    val cell = size.minDimension / count
                    for (r in 0 until count) {
                        for (c in 0 until count) {
                            if (qrMatrix[r][c]) {
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(c * cell, r * cell),
                                    size = Size(cell + 0.5f, cell + 0.5f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = url,
                style = BezelTechMonoStyle.copy(fontSize = 15.sp),
                color = BezelColors.UiTextPrimary,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = onOpenInBrowser,
            modifier = Modifier
                .fillMaxWidth()
                .tvTouchClick(onClick = onOpenInBrowser),
            scale = ButtonDefaults.scale(focusedScale = 1.015f),
            colors = ButtonDefaults.colors(
                containerColor = BezelColors.SurfaceContainerHigh,
                contentColor = BezelColors.TextPrimary,
                focusedContainerColor = BezelColors.TextPrimary,
                focusedContentColor = BezelColors.SurfaceTheme
            )
        ) {
            Text(text = stringResource(R.string.settings_website_open_browser))
        }
    }
}

/**
 * Right-side drawer for toggling the App Vault filter bar and choosing which filter tabs appear.
 */
@Composable
fun VaultFiltersPickerDialog(
    showVaultFilters: Boolean,
    visibleVaultFilters: Set<String>,
    onToggleShowFilters: (Boolean) -> Unit,
    onToggleFilterItem: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val toggleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { toggleFocus.requestFocus() }
    }

    val filterEntries = listOf(
        LauncherSettings.VAULT_FILTER_ALL to R.string.library_filter_all,
        LauncherSettings.VAULT_FILTER_PINNED to R.string.library_on_home_badge,
        LauncherSettings.VAULT_FILTER_UNPINNED to R.string.library_filter_unpinned,
        LauncherSettings.VAULT_FILTER_HIDDEN to R.string.library_filter_hidden
    )

    BezelRightDrawer(
        title = stringResource(R.string.settings_vault_filters_label),
        subtitle = stringResource(R.string.settings_vault_filters_dialog_hint),
        onDismiss = onDismiss
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "vault_filters_master") {
                DrawerSwitchRow(
                    label = stringResource(R.string.settings_vault_filters_toggle),
                    subtitle = stringResource(R.string.settings_vault_filters_toggle_hint),
                    checked = showVaultFilters,
                    onClick = { onToggleShowFilters(!showVaultFilters) },
                    leadingIcon = BezelIcons.Sliders,
                    modifier = Modifier.focusRequester(toggleFocus)
                )
            }

            if (showVaultFilters) {
                itemsIndexed(filterEntries, key = { _, (key, _) -> key }) { _, (filterKey, labelRes) ->
                    val checked = filterKey in visibleVaultFilters
                    DrawerSwitchRow(
                        label = stringResource(labelRes),
                        subtitle = null,
                        checked = checked,
                        onClick = { onToggleFilterItem(filterKey, !checked) },
                        leadingIcon = BezelIcons.AppsGrid
                    )
                }
            }
        }
    }
}

/**
 * Right-side drawer allowing the user to pick a custom OLED screensaver wait time in minutes
 * using D-pad steppers (-5, -1, +1, +5).
 */
@Composable
fun ScreensaverCustomTimeoutDialog(
    initialMinutes: Int,
    onApplyMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember(initialMinutes) {
        mutableStateOf(LauncherSettings.clampScreensaverTimeoutMinutes(initialMinutes))
    }
    val saveFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { saveFocus.requestFocus() }
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_screensaver_custom_title),
        subtitle = stringResource(R.string.settings_screensaver_custom_hint),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                colors = SurfaceDefaults.colors(
                    containerColor = BezelColors.SurfaceContainerHigh,
                    contentColor = BezelColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.settings_screensaver_minutes_full,
                            minutes,
                            minutes
                        ),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = BezelColors.UiAccent
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeoutStepButton(
                            label = "-5",
                            enabled = minutes > LauncherSettings.MIN_SCREENSAVER_TIMEOUT_MINUTES,
                            onClick = {
                                minutes = LauncherSettings.clampScreensaverTimeoutMinutes(minutes - 5)
                            }
                        )
                        TimeoutStepButton(
                            label = "-1",
                            enabled = minutes > LauncherSettings.MIN_SCREENSAVER_TIMEOUT_MINUTES,
                            onClick = {
                                minutes = LauncherSettings.clampScreensaverTimeoutMinutes(minutes - 1)
                            }
                        )
                        TimeoutStepButton(
                            label = "+1",
                            enabled = minutes < LauncherSettings.MAX_SCREENSAVER_TIMEOUT_MINUTES,
                            onClick = {
                                minutes = LauncherSettings.clampScreensaverTimeoutMinutes(minutes + 1)
                            }
                        )
                        TimeoutStepButton(
                            label = "+5",
                            enabled = minutes < LauncherSettings.MAX_SCREENSAVER_TIMEOUT_MINUTES,
                            onClick = {
                                minutes = LauncherSettings.clampScreensaverTimeoutMinutes(minutes + 5)
                            }
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                onApplyMinutes(minutes)
                onDismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(saveFocus)
                .tvTouchClick(onClick = {
                    onApplyMinutes(minutes)
                    onDismiss()
                }),
            scale = ButtonDefaults.scale(focusedScale = 1.015f),
            colors = ButtonDefaults.colors(
                containerColor = BezelColors.UiAccent,
                contentColor = BezelColors.UiOnAccent,
                focusedContainerColor = BezelColors.TextPrimary,
                focusedContentColor = BezelColors.SurfaceTheme
            )
        ) {
            Text(text = stringResource(R.string.action_save))
        }
    }
}

@Composable
private fun TimeoutStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.tvTouchClick(onClick = onClick),
        scale = ButtonDefaults.scale(focusedScale = 1.04f),
        colors = ButtonDefaults.colors(
            containerColor = BezelColors.SurfaceContainerHighest,
            contentColor = BezelColors.TextPrimary,
            focusedContainerColor = BezelColors.TextPrimary,
            focusedContentColor = BezelColors.SurfaceTheme
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
