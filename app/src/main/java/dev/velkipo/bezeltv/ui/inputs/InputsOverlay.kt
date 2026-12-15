package dev.velkipo.bezeltv.ui.inputs

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.inputs.TvInputConnectionState
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputPolicy
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.data.system.SystemActions
import dev.velkipo.bezeltv.ui.components.BezelRightDrawer
import dev.velkipo.bezeltv.ui.icons.BezelIcons
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.TouchOverflowPill
import dev.velkipo.bezeltv.ui.theme.dpadConfirmWithLongPress
import dev.velkipo.bezeltv.ui.theme.isTouchInputMode
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Right-side drawer listing physical TV inputs discovered via [android.media.tv.TvInputManager].
 */
@Composable
fun InputsOverlay(
    allInputs: List<TvInputItem>,
    settings: LauncherSettings,
    isModalOpen: Boolean = false,
    customizeMode: Boolean = false,
    onSelectInput: (TvInputItem) -> Unit,
    onCustomizeInput: (TvInputItem) -> Unit,
    onOpenSystemSwitcher: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasSystemSwitcher = remember(context) { SystemActions.hasSystemInputSwitcher(context) }
    val firstFocus = remember { FocusRequester() }
    val systemSwitcherFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var lastCustomizedInputId by remember { mutableStateOf<String?>(null) }

    val firstInputId = allInputs.firstOrNull()?.id

    LaunchedEffect(allInputs.isEmpty(), customizeMode, hasSystemSwitcher) {
        if (allInputs.isNotEmpty()) {
            runCatching { firstFocus.requestFocus() }
        } else if (!customizeMode && hasSystemSwitcher) {
            runCatching { systemSwitcherFocus.requestFocus() }
        } else {
            runCatching { closeFocus.requestFocus() }
        }
    }

    var wasModalOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isModalOpen) {
        if (wasModalOpen && !isModalOpen) {
            val targetId = lastCustomizedInputId
            if (targetId != null && allInputs.any { it.id == targetId }) {
                runCatching { rowFocusRequesters[targetId]?.requestFocus() }
            } else if (allInputs.isNotEmpty()) {
                runCatching { firstFocus.requestFocus() }
            } else if (!customizeMode && hasSystemSwitcher) {
                runCatching { systemSwitcherFocus.requestFocus() }
            } else {
                runCatching { closeFocus.requestFocus() }
            }
        }
        wasModalOpen = isModalOpen
    }

    val headerTitle = stringResource(
        if (customizeMode) R.string.settings_inputs_customize_label else R.string.inputs_title
    )
    val headerSubtitle = when {
        customizeMode -> stringResource(R.string.settings_inputs_customize_hint)
        !isTouchInputMode() -> stringResource(R.string.inputs_hint)
        else -> null
    }

    BezelRightDrawer(
        title = headerTitle,
        subtitle = headerSubtitle,
        isModalOpen = isModalOpen,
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(
                    items = allInputs,
                    key = { _, item -> item.id }
                ) { index, input ->
                    InputDrawerRow(
                        input = input,
                        index = index,
                        total = allInputs.size,
                        settings = settings,
                        customizeMode = customizeMode,
                        isFirstOverall = input.id == firstInputId,
                        firstFocus = firstFocus,
                        rowFocusRequester = rowFocusRequesters.getOrPut(input.id) { FocusRequester() },
                        onSelect = { onSelectInput(input) },
                        onCustomize = {
                            lastCustomizedInputId = input.id
                            onCustomizeInput(input)
                        }
                    )
                }
            }
        }

        if (!customizeMode && hasSystemSwitcher) {
            Button(
                onClick = onOpenSystemSwitcher,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(systemSwitcherFocus)
                    .tvTouchClick(onClick = onOpenSystemSwitcher),
                scale = ButtonDefaults.scale(focusedScale = 1.015f),
                colors = ButtonDefaults.colors(
                    containerColor = BezelColors.SurfaceContainerHighest,
                    contentColor = BezelColors.TextPrimary,
                    focusedContainerColor = BezelColors.TextPrimary,
                    focusedContentColor = BezelColors.SurfaceTheme
                )
            ) {
                Text(text = stringResource(R.string.inputs_system_switcher))
            }
        }
    }
}

@Composable
private fun InputDrawerRow(
    input: TvInputItem,
    index: Int,
    total: Int,
    settings: LauncherSettings,
    customizeMode: Boolean,
    isFirstOverall: Boolean,
    firstFocus: FocusRequester,
    rowFocusRequester: FocusRequester,
    onSelect: () -> Unit,
    onCustomize: () -> Unit
) {
    val isHidden = input.id in settings.hiddenInputs
    val displayLabel = TvInputPolicy.resolveDisplayLabel(input, settings.customInputLabels)
    val preset = TvInputPolicy.resolveEffectivePreset(input, settings.customInputPresets)
    val statusText = when {
        isHidden -> stringResource(R.string.app_hidden_badge)
        input.connectionState == TvInputConnectionState.CONNECTED ->
            stringResource(R.string.input_state_connected)
        input.connectionState == TvInputConnectionState.STANDBY ->
            stringResource(R.string.input_state_standby)
        else -> stringResource(R.string.input_state_available)
    }
    val rowShape = when {
        total == 1 -> RoundedCornerShape(20.dp)
        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }

    val touchMode = isTouchInputMode()
    val primaryAction: () -> Unit = {
        if (customizeMode) onCustomize() else onSelect()
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = primaryAction,
            onLongClick = onCustomize,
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
                .focusRequester(rowFocusRequester)
                .then(if (isFirstOverall) Modifier.focusRequester(firstFocus) else Modifier)
                .dpadConfirmWithLongPress(
                    key = input.id,
                    debugLabel = "InputRow",
                    onClick = primaryAction,
                    onLongClick = onCustomize
                )
                .tvTouchClick(
                    onClick = primaryAction,
                    onLongClick = onCustomize
                )
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MENU
                    ) {
                        onCustomize()
                        true
                    } else {
                        false
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = if (touchMode && !customizeMode) 52.dp else 16.dp,
                        top = 14.dp,
                        bottom = 14.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        imageVector = BezelIcons.forInputPreset(preset),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(LocalContentColor.current),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isHidden && input.connectionState == TvInputConnectionState.CONNECTED) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(BezelColors.UiStatusOk, CircleShape)
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (touchMode && !customizeMode) {
            TouchOverflowPill(
                onClick = onCustomize,
                modifier = Modifier
                    .zIndex(2f)
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
            )
        }
    }
}
