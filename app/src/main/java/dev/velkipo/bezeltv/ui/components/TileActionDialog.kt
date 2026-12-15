package dev.velkipo.bezeltv.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.consumeTouchTap
import dev.velkipo.bezeltv.ui.theme.focusTrap
import dev.velkipo.bezeltv.ui.theme.touchBackdropDismiss
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Reusable TV contextual action dialog for Home tiles and App Library items.
 */
@Composable
fun TileActionDialog(
    title: String,
    isPinnedOnHome: Boolean,
    showMoveAction: Boolean,
    isHidden: Boolean = false,
    onOpen: () -> Unit,
    onMove: (() -> Unit)? = null,
    onCustomize: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHidden: (() -> Unit)? = null,
    onAppInfo: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val firstActionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        firstActionFocus.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusTrap()
            .ignoreStaleKeyUp()
            .background(BezelColors.BgOled.copy(alpha = 0.78f))
            .touchBackdropDismiss(onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            colors = SurfaceDefaults.colors(
                containerColor = BezelColors.SurfaceContainer,
                contentColor = BezelColors.TextPrimary
            ),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .consumeTouchTap()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                DialogActionButton(
                    label = stringResource(R.string.menu_open),
                    onClick = onOpen,
                    modifier = Modifier.focusRequester(firstActionFocus)
                )

                if (showMoveAction && onMove != null) {
                    DialogActionButton(
                        label = stringResource(R.string.menu_move),
                        onClick = onMove
                    )
                }

                DialogActionButton(
                    label = stringResource(R.string.menu_customize),
                    onClick = onCustomize
                )

                DialogActionButton(
                    label = stringResource(
                        if (isPinnedOnHome) R.string.menu_remove_from_home else R.string.menu_add_to_home
                    ),
                    onClick = onTogglePin
                )

                if (onToggleHidden != null) {
                    DialogActionButton(
                        label = stringResource(
                            if (isHidden) R.string.app_show_short else R.string.app_hide_short
                        ),
                        onClick = onToggleHidden
                    )
                }

                if (onAppInfo != null) {
                    DialogActionButton(
                        label = stringResource(R.string.menu_app_info),
                        onClick = onAppInfo
                    )
                }

                DialogActionButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun DialogActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .tvTouchClick(onClick = onClick),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(16.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.015f),
        border = ButtonDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(2.dp, BezelColors.UiOnAccentContainer))
        ),
        colors = ButtonDefaults.colors(
            containerColor = BezelColors.UiSurfaceElevated,
            contentColor = BezelColors.UiTextPrimary,
            focusedContainerColor = BezelColors.UiAccent,
            focusedContentColor = BezelColors.UiOnAccent
        )
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
