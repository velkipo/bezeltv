package dev.velkipo.bezeltv.ui.customize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.AppVisual
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.settings.HomeOrderPolicy
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.components.BezelRightDrawer
import dev.velkipo.bezeltv.ui.components.CompactTileThumbnail16x9
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Right-side drawer opened from Settings to customize any application,
 * including apps currently hidden from Home and App Library.
 */
@Composable
fun CustomizeAppsOverlay(
    installedApps: List<InstalledApp>,
    settings: LauncherSettings,
    artLoader: AppArtLoader,
    customArtManager: CustomArtManager,
    isModalOpen: Boolean = false,
    onSelectApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val sortedApps = remember(installedApps, settings.customAppLabels) {
        HomeOrderPolicy.sortAppsByDisplayLabel(installedApps, settings.customAppLabels)
    }
    val firstFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var lastSelectedPackage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sortedApps.isEmpty()) {
        if (sortedApps.isNotEmpty()) {
            runCatching { firstFocus.requestFocus() }
        } else {
            runCatching { closeFocus.requestFocus() }
        }
    }

    var wasModalOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isModalOpen) {
        if (wasModalOpen && !isModalOpen) {
            val targetPkg = lastSelectedPackage
            if (targetPkg != null && sortedApps.any { it.packageName == targetPkg }) {
                runCatching { rowFocusRequesters[targetPkg]?.requestFocus() }
            } else if (sortedApps.isNotEmpty()) {
                runCatching { firstFocus.requestFocus() }
            } else {
                runCatching { closeFocus.requestFocus() }
            }
        }
        wasModalOpen = isModalOpen
    }

    BezelRightDrawer(
        title = stringResource(R.string.settings_apps_customize_label),
        subtitle = stringResource(R.string.settings_apps_customize_hint),
        isModalOpen = isModalOpen,
        onDismiss = onDismiss,
        closeFocusRequester = closeFocus
    ) {
        LazyColumn(
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            itemsIndexed(
                items = sortedApps,
                key = { _, app -> "${app.packageName}/${app.activityName}" }
            ) { index, app ->
                val displayLabel = HomeOrderPolicy.resolveDisplayLabel(app, settings.customAppLabels)
                val isHidden = app.packageName in settings.hiddenPackages
                val customBannerFile = customArtManager.resolveIconFile(settings.customAppBanners[app.packageName])
                val customBannerPackage = settings.customAppBannerPackages[app.packageName]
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

                val rowShape = when {
                    sortedApps.size == 1 -> RoundedCornerShape(20.dp)
                    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                    index == sortedApps.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                    else -> RoundedCornerShape(6.dp)
                }

                Surface(
                    onClick = {
                        lastSelectedPackage = app.packageName
                        onSelectApp(app)
                    },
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
                        .focusRequester(rowFocusRequesters.getOrPut(app.packageName) { FocusRequester() })
                        .then(if (index == 0) Modifier.focusRequester(firstFocus) else Modifier)
                        .tvTouchClick(
                            onClick = {
                                lastSelectedPackage = app.packageName
                                onSelectApp(app)
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CompactTileThumbnail16x9(visual = visual)
                            Column {
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (displayLabel != app.label) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        if (isHidden) {
                            Text(
                                text = stringResource(R.string.app_hidden_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = BezelColors.UiStatusWarn
                            )
                        }
                    }
                }
            }
        }
    }
}
