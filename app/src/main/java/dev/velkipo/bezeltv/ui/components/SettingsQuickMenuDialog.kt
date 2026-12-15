package dev.velkipo.bezeltv.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.alpha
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
 * Quick contextual menu opened by long-pressing the Settings icon on Home's top bar.
 */
@Composable
fun SettingsQuickMenuDialog(
    helperInstalled: Boolean,
    onOpenBezelSettings: () -> Unit,
    onOpenHelperSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val firstActionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { firstActionFocus.requestFocus() }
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
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .consumeTouchTap()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.quick_menu_settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = BezelColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                QuickSettingsActionButton(
                    label = stringResource(R.string.quick_menu_bezel_settings),
                    enabled = true,
                    onClick = onOpenBezelSettings,
                    modifier = Modifier.focusRequester(firstActionFocus)
                )

                QuickSettingsActionButton(
                    label = stringResource(R.string.quick_menu_helper_settings),
                    badge = if (!helperInstalled) stringResource(R.string.settings_helper_badge_inactive) else null,
                    enabled = helperInstalled,
                    onClick = onOpenHelperSettings
                )

                QuickSettingsActionButton(
                    label = stringResource(R.string.quick_menu_system_settings),
                    enabled = true,
                    onClick = onOpenSystemSettings
                )

                QuickSettingsActionButton(
                    label = stringResource(R.string.action_cancel),
                    enabled = true,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun QuickSettingsActionButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (enabled) Modifier.tvTouchClick(onClick = onClick) else Modifier),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(16.dp)),
        scale = ButtonDefaults.scale(focusedScale = if (enabled) 1.015f else 1f),
        border = ButtonDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(2.dp, BezelColors.UiOnAccentContainer))
        ),
        colors = ButtonDefaults.colors(
            containerColor = BezelColors.UiSurfaceElevated,
            contentColor = BezelColors.UiTextPrimary,
            focusedContainerColor = BezelColors.UiAccent,
            focusedContentColor = BezelColors.UiOnAccent,
            disabledContainerColor = BezelColors.SurfaceContainerLow,
            disabledContentColor = BezelColors.UiTextMuted
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = BezelColors.UiTextSecondary,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }
    }
}
