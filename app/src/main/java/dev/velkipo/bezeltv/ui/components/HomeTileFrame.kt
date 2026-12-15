package dev.velkipo.bezeltv.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.TouchOverflowPill
import dev.velkipo.bezeltv.ui.theme.dpadConfirmWithLongPress
import dev.velkipo.bezeltv.ui.theme.isTouchInputMode
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Shared 16:9 TV tile frame handling focus zoom, long-press / Menu contextual trigger,
 * D-pad & touch reorder mode, and touch overflow pill across Home apps and TV inputs.
 */
@Composable
fun HomeTileFrame(
    itemKey: Any,
    reorderModeActive: Boolean,
    isReordering: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onGrabForReorder: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onExitReorder: () -> Unit,
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val idleBorderColor = when {
        isReordering -> BezelColors.UiAccent
        reorderModeActive -> BezelColors.UiAccentMuted
        else -> Color.White.copy(alpha = 0.10f)
    }
    val focusedBorderColor = if (isReordering || reorderModeActive) {
        BezelColors.UiAccentFocusRing
    } else {
        BezelColors.UiTextPrimary
    }
    val touchMode = isTouchInputMode()
    var isTileFocused by remember(itemKey) { mutableStateOf(false) }

    val clickAction: () -> Unit = {
        when {
            isReordering -> onExitReorder()
            reorderModeActive -> onGrabForReorder()
            else -> onOpen()
        }
    }
    val longClickAction: (() -> Unit)? = if (!isReordering && !reorderModeActive) onMenu else null

    Box(
        modifier = containerModifier
            .aspectRatio(16f / 9f)
            .zIndex(if (isTileFocused) 10f else 0f)
            .onFocusChanged { isTileFocused = it.hasFocus }
    ) {
        Surface(
            onClick = clickAction,
            onLongClick = longClickAction,
            shape = ClickableSurfaceDefaults.shape(shape = shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = BezelColors.SurfaceMatteCarbon,
                contentColor = BezelColors.TextPrimary,
                focusedContainerColor = BezelColors.SurfaceMatteCarbon,
                focusedContentColor = BezelColors.TextPrimary
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(if (isReordering) 2.dp else 1.dp, idleBorderColor)),
                focusedBorder = Border(BorderStroke(2.5.dp, focusedBorderColor))
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.22f),
            modifier = modifier
                .fillMaxSize()
                .dpadConfirmWithLongPress(
                    key = itemKey,
                    debugLabel = "HomeTile",
                    onClick = clickAction,
                    onLongClick = longClickAction
                )
                .tvTouchClick(
                    onClick = clickAction,
                    onLongClick = longClickAction
                )
                .onPreviewKeyEvent { keyEvent ->
                    val nativeCode = keyEvent.nativeKeyEvent.keyCode
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (isReordering) {
                        when (nativeCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                onMoveLeft()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                onMoveRight()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_UP -> {
                                onMoveUp()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                onMoveDown()
                                true
                            }
                            KeyEvent.KEYCODE_MENU -> true
                            KeyEvent.KEYCODE_BACK -> {
                                onExitReorder()
                                true
                            }
                            else -> false
                        }
                    } else if (reorderModeActive && nativeCode == KeyEvent.KEYCODE_MENU) {
                        true
                    } else if (nativeCode == KeyEvent.KEYCODE_MENU) {
                        onMenu()
                        true
                    } else {
                        false
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }

        if (touchMode && !isReordering && !reorderModeActive) {
            TouchOverflowPill(
                onClick = onMenu,
                modifier = Modifier
                    .zIndex(4f)
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            )
        }

        if (touchMode && isReordering) {
            Row(
                modifier = Modifier
                    .zIndex(4f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(BezelColors.BgOled.copy(alpha = 0.88f))
                    .border(1.dp, BezelColors.UiAccentFocusRing, RoundedCornerShape(50))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReorderTouchChip(label = "◀", onTap = onMoveLeft)
                ReorderTouchChip(label = "✓", accent = true, onTap = onExitReorder)
                ReorderTouchChip(label = "▶", onTap = onMoveRight)
            }
        }
    }
}

@Composable
private fun ReorderTouchChip(
    label: String,
    accent: Boolean = false,
    onTap: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (accent) BezelColors.UiAccent else BezelColors.UiSurfaceElevated)
            .pointerInput(onTap) {
                detectTapGestures(onTap = { onTap() })
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (accent) BezelColors.UiOnAccent else BezelColors.UiTextPrimary
        )
    }
}
