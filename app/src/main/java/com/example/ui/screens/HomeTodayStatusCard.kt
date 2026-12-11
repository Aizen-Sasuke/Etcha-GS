package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HabitEntry
import com.example.ui.HabitStats
import com.example.ui.TrackerConfig
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.recessedWell
import com.example.ui.components.springPressScale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TODAY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
private val MOOD_EMOJIS = listOf("😊", "⚡", "🧘", "🌧️", "🎯")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayStatusCard(
    activeTracker: TrackerConfig,
    today: LocalDate,
    todayCount: Int,
    completionsByDate: Map<String, List<HabitEntry>>,
    selectedMoodTag: String?,
    stats: HabitStats,
    primaryColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    appFont: FontFamily,
    selectedTheme: String,
    onMoodTagSelect: (String) -> Unit,
    onQuickCheckIn: () -> Unit,
    onOpenJournal: () -> Unit,
    isPausedToday: Boolean = false,
    pauseBadge: String? = null,
    onStartFocus: (() -> Unit)? = null
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val isTodayDone = if (activeTracker.targetCount > 1) todayCount >= activeTracker.targetCount else todayCount > 0
    val isWeeklyQuota = activeTracker.frequencyType == "weekly_quota"
    val weeklyTarget = activeTracker.weeklyTarget.coerceIn(1, 7)
    val currentWeekCompletedDays = remember(activeTracker, completionsByDate, today) {
        if (!isWeeklyQuota) 0 else {
            val monday = today.with(DayOfWeek.MONDAY)
            val targetDaily = activeTracker.targetCount.coerceAtLeast(1)
            var count = 0
            for (d in 0..6) {
                val dStr = monday.plusDays(d.toLong()).toString()
                val daySum = completionsByDate[dStr]?.sumOf { it.count } ?: 0
                if (daySum >= targetDaily) count++
            }
            count
        }
    }
    val isWeekQuotaCompleted = isWeeklyQuota && currentWeekCompletedDays >= weeklyTarget
    val isCardHighlight = if (isWeeklyQuota) isWeekQuotaCompleted else isTodayDone

    val isLight = !palette.isDark
    val accentText = palette.accentOnSurface
    val onPrimaryText = palette.onPrimary
    val dangerColor = palette.danger
    val onDangerText = palette.onDanger
    val wellColor = palette.neutralWell

    val cardFillOverride = if (isCardHighlight) primaryColor.copy(alpha = if (palette.isDark) 0.16f else 0.12f) else null
    val todayFormatted = remember(today) { today.format(TODAY_DATE_FORMATTER) }

    LiquidGlassCard(
        palette = palette,
        tier = if (isCardHighlight) LiquidGlassTier.ELEVATED else LiquidGlassTier.CARD,
        shape = RoundedCornerShape(20.dp),
        overrideFill = cardFillOverride,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCardHighlight) {
                    Modifier.border(1.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isBadHabit = activeTracker.type == "bad"
                val buttonText = when {
                    isBadHabit -> if (todayCount > 0) "Log Slip (+1)" else "Log Slip"
                    isTodayDone -> "+1 Log"
                    todayCount > 0 && activeTracker.targetCount > 1 -> "+1 Log ($todayCount/${activeTracker.targetCount})"
                    else -> "Check In"
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCardHighlight) {
                                    if (isBadHabit) dangerColor.copy(alpha = 0.16f) else primaryColor.copy(alpha = 0.22f)
                                } else {
                                    wellColor
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCardHighlight) (if (isBadHabit) "✕" else "✓") else activeTracker.icon,
                            fontSize = if (isCardHighlight) 20.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCardHighlight) (if (isBadHabit) dangerColor else accentText) else textColor
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Today · $todayFormatted",
                                fontFamily = appFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            if (isWeeklyQuota) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isWeekQuotaCompleted) primaryColor.copy(alpha = 0.2f) else borderColor.copy(alpha = 0.35f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isWeekQuotaCompleted) "Week Done ($currentWeekCompletedDays/$weeklyTarget)" else "$currentWeekCompletedDays/$weeklyTarget days",
                                        fontFamily = appFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isWeekQuotaCompleted) accentText else textColor
                                    )
                                }
                            } else if (todayCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isBadHabit) dangerColor.copy(alpha = 0.16f) else primaryColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isBadHabit) "Slip" else if (activeTracker.targetCount > 1) "$todayCount/${activeTracker.targetCount}" else if (todayCount > 1) "x$todayCount" else "Done",
                                        fontFamily = appFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBadHabit) dangerColor else accentText
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isPausedToday) {
                                pauseBadge ?: "Paused today — streak & strength protected"
                            } else if (isWeeklyQuota) {
                                if (isWeekQuotaCompleted) {
                                    "This Week: $currentWeekCompletedDays / $weeklyTarget days · Target reached! 🎉"
                                } else {
                                    "This Week: $currentWeekCompletedDays / $weeklyTarget days"
                                }
                            } else if (isBadHabit) {
                                if (todayCount > 0) "Slip recorded today · Tomorrow is day one" else "Clean today — stay disciplined!"
                            } else if (isTodayDone) {
                                "Streak safe · Keep going!"
                            } else {
                                if (todayCount > 0) "$todayCount of ${activeTracker.targetCount} logged · Keep going!" else "Not logged yet — tap to check in!"
                            },
                            fontFamily = appFont,
                            fontSize = 11.sp,
                            color = if (isPausedToday) accentText else secondaryTextColor
                        )
                    }
                }

                Button(
                    onClick = onQuickCheckIn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBadHabit) {
                            if (todayCount > 0) dangerColor.copy(alpha = 0.16f) else dangerColor
                        } else if (isCardHighlight) {
                            primaryColor.copy(alpha = 0.2f)
                        } else {
                            primaryColor
                        },
                        contentColor = if (isBadHabit) {
                            if (todayCount > 0) dangerColor else onDangerText
                        } else if (isCardHighlight) {
                            accentText
                        } else {
                            onPrimaryText
                        }
                    ),
                    shape = DesignTokens.ControlShape,
                    modifier = Modifier
                        .widthIn(min = 88.dp)
                        .heightIn(min = DesignTokens.ActionButtonHeight)
                        .springPressScale(enabled = !reducedMotion, pressedScale = 0.95f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = buttonText,
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (activeTracker.targetCount > 1) {
                val targetProgress = (todayCount.toFloat() / activeTracker.targetCount.toFloat()).coerceIn(0f, 1f)
                val animatedTargetProgress = if (reducedMotion) {
                    targetProgress
                } else {
                    animateFloatAsState(
                        targetValue = targetProgress,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "today_target_progress"
                    ).value
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Daily Target: $todayCount / ${activeTracker.targetCount}",
                            fontFamily = appFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryTextColor
                        )
                        Text(
                            text = "${(targetProgress * 100).toInt()}%",
                            fontFamily = appFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentText
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedTargetProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .recessedWell(RoundedCornerShape(3.dp), isLight = isLight)
                            .clip(RoundedCornerShape(3.dp)),
                        color = primaryColor,
                        trackColor = borderColor.copy(alpha = 0.3f)
                    )
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .recessedWell(RoundedCornerShape(10.dp), isLight = isLight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(wellColor)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Strength: ${stats.habitStrengthScore}% · ${stats.habitStrengthStatus}",
                            fontFamily = appFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(primaryColor.copy(alpha = 0.12f))
                            .border(0.5.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { onOpenJournal() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "✍️", fontSize = 11.sp)
                            Text(
                                text = "Journal",
                                fontFamily = appFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentText,
                                maxLines = 1
                            )
                        }
                    }

                    if (onStartFocus != null && activeTracker.type != "bad") {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(primaryColor.copy(alpha = 0.12f))
                                .border(0.5.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { onStartFocus() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("today_focus_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "⏱️", fontSize = 11.sp)
                                Text(
                                    text = "Focus",
                                    fontFamily = appFont,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MOOD_EMOJIS.forEach { mood ->
                        val isMoodSelected = selectedMoodTag == mood
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isMoodSelected) primaryColor.copy(alpha = 0.25f) else Color.Transparent)
                                .border(if (isMoodSelected) 1.dp else 0.dp, primaryColor, CircleShape)
                                .clickable { onMoodTagSelect(mood) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = mood, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
