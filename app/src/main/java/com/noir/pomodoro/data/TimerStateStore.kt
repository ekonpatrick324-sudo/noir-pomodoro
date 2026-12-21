package com.noir.pomodoro.data

import android.content.Context

class TimerStateStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PersistedTimerState {
        val phaseName = prefs.getString(KEY_PHASE, PomodoroPhase.WORK.name)
        val phase = runCatching { PomodoroPhase.valueOf(phaseName ?: PomodoroPhase.WORK.name) }
            .getOrDefault(PomodoroPhase.WORK)
        val remainingMs = prefs.getLong(KEY_REMAINING_MS, phase.durationMs)
            .coerceIn(0L, phase.durationMs)
        return PersistedTimerState(
            phase = phase,
            isRunning = prefs.getBoolean(KEY_IS_RUNNING, false),
            remainingMs = remainingMs,
            phaseStartedAtMs = prefs.getLong(KEY_PHASE_STARTED_AT, 0L),
            phaseEndAtMs = prefs.getLong(KEY_PHASE_END_AT, 0L),
            recordedSecondsInPhase = prefs.getLong(KEY_RECORDED_SECONDS, 0L),
            hasStartedCycle = prefs.getBoolean(KEY_HAS_STARTED_CYCLE, false)
        )
    }

    fun save(state: PersistedTimerState) {
        prefs.edit()
            .putString(KEY_PHASE, state.phase.name)
            .putBoolean(KEY_IS_RUNNING, state.isRunning)
            .putLong(KEY_REMAINING_MS, state.remainingMs)
            .putLong(KEY_PHASE_STARTED_AT, state.phaseStartedAtMs)
            .putLong(KEY_PHASE_END_AT, state.phaseEndAtMs)
            .putLong(KEY_RECORDED_SECONDS, state.recordedSecondsInPhase)
            .putBoolean(KEY_HAS_STARTED_CYCLE, state.hasStartedCycle)
            .apply()
    }

    fun isKeepScreenOn(): Boolean = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "noir_timer_prefs"
        private const val KEY_PHASE = "phase"
        private const val KEY_IS_RUNNING = "is_running"
        private const val KEY_REMAINING_MS = "remaining_ms"
        private const val KEY_PHASE_STARTED_AT = "phase_started_at_ms"
        private const val KEY_PHASE_END_AT = "phase_end_at_ms"
        private const val KEY_RECORDED_SECONDS = "recorded_seconds_in_phase"
        private const val KEY_HAS_STARTED_CYCLE = "has_started_cycle"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
    }
}
