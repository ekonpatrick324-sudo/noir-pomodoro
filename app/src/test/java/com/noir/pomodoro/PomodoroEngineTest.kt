package com.noir.pomodoro

import com.noir.pomodoro.data.PersistedTimerState
import com.noir.pomodoro.data.PomodoroPhase
import com.noir.pomodoro.data.StudySession
import com.noir.pomodoro.data.StudyStatsCalculator
import com.noir.pomodoro.timer.PhaseTransition
import com.noir.pomodoro.timer.PomodoroEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class PomodoroEngineTest {

    @Test
    fun workAutomaticallyTransitionsToBreakAndLogsCompletedSession() {
        val t0 = 1_700_000_000_000L
        val started = PomodoroEngine.start(PersistedTimerState(), t0)
        assertTrue(started.isRunning)
        assertEquals(PomodoroPhase.WORK, started.phase)

        // Advance exactly 20 minutes
        val result = PomodoroEngine.advance(started, t0 + PomodoroPhase.WORK.durationMs)
        assertEquals(PomodoroPhase.BREAK, result.state.phase)
        assertTrue(result.state.isRunning)
        assertEquals(PomodoroPhase.BREAK.durationMs, result.state.remainingMs)
        assertEquals(1, result.newSessions.size)
        assertEquals(1200L, result.newSessions[0].durationSeconds)
        assertTrue(result.newSessions[0].completedCycle)
        assertEquals(listOf(PhaseTransition.WORK_COMPLETED), result.transitions)
    }

    @Test
    fun fullCycleWorkBreakWorkAdvancesAcrossBackgroundSleep() {
        val t0 = 1_700_000_000_000L
        val started = PomodoroEngine.start(PersistedTimerState(), t0)

        // Advance 35 minutes: 20m work (done) -> 10m break (done) -> 5m into second work phase
        val result = PomodoroEngine.advance(started, t0 + 35L * 60L * 1000L)
        assertEquals(PomodoroPhase.WORK, result.state.phase)
        assertTrue(result.state.isRunning)
        assertEquals(15L * 60L * 1000L, result.state.remainingMs)
        assertEquals(1, result.newSessions.size)
        assertEquals(
            listOf(PhaseTransition.WORK_COMPLETED, PhaseTransition.BREAK_COMPLETED),
            result.transitions
        )
    }

    @Test
    fun resetDiscardsShortWorkButSavesLongPartialWork() {
        val t0 = 1_700_000_000_000L
        val started = PomodoroEngine.start(PersistedTimerState(), t0)

        // Reset after 15 seconds -> discarded
        val (freshShort, discarded) = PomodoroEngine.reset(started, t0 + 15_000L)
        assertNull(discarded)
        assertEquals(PomodoroPhase.WORK, freshShort.phase)
        assertFalse(freshShort.isRunning)
        assertEquals(PomodoroPhase.WORK.durationMs, freshShort.remainingMs)

        // Reset after 5 minutes -> saved as partial session
        val (freshLong, saved) = PomodoroEngine.reset(started, t0 + 5L * 60L * 1000L)
        assertNotNull(saved)
        assertEquals(300L, saved!!.durationSeconds)
        assertFalse(saved.completedCycle)
        assertEquals(PomodoroPhase.WORK.durationMs, freshLong.remainingMs)
    }

    @Test
    fun countdownFormattingUsesLeadingZeros() {
        assertEquals("20:00", PomodoroEngine.formatCountdown(20L * 60L * 1000L))
        assertEquals("09:59", PomodoroEngine.formatCountdown(9L * 60L * 1000L + 58_200L))
        assertEquals("00:00", PomodoroEngine.formatCountdown(0L))
    }

    @Test
    fun statsCalculatorAggregatesDayWeekAndMonthAccurately() {
        val zone = ZoneOffset.UTC
        // Wednesday, Dec 16, 2026 at 14:00 UTC
        val now = LocalDateTime.of(2026, 12, 16, 14, 0).toInstant(zone).toEpochMilli()
        val earlierToday = LocalDateTime.of(2026, 12, 16, 10, 0).toInstant(zone).toEpochMilli()
        val mondaySameWeek = LocalDateTime.of(2026, 12, 14, 9, 0).toInstant(zone).toEpochMilli()
        val earlierSameMonth = LocalDateTime.of(2026, 12, 2, 18, 0).toInstant(zone).toEpochMilli()
        val prevMonth = LocalDateTime.of(2026, 11, 28, 12, 0).toInstant(zone).toEpochMilli()

        val sessions = listOf(
            StudySession(1, earlierToday - 1200_000L, earlierToday, 1200L, true),
            StudySession(2, mondaySameWeek - 1200_000L, mondaySameWeek, 1200L, true),
            StudySession(3, earlierSameMonth - 600_000L, earlierSameMonth, 600L, false),
            StudySession(4, prevMonth - 1200_000L, prevMonth, 1200L, true)
        )

        val stats = StudyStatsCalculator.compute(
            sessions = sessions,
            recentSessions = sessions,
            nowMs = now,
            liveWorkSeconds = 300L,
            zoneId = zone
        )

        assertEquals(1500L, stats.daySeconds)   // 1200 + 300 live
        assertEquals(2700L, stats.weekSeconds)  // 1200 + 1200 + 300 live
        assertEquals(3300L, stats.monthSeconds) // 1200 + 1200 + 600 + 300 live
        assertEquals(1, stats.dayCycles)
        assertEquals(2, stats.weekCycles)
        assertEquals(2, stats.monthCycles)
        assertEquals(24, stats.dayBuckets.size)
        assertEquals(7, stats.weekBuckets.size)
        assertEquals(31, stats.monthBuckets.size)
    }
}
