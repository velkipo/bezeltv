package dev.velkipo.bezeltv.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.art.ArtImportProgress
import dev.velkipo.bezeltv.data.art.ArtValidationPolicy
import dev.velkipo.bezeltv.data.art.ZipSkippedEntry
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.consumeTouchTap
import dev.velkipo.bezeltv.ui.theme.focusTrap
import dev.velkipo.bezeltv.ui.theme.touchBackdropDismiss
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

fun formatArtRejectReason(
    context: Context,
    reason: ArtValidationPolicy.RejectReason,
    width: Int = 0,
    height: Int = 0,
    isIcon: Boolean = false
): String = when (reason) {
    ArtValidationPolicy.RejectReason.FILE_TOO_LARGE -> {
        val maxMb = if (isIcon) {
            ArtValidationPolicy.MAX_ICON_BYTES / (1024 * 1024)
        } else {
            ArtValidationPolicy.MAX_WALLPAPER_BYTES / (1024 * 1024)
        }
        context.getString(R.string.art_reject_file_too_large, maxMb)
    }
    ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT ->
        context.getString(R.string.art_reject_invalid_image)
    ArtValidationPolicy.RejectReason.WALLPAPER_TOO_SMALL ->
        context.getString(R.string.art_reject_wallpaper_too_small, width, height)
    ArtValidationPolicy.RejectReason.WALLPAPER_BAD_ASPECT ->
        context.getString(R.string.art_reject_wallpaper_bad_aspect, width, height)
    ArtValidationPolicy.RejectReason.ICON_TOO_SMALL ->
        context.getString(R.string.art_reject_icon_too_small, width, height)
    ArtValidationPolicy.RejectReason.ICON_BAD_ASPECT ->
        context.getString(R.string.art_reject_icon_bad_aspect, width, height)
}

@Composable
fun ArtImportProgressDialog(
    progress: ArtImportProgress
) {
    BackHandler(enabled = true) { /* Prevent dismissing while background import is writing files. */ }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .focusTrap(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(BezelColors.SurfaceContainer)
                .border(BorderStroke(1.dp, BezelColors.UiBorderSubtle), RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.art_import_progress_title),
                style = MaterialTheme.typography.titleLarge,
                color = BezelColors.TextPrimary
            )
            if (!progress.currentName.isNullOrBlank()) {
                Text(
                    text = progress.currentName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BezelColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (progress.total > 0) {
                val fraction = (progress.current.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { fraction },
                    color = BezelColors.UiAccent,
                    trackColor = BezelColors.SurfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = stringResource(
                        R.string.art_import_progress_count,
                        progress.current,
                        progress.total,
                        progress.percent
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = BezelColors.UiTextSecondary
                )
            } else {
                LinearProgressIndicator(
                    color = BezelColors.UiAccent,
                    trackColor = BezelColors.SurfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquareIconWarningDialog(
    width: Int,
    height: Int,
    onPickOther: () -> Unit,
    onConfirmCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .touchBackdropDismiss(onDismiss)
            .focusTrap(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(BezelColors.SurfaceContainer)
                .border(BorderStroke(1.dp, BezelColors.UiBorderSubtle), RoundedCornerShape(24.dp))
                .consumeTouchTap()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.art_square_warning_title),
                style = MaterialTheme.typography.titleLarge,
                color = BezelColors.TextPrimary
            )
            Text(
                text = stringResource(R.string.art_square_warning_body, width, height),
                style = MaterialTheme.typography.bodyMedium,
                color = BezelColors.TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickOther,
                    modifier = Modifier
                        .focusRequester(initialFocus)
                        .tvTouchClick(onClick = onPickOther),
                    colors = ButtonDefaults.colors(
                        containerColor = BezelColors.SurfaceContainerHigh,
                        contentColor = BezelColors.TextPrimary,
                        focusedContainerColor = BezelColors.TextPrimary,
                        focusedContentColor = BezelColors.SurfaceTheme
                    )
                ) {
                    Text(text = stringResource(R.string.art_square_warning_pick_other))
                }
                Button(
                    onClick = onConfirmCenter,
                    modifier = Modifier.tvTouchClick(onClick = onConfirmCenter),
                    colors = ButtonDefaults.colors(
                        containerColor = BezelColors.UiAccent,
                        contentColor = BezelColors.UiOnAccent,
                        focusedContainerColor = BezelColors.UiAccentFocusRing,
                        focusedContentColor = BezelColors.UiOnAccent
                    )
                ) {
                    Text(text = stringResource(R.string.art_square_warning_center))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.tvTouchClick(onClick = onDismiss),
                    colors = ButtonDefaults.colors(
                        containerColor = BezelColors.SurfaceContainerHigh,
                        contentColor = BezelColors.TextSecondary,
                        focusedContainerColor = BezelColors.TextPrimary,
                        focusedContentColor = BezelColors.SurfaceTheme
                    )
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlatZipModeDialog(
    imageCount: Int,
    onImportAsIcons: () -> Unit,
    onImportAsWallpapers: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .touchBackdropDismiss(onDismiss)
            .focusTrap(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(BezelColors.SurfaceContainer)
                .border(BorderStroke(1.dp, BezelColors.UiBorderSubtle), RoundedCornerShape(24.dp))
                .consumeTouchTap()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.art_flat_zip_title),
                style = MaterialTheme.typography.titleLarge,
                color = BezelColors.TextPrimary
            )
            Text(
                text = stringResource(R.string.art_flat_zip_body, imageCount),
                style = MaterialTheme.typography.bodyMedium,
                color = BezelColors.TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImportAsIcons,
                    modifier = Modifier
                        .focusRequester(initialFocus)
                        .tvTouchClick(onClick = onImportAsIcons),
                    colors = ButtonDefaults.colors(
                        containerColor = BezelColors.UiAccent,
                        contentColor = BezelColors.UiOnAccent,
                        focusedContainerColor = BezelColors.UiAccentFocusRing,
                        focusedContentColor = BezelColors.UiOnAccent
                    )
                ) {
                    Text(text = stringResource(R.string.art_flat_zip_as_icons))
                }
                Button(
                    onClick = onImportAsWallpapers,
                    modifier = Modifier.tvTouchClick(onClick = onImportAsWallpapers),
                    colors = ButtonDefaults.colors(
                        containerColor = BezelColors.SurfaceContainerHigh,
                        contentColor = BezelColors.TextPrimary,
                        focusedContainerColor = BezelColors.TextPrimary,
                        focusedContentColor = BezelColors.SurfaceTheme
                    )
                ) {
                    Text(text = stringResource(R.string.art_flat_zip_as_wallpapers))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.tvTouchClick(onClick = onDismiss),
                    colors = ButtonDefaults.colors(
                        containerColor = BezelColors.SurfaceContainerHigh,
                        contentColor = BezelColors.TextSecondary,
                        focusedContainerColor = BezelColors.TextPrimary,
                        focusedContentColor = BezelColors.SurfaceTheme
                    )
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

@Composable
fun ArtImportSummaryDialog(
    title: String,
    lines: List<String>,
    skippedDetails: List<String> = emptyList(),
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .touchBackdropDismiss(onDismiss)
            .focusTrap(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(BezelColors.SurfaceContainer)
                .border(BorderStroke(1.dp, BezelColors.UiBorderSubtle), RoundedCornerShape(24.dp))
                .consumeTouchTap()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = BezelColors.TextPrimary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                lines.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BezelColors.TextPrimary
                    )
                }
                if (skippedDetails.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.art_zip_skipped_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = BezelColors.UiTextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    skippedDetails.forEach { detail ->
                        Text(
                            text = "• $detail",
                            style = MaterialTheme.typography.bodySmall,
                            color = BezelColors.TextSecondary
                        )
                    }
                }
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .focusRequester(closeFocus)
                    .tvTouchClick(onClick = onDismiss),
                colors = ButtonDefaults.colors(
                    containerColor = BezelColors.UiAccent,
                    contentColor = BezelColors.UiOnAccent,
                    focusedContainerColor = BezelColors.UiAccentFocusRing,
                    focusedContentColor = BezelColors.UiOnAccent
                )
            ) {
                Text(text = stringResource(R.string.action_close))
            }
        }
    }
}
