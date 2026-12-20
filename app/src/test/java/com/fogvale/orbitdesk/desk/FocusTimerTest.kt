package com.fogvale.orbitdesk.desk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerTest {
    private val t0 = 1_000_000L

    @Test fun countsOnlyWhileRunning() {
        val t = FocusTimer(totalSeconds = 90)
        assertEquals(90, t.remainingSeconds(t0 + 5_000))
        val started = t.start(t0)
        assertEquals(90, started.remainingSeconds(t0))
        assertEquals(89, started.remainingSeconds(t0 + 1_000))
        assertEquals("01:29", started.label(t0 + 1_000))
    }

    @Test fun keepsCountingWithoutTicks() {
        // The Timer window may be closed: no frames, yet the countdown advances with the clock.
        val started = FocusTimer(totalSeconds = 25 * 60).start(t0)
        assertEquals(15 * 60, started.remainingSeconds(t0 + 10 * 60_000))
        assertTrue(started.running(t0 + 10 * 60_000))
    }

    @Test fun partialSecondsRoundUp() {
        val started = FocusTimer(totalSeconds = 10).start(t0)
        assertEquals(10, started.remainingSeconds(t0 + 1))
        assertEquals(1, started.remainingSeconds(t0 + 9_999))
        assertEquals(0, started.remainingSeconds(t0 + 10_000))
    }

    @Test fun stopsAtZeroAndCannotRestartUntilReset() {
        val started = FocusTimer(totalSeconds = 1).start(t0)
        val later = t0 + 60_000
        assertTrue(started.finished(later))
        assertFalse(started.running(later))
        assertEquals(0, started.remainingSeconds(later))
        val paused = started.pause(later)
        assertEquals(paused, paused.start(later))
        assertEquals(FocusTimer(totalSeconds = 1), started.reset())
    }

    @Test fun pauseKeepsRemainingTimeAndResumes() {
        val paused = FocusTimer(totalSeconds = 10).start(t0).pause(t0 + 1_000)
        assertFalse(paused.running(t0 + 60_000))
        assertEquals(9, paused.remainingSeconds(t0 + 60_000))
        val resumed = paused.start(t0 + 60_000)
        assertEquals(7, resumed.remainingSeconds(t0 + 62_000))
    }

    @Test fun startWhileRunningKeepsEndTime() {
        val started = FocusTimer(totalSeconds = 10).start(t0)
        assertEquals(started, started.start(t0 + 3_000))
    }

    @Test fun encodedStateSurvivesARestart() {
        val running = FocusTimer(totalSeconds = 10).start(t0)
        assertEquals(running, FocusTimer.decode(running.encode()))
        val paused = running.pause(t0 + 4_000)
        assertEquals(paused, FocusTimer.decode(paused.encode()))
        // A timer started before the restart has kept counting by the time it is read back.
        assertEquals(3, FocusTimer.decode(running.encode()).remainingSeconds(t0 + 7_000))
    }

    @Test fun malformedSavedStateGivesAFreshTimer() {
        for (raw in listOf(null, "", "garbage", "10,11,", "0,0,", "10,5,abc", "10,5")) {
            assertEquals(raw, FocusTimer(), FocusTimer.decode(raw))
        }
    }

    @Test fun expiredTimerResetsToIdleAcrossRestart() {
        val running = FocusTimer(totalSeconds = 60).start(t0)
        assertFalse(running.isIdle)
        val afterExpiry = t0 + 120_000L
        val restored = FocusTimer.decode(running.encode(), nowMillis = afterExpiry)
        assertEquals(FocusTimer(totalSeconds = 60), restored)
        assertTrue(restored.isIdle)
        assertFalse(restored.finished(afterExpiry))

        val pausedAtZero = running.pause(afterExpiry)
        assertEquals(FocusTimer(totalSeconds = 60), FocusTimer.decode(pausedAtZero.encode(), nowMillis = afterExpiry))

        val stillRunning = FocusTimer.decode(running.encode(), nowMillis = t0 + 20_000L)
        assertEquals(40, stillRunning.remainingSeconds(t0 + 20_000L))
        assertFalse(stillRunning.isIdle)
    }

    @Test fun farPastOrCorruptEndsAtClampsWithoutIntOverflowAndResetsOnReconcile() {
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000
        val farPast = FocusTimer(totalSeconds = 25 * 60, endsAtMillis = t0 - thirtyDaysMillis)
        assertEquals(0, farPast.remainingSeconds(t0))
        assertTrue(farPast.finished(t0))
        assertEquals(FocusTimer(totalSeconds = 25 * 60), farPast.reconcile(t0))

        val minLong = FocusTimer(totalSeconds = 25 * 60, endsAtMillis = Long.MIN_VALUE)
        assertEquals(0, minLong.remainingSeconds(t0))
        assertEquals(FocusTimer(totalSeconds = 25 * 60), FocusTimer.decode(minLong.encode(), nowMillis = t0))

        val maxLong = FocusTimer(totalSeconds = 25 * 60, endsAtMillis = Long.MAX_VALUE)
        assertEquals(25 * 60, maxLong.remainingSeconds(t0))
        assertEquals(25 * 60, maxLong.remainingSeconds(-10L))
        assertEquals(FocusTimer(totalSeconds = 25 * 60), FocusTimer.decode(maxLong.encode(), nowMillis = t0))

        val farFuture = FocusTimer(totalSeconds = 60, endsAtMillis = t0 + 10 * 60_000L)
        assertEquals(60, farFuture.remainingSeconds(t0))
        assertEquals(FocusTimer(totalSeconds = 60), FocusTimer.decode(farFuture.encode(), nowMillis = t0))
    }
}
