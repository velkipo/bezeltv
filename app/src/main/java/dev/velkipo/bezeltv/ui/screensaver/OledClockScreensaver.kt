package dev.velkipo.bezeltv.ui.screensaver

import android.text.format.DateFormat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.data.settings.ClockFormat
import dev.velkipo.bezeltv.ui.theme.BezelColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure-black `#000000` OLED screensaver displaying a dim minimalist clock that gently drifts
 * across safe bounds every minute for burn-in protection without keeping the panel awake.
 */
@Composable
fun OledClockScreensaver(
    clockFormat: ClockFormat,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var driftStep by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisToNextMinute = 60_000L - (nowMillis % 60_000L)
            delay(millisToNextMinute.coerceAtLeast(1_000L))
            driftStep = (driftStep + 1) % DRIFT_ANCHORS.size
        }
    }

    val use24Hour = when (clockFormat) {
        ClockFormat.H24 -> true
        ClockFormat.H12 -> false
        ClockFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    }

    val locale = Locale.getDefault()
    val formatted = remember(nowMillis, use24Hour, locale) {
        val date = Date(nowMillis)
        val timePattern = if (use24Hour) "HH:mm" else "h:mm"
        val time = SimpleDateFormat(timePattern, locale).format(date)
        val amPm = if (use24Hour) "" else SimpleDateFormat("a", locale).format(date).uppercase(locale)
        ScreensaverClockState(time = time, amPm = amPm)
    }

    val targetAnchor = DRIFT_ANCHORS[driftStep]
    val fractionX by animateFloatAsState(
        targetValue = targetAnchor.first,
        animationSpec = tween(durationMillis = 1200),
        label = "oledDriftX"
    )
    val fractionY by animateFloatAsState(
        targetValue = targetAnchor.second,
        animationSpec = tween(durationMillis = 1200),
        label = "oledDriftY"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BezelColors.BgOled)
    ) {
        val density = LocalDensity.current
        val horizontalTravelPx = with(density) { (maxWidth - 280.dp).coerceAtLeast(0.dp).toPx() }
        val verticalTravelPx = with(density) { (maxHeight - 160.dp).coerceAtLeast(0.dp).toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 40.dp)
        ) {
            Column(
                modifier = Modifier.offset {
                    IntOffset(
                        x = ((horizontalTravelPx * fractionX)).roundToInt(),
                        y = ((verticalTravelPx * fractionY)).roundToInt()
                    )
                },
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatted.time,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Light,
                            fontSize = 74.sp,
                            letterSpacing = (-2).sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = Color.White.copy(alpha = 0.44f)
                    )
                    if (formatted.amPm.isNotEmpty()) {
                        Text(
                            text = formatted.amPm,
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color.White.copy(alpha = 0.30f),
                            modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class ScreensaverClockState(
    val time: String,
    val amPm: String
)

private val DRIFT_ANCHORS = listOf(
    0.50f to 0.45f,
    0.18f to 0.22f,
    0.76f to 0.65f,
    0.25f to 0.72f,
    0.72f to 0.24f,
    0.42f to 0.60f,
    0.62f to 0.32f,
    0.16f to 0.50f
)
