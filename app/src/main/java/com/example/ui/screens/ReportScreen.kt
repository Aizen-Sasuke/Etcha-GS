package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.HabitStats
import com.example.ui.HabitViewModel
import com.example.ui.ReportAnalyticsSnapshot
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.components.AnimatedNumberText
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.MotionSpecs
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.recessedWell
import com.example.ui.components.rememberFloatingContentBottomPadding
import java.util.Locale

private val WEEKLY_MILESTONES = listOf(
    HabitMilestone("1_week", "🌱", "First Spark", 1, "Complete 1 full week target"),
    HabitMilestone("2_week", "⚡", "Momentum", 2, "2 consecutive weeks"),
    HabitMilestone("4_week", "🔥", "Month Master", 4, "4 consecutive weeks"),
    HabitMilestone("8_week", "🚀", "Two Months", 8, "8 consecutive weeks"),
    HabitMilestone("12_week", "🧠", "Quarter Loop", 12, "12 consecutive weeks"),
    HabitMilestone("26_week", "🏆", "Half Year", 26, "26 weeks dedication"),
    HabitMilestone("52_week", "👑", "Centurion", 52, "52 weeks legendary")
)

private val DAILY_MILESTONES = listOf(
    HabitMilestone("1_day", "🌱", "First Spark", 1, "Log your first day"),
    HabitMilestone("3_day", "⚡", "Momentum", 3, "3 days streak"),
    HabitMilestone("7_day", "🔥", "Week Streak", 7, "7 consecutive days"),
    HabitMilestone("14_day", "🚀", "Two Weeks", 14, "14 days unbroken"),
    HabitMilestone("21_day", "🧠", "Habit Builder", 21, "21 days habit loop"),
    HabitMilestone("30_day", "🏆", "Month Master", 30, "30 days dedication"),
    HabitMilestone("50_day", "💎", "Unbreakable", 50, "50 days resilience"),
    HabitMilestone("100_day", "👑", "Centurion", 100, "100 days legendary")
)

@Composable
fun ReportScreen(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier,
    isTwoPane: Boolean = false
) {
    val stats by viewModel.reportStats.collectAsStateWithLifecycle(initialValue = HabitStats())
    val analytics by viewModel.reportAnalytics.collectAsStateWithLifecycle(initialValue = ReportAnalyticsSnapshot())
    val correlationInsights by viewModel.correlationInsights.collectAsStateWithLifecycle()
    val activeTracker by viewModel.reportTracker.collectAsStateWithLifecycle()
    val allTrackers by viewModel.allTrackers.collectAsStateWithLifecycle()
    val vacationState by viewModel.vacationState.collectAsStateWithLifecycle()
    val dayRolloverHour by viewModel.dayRolloverHour.collectAsStateWithLifecycle()
    val today = remember(dayRolloverHour) { viewModel.getEffectiveToday() }
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    var trackerToAdjustReminder by remember { mutableStateOf<TrackerConfig?>(null) }
    var trackerToArchive by remember { mutableStateOf<TrackerConfig?>(null) }
    var trackerToDelete by remember { mutableStateOf<TrackerConfig?>(null) }

    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val appFont = remember(selectedFont) { ThemeStyles.getSelectedFontFamily(selectedFont) }
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val isGlass = palette.isGlass
    val isLight = !palette.isDark
    val cardBgColor = palette.cardSurface
    val modalBgColor = palette.modalSurface
    val neutralWellColor = palette.neutralWell
    val borderColor = palette.border
    val cardStroke = remember(selectedTheme, customBgHex) {
        ThemeStyles.getGlassBorderStroke(selectedTheme, customBgHex)
    }
    val primaryColor = palette.primary
    val accentTextColor = palette.accentOnSurface
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary
    val onPrimaryColor = palette.onPrimary

    val streakLabel = remember(activeTracker.type) {
        if (activeTracker.type == "bad") "Longest clean streak" else "Longest consecutive streak"
    }
    val streakSubtitle = remember(stats.bestStreakTimeline) {
        stats.bestStreakTimeline ?: "best record"
    }

    var trendFilter by remember { mutableStateOf("all") }
    var dowFilter by remember { mutableStateOf("all") }
    var selectedReportTab by remember { mutableIntStateOf(0) }

    val monthlyData = remember(analytics, trendFilter) {
        if (trendFilter == "year") analytics.monthlyTrendYear else analytics.monthlyTrendAll
    }
    val dayOfWeekPoints = remember(analytics, dowFilter) {
        if (dowFilter == "year") analytics.dayOfWeekYear else analytics.dayOfWeekAll
    }

    val isWeeklyQuota = activeTracker.frequencyType == "weekly_quota"
    val milestonesList = if (isWeeklyQuota) WEEKLY_MILESTONES else DAILY_MILESTONES

    val effectiveStreak = maxOf(stats.currentStreak, stats.bestStreak)
    val unlockedCount = remember(effectiveStreak, milestonesList) {
        milestonesList.count { effectiveStreak >= it.targetDays }
    }

    val monthProgressFraction = remember(analytics.currentMonthLoggedDays, analytics.daysInCurrentMonth) {
        (analytics.currentMonthLoggedDays.toFloat() / analytics.daysInCurrentMonth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }
    val monthPercent = remember(monthProgressFraction) { (monthProgressFraction * 100).toInt() }
    val listBottomClearance = rememberFloatingContentBottomPadding()

    CompositionLocalProvider(LocalEtchaPalette provides palette) {
        Box(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(allTrackers, key = { it.id }) { tracker ->
                        val isSelected = tracker.id == activeTracker.id
                        val isArchived = tracker.isArchived
                        val chipShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(chipShape)
                                .liquidGlassSurface(
                                    shape = chipShape,
                                    palette = palette,
                                    tier = if (isSelected) LiquidGlassTier.ELEVATED else LiquidGlassTier.SUBTLE,
                                    overrideFill = if (isSelected) primaryColor.copy(alpha = 0.22f) else palette.glassSurface
                                )
                                .then(
                                    if (isSelected) Modifier.border(1.5.dp, primaryColor, chipShape)
                                    else Modifier
                                )
                                .clickable { viewModel.selectReportTracker(tracker.id) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = if (isArchived) "📦 ${tracker.icon}" else tracker.icon, fontSize = 14.sp)
                                Text(
                                    text = if (isArchived) "${tracker.title} (Archived)" else tracker.title,
                                    fontFamily = appFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accentTextColor else (if (isArchived) secondaryTextColor else textColor)
                                )
                            }
                        }
                    }
                }

                if (activeTracker.isArchived) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.subtleGlassSurface)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "📦", fontSize = 13.sp)
                            Text(
                                text = "Archived Habit — Past logs, streaks, and milestone achievements are safely preserved.",
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                color = secondaryTextColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DesignTokens.ScreenHorizontalPadding, vertical = 6.dp)
                        .heightIn(min = DesignTokens.SegmentedTabHeight)
                        .height(IntrinsicSize.Max)
                        .recessedWell(RoundedCornerShape(14.dp), isLight = isLight)
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            palette = palette,
                            tier = LiquidGlassTier.SUBTLE
                        )
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedReportTab == 0) primaryColor else Color.Transparent)
                            .clickable { selectedReportTab = 0 }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📊 Analytics & Streaks",
                            fontFamily = appFont,
                            color = if (selectedReportTab == 0) onPrimaryColor else secondaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = if (selectedReportTab == 0) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedReportTab == 1) primaryColor else Color.Transparent)
                            .clickable { selectedReportTab = 1 }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🟩 Year Heatmap",
                            fontFamily = appFont,
                            color = if (selectedReportTab == 1) onPrimaryColor else secondaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = if (selectedReportTab == 1) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AnimatedContent(
                    targetState = selectedReportTab,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(80))
                        }
                    },
                    label = "report_tab_transition",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    if (tab == 0) {
                        val maxContentWidth = if (isTwoPane) 1040.dp else 640.dp
                        val streakUnit = if (isWeeklyQuota) {
                            if (stats.bestStreak == 1) "week" else "weeks"
                        } else "days"

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottomClearance),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            item(key = "stats_grid") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CompactStatsCard(
                                            appFont = appFont,
                                            title = "Total logged days",
                                            value = "${analytics.loggedDaysCount}",
                                            subtitle = "out of ~${analytics.totalSpanDays} days",
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor,
                                            borderStroke = cardStroke,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 104.dp)
                                        )

                                        CompactStatsCard(
                                            appFont = appFont,
                                            title = "Total count",
                                            value = "${analytics.totalCount}",
                                            subtitle = analytics.countSubtitle,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor,
                                            borderStroke = cardStroke,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 104.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CompactStatsCard(
                                            appFont = appFont,
                                            title = "Avg per month",
                                            value = String.format(Locale.US, "%.1f", analytics.avgPerMonth),
                                            subtitle = analytics.avgSubtitle,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor,
                                            borderStroke = cardStroke,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 104.dp)
                                        )

                                        CompactStatsCard(
                                            appFont = appFont,
                                            title = streakLabel,
                                            value = "${stats.bestStreak} $streakUnit",
                                            subtitle = streakSubtitle,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor,
                                            borderStroke = cardStroke,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 104.dp)
                                        )
                                    }
                                }
                            }

                            item(key = "month_consistency") {
                                LiquidGlassCard(
                                    palette = palette,
                                    tier = LiquidGlassTier.ELEVATED,
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = maxContentWidth)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "THIS MONTH'S CONSISTENCY",
                                                fontFamily = appFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                letterSpacing = 0.5.sp,
                                                color = secondaryTextColor
                                            )
                                            Text(
                                                text = "${analytics.currentMonthLoggedDays} of ${analytics.daysInCurrentMonth} days logged",
                                                fontFamily = appFont,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.5.sp,
                                                color = textColor
                                            )
                                        }
                                        AnimatedNumberText(
                                            value = monthPercent,
                                            suffix = "%",
                                            fontFamily = appFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 24.sp,
                                            color = accentTextColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    val animatedMonthProgress = if (reducedMotion) {
                                        monthProgressFraction
                                    } else {
                                        animateFloatAsState(
                                            targetValue = monthProgressFraction,
                                            animationSpec = MotionSpecs.SnappyFloatSpring,
                                            label = "month_consistency_bar"
                                        ).value
                                    }
                                    LinearProgressIndicator(
                                        progress = { animatedMonthProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .recessedWell(RoundedCornerShape(4.dp), isLight = isLight)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = primaryColor,
                                        trackColor = borderColor.copy(alpha = if (isLight) 0.45f else 0.34f)
                                    )
                                }
                            }

                            item(key = "weekly_consistency") {
                                Box(modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth)) {
                                    WeeklyConsistencyChartCard(
                                        appFont = appFont,
                                        points = analytics.weeklyConsistency,
                                        primaryColor = primaryColor,
                                        textColor = textColor,
                                        secondaryTextColor = secondaryTextColor,
                                        cardBgColor = cardBgColor,
                                        borderColor = borderColor
                                    )
                                }
                            }

                            item(key = "milestones_section") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "STREAK MILESTONES",
                                            fontFamily = appFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            letterSpacing = 0.6.sp,
                                            color = secondaryTextColor
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(primaryColor.copy(alpha = 0.14f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "$unlockedCount / ${milestonesList.size} unlocked",
                                                fontFamily = appFont,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentTextColor
                                            )
                                        }
                                    }

                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(milestonesList, key = { it.id }) { milestone ->
                                            val isUnlocked = effectiveStreak >= milestone.targetDays
                                            val progress = (effectiveStreak.toFloat() / milestone.targetDays.toFloat()).coerceIn(0f, 1f)
                                            val badgeBg = if (isUnlocked) primaryColor.copy(alpha = 0.24f) else neutralWellColor
                                            val cardShape = RoundedCornerShape(18.dp)

                                            LiquidGlassCard(
                                                palette = palette,
                                                tier = if (isUnlocked) LiquidGlassTier.ELEVATED else LiquidGlassTier.CARD,
                                                shape = cardShape,
                                                overrideFill = if (isUnlocked) primaryColor.copy(alpha = 0.14f) else null,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                                modifier = Modifier
                                                    .width(142.dp)
                                                    .heightIn(min = 152.dp)
                                                    .then(
                                                        if (isUnlocked) Modifier.border(1.3.dp, primaryColor.copy(alpha = 0.6f), cardShape)
                                                        else Modifier
                                                    )
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    MilestoneProgressRingBadge(
                                                        icon = milestone.icon,
                                                        progress = progress,
                                                        isUnlocked = isUnlocked,
                                                        primaryColor = primaryColor,
                                                        trackColor = borderColor.copy(alpha = 0.4f),
                                                        badgeBgColor = badgeBg
                                                    )

                                                    Text(
                                                        text = milestone.title,
                                                        fontFamily = appFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.5.sp,
                                                        color = textColor,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Text(
                                                        text = milestone.description,
                                                        fontFamily = appFont,
                                                        fontSize = 10.sp,
                                                        color = secondaryTextColor,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    if (isUnlocked) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .background(primaryColor)
                                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                        ) {
                                                            Text(
                                                                text = "UNLOCKED",
                                                                fontFamily = appFont,
                                                                fontSize = 9.sp,
                                                                letterSpacing = 0.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = onPrimaryColor,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = if (isWeeklyQuota) "$effectiveStreak / ${milestone.targetDays} wks" else "$effectiveStreak / ${milestone.targetDays} d",
                                                            fontFamily = appFont,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = secondaryTextColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "monthly_trend") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "MONTHLY TREND",
                                            fontFamily = appFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            letterSpacing = 0.6.sp,
                                            color = secondaryTextColor
                                        )

                                        FilterSelector(
                                            selected = trendFilter,
                                            onSelect = { trendFilter = it },
                                            appFont = appFont,
                                            primaryColor = primaryColor,
                                            accentTextColor = accentTextColor,
                                            secondaryTextColor = secondaryTextColor,
                                            borderColor = borderColor,
                                            isLight = isLight
                                        )
                                    }

                                    LiquidGlassCard(
                                        palette = palette,
                                        tier = LiquidGlassTier.CARD,
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        InteractiveMonthlyTrendChart(
                                            appFont = appFont,
                                            dataPoints = monthlyData,
                                            lineColor = primaryColor,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            gridColor = borderColor,
                                            cardBgColor = cardBgColor
                                        )
                                    }
                                }
                            }

                            item(key = "dow_chart") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "BY DAY OF WEEK",
                                            fontFamily = appFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            letterSpacing = 0.6.sp,
                                            color = secondaryTextColor
                                        )

                                        FilterSelector(
                                            selected = dowFilter,
                                            onSelect = { dowFilter = it },
                                            appFont = appFont,
                                            primaryColor = primaryColor,
                                            accentTextColor = accentTextColor,
                                            secondaryTextColor = secondaryTextColor,
                                            borderColor = borderColor,
                                            isLight = isLight
                                        )
                                    }

                                    LiquidGlassCard(
                                        palette = palette,
                                        tier = LiquidGlassTier.CARD,
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        InteractiveDayOfWeekBarChart(
                                            appFont = appFont,
                                            dataPoints = dayOfWeekPoints,
                                            primaryColor = primaryColor,
                                            secondaryTextColor = secondaryTextColor,
                                            gridColor = borderColor,
                                            cardBgColor = modalBgColor
                                        )
                                    }
                                }
                            }

                            if (analytics.moodBreakdown.isNotEmpty() || analytics.timeOfDayBreakdown.isNotEmpty()) {
                                item(key = "mood_rhythm") {
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth)) {
                                        MoodAndRhythmBreakdownCard(
                                            appFont = appFont,
                                            moods = analytics.moodBreakdown,
                                            timeOfDay = analytics.timeOfDayBreakdown,
                                            primaryColor = primaryColor,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor
                                        )
                                    }
                                }
                            }

                            item(key = "patterns_insights") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "PATTERNS & INSIGHTS",
                                        fontFamily = appFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        letterSpacing = 0.6.sp,
                                        color = secondaryTextColor,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )

                                    LiquidGlassCard(
                                        palette = palette,
                                        tier = LiquidGlassTier.CARD,
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(primaryColor.copy(alpha = 0.14f))
                                                    .border(0.5.dp, primaryColor.copy(alpha = 0.35f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = "Highlight Icon",
                                                    tint = accentTextColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Text(
                                                text = analytics.annualInsights,
                                                fontFamily = appFont,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = textColor,
                                                lineHeight = 19.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "behavioral_insights") {
                                Box(modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth)) {
                                    BehavioralInsightsSection(
                                        insights = correlationInsights,
                                        appFont = appFont,
                                        primaryColor = primaryColor,
                                        cardBgColor = cardBgColor,
                                        borderColor = borderColor,
                                        cardStroke = cardStroke,
                                        textColor = textColor,
                                        secondaryTextColor = secondaryTextColor,
                                        isLight = isLight,
                                        isGlass = isGlass,
                                        onAdjustReminder = { trackerId ->
                                            val target = allTrackers.find { it.id == trackerId }
                                            if (target != null) {
                                                trackerToAdjustReminder = target
                                            } else {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "Open Settings or edit the habit to fine-tune reminder timing.",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        HeatmapScreen(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            UnifiedHabitSettingsSheet(
                tracker = trackerToAdjustReminder,
                initialTab = 2,
                today = today,
                vacationState = vacationState,
                canDelete = allTrackers.size > 1,
                onDismiss = { trackerToAdjustReminder = null },
                onPauseUntil = { id, dateStr -> viewModel.setTrackerPausedUntil(id, dateStr) },
                onArchive = { trackerToArchive = it },
                onDelete = { trackerToDelete = it },
                viewModel = viewModel,
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor,
                selectedTheme = selectedTheme
            )

            ArchiveTrackerDialog(
                tracker = trackerToArchive,
                onDismiss = { trackerToArchive = null },
                onConfirm = { id -> viewModel.archiveTracker(id) },
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor
            )

            DeleteTrackerDialog(
                tracker = trackerToDelete,
                onDismiss = { trackerToDelete = null },
                onConfirm = { id -> viewModel.deleteTracker(id) },
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor
            )
        }
    }
}
