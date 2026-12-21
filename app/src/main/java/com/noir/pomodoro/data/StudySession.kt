package com.noir.pomodoro.data

enum class PomodoroPhase(val durationSeconds: Long, val label: String) {
    WORK(durationSeconds = 20L * 60L, label = "FOCUS"),
    BREAK(durationSeconds = 10L * 60L, label = "BREAK");

    val durationMs: Long
        get() = durationSeconds * 1000L

    fun next(): PomodoroPhase = when (this) {
        WORK -> BREAK
        BREAK -> WORK
    }
}

enum class StatsRange(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

data class StudySession(
    val id: Long = 0L,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationSeconds: Long,
    val completedCycle: Boolean
)

data class ChartBucket(
    val label: String,
    val seconds: Long,
    val isCurrent: Boolean
)

data class StudyDashboardData(
    val daySeconds: Long,
    val weekSeconds: Long,
    val monthSeconds: Long,
    val dayCycles: Int,
    val weekCycles: Int,
    val monthCycles: Int,
    val dayBuckets: List<ChartBucket>,
    val weekBuckets: List<ChartBucket>,
    val monthBuckets: List<ChartBucket>,
    val recentSessions: List<StudySession>
) {
    fun totalSecondsFor(range: StatsRange): Long = when (range) {
        StatsRange.DAY -> daySeconds
        StatsRange.WEEK -> weekSeconds
        StatsRange.MONTH -> monthSeconds
    }

    fun cyclesFor(range: StatsRange): Int = when (range) {
        StatsRange.DAY -> dayCycles
        StatsRange.WEEK -> weekCycles
        StatsRange.MONTH -> monthCycles
    }

    fun bucketsFor(range: StatsRange): List<ChartBucket> = when (range) {
        StatsRange.DAY -> dayBuckets
        StatsRange.WEEK -> weekBuckets
        StatsRange.MONTH -> monthBuckets
    }
}

data class PersistedTimerState(
    val phase: PomodoroPhase = PomodoroPhase.WORK,
    val isRunning: Boolean = false,
    val remainingMs: Long = PomodoroPhase.WORK.durationMs,
    val phaseStartedAtMs: Long = 0L,
    val phaseEndAtMs: Long = 0L,
    val recordedSecondsInPhase: Long = 0L,
    val hasStartedCycle: Boolean = false
)
