package com.noir.pomodoro.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.pomodoro.data.PomodoroPhase
import com.noir.pomodoro.data.StudyStatsCalculator
import com.noir.pomodoro.ui.components.GlassCard
import com.noir.pomodoro.ui.components.GlassCircleButton
import com.noir.pomodoro.ui.components.GlassPrimaryButton
import com.noir.pomodoro.ui.theme.NoirColors
import com.noir.pomodoro.viewmodel.MainUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerScreen(
    uiState: MainUiState,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkipPhase: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = uiState.timer.phase
    val isRunning = uiState.timer.isRunning
    val accentColor by animateColorAsState(
        targetValue = if (phase == PomodoroPhase.WORK) NoirColors.WorkAccent else NoirColors.BreakAccent,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "timerAccent"
    )
    val glowColor by animateColorAsState(
        targetValue = if (phase == PomodoroPhase.WORK) NoirColors.WorkGlow else NoirColors.BreakGlow,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "timerGlow"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "ringProgress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "dotPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Minimal header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "NOIR",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 5.sp,
                    color = NoirColors.TextPrimary
                )
                Text(
                    text = "20 / 10 CYCLE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    color = NoirColors.TextMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCircleButton(
                    icon = Icons.Rounded.WbSunny,
                    contentDescription = "Keep screen on",
                    onClick = onToggleKeepScreenOn,
                    size = 40.dp,
                    active = uiState.keepScreenOn,
                    iconTint = if (uiState.keepScreenOn) accentColor else NoirColors.TextMuted
                )
                GlassCircleButton(
                    icon = if (uiState.soundEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.NotificationsOff
                    },
                    contentDescription = "Toggle chime",
                    onClick = onToggleSound,
                    size = 40.dp,
                    active = uiState.soundEnabled,
                    iconTint = if (uiState.soundEnabled) accentColor else NoirColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Hero Frosted Glass Timer Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 36.dp,
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Phase status pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x14FFFFFF))
                        .border(0.75.dp, Color(0x28FFFFFF), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .alpha(if (isRunning) dotAlpha else 0.45f)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (phase == PomodoroPhase.WORK) "FOCUS · 20 MIN" else "BREAK · 10 MIN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.8.sp,
                        color = accentColor
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Circular precision frosted dial
                Box(
                    modifier = Modifier.size(248.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 6.dp.toPx()
                        val ringInset = 18.dp.toPx()
                        val arcSize = Size(
                            width = size.width - ringInset * 2,
                            height = size.height - ringInset * 2
                        )
                        val topLeft = Offset(ringInset, ringInset)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerRadius = size.width / 2f - 4.dp.toPx()

                        // Subtle bezel tick marks
                        for (i in 0 until 60) {
                            val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                            val isMajor = i % 5 == 0
                            val tickLength = if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
                            val inner = outerRadius - tickLength
                            val start = Offset(
                                x = center.x + (inner * cos(angleRad)).toFloat(),
                                y = center.y + (inner * sin(angleRad)).toFloat()
                            )
                            val end = Offset(
                                x = center.x + (outerRadius * cos(angleRad)).toFloat(),
                                y = center.y + (outerRadius * sin(angleRad)).toFloat()
                            )
                            drawLine(
                                color = if (isMajor) Color(0x30FFFFFF) else Color(0x14FFFFFF),
                                start = start,
                                end = end,
                                strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Frosted ring track
                        drawArc(
                            color = NoirColors.RingTrack,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        val sweep = (animatedProgress * 360f).coerceIn(0f, 360f)
                        if (sweep > 0.5f) {
                            // Soft luminous halo behind active arc
                            drawArc(
                                color = glowColor.copy(alpha = 0.38f),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth + 8.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Crisp frosted progress arc
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(accentColor.copy(alpha = 0.65f), accentColor, accentColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            // Glowing tip dot
                            val tipAngleRad = (-90f + sweep) * PI / 180.0
                            val ringRadius = arcSize.width / 2f
                            val tipCenter = Offset(
                                x = center.x + (ringRadius * cos(tipAngleRad)).toFloat(),
                                y = center.y + (ringRadius * sin(tipAngleRad)).toFloat()
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = 0.35f),
                                radius = 9.dp.toPx(),
                                center = tipCenter
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = tipCenter
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.countdownText,
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.ExtraLight,
                                fontSize = 62.sp,
                                letterSpacing = (-1.5).sp,
                                color = NoirColors.TextPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                !uiState.timer.hasStartedCycle && !isRunning -> "Auto cycles 20m → 10m"
                                !isRunning -> "Paused"
                                phase == PomodoroPhase.WORK -> "Next · 10 min break"
                                else -> "Next · 20 min focus"
                            },
                            fontSize = 12.sp,
                            color = NoirColors.TextMuted,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Start / Pause / Reset controls (plus subtle Skip)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCircleButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Reset",
                onClick = onReset,
                size = 58.dp,
                iconTint = NoirColors.TextSecondary
            )

            GlassPrimaryButton(
                text = if (isRunning) "Pause" else "Start",
                icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                onClick = onToggleStartPause,
                isActiveStyle = !isRunning,
                modifier = Modifier.width(156.dp)
            )

            GlassCircleButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Skip phase",
                onClick = onSkipPhase,
                size = 58.dp,
                iconTint = NoirColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Compact frosted live snapshot strip
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniStatColumn(
                    label = "TODAY",
                    value = StudyStatsCalculator.formatDurationCompact(uiState.dashboard.daySeconds),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(Color(0x18FFFFFF))
                )
                MiniStatColumn(
                    label = "CYCLES",
                    value = uiState.dashboard.dayCycles.toString(),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(Color(0x18FFFFFF))
                )
                MiniStatColumn(
                    label = "WEEK",
                    value = StudyStatsCalculator.formatHoursShort(uiState.dashboard.weekSeconds),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        // Space reserved for floating glass bottom navigation pill
        Spacer(modifier = Modifier.height(82.dp))
    }
}

@Composable
private fun MiniStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 9.sp,
            letterSpacing = 1.6.sp,
            color = NoirColors.TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = NoirColors.TextPrimary,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
