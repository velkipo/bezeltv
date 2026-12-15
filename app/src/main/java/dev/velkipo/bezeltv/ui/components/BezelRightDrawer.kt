package dev.velkipo.bezeltv.ui.components

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.consumeTouchTap
import dev.velkipo.bezeltv.ui.theme.focusBlockedWhen
import dev.velkipo.bezeltv.ui.theme.focusTrap
import dev.velkipo.bezeltv.ui.theme.touchBackdropDismiss
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Shared right-aligned drawer surface used across customization overlays and settings sub-menus
 * so secondary flows feel visually unified over the underlying screen.
 */
@Composable
fun BezelRightDrawer(
    title: String,
    subtitle: String? = null,
    isModalOpen: Boolean = false,
    onDismiss: () -> Unit,
    closeFocusRequester: FocusRequester? = null,
    dismissActionLabel: String = stringResource(R.string.action_close),
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(enabled = !isModalOpen, onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isModalOpen) {
                    Modifier.focusBlockedWhen(true)
                } else {
                    Modifier.focusTrap()
                }
            )
            .ignoreStaleKeyUp()
            .background(BezelColors.BgOled.copy(alpha = 0.78f))
            .touchBackdropDismiss(onDismiss)
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            colors = SurfaceDefaults.colors(
                containerColor = BezelColors.SurfaceContainer,
                contentColor = BezelColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .consumeTouchTap()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = BezelColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = BezelColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .then(
                                if (closeFocusRequester != null) {
                                    Modifier.focusRequester(closeFocusRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .tvTouchClick(onClick = onDismiss),
                        colors = ButtonDefaults.colors(
                            containerColor = BezelColors.SurfaceContainerHigh,
                            contentColor = BezelColors.TextPrimary,
                            focusedContainerColor = BezelColors.TextPrimary,
                            focusedContentColor = BezelColors.SurfaceTheme
                        )
                    ) {
                        Text(text = dismissActionLabel)
                    }
                }

                content()
            }
        }
    }
}

/**
 * Deterministic Material 3 Expressive pill toggle driven directly by Compose state animations.
 */
@Composable
fun BezelExpressiveSwitch(checked: Boolean) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) BezelColors.UiAccent else BezelColors.SurfaceContainerHigh,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSwitchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) BezelColors.UiAccent else BezelColors.UiBorderSubtle,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSwitchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) BezelColors.UiOnAccent else BezelColors.UiTextSecondary,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSwitchThumbColor"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSwitchThumbSize"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 8.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bezelSwitchThumbOffset"
    )
    val thumbTopOffset = (32.dp - thumbSize) / 2

    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        androidx.compose.material3.Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {}
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = thumbTopOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Consumes a stale confirm `KeyUp` (from a preceding long-press or parent button activation)
 * so newly opened dialogs or modes do not immediately activate their first focused item on release.
 */
fun Modifier.ignoreStaleKeyUp(key: Any = Unit): Modifier = composed {
    var sawKeyDown by remember(key) { mutableStateOf(false) }
    onPreviewKeyEvent { event ->
        val code = event.nativeKeyEvent.keyCode
        val isConfirm = code == KeyEvent.KEYCODE_DPAD_CENTER ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        if (!isConfirm) return@onPreviewKeyEvent false

        when (event.type) {
            KeyEventType.KeyDown -> {
                if (event.nativeKeyEvent.repeatCount == 0) {
                    sawKeyDown = true
                }
                false
            }
            KeyEventType.KeyUp -> {
                if (!sawKeyDown) {
                    true
                } else {
                    sawKeyDown = false
                    false
                }
            }
            else -> false
        }
    }
}
