package com.noir.pomodoro.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.pomodoro.data.StatsRange
import com.noir.pomodoro.data.StudySession
import com.noir.pomodoro.data.StudyStatsCalculator
import com.noir.pomodoro.ui.components.GlassCard
import com.noir.pomodoro.ui.components.StudyBarChart
import com.noir.pomodoro.ui.theme.NoirColors
import com.noir.pomodoro.viewmodel.MainUiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onSelectRange: (StatsRange) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val selectedRange = uiState.selectedRange
    val dashboard = uiState.dashboard
    val selectedTotalSeconds = dashboard.totalSecondsFor(selectedRange)
    val selectedCycles = dashboard.cyclesFor(selectedRange)

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = Color(0xFF141418),
            titleContentColor = NoirColors.TextPrimary,
            textContentColor = NoirColors.TextSecondary,
            title = { Text("Clear study history?") },
            text = { Text("All saved daily, weekly, and monthly focus records will be permanently removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clear", color = NoirColors.DangerMuted, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = NoirColors.TextSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "DASHBOARD",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.5.sp,
                        color = NoirColors.TextPrimary
                    )
                    Text(
                        text = "LOCAL STUDY ANALYTICS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.sp,
                        color = NoirColors.TextMuted
                    )
                }

                if (dashboard.recentSessions.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x14FFFFFF))
                            .border(0.75.dp, Color(0x24FFFFFF), CircleShape)
                            .clickable { showClearDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear history",
                            tint = NoirColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Day / Week / Month Frosted Segmented Control
        item {
            RangeSegmentedControl(
                selectedRange = selectedRange,
                onSelectRange = onSelectRange
            )
        }

        // Hero Frosted Summary Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 32.dp,
                elevated = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (selectedRange) {
                                StatsRange.DAY -> "TODAY'S FOCUS"
                                StatsRange.WEEK -> "THIS WEEK"
                                StatsRange.MONTH -> "THIS MONTH"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = NoirColors.TextMuted
                        )

                        if (uiState.isLiveWorkActive) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x1AFFFFFF))
                                    .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NoirColors.WorkAccent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LIVE",
                                    fontSize = 9.sp,
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NoirColors.WorkAccent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = StudyStatsCalculator.formatDurationCompact(selectedTotalSeconds),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.ExtraLight,
                            fontSize = 52.sp,
                            letterSpacing = (-1.5).sp,
                            color = NoirColors.TextPrimary,
                            fontFeatureSettings = "tnum"
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StudyStatsCalculator.formatHoursDecimal(selectedTotalSeconds),
                            fontSize = 13.sp,
                            color = NoirColors.TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(NoirColors.TextMuted)
                        )
                        Text(
                            text = "$selectedCycles completed ${if (selectedCycles == 1) "cycle" else "cycles"}",
                            fontSize = 13.sp,
                            color = NoirColors.TextMuted
                        )
                    }
                }
            }
        }

        // Always-visible Day / Week / Month comparison tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryTile(
                    label = "DAY",
                    hoursText = StudyStatsCalculator.formatHoursShort(dashboard.daySeconds),
                    cyclesText = "${dashboard.dayCycles}c",
                    selected = selectedRange == StatsRange.DAY,
                    onClick = { onSelectRange(StatsRange.DAY) },
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    label = "WEEK",
                    hoursText = StudyStatsCalculator.formatHoursShort(dashboard.weekSeconds),
                    cyclesText = "${dashboard.weekCycles}c",
                    selected = selectedRange == StatsRange.WEEK,
                    onClick = { onSelectRange(StatsRange.WEEK) },
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    label = "MONTH",
                    hoursText = StudyStatsCalculator.formatHoursShort(dashboard.monthSeconds),
                    cyclesText = "${dashboard.monthCycles}c",
                    selected = selectedRange == StatsRange.MONTH,
                    onClick = { onSelectRange(StatsRange.MONTH) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Activity Bar Chart Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (selectedRange) {
                                StatsRange.DAY -> "HOURLY ACTIVITY"
                                StatsRange.WEEK -> "MONDAY – SUNDAY"
                                StatsRange.MONTH -> "MONTHLY TIMELINE"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = NoirColors.TextMuted
                        )
                        Text(
                            text = StudyStatsCalculator.formatHoursDecimal(selectedTotalSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = NoirColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    StudyBarChart(
                        buckets = dashboard.bucketsFor(selectedRange),
                        accentColor = NoirColors.WorkAccent
                    )
                }
            }
        }

        // Recent Sessions Header
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "RECENT SESSIONS",
                style = MaterialTheme.typography.labelMedium,
                color = NoirColors.TextMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        if (dashboard.recentSessions.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timelapse,
                            contentDescription = null,
                            tint = NoirColors.TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No sessions logged yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = NoirColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Complete a 20-minute focus block to save your progress automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NoirColors.TextMuted
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = dashboard.recentSessions.take(15),
                key = { _, session -> session.id }
            ) { _, session ->
                SessionRowCard(session = session, nowMs = uiState.nowMs)
            }
        }
    }
}

@Composable
private fun RangeSegmentedControl(
    selectedRange: StatsRange,
    onSelectRange: (StatsRange) -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
        ) {
            val segmentWidth = maxWidth / StatsRange.entries.size
            val offsetX by animateDpAsState(
                targetValue = segmentWidth * selectedRange.ordinal,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "rangeSlide"
            )

            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(segmentWidth)
                    .height(40.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x28FFFFFF))
                    .border(0.75.dp, Color(0x3DFFFFFF), RoundedCornerShape(22.dp))
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                StatsRange.entries.forEach { range ->
                    val selected = range == selectedRange
                    val textColor by animateColorAsState(
                        targetValue = if (selected) NoirColors.TextPrimary else NoirColors.TextMuted,
                        animationSpec = tween(200),
                        label = "rangeText"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectRange(range) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = range.label,
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(
    label: String,
    hoursText: String,
    cyclesText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        cornerRadius = 22.dp,
        elevated = selected
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 9.sp,
                letterSpacing = 1.6.sp,
                color = if (selected) NoirColors.WorkAccent else NoirColors.TextMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = hoursText,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp,
                    color = NoirColors.TextPrimary,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$cyclesText cycles",
                style = MaterialTheme.typography.labelSmall,
                color = NoirColors.TextMuted
            )
        }
    }
}

@Composable
private fun SessionRowCard(
    session: StudySession,
    nowMs: Long
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (session.completedCycle) Color(0x1EEAF0FF) else Color(0x12FFFFFF)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session.completedCycle) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.Timelapse
                        },
                        contentDescription = null,
                        tint = if (session.completedCycle) NoirColors.WorkAccent else NoirColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (session.completedCycle) "Focus cycle" else "Partial focus",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 14.sp
                    )
                    Text(
                        text = StudyStatsCalculator.formatSessionDate(session.endedAtMs, nowMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoirColors.TextMuted
                    )
                }
            }

            Text(
                text = StudyStatsCalculator.formatDurationCompact(session.durationSeconds),
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = NoirColors.TextPrimary,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
