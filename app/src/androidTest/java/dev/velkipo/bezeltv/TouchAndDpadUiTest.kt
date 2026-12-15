package dev.velkipo.bezeltv

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.inputs.TvInputConnectionState
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputKind
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.home.AppTileCard
import dev.velkipo.bezeltv.ui.inputs.InputTileCard
import dev.velkipo.bezeltv.ui.inputs.InputsOverlay
import dev.velkipo.bezeltv.ui.library.AppLibraryOverlay
import dev.velkipo.bezeltv.ui.settings.SettingsOverlay
import dev.velkipo.bezeltv.ui.theme.BezelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies separation between touch-screen controls and non-touch TV D-pad hints across BezelTV UI.
 */
@RunWith(AndroidJUnit4::class)
class TouchAndDpadUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeInputModeManager(initialMode: InputMode) : InputModeManager {
        override var inputMode by mutableStateOf(initialMode)

        @ExperimentalComposeUiApi
        override fun requestInputMode(inputMode: InputMode): Boolean {
            this.inputMode = inputMode
            return true
        }
    }

    @Composable
    private fun WithScreenMode(
        touchscreen: Int,
        inputMode: InputMode,
        content: @Composable () -> Unit
    ) {
        val baseConfig = LocalConfiguration.current
        val overrideConfig = Configuration(baseConfig).apply {
            this.touchscreen = touchscreen
        }
        val modeManager = FakeInputModeManager(inputMode)
        CompositionLocalProvider(
            LocalConfiguration provides overrideConfig,
            LocalInputModeManager provides modeManager
        ) {
            BezelTheme {
                content()
            }
        }
    }

    private fun sampleApp() = InstalledApp(
        packageName = "dev.velkipo.sample",
        activityName = "dev.velkipo.sample.MainActivity",
        label = "Sample App",
        isLeanback = true
    )

    private fun sampleInput() = TvInputItem(
        id = "hdmi1",
        label = "HDMI 1",
        kind = TvInputKind.HDMI,
        connectionState = TvInputConnectionState.CONNECTED,
        isPassthrough = true,
        packageName = null
    )

    @Test
    fun appTileShowsTouchControlsOnlyOnTouchscreensAndRespondsToTaps() {
        var opened = 0
        var menuOpened = 0
        var movedLeft = 0
        var movedRight = 0
        var exited = 0
        var isTouch by mutableStateOf(true)
        var isReordering by mutableStateOf(false)

        composeRule.setContent {
            val context = LocalContext.current
            WithScreenMode(
                touchscreen = if (isTouch) Configuration.TOUCHSCREEN_FINGER else Configuration.TOUCHSCREEN_NOTOUCH,
                inputMode = InputMode.Touch
            ) {
                Box(modifier = Modifier.size(width = 320.dp, height = 180.dp)) {
                    AppTileCard(
                        app = sampleApp(),
                        displayLabel = "Sample App",
                        customBannerFile = null,
                        artLoader = AppArtLoader(context),
                        isReordering = isReordering,
                        onOpen = { opened++ },
                        onMenu = { menuOpened++ },
                        onMoveLeft = { movedLeft++ },
                        onMoveRight = { movedRight++ },
                        onExitReorder = { exited++ }
                    )
                }
            }
        }

        // Touch screen idle: overflow pill visible and clickable; tile body tap launches app.
        composeRule.onNodeWithTag("touch_overflow_pill").assertIsDisplayed().performTouchInput { click() }
        assertEquals(1, menuOpened)
        composeRule.onNodeWithContentDescription("Sample App").performTouchInput { click() }
        assertEquals(1, opened)

        // Touch screen reorder: ◀ / ✓ / ▶ visible and clickable; overflow pill hidden.
        composeRule.runOnUiThread { isReordering = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("touch_overflow_pill").assertDoesNotExist()
        composeRule.onNodeWithText("◀").assertIsDisplayed().performTouchInput { click() }
        composeRule.onNodeWithText("▶").assertIsDisplayed().performTouchInput { click() }
        composeRule.onNodeWithText("✓").assertIsDisplayed().performTouchInput { click() }
        assertEquals(1, movedLeft)
        assertEquals(1, movedRight)
        assertEquals(1, exited)

        // Non-touch TV panel even in initial Touch InputMode: zero touch-only buttons shown.
        composeRule.runOnUiThread { isTouch = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("◀").assertDoesNotExist()
        composeRule.onNodeWithText("✓").assertDoesNotExist()
        composeRule.onNodeWithText("▶").assertDoesNotExist()
        composeRule.runOnUiThread { isReordering = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("touch_overflow_pill").assertDoesNotExist()
    }

    @Test
    fun inputTileShowsOverflowPillOnlyOnTouchscreen() {
        var customized = 0
        var isTouch by mutableStateOf(true)

        composeRule.setContent {
            val context = LocalContext.current
            WithScreenMode(
                touchscreen = if (isTouch) Configuration.TOUCHSCREEN_FINGER else Configuration.TOUCHSCREEN_NOTOUCH,
                inputMode = InputMode.Touch
            ) {
                Box(modifier = Modifier.size(width = 320.dp, height = 180.dp)) {
                    InputTileCard(
                        input = sampleInput(),
                        displayLabel = "HDMI 1",
                        preset = InputPreset.CONSOLE,
                        customBannerFile = null,
                        artLoader = AppArtLoader(context),
                        onOpen = {},
                        onCustomize = { customized++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("touch_overflow_pill").assertIsDisplayed().performTouchInput { click() }
        assertEquals(1, customized)

        composeRule.runOnUiThread { isTouch = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("touch_overflow_pill").assertDoesNotExist()
    }

    @Test
    fun appLibraryHidesDpadGuideOnTouchscreenAndHidesOverflowOnTv() {
        var isTouch by mutableStateOf(true)
        var dismissed = false

        composeRule.setContent {
            val context = LocalContext.current
            WithScreenMode(
                touchscreen = if (isTouch) Configuration.TOUCHSCREEN_FINGER else Configuration.TOUCHSCREEN_NOTOUCH,
                inputMode = if (isTouch) InputMode.Touch else InputMode.Keyboard
            ) {
                AppLibraryOverlay(
                    installedApps = listOf(sampleApp()),
                    settings = LauncherSettings(),
                    artLoader = AppArtLoader(context),
                    customArtManager = CustomArtManager(context),
                    onOpenApp = {},
                    onCustomizeApp = {},
                    onTogglePin = {},
                    onOpenAppInfo = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("touch_overflow_pill").assertIsDisplayed()
        composeRule.onNodeWithText("OK: Open • Hold OK: Options").assertDoesNotExist()

        composeRule.runOnUiThread { isTouch = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("touch_overflow_pill").assertDoesNotExist()
        composeRule.onNodeWithText("OK: Open • Hold OK: Options").assertIsDisplayed()

        composeRule.onNodeWithText("Close").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun inputsOverlayHidesDpadGuideOnTouchscreenAndHidesOverflowOnTv() {
        var isTouch by mutableStateOf(true)
        var customized = 0

        composeRule.setContent {
            WithScreenMode(
                touchscreen = if (isTouch) Configuration.TOUCHSCREEN_FINGER else Configuration.TOUCHSCREEN_NOTOUCH,
                inputMode = if (isTouch) InputMode.Touch else InputMode.Keyboard
            ) {
                InputsOverlay(
                    allInputs = listOf(sampleInput()),
                    settings = LauncherSettings(),
                    onSelectInput = {},
                    onCustomizeInput = { customized++ },
                    onOpenSystemSwitcher = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("touch_overflow_pill").assertIsDisplayed().performTouchInput { click() }
        assertEquals(1, customized)
        composeRule.onNodeWithText("OK: Open • Hold OK: Customize").assertDoesNotExist()

        composeRule.runOnUiThread { isTouch = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("touch_overflow_pill").assertDoesNotExist()
        composeRule.onNodeWithText("OK: Open • Hold OK: Customize").assertIsDisplayed()
    }

    @Test
    fun settingsOverlayHidesRemoteArrowsHintOnTouchscreenAndSwitchesTabsByTap() {
        var isTouch by mutableStateOf(true)

        composeRule.setContent {
            WithScreenMode(
                touchscreen = if (isTouch) Configuration.TOUCHSCREEN_FINGER else Configuration.TOUCHSCREEN_NOTOUCH,
                inputMode = if (isTouch) InputMode.Touch else InputMode.Keyboard
            ) {
                SettingsOverlay(
                    settings = LauncherSettings(),
                    currentLocaleTag = "",
                    wallpaperBitmap = null,
                    availableWallpapers = emptyList(),
                    homeAppsCount = 4,
                    tvInputsCount = 1,
                    helperVerified = false,
                    helperServiceRunning = false,
                    helperVersionName = null,
                    onStartReorder = {},
                    onSetColumns = {},
                    onSetLibraryColumns = {},
                    onSetClockFormat = {},
                    onSetLocaleTag = {},
                    onSetFocusFirstApp = {},
                    onSetShowNetworkButton = {},
                    onSetShowInputsButton = {},
                    onSetShowInputsOnHome = {},
                    onOpenCustomizeApps = {},
                    onOpenCustomizeInputs = {},
                    onOpenHelperSettings = {},
                    onPickWallpaper = {},
                    onSelectWallpaper = {},
                    onImportZipPack = {},
                    onOpenDefaultHome = {},
                    onResetSettings = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Move Home tiles freely with directional arrows").assertDoesNotExist()
        composeRule.onNodeWithText("Appearance").performClick()
        composeRule.onNodeWithText("Top bar buttons").assertIsDisplayed()
        composeRule.onNodeWithText("Home").performClick()

        composeRule.runOnUiThread { isTouch = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Move Home tiles freely with directional arrows").assertIsDisplayed()
    }
}
