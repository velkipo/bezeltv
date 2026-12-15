package dev.velkipo.bezeltv.ui.theme

import android.content.res.Configuration
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes as M3Shapes
import androidx.compose.material3.Typography as M3Typography
import androidx.compose.material3.darkColorScheme as m3DarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import dev.velkipo.bezeltv.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BezelDarkColorScheme = darkColorScheme(
    primary = BezelColors.UiAccent,
    onPrimary = BezelColors.UiOnAccent,
    primaryContainer = BezelColors.UiAccentContainer,
    onPrimaryContainer = BezelColors.UiOnAccentContainer,
    secondary = BezelColors.UiAccentMuted,
    onSecondary = BezelColors.UiTextPrimary,
    secondaryContainer = BezelColors.UiSurfaceCard,
    onSecondaryContainer = BezelColors.UiTextPrimary,
    tertiary = BezelColors.UiAccentFocusRing,
    onTertiary = BezelColors.UiOnAccent,
    background = BezelColors.UiBgTheme,
    onBackground = BezelColors.UiTextPrimary,
    surface = BezelColors.UiSurfaceCard,
    onSurface = BezelColors.UiTextPrimary,
    surfaceVariant = BezelColors.UiSurfaceElevated,
    onSurfaceVariant = BezelColors.UiTextSecondary,
    border = BezelColors.UiBorderSubtle,
    error = BezelColors.UiStatusError,
    onError = BezelColors.UiOnAccent
)

private val BezelM3ColorScheme = m3DarkColorScheme(
    primary = BezelColors.UiAccent,
    onPrimary = BezelColors.UiOnAccent,
    primaryContainer = BezelColors.UiAccentContainer,
    onPrimaryContainer = BezelColors.UiOnAccentContainer,
    secondary = BezelColors.UiAccentMuted,
    onSecondary = BezelColors.UiTextPrimary,
    secondaryContainer = BezelColors.UiSurfaceCard,
    onSecondaryContainer = BezelColors.UiTextPrimary,
    tertiary = BezelColors.UiAccentFocusRing,
    onTertiary = BezelColors.UiOnAccent,
    background = BezelColors.UiBgTheme,
    onBackground = BezelColors.UiTextPrimary,
    surface = BezelColors.UiSurfaceCard,
    onSurface = BezelColors.UiTextPrimary,
    surfaceVariant = BezelColors.UiSurfaceElevated,
    onSurfaceVariant = BezelColors.UiTextSecondary,
    outline = BezelColors.UiBorderSubtle,
    error = BezelColors.UiStatusError,
    onError = BezelColors.UiOnAccent
)

private val BezelM3Shapes = M3Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

val BezelTechMonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 18.sp
)

private val DisplaySmallStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 34.sp,
    lineHeight = 40.sp,
    letterSpacing = (-0.5).sp
)

private val HeadlineMediumStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.4).sp
)

private val HeadlineSmallStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.25).sp
)

private val TitleLargeStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.2).sp
)

private val TitleMediumStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.1).sp
)

private val TitleSmallStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp
)

private val BodyLargeStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 22.sp
)

private val BodyMediumStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 21.sp
)

private val BodySmallStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 13.5.sp,
    lineHeight = 18.sp
)

private val LabelLargeStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.25.sp
)

private val LabelMediumStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 12.5.sp,
    lineHeight = 17.sp,
    letterSpacing = 0.1.sp
)

private val LabelSmallStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.2.sp
)

private val BezelTypography = Typography(
    displaySmall = DisplaySmallStyle,
    headlineMedium = HeadlineMediumStyle,
    headlineSmall = HeadlineSmallStyle,
    titleLarge = TitleLargeStyle,
    titleMedium = TitleMediumStyle,
    titleSmall = TitleSmallStyle,
    bodyLarge = BodyLargeStyle,
    bodyMedium = BodyMediumStyle,
    bodySmall = BodySmallStyle,
    labelLarge = LabelLargeStyle,
    labelMedium = LabelMediumStyle,
    labelSmall = LabelSmallStyle
)

private val BezelM3Typography = M3Typography(
    displaySmall = DisplaySmallStyle,
    headlineMedium = HeadlineMediumStyle,
    headlineSmall = HeadlineSmallStyle,
    titleLarge = TitleLargeStyle,
    titleMedium = TitleMediumStyle,
    titleSmall = TitleSmallStyle,
    bodyLarge = BodyLargeStyle,
    bodyMedium = BodyMediumStyle,
    bodySmall = BodySmallStyle,
    labelLarge = LabelLargeStyle,
    labelMedium = LabelMediumStyle,
    labelSmall = LabelSmallStyle
)

/**
 * Root Compose for TV + Material 3 Expressive theme for BezelTV using Pure-Dark OLED tokens.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BezelTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = BezelM3ColorScheme,
        shapes = BezelM3Shapes,
        typography = BezelM3Typography,
        motionScheme = MotionScheme.expressive()
    ) {
        MaterialTheme(
            colorScheme = BezelDarkColorScheme,
            typography = BezelTypography,
            content = content
        )
    }
}

/**
 * Blocks D-pad focus entry into a covered background subtree while an overlay or modal is open.
 */
fun Modifier.focusBlockedWhen(blocked: Boolean): Modifier =
    this
        .focusProperties {
            onEnter = {
                if (blocked) {
                    cancelFocusChange()
                }
            }
        }
        .focusGroup()

/**
 * Traps directional D-pad focus inside an active overlay or modal dialog so focus cannot bleed out.
 */
fun Modifier.focusTrap(): Modifier =
    this
        .focusProperties {
            onExit = {
                cancelFocusChange()
            }
        }
        .focusGroup()

/**
 * Dismisses a modal dialog or drawer when tapping on its dimmed backdrop scrim without
 * adding D-pad focus stops.
 */
fun Modifier.touchBackdropDismiss(onDismiss: () -> Unit): Modifier =
    pointerInput(onDismiss) {
        detectTapGestures(onTap = { onDismiss() })
    }

/**
 * Consumes pointer taps on dialog surfaces so taps inside the card do not dismiss it.
 */
fun Modifier.consumeTouchTap(): Modifier =
    pointerInput(Unit) {
        detectTapGestures(onTap = {})
    }

/**
 * Adds explicit pointer tap / long-press handling for `androidx.tv.material3` surfaces and buttons
 * whose internal `tvClickable` modifier only dispatches D-pad key presses and not touch taps.
 */
fun Modifier.tvTouchClick(
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onTap = { onClick() },
                onLongPress = onLongClick?.let { callback -> { callback() } }
            )
        }
    }

/**
 * Returns true when the current Android [Configuration.touchscreen] reports a physical
 * touchscreen (e.g. phone, tablet, or touch monitor) rather than a non-touch TV panel.
 */
internal fun isHardwareTouchscreen(touchscreen: Int): Boolean =
    touchscreen != Configuration.TOUCHSCREEN_NOTOUCH &&
        touchscreen != Configuration.TOUCHSCREEN_UNDEFINED

/**
 * Returns true only when the device actually has a touchscreen and Android is currently in
 * touch input mode rather than hardware D-pad/keyboard mode. Prevents Compose's initial
 * touch-mode default from showing touch buttons on non-touch TV screens.
 */
@Composable
fun isTouchInputMode(): Boolean {
    val configuration = LocalConfiguration.current
    return isHardwareTouchscreen(configuration.touchscreen) &&
        LocalInputModeManager.current.inputMode == InputMode.Touch
}

/**
 * Discreet non-focusable touch overflow trigger (`⋮`) shown in touch mode so users can
 * open tile/row actions with a single tap without altering D-pad focus navigation.
 */
@Composable
fun TouchOverflowPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moreOptionsDesc = stringResource(R.string.cd_more_options)
    Box(
        modifier = modifier
            .size(36.dp)
            .testTag("touch_overflow_pill")
            .semantics(mergeDescendants = true) {
                contentDescription = moreOptionsDesc
                role = Role.Button
            }
            .pointerInput(onClick) {
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(BezelColors.BgOled.copy(alpha = 0.78f))
                .border(1.dp, BezelColors.UiBorderSubtle.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(2.6.dp)
                            .clip(CircleShape)
                            .background(BezelColors.UiTextPrimary)
                    )
                }
            }
        }
    }
}

internal enum class DpadConfirmOutcome {
    NONE,
    CLICK,
    LONG_CLICK
}

/**
 * Stateful tracker for hardware D-pad confirm keys (`DPAD_CENTER`, `ENTER`, `NUMPAD_ENTER`)
 * combining coroutine hold timing, OS key repeats, and key-up hold duration so long-press works
 * reliably across IR, HDMI-CEC, and Bluetooth remotes.
 */
internal class DpadConfirmTracker {
    var activeKeyCode: Int? = null
        private set
    private var downUptimeMs: Long = 0L
    private var longPressTriggered: Boolean = false

    fun onKeyDown(
        keyCode: Int,
        repeatCount: Int,
        isLongPressFlag: Boolean,
        nowUptimeMs: Long,
        hasLongClick: Boolean
    ): Pair<Boolean, DpadConfirmOutcome> {
        if (repeatCount == 0) {
            activeKeyCode = keyCode
            downUptimeMs = nowUptimeMs
            longPressTriggered = false
            return true to DpadConfirmOutcome.NONE
        }
        if (activeKeyCode == keyCode &&
            !longPressTriggered &&
            hasLongClick &&
            (repeatCount >= 1 || isLongPressFlag)
        ) {
            longPressTriggered = true
            return false to DpadConfirmOutcome.LONG_CLICK
        }
        return false to DpadConfirmOutcome.NONE
    }

    fun onTimerFired(keyCode: Int, hasLongClick: Boolean): DpadConfirmOutcome {
        if (activeKeyCode != keyCode || longPressTriggered || !hasLongClick) {
            return DpadConfirmOutcome.NONE
        }
        longPressTriggered = true
        return DpadConfirmOutcome.LONG_CLICK
    }

    fun onKeyUp(
        keyCode: Int,
        nativeDownTimeMs: Long,
        nativeEventTimeMs: Long,
        nowUptimeMs: Long,
        isLongPressFlag: Boolean,
        hasLongClick: Boolean,
        longPressTimeoutMs: Long
    ): DpadConfirmOutcome {
        if (activeKeyCode != keyCode) {
            return DpadConfirmOutcome.NONE
        }
        val alreadyTriggeredLong = longPressTriggered
        val nativeDurationMs = (nativeEventTimeMs - nativeDownTimeMs).coerceAtLeast(0L)
        val wallDurationMs = (nowUptimeMs - downUptimeMs).coerceAtLeast(0L)
        val elapsedMs = maxOf(nativeDurationMs, wallDurationMs)
        reset()

        if (alreadyTriggeredLong) {
            return DpadConfirmOutcome.NONE
        }
        return if (hasLongClick && (isLongPressFlag || elapsedMs >= longPressTimeoutMs)) {
            DpadConfirmOutcome.LONG_CLICK
        } else {
            DpadConfirmOutcome.CLICK
        }
    }

    fun reset() {
        activeKeyCode = null
        downUptimeMs = 0L
        longPressTriggered = false
    }
}

/**
 * Handles hardware D-pad confirm (`DPAD_CENTER`, `ENTER`, `NUMPAD_ENTER`) clicks and long presses
 * deterministically before TV/Foundation click modifiers, bypassing `repeatCount == 1` heuristics.
 */
fun Modifier.dpadConfirmWithLongPress(
    key: Any = Unit,
    enabled: Boolean = true,
    debugLabel: String = "ConfirmTarget",
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier = composed {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewConfiguration = LocalViewConfiguration.current
    val longPressTimeoutMs = remember(viewConfiguration) {
        viewConfiguration.longPressTimeoutMillis.coerceIn(320L, 420L)
    }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentEnabled by rememberUpdatedState(enabled)

    val tracker = remember(key) { DpadConfirmTracker() }
    var timerJob by remember(key) { mutableStateOf<Job?>(null) }

    fun cancelActivePress(reason: String? = null) {
        if (reason != null && tracker.activeKeyCode != null && BezelDebugLogger.isEnabled(context)) {
            BezelDebugLogger.log(
                context,
                "Key",
                "target=$debugLabel cancel($reason) key=${KeyEvent.keyCodeToString(tracker.activeKeyCode!!)}"
            )
        }
        timerJob?.cancel()
        timerJob = null
        tracker.reset()
    }

    LaunchedEffect(key, enabled, onLongClick == null) {
        if (!enabled) {
            cancelActivePress("disabled")
        } else if (onLongClick == null) {
            timerJob?.cancel()
            timerJob = null
        }
    }

    DisposableEffect(key) {
        onDispose { cancelActivePress("dispose") }
    }

    this
        .onFocusChanged { focusState ->
            if (!focusState.hasFocus) {
                cancelActivePress("focusLoss")
            }
        }
        .onPreviewKeyEvent { keyEvent ->
            val native = keyEvent.nativeKeyEvent
            val code = native.keyCode
            val isConfirm = code == KeyEvent.KEYCODE_DPAD_CENTER ||
                code == KeyEvent.KEYCODE_ENTER ||
                code == KeyEvent.KEYCODE_NUMPAD_ENTER
            if (!isConfirm) return@onPreviewKeyEvent false

            val flagLongPress = native.isLongPress ||
                (native.flags and KeyEvent.FLAG_LONG_PRESS) != 0
            val longHandler = currentOnLongClick

            when (keyEvent.type) {
                KeyEventType.KeyDown -> {
                    if (!currentEnabled) return@onPreviewKeyEvent false
                    val (shouldStartTimer, outcome) = tracker.onKeyDown(
                        keyCode = code,
                        repeatCount = native.repeatCount,
                        isLongPressFlag = flagLongPress,
                        nowUptimeMs = SystemClock.uptimeMillis(),
                        hasLongClick = longHandler != null
                    )
                    if (shouldStartTimer) {
                        timerJob?.cancel()
                        timerJob = if (longHandler != null) {
                            scope.launch {
                                delay(longPressTimeoutMs)
                                if (currentEnabled &&
                                    tracker.onTimerFired(code, currentOnLongClick != null) == DpadConfirmOutcome.LONG_CLICK
                                ) {
                                    BezelDebugLogger.log(
                                        context,
                                        "Key",
                                        "target=$debugLabel key=${KeyEvent.keyCodeToString(code)}($code) timer=${longPressTimeoutMs}ms -> LONG_CLICK"
                                    )
                                    currentOnLongClick?.invoke()
                                }
                            }
                        } else {
                            null
                        }
                    } else if (outcome == DpadConfirmOutcome.LONG_CLICK) {
                        timerJob?.cancel()
                        timerJob = null
                        BezelDebugLogger.log(
                            context,
                            "Key",
                            "target=$debugLabel key=${KeyEvent.keyCodeToString(code)}($code) repeat=${native.repeatCount} -> LONG_CLICK"
                        )
                        longHandler?.invoke()
                    }
                    true
                }
                KeyEventType.KeyUp -> {
                    val hadMatchingKey = tracker.activeKeyCode == code
                    timerJob?.cancel()
                    timerJob = null
                    val nativeDurationMs = (native.eventTime - native.downTime).coerceAtLeast(0L)
                    val outcome = tracker.onKeyUp(
                        keyCode = code,
                        nativeDownTimeMs = native.downTime,
                        nativeEventTimeMs = native.eventTime,
                        nowUptimeMs = SystemClock.uptimeMillis(),
                        isLongPressFlag = flagLongPress,
                        hasLongClick = longHandler != null,
                        longPressTimeoutMs = longPressTimeoutMs
                    )
                    if (!hadMatchingKey) {
                        BezelDebugLogger.log(
                            context,
                            "Key",
                            "target=$debugLabel key=${KeyEvent.keyCodeToString(code)}($code) staleKeyUpDropped"
                        )
                    } else if (currentEnabled) {
                        BezelDebugLogger.log(
                            context,
                            "Key",
                            "target=$debugLabel key=${KeyEvent.keyCodeToString(code)}($code) dur=${nativeDurationMs}ms flags=0x${native.flags.toString(16)} hasLong=${longHandler != null} -> $outcome"
                        )
                        when (outcome) {
                            DpadConfirmOutcome.LONG_CLICK -> longHandler?.invoke()
                            DpadConfirmOutcome.CLICK -> currentOnClick()
                            DpadConfirmOutcome.NONE -> Unit
                        }
                    }
                    true
                }
                else -> false
            }
        }
}
