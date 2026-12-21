package com.noir.pomodoro.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.pomodoro.data.ChartBucket
import com.noir.pomodoro.data.PomodoroPhase
import com.noir.pomodoro.ui.theme.NoirColors

/**
 * Pure black AMOLED canvas with subtle drifting radial light orbs underneath frosted glass cards.
 * Keeping soft blur strictly in the backdrop lets glass cards appear truly translucent while text stays sharp.
 */
@Composable
fun AmbientBackdrop(
    phase: PomodoroPhase,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryGlow by animateColorAsState(
        targetValue = if (phase == PomodoroPhase.WORK) NoirColors.WorkGlow else NoirColors.BreakGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "primaryGlow"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = if (phase == PomodoroPhase.WORK) NoirColors.WorkGlowSecondary else NoirColors.BreakGlowSecondary,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "secondaryGlow"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbMotion")
    val drift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val intensity by animateFloatAsState(
        targetValue = if (isRunning) 0.24f else 0.14f,
        animationSpec = tween(durationMillis = 700),
        label = "intensity"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NoirColors.PureBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topCenter = Offset(
                x = w * (0.5f + drift * 0.08f),
                y = h * (0.28f + drift * 0.025f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = intensity * pulse),
                        primaryGlow.copy(alpha = intensity * 0.25f),
                        Color.Transparent
                    ),
                    center = topCenter,
                    radius = w * 0.85f
                ),
                center = topCenter,
                radius = w * 0.85f
            )

            val bottomCenter = Offset(
                x = w * (0.22f - drift * 0.07f),
                y = h * 0.78f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlow.copy(alpha = intensity * 0.75f),
                        Color.Transparent
                    ),
                    center = bottomCenter,
                    radius = w * 0.65f
                ),
                center = bottomCenter,
                radius = w * 0.65f
            )

            val rimCenter = Offset(
                x = w * (0.86f + drift * 0.04f),
                y = h * 0.62f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = intensity * 0.18f),
                        Color.Transparent
                    ),
                    center = rimCenter,
                    radius = w * 0.50f
                ),
                center = rimCenter,
                radius = w * 0.50f
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    elevated: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.verticalGradient(
        colors = if (elevated) {
            listOf(NoirColors.GlassFillElevated, NoirColors.GlassFillSubtle)
        } else {
            listOf(NoirColors.GlassFillTop, NoirColors.GlassFillBottom)
        }
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            if (elevated) Color(0x47FFFFFF) else NoirColors.GlassBorderTop,
            NoirColors.GlassBorderSubtle,
            NoirColors.GlassBorderBottom
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush, shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    active: Boolean = false,
    iconTint: Color = NoirColors.TextPrimary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circleScale"
    )
    val fillColor = if (active) Color(0x2EFFFFFF) else NoirColors.GlassFillTop
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            if (active) Color(0x55FFFFFF) else NoirColors.GlassBorderTop,
            NoirColors.GlassBorderBottom
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(fillColor, NoirColors.GlassFillBottom)
                ),
                shape = CircleShape
            )
            .border(width = 1.dp, brush = borderBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

@Composable
fun GlassPrimaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isActiveStyle: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(32.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "primaryScale"
    )

    val containerBrush = if (isActiveStyle) {
        Brush.verticalGradient(
            listOf(Color(0xF2FFFFFF), Color(0xD8E9EEF7))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0x2BFFFFFF), Color(0x14FFFFFF))
        )
    }
    val contentColor = if (isActiveStyle) NoirColors.PureBlack else NoirColors.TextPrimary
    val borderBrush = if (isActiveStyle) {
        Brush.linearGradient(listOf(Color.White, Color(0x99FFFFFF)))
    } else {
        Brush.linearGradient(listOf(Color(0x4DFFFFFF), Color(0x14FFFFFF)))
    }

    Row(
        modifier = modifier
            .height(60.dp)
            .scale(scale)
            .clip(shape)
            .background(containerBrush, shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 28.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            letterSpacing = 0.4.sp
        )
    }
}

enum class AppTab { TIMER, STATS }

@Composable
fun FloatingGlassNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillWidth = 104.dp
    val indicatorOffset by animateDpAsState(
        targetValue = if (selectedTab == AppTab.TIMER) 0.dp else pillWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navIndicator"
    )

    GlassCard(
        modifier = modifier,
        cornerRadius = 32.dp,
        elevated = true
    ) {
        Box(modifier = Modifier.padding(5.dp)) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(pillWidth)
                    .height(44.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0x26FFFFFF))
                    .border(
                        width = 0.75.dp,
                        color = Color(0x38FFFFFF),
                        shape = RoundedCornerShape(26.dp)
                    )
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                NavTabItem(
                    label = "Timer",
                    icon = Icons.Rounded.Timer,
                    selected = selectedTab == AppTab.TIMER,
                    onClick = { onSelectTab(AppTab.TIMER) },
                    modifier = Modifier.width(pillWidth)
                )
                NavTabItem(
                    label = "Stats",
                    icon = Icons.Rounded.BarChart,
                    selected = selectedTab == AppTab.STATS,
                    onClick = { onSelectTab(AppTab.STATS) },
                    modifier = Modifier.width(pillWidth)
                )
            }
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (selected) NoirColors.TextPrimary else NoirColors.TextMuted,
        animationSpec = tween(220),
        label = "tabTint"
    )
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun StudyBarChart(
    buckets: List<ChartBucket>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val maxSeconds = (buckets.maxOfOrNull { it.seconds } ?: 0L).coerceAtLeast(1200L)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            if (buckets.isEmpty()) return@Canvas
            val totalWidth = size.width
            val chartHeight = size.height - 8.dp.toPx()
            val slotWidth = totalWidth / buckets.size
            val barWidth = (slotWidth * 0.56f).coerceIn(3.dp.toPx(), 24.dp.toPx())
            val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

            // Subtle baseline
            drawLine(
                color = Color(0x1CFFFFFF),
                start = Offset(0f, chartHeight),
                end = Offset(totalWidth, chartHeight),
                strokeWidth = 1.dp.toPx()
            )

            // Faint midpoint guide line
            drawLine(
                color = Color(0x0DFFFFFF),
                start = Offset(0f, chartHeight * 0.5f),
                end = Offset(totalWidth, chartHeight * 0.5f),
                strokeWidth = 1.dp.toPx()
            )

            buckets.forEachIndexed { index, bucket ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                val ratio = (bucket.seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
                val minBarHeight = if (bucket.seconds > 0L) 6.dp.toPx() else 2.5.dp.toPx()
                val barHeight = if (bucket.seconds > 0L) {
                    (chartHeight * ratio).coerceAtLeast(minBarHeight)
                } else {
                    minBarHeight
                }
                val top = chartHeight - barHeight

                val barColor = when {
                    bucket.seconds <= 0L && bucket.isCurrent -> Color(0x45FFFFFF)
                    bucket.seconds <= 0L -> Color(0x14FFFFFF)
                    bucket.isCurrent -> accentColor
                    else -> Color(0x66FFFFFF)
                }

                if (bucket.isCurrent && bucket.seconds > 0L) {
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.22f),
                        topLeft = Offset(x - 2.dp.toPx(), top - 2.dp.toPx()),
                        size = Size(barWidth + 4.dp.toPx(), barHeight + 2.dp.toPx()),
                        cornerRadius = cornerRadius
                    )
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = cornerRadius
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            buckets.forEach { bucket ->
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bucket.isCurrent) NoirColors.TextPrimary else NoirColors.TextMuted,
                    fontWeight = if (bucket.isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
