package dev.velkipo.bezeltv

import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.isHardwareTouchscreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that Compose theme tokens strictly match the official BezelTV brand specification.
 */
class BezelColorsTest {

    @Test
    fun brandColorTokensMatchOfficialPalette() {
        assertEquals(0xFF000000.toInt(), BezelColors.BgOled.toArgb())
        assertEquals(0xFF0E0F12.toInt(), BezelColors.SurfaceTheme.toArgb())
        assertEquals(0xFF222222.toInt(), BezelColors.SurfaceMatteCarbon.toArgb())
        assertEquals(0xFF3A3A3A.toInt(), BezelColors.ChassisGraphite.toArgb())
        assertEquals(0xFF525252.toInt(), BezelColors.ChassisOutline.toArgb())
        assertEquals(0xFF3E3E3E.toInt(), BezelColors.StandNeck.toArgb())
        assertEquals(0xFF484848.toInt(), BezelColors.StandBase.toArgb())
        assertEquals(0xFFE0E0E0.toInt(), BezelColors.TextPrimary.toArgb())
        assertEquals(0xFF9E9E9E.toInt(), BezelColors.TextSecondary.toArgb())
        assertEquals(0xFFFFFFFF.toInt(), BezelColors.LightSurface.toArgb())
        assertEquals(0xFF181818.toInt(), BezelColors.LightInk.toArgb())
        assertEquals(0xFFD91E18.toInt(), BezelColors.LightLed.toArgb())
        assertEquals(0xFFFF2A2A.toInt(), BezelColors.LedCore.toArgb())
        assertEquals(0xFFE51C23.toInt(), BezelColors.LedHalo.toArgb())
    }

    @Test
    fun launcherUiTokensMatchMutedCrimsonOledPalette() {
        assertEquals(0xFF000000.toInt(), BezelColors.UiBgOled.toArgb())
        assertEquals(0xFF0E0F12.toInt(), BezelColors.UiBgTheme.toArgb())
        assertEquals(0xFF161920.toInt(), BezelColors.UiSurfaceCard.toArgb())
        assertEquals(0xFF1E222B.toInt(), BezelColors.UiSurfaceElevated.toArgb())
        assertEquals(0xFF262B36.toInt(), BezelColors.UiBorderSubtle.toArgb())
        assertEquals(0xFFE0E0E0.toInt(), BezelColors.UiTextPrimary.toArgb())
        assertEquals(0xFF8F96A3.toInt(), BezelColors.UiTextSecondary.toArgb())
        assertEquals(0xFF5F6673.toInt(), BezelColors.UiTextMuted.toArgb())
        assertEquals(0xFFD17777.toInt(), BezelColors.UiAccent.toArgb())
        assertEquals(0xFF140909.toInt(), BezelColors.UiOnAccent.toArgb())
        assertEquals(0xFFD17777.toInt(), BezelColors.UiAccentFocusRing.toArgb())
        assertEquals(0xFF27181A.toInt(), BezelColors.UiAccentContainer.toArgb())
        assertEquals(0xFFEED6D6.toInt(), BezelColors.UiOnAccentContainer.toArgb())
        assertEquals(0xFF874E51.toInt(), BezelColors.UiAccentMuted.toArgb())
        assertEquals(0xFF6EBF9B.toInt(), BezelColors.UiStatusOk.toArgb())
        assertEquals(0xFFD6A656.toInt(), BezelColors.UiStatusWarn.toArgb())
        assertEquals(0xFFD46A6A.toInt(), BezelColors.UiStatusError.toArgb())
    }

    @Test
    fun hardwareTouchscreenDetectionSeparatesNonTouchTvPanels() {
        assertFalse(isHardwareTouchscreen(Configuration.TOUCHSCREEN_NOTOUCH))
        assertFalse(isHardwareTouchscreen(Configuration.TOUCHSCREEN_UNDEFINED))
        assertTrue(isHardwareTouchscreen(Configuration.TOUCHSCREEN_FINGER))
        assertTrue(isHardwareTouchscreen(Configuration.TOUCHSCREEN_STYLUS))
    }
}
