package dev.velkipo.bezeltv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.AppVisual
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.ui.components.HomeTileFrame
import dev.velkipo.bezeltv.ui.theme.BezelColors
import java.io.File

/**
 * 16:9 Home grid tile displaying custom or native Leanback banners when available,
 * or a clean Matte Carbon icon card fallback when an app provides only a square icon.
 */
@Composable
fun AppTileCard(
    app: InstalledApp,
    displayLabel: String,
    customBannerFile: File?,
    customBannerPackage: String? = null,
    artLoader: AppArtLoader,
    reorderModeActive: Boolean = false,
    isReordering: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onGrabForReorder: () -> Unit = {},
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onExitReorder: () -> Unit,
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier.fillMaxWidth()
) {
    val visual by produceState<AppVisual?>(
        initialValue = null,
        key1 = app,
        key2 = customBannerFile?.let { "${it.absolutePath}:${it.lastModified()}" },
        key3 = "bp=${customBannerPackage.orEmpty()}"
    ) {
        value = artLoader.loadVisual(
            app = app,
            customBannerFile = customBannerFile,
            customBannerPackage = customBannerPackage
        )
    }

    HomeTileFrame(
        itemKey = app.packageName,
        reorderModeActive = reorderModeActive,
        isReordering = isReordering,
        onOpen = onOpen,
        onMenu = onMenu,
        onGrabForReorder = onGrabForReorder,
        onMoveLeft = onMoveLeft,
        onMoveRight = onMoveRight,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        onExitReorder = onExitReorder,
        modifier = modifier,
        containerModifier = containerModifier
    ) {
        val resolved = visual
        if (resolved?.banner != null) {
            Image(
                bitmap = resolved.banner,
                contentDescription = displayLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BezelColors.SurfaceMatteCarbon)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val icon = resolved?.icon
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = displayLabel,
                        modifier = Modifier.size(48.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = displayLabel }
                            .background(BezelColors.ChassisGraphite, RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}
