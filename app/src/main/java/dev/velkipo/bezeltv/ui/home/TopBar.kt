package dev.velkipo.bezeltv.ui.home

import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.settings.ClockFormat
import dev.velkipo.bezeltv.data.system.SystemStatsSnapshot
import dev.velkipo.bezeltv.ui.icons.BezelIcons
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.dpadConfirmWithLongPress
import dev.velkipo.bezeltv.ui.theme.tvTouchClick
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimalist Pure-Dark OLED top bar featuring large light clock typography,
 * a subtle vertical divider with two-line uppercase date, optional RAM/storage pill,
 * and circular action pills.
 */
@Composable
fun TopBar(
    clockFormat: ClockFormat,
    showAppsButton: Boolean = true,
    showNetworkButton: Boolean,
    showBluetoothButton: Boolean,
    showInputsButton: Boolean,
    systemStats: SystemStatsSnapshot? = null,
    onOpenApps: () -> Unit,
    onOpenInputs: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenSettings: () -> Unit,
    onLongClickSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    appsButtonFocus: FocusRequester? = null,
    settingsButtonFocus: FocusRequester? = null,
    compact: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClockAndDateBlock(clockFormat = clockFormat, compact = compact)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            if (systemStats != null && !compact) {
                TopBarStatsPill(stats = systemStats)
            }
            if (showAppsButton) {
                TopBarIconButton(
                    icon = BezelIcons.AppsGrid,
                    contentDescription = stringResource(R.string.action_apps),
                    onClick = onOpenApps,
                    modifier = if (appsButtonFocus != null) {
                        Modifier.focusRequester(appsButtonFocus)
                    } else {
                        Modifier
                    }
                )
            }
            if (showInputsButton) {
                TopBarIconButton(
                    icon = BezelIcons.TvInputs,
                    contentDescription = stringResource(R.string.action_inputs),
                    onClick = onOpenInputs
                )
            }
            if (showBluetoothButton) {
                TopBarIconButton(
                    icon = BezelIcons.Bluetooth,
                    contentDescription = stringResource(R.string.action_bluetooth),
                    onClick = onOpenBluetooth
                )
            }
            if (showNetworkButton) {
                TopBarIconButton(
                    icon = BezelIcons.NetworkWifi,
                    contentDescription = stringResource(R.string.action_network),
                    onClick = onOpenNetwork
                )
            }
            TopBarIconButton(
                icon = BezelIcons.SettingsGear,
                contentDescription = stringResource(R.string.action_settings),
                onClick = onOpenSettings,
                onLongClick = onLongClickSettings,
                modifier = if (settingsButtonFocus != null) {
                    Modifier.focusRequester(settingsButtonFocus)
                } else {
                    Modifier
                }
            )
        }
    }
}

@Composable
private fun TopBarStatsPill(stats: SystemStatsSnapshot) {
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(BezelColors.SurfaceMatteCarbon.copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatMeterBlock(
            label = stringResource(R.string.stats_ram_label),
            valueText = stats.ramText,
            progress = stats.ramProgress
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(Color.White.copy(alpha = 0.18f))
        )
        StatMeterBlock(
            label = stringResource(R.string.stats_disk_label),
            valueText = stats.diskText,
            progress = stats.diskProgress
        )
    }
}

@Composable
private fun StatMeterBlock(
    label: String,
    valueText: String,
    progress: Float
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = BezelColors.TextSecondary
            )
            Text(
                text = valueText,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = BezelColors.TextPrimary
            )
        }
        Box(
            modifier = Modifier
                .width(76.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(BezelColors.TextPrimary.copy(alpha = 0.88f))
            )
        }
    }
}

@Composable
private fun ClockAndDateBlock(clockFormat: ClockFormat, compact: Boolean) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisToNextMinute = 60_000L - (nowMillis % 60_000L)
            delay(millisToNextMinute.coerceAtLeast(1_000L))
        }
    }

    val use24Hour = when (clockFormat) {
        ClockFormat.H24 -> true
        ClockFormat.H12 -> false
        ClockFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    }

    val locale = Locale.getDefault()
    val headerParts = remember(nowMillis, use24Hour, locale) {
        val date = Date(nowMillis)
        val timePattern = if (use24Hour) "HH:mm" else "h:mm"
        val timeText = SimpleDateFormat(timePattern, locale).format(date)
        val amPmText = if (use24Hour) "" else SimpleDateFormat("a", locale).format(date).uppercase(locale)
        val weekdayText = SimpleDateFormat("EEEE", locale).format(date).uppercase(locale)
        val monthDayPattern = DateFormat.getBestDateTimePattern(locale, "MMMMd")
        val dateText = SimpleDateFormat(monthDayPattern, locale).format(date).uppercase(locale)
        HeaderClockState(
            time = timeText,
            amPm = amPmText,
            weekday = weekdayText,
            monthDay = dateText
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = headerParts.time,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Light,
                    fontSize = if (compact) 36.sp else 52.sp,
                    letterSpacing = (-1.5).sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = BezelColors.LightSurface
            )
            if (headerParts.amPm.isNotEmpty()) {
                Text(
                    text = headerParts.amPm,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 11.sp else 14.sp,
                        letterSpacing = 1.sp
                    ),
                    color = BezelColors.TextSecondary,
                    modifier = Modifier.padding(start = 6.dp, bottom = if (compact) 5.dp else 9.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = if (compact) 10.dp else 18.dp)
                .width(1.dp)
                .height(if (compact) 22.dp else 30.dp)
                .background(Color.White.copy(alpha = 0.22f))
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 3.dp)
        ) {
            Text(
                text = headerParts.weekday,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = if (compact) 10.5.sp else 13.sp,
                    letterSpacing = 1.5.sp
                ),
                color = Color.White.copy(alpha = 0.65f)
            )
            Text(
                text = headerParts.monthDay,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = if (compact) 10.5.sp else 13.sp,
                    letterSpacing = 1.5.sp
                ),
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

private data class HeaderClockState(
    val time: String,
    val amPm: String,
    val weekday: String,
    val monthDay: String
)

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = BezelColors.SurfaceMatteCarbon.copy(alpha = 0.78f),
            contentColor = BezelColors.TextPrimary,
            focusedContainerColor = BezelColors.TextPrimary,
            focusedContentColor = BezelColors.SurfaceTheme
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))),
            focusedBorder = Border(BorderStroke(2.dp, BezelColors.TextPrimary))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.14f),
        modifier = modifier
            .dpadConfirmWithLongPress(
                key = contentDescription,
                debugLabel = "TopBar",
                onClick = onClick,
                onLongClick = onLongClick
            )
            .tvTouchClick(onClick = onClick, onLongClick = onLongClick)
            .onPreviewKeyEvent { keyEvent ->
                if (onLongClick != null &&
                    keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MENU
                ) {
                    onLongClick()
                    true
                } else {
                    false
                }
            }
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                imageVector = icon,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(LocalContentColor.current),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
