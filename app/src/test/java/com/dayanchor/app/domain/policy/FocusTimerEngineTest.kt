package com.dayanchor.app.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerEngineTest {

    @Test
    fun countdownCompletesAtPlannedDurationAndRecordsFocus() {
        var session = FocusTimerEngine.startCountdown(
            id = "s1",
            subject = "Math",
            durationMinutes = 1,
            strictMode = true,
            nowEpochMs = 1_000L,
            monotonicNowMs = 100L,
        )
        assertTrue(session.isStrictLockedNow)
        assertTrue(session.isFocusProtectionActive)
        assertNotNull(session.strictEndEpochMs)

        var recorded = false
        repeat(60) {
            val (next, didCompleteFocus) = FocusTimerEngine.tickOneSecond(session, 1_000L + (it + 1) * 1_000L)
            session = next
            if (didCompleteFocus) recorded = true
        }
        assertTrue(recorded)
        assertEquals(FocusSessionState.COMPLETED, session.state)
        assertFalse(session.isStrictLockedNow)
    }

    @Test
    fun pomodoroTransitionsThroughFocusShortBreakNextRoundAndLongBreak() {
        val config = PomodoroConfig(
            focusMinutes = 1,
            shortBreakMinutes = 1,
            longBreakMinutes = 1,
            roundsBeforeLongBreak = 2,
        )
        var session = FocusTimerEngine.startPomodoro(
            id = "p1",
            subject = "Coding",
            config = config,
            strictMode = true,
            nowEpochMs = 0L,
            monotonicNowMs = 0L,
        )
        assertEquals(PomodoroPhase.FOCUS, session.pomodoroPhase)
        assertEquals(1, session.currentRound)
        assertTrue(session.isFocusProtectionActive)

        // Finish Round 1 Focus -> transitions to SHORT_BREAK
        repeat(60) {
            session = FocusTimerEngine.tickOneSecond(session, (it + 1) * 1_000L).first
        }
        assertEquals(PomodoroPhase.SHORT_BREAK, session.pomodoroPhase)
        assertFalse(session.isFocusProtectionActive) // Break relaxes focus-only blocking
        assertNull(session.strictEndEpochMs)

        // Finish SHORT_BREAK -> transitions to Round 2 FOCUS
        repeat(60) {
            session = FocusTimerEngine.tickOneSecond(session, 60_000L + (it + 1) * 1_000L).first
        }
        assertEquals(PomodoroPhase.FOCUS, session.pomodoroPhase)
        assertEquals(2, session.currentRound)
        assertTrue(session.isFocusProtectionActive)

        // Finish Round 2 Focus -> transitions to LONG_BREAK
        repeat(60) {
            session = FocusTimerEngine.tickOneSecond(session, 120_000L + (it + 1) * 1_000L).first
        }
        assertEquals(PomodoroPhase.LONG_BREAK, session.pomodoroPhase)

        // Finish LONG_BREAK -> COMPLETED
        repeat(60) {
            session = FocusTimerEngine.tickOneSecond(session, 180_000L + (it + 1) * 1_000L).first
        }
        assertEquals(FocusSessionState.COMPLETED, session.state)
    }

    @Test
    fun stopwatchCountsUpWithoutAutoCompleting() {
        var session = FocusTimerEngine.startStopwatch(
            id = "sw1",
            subject = "Reading",
            strictMode = false,
            nowEpochMs = 0L,
            monotonicNowMs = 0L,
        )
        repeat(75) {
            session = FocusTimerEngine.tickOneSecond(session, (it + 1) * 1_000L).first
        }
        assertEquals(FocusSessionState.RUNNING, session.state)
        assertEquals(75, session.elapsedSec)
        assertTrue(session.isFocusProtectionActive)
    }
}

