package com.noir.pomodoro.timer

import com.noir.pomodoro.data.PersistedTimerState
import com.noir.pomodoro.data.PomodoroPhase
import com.noir.pomodoro.data.StudySession

enum class PhaseTransition {
    WORK_COMPLETED,
    BREAK_COMPLETED
}

data class AdvanceResult(
    val state: PersistedTimerState,
    val newSessions: List<StudySession>,
    val transitions: List<PhaseTransition>
)

object PomodoroEngine {
    const val MIN_PARTIAL_RECORD_SECONDS = 60L

    /**
     * Prevents runaway loops if a device clock jumps far ahead (e.g., years).
     */
    private const val MAX_TRANSITIONS_PER_SYNC = 48

    fun start(state: PersistedTimerState, nowMs: Long): PersistedTimerState {
        if (state.isRunning) return state
        val remaining = state.remainingMs.coerceIn(1_000L, state.phase.durationMs)
        val startedAt = if (state.phaseStartedAtMs > 0L && state.hasStartedCycle) {
            state.phaseStartedAtMs
        } else {
            nowMs - (state.phase.durationMs - remaining)
        }
        return state.copy(
            isRunning = true,
            remainingMs = remaining,
            phaseStartedAtMs = startedAt,
            phaseEndAtMs = nowMs + remaining,
            hasStartedCycle = true
        )
    }

    fun pause(state: PersistedTimerState, nowMs: Long): AdvanceResult {
        if (!state.isRunning) {
            return AdvanceResult(state, emptyList(), emptyList())
        }
        val synced = advance(state, nowMs)
        val remaining = (synced.state.phaseEndAtMs - nowMs).coerceIn(0L, synced.state.phase.durationMs)
        return synced.copy(
            state = synced.state.copy(
                isRunning = false,
                remainingMs = remaining,
                phaseEndAtMs = 0L
            )
        )
    }

    /**
     * Resets the timer back to a fresh 20-minute Work phase.
     * Any unrecorded Work time >= 60s is saved as a partial session so genuine study time is kept.
     */
    fun reset(state: PersistedTimerState, nowMs: Long): Pair<PersistedTimerState, StudySession?> {
        val synced = if (state.isRunning) advance(state, nowMs).state else state
        val partialSession = buildPartialSessionIfEligible(synced, nowMs)
        val freshState = PersistedTimerState(
            phase = PomodoroPhase.WORK,
            isRunning = false,
            remainingMs = PomodoroPhase.WORK.durationMs,
            phaseStartedAtMs = 0L,
            phaseEndAtMs = 0L,
            recordedSecondsInPhase = 0L,
            hasStartedCycle = false
        )
        return freshState to partialSession
    }

    /**
     * Manually skips to the next phase (Work -> Break or Break -> Work).
     * Saves eligible partial work time if skipping out of a Work session.
     */
    fun skipPhase(state: PersistedTimerState, nowMs: Long): Pair<PersistedTimerState, StudySession?> {
        val synced = if (state.isRunning) advance(state, nowMs).state else state
        val partialSession = buildPartialSessionIfEligible(synced, nowMs)
        val nextPhase = synced.phase.next()
        val nextState = PersistedTimerState(
            phase = nextPhase,
            isRunning = synced.isRunning,
            remainingMs = nextPhase.durationMs,
            phaseStartedAtMs = if (synced.isRunning) nowMs else 0L,
            phaseEndAtMs = if (synced.isRunning) nowMs + nextPhase.durationMs else 0L,
            recordedSecondsInPhase = 0L,
            hasStartedCycle = synced.isRunning
        )
        return nextState to partialSession
    }

    /**
     * Advances the running timer to [nowMs], automatically cycling 20m Work -> 10m Break -> 20m Work.
     * Records a completed [StudySession] every time a Work phase finishes.
     */
    fun advance(state: PersistedTimerState, nowMs: Long): AdvanceResult {
        if (!state.isRunning || state.phaseEndAtMs <= 0L) {
            return AdvanceResult(state, emptyList(), emptyList())
        }

        var current = state
        val completedSessions = mutableListOf<StudySession>()
        val transitions = mutableListOf<PhaseTransition>()
        var transitionCount = 0

        while (nowMs >= current.phaseEndAtMs && transitionCount < MAX_TRANSITIONS_PER_SYNC) {
            transitionCount++
            val endMs = current.phaseEndAtMs
            val phaseStartMs = if (current.phaseStartedAtMs > 0L) {
                current.phaseStartedAtMs
            } else {
                endMs - current.phase.durationMs
            }

            if (current.phase == PomodoroPhase.WORK) {
                val unrecordedSeconds = (current.phase.durationSeconds - current.recordedSecondsInPhase)
                    .coerceAtLeast(0L)
                if (unrecordedSeconds > 0L) {
                    completedSessions += StudySession(
                        startedAtMs = phaseStartMs,
                        endedAtMs = endMs,
                        durationSeconds = unrecordedSeconds,
                        completedCycle = current.recordedSecondsInPhase == 0L
                    )
                }
                transitions += PhaseTransition.WORK_COMPLETED
            } else {
                transitions += PhaseTransition.BREAK_COMPLETED
            }

            val nextPhase = current.phase.next()
            current = PersistedTimerState(
                phase = nextPhase,
                isRunning = true,
                remainingMs = nextPhase.durationMs,
                phaseStartedAtMs = endMs,
                phaseEndAtMs = endMs + nextPhase.durationMs,
                recordedSecondsInPhase = 0L,
                hasStartedCycle = true
            )
        }

        val updatedRemaining = if (nowMs >= current.phaseEndAtMs) {
            // Clock jumped extraordinarily far; reset cleanly to current phase start
            current.phase.durationMs
        } else {
            (current.phaseEndAtMs - nowMs).coerceIn(0L, current.phase.durationMs)
        }

        val finalState = if (transitionCount >= MAX_TRANSITIONS_PER_SYNC && nowMs >= current.phaseEndAtMs) {
            current.copy(
                isRunning = false,
                remainingMs = current.phase.durationMs,
                phaseStartedAtMs = 0L,
                phaseEndAtMs = 0L
            )
        } else {
            current.copy(remainingMs = updatedRemaining)
        }

        return AdvanceResult(finalState, completedSessions, transitions)
    }

    /**
     * Returns live unrecorded elapsed seconds in the current Work phase (0 during Break).
     */
    fun liveWorkElapsedSeconds(state: PersistedTimerState, nowMs: Long): Long {
        if (state.phase != PomodoroPhase.WORK) return 0L
        val remaining = if (state.isRunning && state.phaseEndAtMs > 0L) {
            (state.phaseEndAtMs - nowMs).coerceIn(0L, state.phase.durationMs)
        } else {
            state.remainingMs.coerceIn(0L, state.phase.durationMs)
        }
        val elapsedSeconds = ((state.phase.durationMs - remaining) / 1000L).coerceAtLeast(0L)
        return (elapsedSeconds - state.recordedSecondsInPhase).coerceAtLeast(0L)
    }

    fun formatCountdown(remainingMs: Long): String {
        val totalSeconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "%02d:%02d".format(minutes, seconds)
    }

    private fun buildPartialSessionIfEligible(state: PersistedTimerState, nowMs: Long): StudySession? {
        if (state.phase != PomodoroPhase.WORK) return null
        val elapsedSeconds = ((state.phase.durationMs - state.remainingMs.coerceIn(0L, state.phase.durationMs)) / 1000L)
            .coerceAtLeast(0L)
        val unrecorded = (elapsedSeconds - state.recordedSecondsInPhase).coerceAtLeast(0L)
        if (unrecorded < MIN_PARTIAL_RECORD_SECONDS) return null
        val startedAt = if (state.phaseStartedAtMs > 0L) state.phaseStartedAtMs else (nowMs - unrecorded * 1000L)
        return StudySession(
            startedAtMs = startedAt,
            endedAtMs = nowMs,
            durationSeconds = unrecorded,
            completedCycle = false
        )
    }
}
