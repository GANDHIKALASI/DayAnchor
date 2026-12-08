package com.dayanchor.app.domain.policy

/**
 * Pure, deterministic state transitions for Countdown, Stopwatch, Pomodoro, and Strict Mode.
 */
object FocusTimerEngine {

    fun startCountdown(
        id: String,
        subject: String,
        durationMinutes: Int,
        strictMode: Boolean,
        nowEpochMs: Long,
        monotonicNowMs: Long,
    ): FocusSession {
        val plannedSec = durationMinutes.coerceAtLeast(1) * 60
        return FocusSession(
            id = id,
            mode = FocusMode.COUNTDOWN,
            state = FocusSessionState.RUNNING,
            subjectTag = subject,
            plannedDurationSec = plannedSec,
            elapsedSec = 0,
            startedAtEpochMs = nowEpochMs,
            monotonicStartMs = monotonicNowMs,
            strictMode = strictMode,
            strictEndEpochMs = if (strictMode) nowEpochMs + plannedSec * 1_000L else null,
        )
    }

    fun startStopwatch(
        id: String,
        subject: String,
        strictMode: Boolean,
        nowEpochMs: Long,
        monotonicNowMs: Long,
    ): FocusSession = FocusSession(
        id = id,
        mode = FocusMode.STOPWATCH,
        state = FocusSessionState.RUNNING,
        subjectTag = subject,
        plannedDurationSec = 0,
        elapsedSec = 0,
        startedAtEpochMs = nowEpochMs,
        monotonicStartMs = monotonicNowMs,
        strictMode = strictMode,
        strictEndEpochMs = null,
    )

    fun startPomodoro(
        id: String,
        subject: String,
        config: PomodoroConfig,
        strictMode: Boolean,
        nowEpochMs: Long,
        monotonicNowMs: Long,
    ): FocusSession {
        val focusSec = config.focusMinutes.coerceAtLeast(1) * 60
        return FocusSession(
            id = id,
            mode = FocusMode.POMODORO,
            state = FocusSessionState.RUNNING,
            subjectTag = subject,
            plannedDurationSec = focusSec,
            elapsedSec = 0,
            startedAtEpochMs = nowEpochMs,
            monotonicStartMs = monotonicNowMs,
            strictMode = strictMode,
            strictEndEpochMs = if (strictMode) nowEpochMs + focusSec * 1_000L else null,
            pomodoroPhase = PomodoroPhase.FOCUS,
            currentRound = 1,
            pomodoroConfig = config,
        )
    }

    /**
     * Advances a running session by 1 second, handling Pomodoro round/break transitions.
     * Returns the updated session and whether a focus phase just completed (to record history).
     */
    fun tickOneSecond(
        session: FocusSession,
        nowEpochMs: Long,
    ): Pair<FocusSession, Boolean> {
        if (session.state != FocusSessionState.RUNNING) return session to false

        if (session.mode == FocusMode.STOPWATCH) {
            return session.copy(elapsedSec = session.elapsedSec + 1) to false
        }

        val nextElapsed = session.elapsedSec + 1
        if (nextElapsed < session.plannedDurationSec) {
            return session.copy(elapsedSec = nextElapsed) to false
        }

        if (session.mode == FocusMode.COUNTDOWN) {
            return session.copy(
                elapsedSec = session.plannedDurationSec,
                state = FocusSessionState.COMPLETED,
            ) to true
        }

        // Pomodoro phase transition
        val cfg = session.pomodoroConfig
        return when (session.pomodoroPhase) {
            PomodoroPhase.FOCUS -> {
                val isLongBreak = session.currentRound >= cfg.roundsBeforeLongBreak
                val nextPhase = if (isLongBreak) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                val nextDurSec = if (isLongBreak) {
                    cfg.longBreakMinutes.coerceAtLeast(1) * 60
                } else {
                    cfg.shortBreakMinutes.coerceAtLeast(1) * 60
                }
                session.copy(
                    pomodoroPhase = nextPhase,
                    plannedDurationSec = nextDurSec,
                    elapsedSec = 0,
                    strictEndEpochMs = null, // Break relaxes focus lock until next focus round
                ) to true
            }
            PomodoroPhase.SHORT_BREAK -> {
                val nextRound = session.currentRound + 1
                val nextDurSec = cfg.focusMinutes.coerceAtLeast(1) * 60
                session.copy(
                    pomodoroPhase = PomodoroPhase.FOCUS,
                    currentRound = nextRound,
                    plannedDurationSec = nextDurSec,
                    elapsedSec = 0,
                    strictEndEpochMs = if (session.strictMode) nowEpochMs + nextDurSec * 1_000L else null,
                ) to false
            }
            PomodoroPhase.LONG_BREAK -> {
                session.copy(
                    elapsedSec = session.plannedDurationSec,
                    state = FocusSessionState.COMPLETED,
                ) to false
            }
        }
    }
}

