package dev.velkipo.bezeltv.ui.library

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.AppVisual
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.settings.HomeOrderPolicy
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.data.settings.VaultFilterPolicy
import dev.velkipo.bezeltv.ui.components.TileActionDialog
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.TouchOverflowPill
import dev.velkipo.bezeltv.ui.theme.dpadConfirmWithLongPress
import dev.velkipo.bezeltv.ui.theme.focusBlockedWhen
import dev.velkipo.bezeltv.ui.theme.focusTrap
import dev.velkipo.bezeltv.ui.theme.isTouchInputMode
import java.io.File

private enum class VaultFilter(val key: String) {
    ALL(LauncherSettings.VAULT_FILTER_ALL),
    PINNED(LauncherSettings.VAULT_FILTER_PINNED),
    UNPINNED(LauncherSettings.VAULT_FILTER_UNPINNED),
    HIDDEN(LauncherSettings.VAULT_FILTER_HIDDEN)
}

/**
 * Modern Material 3 Expressive installed-apps vault overlay with configurable filters and 4–7 columns.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLibraryOverlay(
    installedApps: List<InstalledApp>,
    settings: LauncherSettings,
    artLoader: AppArtLoader,
    customArtManager: CustomArtManager,
    isModalOpen: Boolean = false,
    onOpenApp: (InstalledApp) -> Unit,
    onCustomizeApp: (InstalledApp) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleHidden: (String) -> Unit = {},
    onOpenAppInfo: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val appContext = LocalContext.current
    val sortedApps = remember(installedApps, settings.customAppLabels) {
        HomeOrderPolicy.sortAppsByDisplayLabel(installedApps, settings.customAppLabels)
    }
    val visibleApps = remember(sortedApps, settings.hiddenPackages) {
        HomeOrderPolicy.resolveVisibleApps(sortedApps, settings.hiddenPackages)
    }
    val pinnedApps = remember(visibleApps, sortedApps, settings.pinnedPackages, settings.hiddenPackages) {
        visibleApps.filter { app ->
            HomeOrderPolicy.isPinnedOnHome(
                installedApps = sortedApps,
                pinnedPackages = settings.pinnedPackages,
                packageName = app.packageName,
                hiddenPackages = settings.hiddenPackages
            )
        }
    }

    val unpinnedApps = remember(visibleApps, pinnedApps) {
        val pinnedSet = pinnedApps.mapTo(HashSet()) { it.packageName }
        visibleApps.filterNot { it.packageName in pinnedSet }
    }

    val hiddenApps = remember(sortedApps, settings.hiddenPackages) {
        if (settings.hiddenPackages.isEmpty()) {
            emptyList()
        } else {
            sortedApps.filter { it.packageName in settings.hiddenPackages }
        }
    }

    val enabledFilters = remember(settings.showVaultFilters, settings.visibleVaultFilters) {
        if (!settings.showVaultFilters) {
            emptyList()
        } else {
            VaultFilter.entries.filter { it.key in settings.visibleVaultFilters }
        }
    }
    val enabledFilterKeys = remember(enabledFilters) {
        enabledFilters.mapTo(HashSet()) { it.key }
    }

    var filter by remember { mutableStateOf(VaultFilter.ALL) }
    LaunchedEffect(settings.showVaultFilters, enabledFilterKeys) {
        val resolvedKey = VaultFilterPolicy.resolveActiveFilter(
            currentFilterKey = filter.key,
            showVaultFilters = settings.showVaultFilters,
            enabledFilterKeys = enabledFilterKeys
        )
        filter = VaultFilter.entries.firstOrNull { it.key == resolvedKey } ?: VaultFilter.ALL
    }

    val filteredApps = remember(filter, visibleApps, pinnedApps, unpinnedApps, hiddenApps) {
        when (filter) {
            VaultFilter.ALL -> visibleApps
            VaultFilter.PINNED -> pinnedApps
            VaultFilter.UNPINNED -> unpinnedApps
            VaultFilter.HIDDEN -> hiddenApps
        }
    }

    var selectedForMenu by remember { mutableStateOf<InstalledApp?>(null) }
    var focusedAppLabel by remember { mutableStateOf<String?>(null) }
    var lastFocusedPackage by remember { mutableStateOf<String?>(null) }
    val itemFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    BackHandler(enabled = selectedForMenu == null && !isModalOpen, onBack = onDismiss)

    val firstItemFocus = remember { FocusRequester() }
    val closeButtonFocus = remember { FocusRequester() }

    LaunchedEffect(visibleApps.isEmpty()) {
        if (visibleApps.isNotEmpty()) {
            runCatching { firstItemFocus.requestFocus() }
        } else {
            runCatching { closeButtonFocus.requestFocus() }
        }
    }

    LaunchedEffect(filteredApps) {
        if (filteredApps.isEmpty()) {
            focusedAppLabel = null
        } else if (lastFocusedPackage != null && filteredApps.none { it.packageName == lastFocusedPackage }) {
            focusedAppLabel = null
        }
    }

    val childModalOpen = selectedForMenu != null || isModalOpen
    var wasChildModalOpen by remember { mutableStateOf(false) }
    LaunchedEffect(childModalOpen) {
        if (wasChildModalOpen && !childModalOpen) {
            val targetPkg = lastFocusedPackage
            if (targetPkg != null && filteredApps.any { it.packageName == targetPkg }) {
                runCatching { itemFocusRequesters[targetPkg]?.requestFocus() }
            } else if (filteredApps.isNotEmpty()) {
                runCatching { firstItemFocus.requestFocus() }
            } else {
                runCatching { closeButtonFocus.requestFocus() }
            }
        }
        wasChildModalOpen = childModalOpen
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (childModalOpen) {
                    Modifier.focusBlockedWhen(true)
                } else {
                    Modifier.focusTrap()
                }
            )
            .background(BezelColors.SurfaceTheme)
    ) {
        val compactScreen = maxWidth < 760.dp
        val maxColsForWidth = when {
            maxWidth < 480.dp -> 2
            maxWidth < 760.dp -> 3
            else -> Int.MAX_VALUE
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(
                    horizontal = if (compactScreen) 16.dp else 48.dp,
                    vertical = if (compactScreen) 18.dp else 30.dp
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .focusBlockedWhen(childModalOpen),
                verticalArrangement = Arrangement.spacedBy(if (compactScreen) 12.dp else 18.dp)
            ) {
                // Expressive Header + Optional Filter Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.library_title),
                            style = if (compactScreen) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                            color = BezelColors.TextPrimary
                        )

                        if (enabledFilters.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                enabledFilters.forEach { entry ->
                                    val count = when (entry) {
                                        VaultFilter.ALL -> visibleApps.size
                                        VaultFilter.PINNED -> pinnedApps.size
                                        VaultFilter.UNPINNED -> unpinnedApps.size
                                        VaultFilter.HIDDEN -> hiddenApps.size
                                    }
                                    val labelRes = when (entry) {
                                        VaultFilter.ALL -> R.string.library_filter_all
                                        VaultFilter.PINNED -> R.string.library_on_home_badge
                                        VaultFilter.UNPINNED -> R.string.library_filter_unpinned
                                        VaultFilter.HIDDEN -> R.string.library_filter_hidden
                                    }
                                    VaultFilterChip(
                                        label = "${stringResource(labelRes)} · $count",
                                        selected = filter == entry,
                                        onFocused = { focusedAppLabel = null },
                                        onClick = {
                                            val nextKey = VaultFilterPolicy.selectOrToggleFilter(
                                                currentFilterKey = filter.key,
                                                clickedFilterKey = entry.key,
                                                enabledFilterKeys = enabledFilterKeys
                                            )
                                            filter = VaultFilter.entries.firstOrNull { it.key == nextKey } ?: VaultFilter.ALL
                                            BezelDebugLogger.log(
                                                appContext,
                                                "Vault",
                                                "filter clicked=${entry.key} -> active=${filter.key} enabled=$enabledFilterKeys"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.size(8.dp))

                    VaultCloseButton(
                        label = stringResource(R.string.action_close),
                        onFocused = { focusedAppLabel = null },
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeButtonFocus)
                    )
                }

                // Main Grid
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = BezelColors.SurfaceContainer
                            ) {
                                Text(
                                    text = stringResource(
                                        when {
                                            filter == VaultFilter.HIDDEN -> R.string.library_filter_hidden_empty
                                            visibleApps.isEmpty() -> R.string.library_empty
                                            filter == VaultFilter.UNPINNED -> R.string.library_filter_unpinned_empty
                                            else -> R.string.library_filter_empty
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BezelColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                                )
                            }
                        }
                    } else {
                        val effectiveColumns = LauncherSettings.resolveEffectiveVaultColumns(
                            configuredColumns = settings.libraryColumns,
                            itemCount = filteredApps.size
                        ).coerceAtMost(maxColsForWidth)
                        val gridSpacing = when {
                            effectiveColumns <= 4 -> 20.dp
                            effectiveColumns == 5 -> 16.dp
                            else -> 14.dp
                        }
                        val singleCardMaxWidth = ((maxHeight - 84.dp) * (16f / 9f)).coerceAtLeast(240.dp)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(effectiveColumns),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                            verticalArrangement = Arrangement.spacedBy(gridSpacing),
                            modifier = Modifier
                                .fillMaxSize()
                                .onFocusChanged { state ->
                                    if (!state.hasFocus) {
                                        focusedAppLabel = null
                                    }
                                }
                        ) {
                            itemsIndexed(
                                items = filteredApps,
                                key = { _, app -> "${app.packageName}/${app.activityName}" }
                            ) { index, app ->
                                val isAppHidden = app.packageName in settings.hiddenPackages
                                val displayLabel = HomeOrderPolicy.resolveDisplayLabel(app, settings.customAppLabels)
                                val customBannerFile = customArtManager.resolveIconFile(settings.customAppBanners[app.packageName])
                                val customBannerPackage = settings.customAppBannerPackages[app.packageName]
                                val card = @Composable { cardModifier: Modifier ->
                                    LibraryAppCard(
                                        app = app,
                                        displayLabel = displayLabel,
                                        customBannerFile = customBannerFile,
                                        customBannerPackage = customBannerPackage,
                                        artLoader = artLoader,
                                        isHidden = isAppHidden,
                                        gridColumns = effectiveColumns,
                                        onFocused = {
                                            focusedAppLabel = displayLabel
                                            lastFocusedPackage = app.packageName
                                        },
                                        onOpen = { onOpenApp(app) },
                                        onMenu = {
                                            lastFocusedPackage = app.packageName
                                            selectedForMenu = app
                                        },
                                        modifier = cardModifier
                                    )
                                }
                                val itemFocusReq = itemFocusRequesters.getOrPut(app.packageName) { FocusRequester() }
                                val focusMod = Modifier
                                    .focusRequester(itemFocusReq)
                                    .let { if (index == 0) it.focusRequester(firstItemFocus) else it }
                                if (effectiveColumns == 1) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        card(focusMod.widthIn(max = singleCardMaxWidth))
                                    }
                                } else {
                                    card(focusMod)
                                }
                            }
                        }
                    }
                }

                // Anchored Bottom Action & Status Bar (blank app name when focus is outside app grid)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BezelColors.SurfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (focusedAppLabel != null) BezelColors.UiAccent
                                        else BezelColors.UiTextMuted
                                    )
                            )
                            Text(
                                text = focusedAppLabel.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                color = BezelColors.UiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isTouchInputMode()) {
                            Spacer(Modifier.size(16.dp))
                            Text(
                                text = stringResource(R.string.library_hint),
                                style = MaterialTheme.typography.labelMedium,
                                color = BezelColors.UiTextSecondary
                            )
                        }
                    }
                }
            }
        }

        val menuApp = selectedForMenu
        if (menuApp != null) {
            val isHiddenApp = menuApp.packageName in settings.hiddenPackages
            val isPinned = !isHiddenApp && HomeOrderPolicy.isPinnedOnHome(
                installedApps = installedApps,
                pinnedPackages = settings.pinnedPackages,
                packageName = menuApp.packageName,
                hiddenPackages = settings.hiddenPackages
            )
            TileActionDialog(
                title = HomeOrderPolicy.resolveDisplayLabel(menuApp, settings.customAppLabels),
                isPinnedOnHome = isPinned,
                showMoveAction = false,
                isHidden = isHiddenApp,
                onOpen = {
                    selectedForMenu = null
                    onOpenApp(menuApp)
                },
                onCustomize = {
                    selectedForMenu = null
                    onCustomizeApp(menuApp)
                },
                onTogglePin = {
                    onTogglePin(menuApp.packageName)
                    selectedForMenu = null
                },
                onToggleHidden = {
                    onToggleHidden(menuApp.packageName)
                    selectedForMenu = null
                },
                onAppInfo = {
                    selectedForMenu = null
                    onOpenAppInfo(menuApp)
                },
                onDismiss = { selectedForMenu = null }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryAppCard(
    app: InstalledApp,
    displayLabel: String,
    customBannerFile: File?,
    customBannerPackage: String?,
    artLoader: AppArtLoader,
    isHidden: Boolean,
    gridColumns: Int,
    onFocused: () -> Unit,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual by produceState<AppVisual?>(
        initialValue = null,
        key1 = app,
        key2 = "${customBannerFile?.let { "${it.absolutePath}:${it.lastModified()}" }}|bp=${customBannerPackage.orEmpty()}"
    ) {
        value = artLoader.loadVisual(
            app = app,
            customBannerFile = customBannerFile,
            customBannerPackage = customBannerPackage
        )
    }

    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.045f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vaultCardScale"
    )
    val cardColor by animateColorAsState(
        targetValue = if (focused) BezelColors.SurfaceContainerHighest else BezelColors.SurfaceContainer,
        label = "vaultCardBg"
    )
    val cardCorner = when {
        gridColumns <= 4 -> 22.dp
        gridColumns == 5 -> 18.dp
        else -> 16.dp
    }
    val fallbackIconSize = when {
        gridColumns <= 4 -> 62.dp
        gridColumns == 5 -> 54.dp
        else -> 44.dp
    }
    val footerHorizontalPadding = when {
        gridColumns <= 4 -> 16.dp
        gridColumns == 5 -> 12.dp
        else -> 10.dp
    }
    val footerVerticalPadding = when {
        gridColumns <= 4 -> 12.dp
        gridColumns == 5 -> 10.dp
        else -> 8.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
    ) {
        Surface(
            shape = RoundedCornerShape(cardCorner),
            color = cardColor,
            border = if (focused) BorderStroke(2.dp, BezelColors.UiAccentFocusRing) else null,
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cardCorner))
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocused()
                }
                .dpadConfirmWithLongPress(
                    key = app.packageName,
                    debugLabel = "VaultCard",
                    onClick = onOpen,
                    onLongClick = onMenu
                )
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = onMenu
                )
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MENU
                    ) {
                        onMenu()
                        true
                    } else {
                        false
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = cardCorner, topEnd = cardCorner))
                        .background(BezelColors.SurfaceContainerHigh),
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
                            modifier = Modifier.size(fallbackIconSize)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(fallbackIconSize - 6.dp)
                                .background(BezelColors.ChassisGraphite, RoundedCornerShape(14.dp))
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = footerHorizontalPadding, vertical = footerVerticalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayLabel,
                        style = if (gridColumns >= 5) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = BezelColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isHidden) {
                        if (gridColumns >= 6) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (focused) BezelColors.UiAccent else BezelColors.UiTextSecondary
                                    )
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (focused) BezelColors.UiAccentContainer else BezelColors.UiSurfaceElevated
                            ) {
                                Text(
                                    text = stringResource(R.string.app_hidden_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (focused) BezelColors.UiOnAccentContainer else BezelColors.UiTextSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isTouchInputMode()) {
            TouchOverflowPill(
                onClick = onMenu,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun VaultFilterChip(
    label: String,
    selected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vaultChipMorph"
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
        modifier = Modifier.onFocusChanged {
            focused = it.isFocused
            if (it.isFocused) onFocused()
        }
    ) {
        Text(
            text = label,
            style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected && !focused) BezelColors.UiOnAccentContainer else BezelColors.UiTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun VaultCloseButton(
    label: String,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vaultCloseScale"
    )
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) BezelColors.UiAccentFocusRing else BezelColors.UiBorderSubtle
        ),
        modifier = modifier
            .scale(scale)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (focused) BezelColors.UiAccent else BezelColors.UiTextPrimary
        )
    }
}
