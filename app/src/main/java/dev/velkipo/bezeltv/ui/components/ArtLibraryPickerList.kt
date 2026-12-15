package dev.velkipo.bezeltv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.AppVisual
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.art.LibraryArtEntry
import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.icons.BezelIcons
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Shared library browser displayed inside customization drawers to pick saved or pack-imported
 * 1:1 icons and 16:9 banners (plus future built-in BezelTV art).
 */
@Composable
fun ColumnScope.ArtLibraryPickerList(
    entries: List<LibraryArtEntry>,
    isBanner: Boolean,
    artLoader: AppArtLoader?,
    initialFocusRequester: FocusRequester,
    builtinPresets: List<InputPreset> = emptyList(),
    selectedPreset: InputPreset? = null,
    onSelectBuiltinPreset: ((InputPreset) -> Unit)? = null,
    onImportImage: (() -> Unit)? = null,
    onSelectEntry: (LibraryArtEntry) -> Unit
) {
    val hasBuiltins = builtinPresets.isNotEmpty() && onSelectBuiltinPreset != null
    var anchorFocused by remember { mutableStateOf(false) }
    var anchorEnabled by remember { mutableStateOf(true) }
    // Silent idle focus anchor so entering Gallery highlights nothing until D-pad navigation begins.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .focusRequester(initialFocusRequester)
            .onFocusChanged { state ->
                if (anchorFocused && !state.isFocused) {
                    anchorEnabled = false
                }
                anchorFocused = state.isFocused
            }
            .focusable(enabled = anchorEnabled)
    )
    LazyColumn(
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
    ) {
        item(key = "builtin_header") {
            Text(
                text = stringResource(R.string.library_art_section_builtin),
                style = MaterialTheme.typography.labelLarge,
                color = BezelColors.UiTextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
        if (!hasBuiltins) {
            item(key = "builtin_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BezelColors.SurfaceContainerHigh, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.library_art_builtin_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = BezelColors.UiTextSecondary
                    )
                }
            }
        } else {
            itemsIndexed(
                items = builtinPresets,
                key = { _, preset -> "preset_${preset.key}" }
            ) { index, preset ->
                val isSelected = selectedPreset == preset
                val rowShape = when {
                    builtinPresets.size == 1 -> RoundedCornerShape(18.dp)
                    index == 0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                    index == builtinPresets.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                    else -> RoundedCornerShape(6.dp)
                }
                Surface(
                    onClick = { onSelectBuiltinPreset!!(preset) },
                    shape = ClickableSurfaceDefaults.shape(shape = rowShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) BezelColors.UiAccentContainer else BezelColors.SurfaceContainerHigh,
                        contentColor = if (isSelected) BezelColors.UiOnAccentContainer else BezelColors.TextPrimary,
                        focusedContainerColor = BezelColors.TextPrimary,
                        focusedContentColor = BezelColors.SurfaceTheme
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = if (isSelected) Border(BorderStroke(1.5.dp, BezelColors.UiAccentMuted)) else Border.None,
                        focusedBorder = Border(BorderStroke(2.dp, BezelColors.TextPrimary))
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvTouchClick(onClick = { onSelectBuiltinPreset!!(preset) })
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            InputPresetBannerBackdrop(preset = preset)
                            Image(
                                imageVector = BezelIcons.forInputPreset(preset),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(BezelColors.TextPrimary),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(inputPresetLabelRes(preset)),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        item(key = "saved_header") {
            Text(
                text = stringResource(R.string.library_art_section_saved),
                style = MaterialTheme.typography.labelLarge,
                color = BezelColors.UiTextSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
            )
        }
        if (entries.isEmpty()) {
            item(key = "saved_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BezelColors.SurfaceContainerHigh, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.library_art_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = BezelColors.UiTextSecondary
                    )
                }
            }
        } else {
            itemsIndexed(
                items = entries,
                key = { _, entry -> entry.file.absolutePath }
            ) { index, entry ->
                val preview by produceState<ImageBitmap?>(
                    initialValue = null,
                    key1 = entry.file.absolutePath,
                    key2 = entry.file.lastModified()
                ) {
                    value = artLoader?.loadLibraryPreview(entry.file)
                }
                val rowShape = when {
                    entries.size == 1 -> RoundedCornerShape(18.dp)
                    index == 0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                    index == entries.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                    else -> RoundedCornerShape(6.dp)
                }
                val thumbWidth = if (isBanner) 64.dp else 36.dp
                val thumbHeight = 36.dp

                Surface(
                    onClick = { onSelectEntry(entry) },
                    shape = ClickableSurfaceDefaults.shape(shape = rowShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = BezelColors.SurfaceContainerHigh,
                        contentColor = BezelColors.TextPrimary,
                        focusedContainerColor = BezelColors.TextPrimary,
                        focusedContentColor = BezelColors.SurfaceTheme
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(BorderStroke(2.dp, BezelColors.TextPrimary))
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvTouchClick(onClick = { onSelectEntry(entry) })
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (preview != null) {
                            Image(
                                bitmap = preview!!,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = thumbWidth, height = thumbHeight)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(width = thumbWidth, height = thumbHeight)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BezelColors.ChassisGraphite)
                            )
                        }
                        Text(
                            text = entry.fileName.substringBeforeLast('.'),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        if (onImportImage != null) {
            item(key = "saved_import") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    SlotActionButton(
                        label = stringResource(R.string.app_pick_image),
                        onClick = onImportImage
                    )
                }
            }
        }
    }
}

/**
 * Shared installed-app picker displayed inside customization drawers to reuse another app's icon or 16:9 banner.
 */
@Composable
fun ColumnScope.InstalledAppArtPickerList(
    installedApps: List<InstalledApp>,
    artLoader: AppArtLoader?,
    initialFocusRequester: FocusRequester,
    settings: LauncherSettings? = null,
    customArtManager: CustomArtManager? = null,
    onSelectApp: (InstalledApp) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
    ) {
        itemsIndexed(
            items = installedApps,
            key = { _, candidate -> "${candidate.packageName}/${candidate.activityName}" }
        ) { index, candidate ->
            val customBannerFile = customArtManager?.resolveIconFile(
                settings?.customAppBanners?.get(candidate.packageName)
            )
            val customBannerPackage = settings?.customAppBannerPackages?.get(candidate.packageName)
            val visual by produceState<AppVisual?>(
                initialValue = null,
                key1 = candidate,
                key2 = "${customBannerFile?.let { "${it.absolutePath}:${it.lastModified()}" }}|bp=${customBannerPackage.orEmpty()}"
            ) {
                value = artLoader?.loadVisual(
                    app = candidate,
                    customBannerFile = customBannerFile,
                    customBannerPackage = customBannerPackage
                )
            }
            val rowShape = when {
                installedApps.size == 1 -> RoundedCornerShape(20.dp)
                index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                index == installedApps.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                else -> RoundedCornerShape(6.dp)
            }
            Surface(
                onClick = { onSelectApp(candidate) },
                shape = ClickableSurfaceDefaults.shape(shape = rowShape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = BezelColors.SurfaceContainerHigh,
                    contentColor = BezelColors.TextPrimary,
                    focusedContainerColor = BezelColors.TextPrimary,
                    focusedContentColor = BezelColors.SurfaceTheme
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border.None,
                    focusedBorder = Border(BorderStroke(2.dp, BezelColors.TextPrimary))
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (index == 0) Modifier.focusRequester(initialFocusRequester) else Modifier)
                    .tvTouchClick(onClick = { onSelectApp(candidate) })
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactTileThumbnail16x9(visual = visual)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = candidate.label,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = candidate.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact 16:9 list thumbnail (60×34 dp) displaying the 16:9 banner when present or
 * centering the app's native 1:1 system icon on a Matte Carbon 16:9 surface.
 */
@Composable
internal fun CompactTileThumbnail16x9(
    visual: AppVisual?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 60.dp, height = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(BezelColors.SurfaceMatteCarbon)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        val banner = visual?.banner
        val icon = visual?.icon
        if (banner != null) {
            Image(
                bitmap = banner,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 14.dp)
                    .background(BezelColors.ChassisGraphite, RoundedCornerShape(4.dp))
            )
        }
    }
}

/**
 * Native 16:9 Pure-Dark OLED backdrop for built-in BezelTV TV input banners.
 */
@Composable
internal fun InputPresetBannerBackdrop(
    preset: InputPreset,
    modifier: Modifier = Modifier
) {
    val accentTint = when (preset) {
        InputPreset.AUTO -> Color(0xFF282E3B)
        InputPreset.TV -> Color(0xFF332024)
        InputPreset.CONSOLE -> Color(0xFF242D3C)
        InputPreset.STREAMING -> Color(0xFF2E2235)
        InputPreset.PC -> Color(0xFF213038)
        InputPreset.AUDIO -> Color(0xFF262B36)
        InputPreset.DECODER -> Color(0xFF2A2835)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(accentTint, BezelColors.SurfaceTheme)
                )
            )
    )
}

internal fun inputPresetLabelRes(preset: InputPreset): Int = when (preset) {
    InputPreset.AUTO -> R.string.input_preset_default
    InputPreset.TV -> R.string.input_preset_tv
    InputPreset.CONSOLE -> R.string.input_preset_console
    InputPreset.STREAMING -> R.string.input_preset_streaming
    InputPreset.PC -> R.string.input_preset_pc
    InputPreset.AUDIO -> R.string.input_preset_audio
    InputPreset.DECODER -> R.string.input_preset_decoder
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArtSlotSection(
    title: String,
    statusText: String,
    isCustomSet: Boolean,
    canPickFromApp: Boolean,
    onPickFromLibrary: () -> Unit,
    onPickFromApp: () -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BezelColors.SurfaceContainerHigh, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = BezelColors.TextPrimary
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCustomSet) BezelColors.UiAccent else BezelColors.UiTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SlotActionButton(
                label = stringResource(R.string.app_pick_from_library),
                onClick = onPickFromLibrary
            )
            if (canPickFromApp) {
                SlotActionButton(
                    label = stringResource(R.string.app_pick_from_app),
                    onClick = onPickFromApp
                )
            }
            if (isCustomSet) {
                SlotActionButton(
                    label = stringResource(R.string.app_clear_art),
                    onClick = onClear
                )
            }
        }
    }
}

@Composable
internal fun SlotActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.tvTouchClick(onClick = onClick),
        colors = ButtonDefaults.colors(
            containerColor = BezelColors.SurfaceContainerHighest,
            contentColor = BezelColors.TextPrimary,
            focusedContainerColor = BezelColors.TextPrimary,
            focusedContentColor = BezelColors.SurfaceTheme
        )
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
