package app.still.focus

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deterministic decision tests: no service, permission grant, or real phone is involved. */
class CheckInPolicyTest {
    private val now = 1_800_000L
    private fun allowed(
        options: CheckInOptions = CheckInOptions(enabled = true),
        at: Long = now,
        lastShown: Long = 0L,
        locked: Boolean = false,
        interactive: Boolean = true,
        callActive: Boolean = false,
        mainForeground: Boolean = false,
        hasPendingTasks: Boolean = true,
    ) = CheckInPolicy.shouldShow(options, at, lastShown, locked, interactive, callActive, mainForeground, hasPendingTasks)

    @Test fun checkInsAreOffUntilTheUserExplicitlyEnablesThem() {
        assertFalse(allowed(options = CheckInOptions()))
        assertFalse(allowed(options = CheckInOptions(enabled = false, intervalMinutes = 0)))
    }

    @Test fun everyUnlockDoesNotApplyAnArtificialCooldown() {
        assertTrue(allowed(lastShown = now))
        assertTrue(allowed(lastShown = now - 1))
    }

    @Test fun firstUnlockIsEligibleWithoutWaitingTheConfiguredInterval() {
        assertTrue(allowed(options = CheckInOptions(enabled = true, intervalMinutes = 30), at = 10_000L))
    }

    @Test fun fifteenMinuteCooldownIncludesItsBoundary() {
        val options = CheckInOptions(enabled = true, intervalMinutes = 15)
        assertFalse(allowed(options, lastShown = now - 15 * 60_000L + 1))
        assertTrue(allowed(options, lastShown = now - 15 * 60_000L))
    }

    @Test fun thirtyMinuteCooldownIsNotTreatedAsFifteenMinutes() {
        val options = CheckInOptions(enabled = true, intervalMinutes = 30)
        assertFalse(allowed(options, at = now + 30 * 60_000L - 1, lastShown = now))
        assertTrue(allowed(options, at = now + 30 * 60_000L, lastShown = now))
    }

    @Test fun snoozeSuppressesEveryUnlockModeUntilItsBoundary() {
        val options = CheckInOptions(enabled = true, intervalMinutes = 0, snoozedUntil = now + 900_000L)
        assertFalse(allowed(options, at = now + 899_999L))
        assertTrue(allowed(options, at = now + 900_000L))
    }

    @Test fun lockedOrSleepingPhonesDoNotGetAnOverlay() {
        assertFalse(allowed(locked = true))
        assertFalse(allowed(interactive = false))
        assertFalse(allowed(locked = true, interactive = false))
    }

    @Test fun callsSuppressTheCheckInEvenWhenOtherConditionsAllowIt() {
        assertFalse(allowed(callActive = true))
    }

    @Test fun theMainAppDoesNotGetCoveredByItsOwnUnlockOverlay() {
        assertFalse(allowed(mainForeground = true))
    }

    @Test fun anEmptyOrFullyCompletedListDoesNotCreateAnInterruption() {
        assertFalse(allowed(hasPendingTasks = false))
    }

    @Test fun snoozeExpiryDoesNotOverrideTheUserTurningTheFeatureOff() {
        assertFalse(allowed(CheckInOptions(enabled = false, snoozedUntil = now - 1)))
    }

    @Test fun elapsedCooldownDoesNotOverrideAnActiveCallOrLock() {
        val options = CheckInOptions(enabled = true, intervalMinutes = 15)
        assertFalse(allowed(options, lastShown = 1L, callActive = true))
        assertFalse(allowed(options, lastShown = 1L, locked = true))
    }

    @Test fun movingTheWallClockBackwardDoesNotSuppressTheListIndefinitely() {
        val options = CheckInOptions(enabled = true, intervalMinutes = 30)
        assertTrue(allowed(options, lastShown = now + 3_600_000L))
    }
}
