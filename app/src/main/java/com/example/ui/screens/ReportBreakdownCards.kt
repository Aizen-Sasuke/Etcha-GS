package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MoodStat
import com.example.ui.ThemeStyles
import com.example.ui.TimeOfDayStat
import com.example.ui.WeeklyConsistencyPoint
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.recessedWell
import kotlin.math.roundToInt

@Composable
fun WeeklyConsistencyChartCard(
    appFont: FontFamily,
    points: List<WeeklyConsistencyPoint>,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (points.isEmpty()) return
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    var selectedWeekIdx by remember(points) { mutableStateOf<Int?>(null) }
    val avgPct = remember(points) {
        points.map { it.completionPercent }.average().roundToInt()
    }
    val inspected = selectedWeekIdx?.let { points.getOrNull(it) }
    val accentText = remember(primaryColor, palette) {
        ThemeStyles.accentOnSurface(primaryColor, palette.modalSurface, fallbackInk = textColor)
    }

    val barReveal = remember(points) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(points, reducedMotion) {
        if (reducedMotion) {
            barReveal.snapTo(1f)
        } else {
            barReveal.snapTo(0f)
            barReveal.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_consistency_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "12-WEEK SCHEDULE ADHERENCE",
                        fontFamily = appFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = secondaryTextColor
                    )
                    Text(
                        text = if (inspected != null) {
                            "Week of ${inspected.weekLabel}: ${inspected.completedDays}/${inspected.scheduledDays} scheduled (${inspected.completionPercent}%)"
                        } else {
                            "Schedule-aware consistency (tap a bar)"
                        },
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (inspected != null) accentText else textColor
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(primaryColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$avgPct% avg",
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentText
                    )
                }
            }

            val reveal = barReveal.value
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEachIndexed { idx, pt ->
                    val isSel = selectedWeekIdx == idx
                    val heightFrac = ((pt.completionPercent / 100f).coerceIn(0.06f, 1f)) * reveal
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .testTag("weekly_bar_$idx")
                            .clickable { selectedWeekIdx = if (isSel) null else idx },
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(heightFrac)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(
                                    when {
                                        isSel -> primaryColor
                                        pt.completionPercent >= 80 -> primaryColor.copy(alpha = 0.78f)
                                        pt.completionPercent >= 40 -> primaryColor.copy(alpha = 0.45f)
                                        else -> borderColor.copy(alpha = 0.45f)
                                    }
                                )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.first().weekLabel,
                    fontFamily = appFont,
                    fontSize = 10.sp,
                    color = secondaryTextColor
                )
                Text(
                    text = "This week",
                    fontFamily = appFont,
                    fontSize = 10.sp,
                    color = secondaryTextColor
                )
            }
        }
    }
}

@Composable
fun MoodAndRhythmBreakdownCard(
    appFont: FontFamily,
    moods: List<MoodStat>,
    timeOfDay: List<TimeOfDayStat>,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (moods.isEmpty() && timeOfDay.isEmpty()) return
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val isLight = !palette.isDark
    val accentText = remember(primaryColor, palette) {
        ThemeStyles.accentOnSurface(primaryColor, palette.modalSurface, fallbackInk = textColor)
    }

    val moodReveal = remember(moods) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(moods, reducedMotion) {
        if (reducedMotion) {
            moodReveal.snapTo(1f)
        } else {
            moodReveal.snapTo(0f)
            moodReveal.animateTo(1f, animationSpec = tween(durationMillis = 360))
        }
    }

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mood_rhythm_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (timeOfDay.isNotEmpty()) {
                val peakWindow = timeOfDay.maxByOrNull { it.count }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CHECK-IN RHYTHM",
                            fontFamily = appFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = secondaryTextColor
                        )
                        if (peakWindow != null && peakWindow.count > 0) {
                            Text(
                                text = "Peak: ${peakWindow.icon} ${peakWindow.label}",
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timeOfDay.forEach { slot ->
                            val isPeak = peakWindow?.label == slot.label && slot.count > 0
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isPeak) primaryColor.copy(alpha = 0.14f) else palette.subtleGlassSurface)
                                    .border(
                                        width = if (isPeak) 1.dp else 0.5.dp,
                                        color = if (isPeak) primaryColor.copy(alpha = 0.5f) else borderColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(text = slot.icon, fontSize = 15.sp)
                                Text(
                                    text = "${(slot.fraction * 100).roundToInt()}%",
                                    fontFamily = appFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPeak) accentText else textColor
                                )
                                Text(
                                    text = slot.label,
                                    fontFamily = appFont,
                                    fontSize = 10.sp,
                                    color = secondaryTextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (moods.isNotEmpty()) {
                val reveal = moodReveal.value
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MOOD TAGS ON CHECK-INS",
                        fontFamily = appFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = secondaryTextColor
                    )
                    moods.forEach { mood ->
                        val frac = (mood.fraction.coerceIn(0f, 1f) * reveal)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = mood.emoji, fontSize = 15.sp)
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .recessedWell(RoundedCornerShape(4.dp), isLight = isLight)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = primaryColor,
                                trackColor = borderColor.copy(alpha = 0.25f)
                            )
                            Text(
                                text = "${mood.count} (${(mood.fraction * 100).roundToInt()}%)",
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MilestoneProgressRingBadge(
    icon: String,
    progress: Float,
    isUnlocked: Boolean,
    primaryColor: Color,
    trackColor: Color,
    badgeBgColor: Color
) {
    val reducedMotion = LocalReducedMotion.current
    val targetFrac = if (isUnlocked) 1f else progress.coerceIn(0f, 1f)
    val animatedArc = if (reducedMotion) {
        targetFrac
    } else {
        animateFloatAsState(
            targetValue = targetFrac,
            animationSpec = tween(durationMillis = 480),
            label = "milestone_ring"
        ).value
    }
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4f
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = if (isUnlocked) primaryColor else primaryColor.copy(alpha = 0.7f),
                startAngle = -90f,
                sweepAngle = 360f * animatedArc,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(badgeBgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 18.sp)
        }
    }
}
