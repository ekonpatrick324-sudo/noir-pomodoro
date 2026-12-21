package com.noir.pomodoro.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

object StudyStatsCalculator {

    fun earliestQueryStartMs(nowMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val monthStart = today.withDayOfMonth(1)
        val earliest = if (weekStart.isBefore(monthStart)) weekStart else monthStart
        return earliest.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun compute(
        sessions: List<StudySession>,
        recentSessions: List<StudySession>,
        nowMs: Long,
        liveWorkSeconds: Long = 0L,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): StudyDashboardData {
        val nowZoned = Instant.ofEpochMilli(nowMs).atZone(zoneId)
        val today = nowZoned.toLocalDate()
        val currentHour = nowZoned.hour
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)
        val yearMonth = YearMonth.from(today)
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()

        val hourlyTotals = LongArray(24)
        val dailyWeekTotals = LongArray(7)
        val dailyMonthTotals = LongArray(yearMonth.lengthOfMonth())

        var daySeconds = 0L
        var weekSeconds = 0L
        var monthSeconds = 0L
        var dayCycles = 0
        var weekCycles = 0
        var monthCycles = 0

        for (session in sessions) {
            if (session.durationSeconds <= 0L) continue
            val endZoned = Instant.ofEpochMilli(session.endedAtMs).atZone(zoneId)
            val sessionDate = endZoned.toLocalDate()

            if (sessionDate == today) {
                daySeconds += session.durationSeconds
                hourlyTotals[endZoned.hour] += session.durationSeconds
                if (session.completedCycle) dayCycles++
            }

            if (!sessionDate.isBefore(weekStart) && !sessionDate.isAfter(weekEnd)) {
                weekSeconds += session.durationSeconds
                val dayIndex = (sessionDate.dayOfWeek.value - 1).coerceIn(0, 6)
                dailyWeekTotals[dayIndex] += session.durationSeconds
                if (session.completedCycle) weekCycles++
            }

            if (!sessionDate.isBefore(monthStart) && !sessionDate.isAfter(monthEnd)) {
                monthSeconds += session.durationSeconds
                val dayOfMonthIndex = (sessionDate.dayOfMonth - 1).coerceIn(0, dailyMonthTotals.lastIndex)
                dailyMonthTotals[dayOfMonthIndex] += session.durationSeconds
                if (session.completedCycle) monthCycles++
            }
        }

        if (liveWorkSeconds > 0L) {
            daySeconds += liveWorkSeconds
            weekSeconds += liveWorkSeconds
            monthSeconds += liveWorkSeconds
            hourlyTotals[currentHour] += liveWorkSeconds
            dailyWeekTotals[(today.dayOfWeek.value - 1).coerceIn(0, 6)] += liveWorkSeconds
            dailyMonthTotals[(today.dayOfMonth - 1).coerceIn(0, dailyMonthTotals.lastIndex)] += liveWorkSeconds
        }

        // Day chart: 24 hourly buckets with sparse clean axis labels
        val dayBuckets = (0 until 24).map { hour ->
            val label = if (hour % 6 == 0) String.format(Locale.US, "%02d", hour) else ""
            ChartBucket(
                label = label,
                seconds = hourlyTotals[hour],
                isCurrent = hour == currentHour
            )
        }

        // Week chart: Mon..Sun
        val weekBuckets = (0 until 7).map { offset ->
            val date = weekStart.plusDays(offset.toLong())
            val shortName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2)
            ChartBucket(
                label = shortName,
                seconds = dailyWeekTotals[offset],
                isCurrent = date == today
            )
        }

        // Month chart: 1..daysInMonth with clean tick labels
        val daysInMonth = yearMonth.lengthOfMonth()
        val monthBuckets = (1..daysInMonth).map { day ->
            val date = yearMonth.atDay(day)
            val label = if (day == 1 || day % 5 == 0 || day == daysInMonth) day.toString() else ""
            ChartBucket(
                label = label,
                seconds = dailyMonthTotals[day - 1],
                isCurrent = date == today
            )
        }

        return StudyDashboardData(
            daySeconds = daySeconds,
            weekSeconds = weekSeconds,
            monthSeconds = monthSeconds,
            dayCycles = dayCycles,
            weekCycles = weekCycles,
            monthCycles = monthCycles,
            dayBuckets = dayBuckets,
            weekBuckets = weekBuckets,
            monthBuckets = monthBuckets,
            recentSessions = recentSessions
        )
    }

    fun formatDurationCompact(seconds: Long): String {
        val totalMinutes = (seconds / 60L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            totalMinutes > 0L -> "${minutes}m"
            seconds > 0L -> "<1m"
            else -> "0m"
        }
    }

    fun formatHoursDecimal(seconds: Long): String {
        val hours = seconds.coerceAtLeast(0L) / 3600.0
        return String.format(Locale.US, "%.2f hrs", hours)
    }

    fun formatHoursShort(seconds: Long): String {
        val hours = seconds.coerceAtLeast(0L) / 3600.0
        return if (hours >= 10.0) {
            String.format(Locale.US, "%.1fh", hours)
        } else {
            String.format(Locale.US, "%.1fh", hours)
        }
    }

    fun formatSessionDate(epochMs: Long, nowMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val dateTime = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val timeText = String.format(Locale.US, "%02d:%02d", dateTime.hour, dateTime.minute)
        return when (dateTime.toLocalDate()) {
            today -> "Today · $timeText"
            today.minusDays(1) -> "Yesterday · $timeText"
            else -> {
                val month = dateTime.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                "$month ${dateTime.dayOfMonth} · $timeText"
            }
        }
    }
}
