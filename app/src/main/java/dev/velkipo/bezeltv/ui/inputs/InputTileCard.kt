package dev.velkipo.bezeltv.ui.inputs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.AppVisual
import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.inputs.TvInputConnectionState
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.ui.components.HomeTileFrame
import dev.velkipo.bezeltv.ui.components.InputPresetBannerBackdrop
import dev.velkipo.bezeltv.ui.icons.BezelIcons
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.isTouchInputMode
import java.io.File

/**
 * 16:9 Home tile for a standard TV input (HDMI, Tuner, AV, etc.).
 */
@Composable
fun InputTileCard(
    input: TvInputItem,
    displayLabel: String,
    preset: InputPreset,
    customBannerFile: File?,
    customBannerPackage: String? = null,
    artLoader: AppArtLoader,
    reorderModeActive: Boolean = false,
    isReordering: Boolean = false,
    onOpen: () -> Unit,
    onCustomize: () -> Unit,
    onMenu: () -> Unit = onCustomize,
    onGrabForReorder: () -> Unit = {},
    onMoveLeft: () -> Unit = {},
    onMoveRight: () -> Unit = {},
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onExitReorder: () -> Unit = {},
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier.fillMaxWidth()
) {
    val visual by produceState<AppVisual?>(
        initialValue = null,
        key1 = customBannerFile?.let { "${it.absolutePath}:${it.lastModified()}" },
        key2 = "bp=${customBannerPackage.orEmpty()}"
    ) {
        value = artLoader.loadInputVisual(
            bannerFile = customBannerFile,
            customBannerPackage = customBannerPackage
        )
    }

    val touchMode = isTouchInputMode()
    HomeTileFrame(
        itemKey = input.id,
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
        val banner = visual?.banner
        val appIcon = visual?.icon
        if (banner != null) {
            Image(
                bitmap = banner,
                contentDescription = displayLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (appIcon != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BezelColors.SurfaceMatteCarbon),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = appIcon,
                    contentDescription = displayLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(48.dp)
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                InputPresetBannerBackdrop(preset = preset)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (input.connectionState == TvInputConnectionState.CONNECTED) {
                        Box(
                            modifier = Modifier
                                .align(if (touchMode) Alignment.TopStart else Alignment.TopEnd)
                                .size(8.dp)
                                .background(BezelColors.UiStatusOk, CircleShape)
                        )
                    }

                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            imageVector = BezelIcons.forInputPreset(preset),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(LocalContentColor.current),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = displayLabel,
                            style = androidx.tv.material3.MaterialTheme.typography.bodyMedium,
                            color = BezelColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
