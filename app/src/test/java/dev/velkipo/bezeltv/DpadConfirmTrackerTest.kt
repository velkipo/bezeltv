package dev.velkipo.bezeltv

import android.view.KeyEvent
import dev.velkipo.bezeltv.ui.theme.DpadConfirmOutcome
import dev.velkipo.bezeltv.ui.theme.DpadConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DpadConfirmTrackerTest {

    @Test
    fun shortPressTriggersClickOnKeyUp() {
        val tracker = DpadConfirmTracker()
        val (startTimer, downOutcome) = tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            repeatCount = 0,
            isLongPressFlag = false,
            nowUptimeMs = 1_000L,
            hasLongClick = true
        )
        assertTrue(startTimer)
        assertEquals(DpadConfirmOutcome.NONE, downOutcome)

        val upOutcome = tracker.onKeyUp(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            nativeDownTimeMs = 1_000L,
            nativeEventTimeMs = 1_140L,
            nowUptimeMs = 1_140L,
            isLongPressFlag = false,
            hasLongClick = true,
            longPressTimeoutMs = 400L
        )
        assertEquals(DpadConfirmOutcome.CLICK, upOutcome)
        assertNull(tracker.activeKeyCode)
    }

    @Test
    fun holdTimerFiresLongClickOnceAndSuppressesSubsequentKeyUp() {
        val tracker = DpadConfirmTracker()
        tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            repeatCount = 0,
            isLongPressFlag = false,
            nowUptimeMs = 1_000L,
            hasLongClick = true
        )

        assertEquals(
            DpadConfirmOutcome.LONG_CLICK,
            tracker.onTimerFired(KeyEvent.KEYCODE_DPAD_CENTER, hasLongClick = true)
        )
        assertEquals(
            DpadConfirmOutcome.NONE,
            tracker.onTimerFired(KeyEvent.KEYCODE_DPAD_CENTER, hasLongClick = true)
        )

        val (_, repeatOutcome) = tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            repeatCount = 1,
            isLongPressFlag = true,
            nowUptimeMs = 1_500L,
            hasLongClick = true
        )
        assertEquals(DpadConfirmOutcome.NONE, repeatOutcome)

        assertEquals(
            DpadConfirmOutcome.NONE,
            tracker.onKeyUp(
                keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
                nativeDownTimeMs = 1_000L,
                nativeEventTimeMs = 1_650L,
                nowUptimeMs = 1_650L,
                isLongPressFlag = false,
                hasLongClick = true,
                longPressTimeoutMs = 400L
            )
        )
    }

    @Test
    fun slowReleaseWithoutRepeatsOrTimerTriggersLongClickInsteadOfClick() {
        val tracker = DpadConfirmTracker()
        tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_ENTER,
            repeatCount = 0,
            isLongPressFlag = false,
            nowUptimeMs = 2_000L,
            hasLongClick = true
        )

        val upOutcome = tracker.onKeyUp(
            keyCode = KeyEvent.KEYCODE_ENTER,
            nativeDownTimeMs = 2_000L,
            nativeEventTimeMs = 2_450L,
            nowUptimeMs = 2_450L,
            isLongPressFlag = false,
            hasLongClick = true,
            longPressTimeoutMs = 400L
        )
        assertEquals(DpadConfirmOutcome.LONG_CLICK, upOutcome)
    }

    @Test
    fun hardwareRepeatBeforeTimerTriggersLongClickOnce() {
        val tracker = DpadConfirmTracker()
        tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            repeatCount = 0,
            isLongPressFlag = false,
            nowUptimeMs = 3_000L,
            hasLongClick = true
        )

        val (startTimerOnRepeat, repeatOutcome) = tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            repeatCount = 1,
            isLongPressFlag = false,
            nowUptimeMs = 3_350L,
            hasLongClick = true
        )
        assertFalse(startTimerOnRepeat)
        assertEquals(DpadConfirmOutcome.LONG_CLICK, repeatOutcome)
        assertEquals(
            DpadConfirmOutcome.NONE,
            tracker.onTimerFired(KeyEvent.KEYCODE_DPAD_CENTER, hasLongClick = true)
        )
    }

    @Test
    fun staleKeyUpWithoutPriorKeyDownOrAfterResetIsIgnored() {
        val tracker = DpadConfirmTracker()
        assertEquals(
            DpadConfirmOutcome.NONE,
            tracker.onKeyUp(
                keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
                nativeDownTimeMs = 100L,
                nativeEventTimeMs = 200L,
                nowUptimeMs = 200L,
                isLongPressFlag = false,
                hasLongClick = true,
                longPressTimeoutMs = 400L
            )
        )

        tracker.onKeyDown(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            repeatCount = 0,
            isLongPressFlag = false,
            nowUptimeMs = 4_000L,
            hasLongClick = true
        )
        tracker.reset()

        assertEquals(
            DpadConfirmOutcome.NONE,
            tracker.onKeyUp(
                keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
                nativeDownTimeMs = 4_000L,
                nativeEventTimeMs = 4_100L,
                nowUptimeMs = 4_100L,
                isLongPressFlag = false,
                hasLongClick = true,
                longPressTimeoutMs = 400L
            )
        )
    }
}
