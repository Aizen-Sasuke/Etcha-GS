package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TodayDashboardState
import com.example.ui.TodayHabitItem
import com.example.ui.TodayHabitStatus
import com.example.ui.components.AnimatedNumberText
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.MotionSpecs
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.recessedWell
import com.example.ui.components.springPressScale
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DASHBOARD_DATE_FORMATTER = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedTodayDashboardCard(
    dashboard: TodayDashboardState,
    selectedTrackerId: String,
    selectedRoutineFilter: String,
    themeConfig: HomeThemeConfig,
    onQuickIncrement: (String) -> Unit,
    onOpenHabitDetail: (TodayHabitItem) -> Unit,
    onAddTrackerClick: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val primaryColor = themeConfig.primaryColor
    val textColor = themeConfig.textColor
    val secondaryTextColor = themeConfig.secondaryTextColor
    val borderColor = themeConfig.borderColor
    val appFont = themeConfig.appFont
    val isLight = !palette.isDark
    val onPrimaryTextColor = themeConfig.onPrimaryColor
    val primaryAccentTextColor = themeConfig.accentTextColor

    var isCardExpanded by remember { mutableStateOf(true) }
    var showAllAttention by remember { mutableStateOf(false) }
    var showCompletedGroup by remember { mutableStateOf(false) }
    var showRestGroup by remember { mutableStateOf(false) }

    val filterMatches: (TodayHabitItem) -> Boolean = { item ->
        selectedRoutineFilter == "all" || item.tracker.timeOfDay == selectedRoutineFilter
    }

    val filteredAttention = remember(dashboard.attentionItems, selectedRoutineFilter) {
        dashboard.attentionItems.filter(filterMatches)
    }
    val filteredAvoidance = remember(dashboard.avoidanceItems, selectedRoutineFilter) {
        dashboard.avoidanceItems.filter(filterMatches)
    }
    val filteredCompleted = remember(dashboard.completedItems, selectedRoutineFilter) {
        dashboard.completedItems.filter(filterMatches)
    }
    val filteredRest = remember(dashboard.restAndProtectedItems, selectedRoutineFilter) {
        dashboard.restAndProtectedItems.filter(filterMatches)
    }

    val targetProgress = dashboard.overallProgress.coerceIn(0f, 1f)
    val animatedProgress = if (reducedMotion) {
        targetProgress
    } else {
        animateFloatAsState(
            targetValue = targetProgress,
            animationSpec = tween(durationMillis = 260),
            label = "today_overall_progress"
        ).value
    }
    val progressPercent = (dashboard.overallProgress * 100).toInt()
    val dateHeader = remember(dashboard.effectiveToday) {
        dashboard.effectiveToday.format(DASHBOARD_DATE_FORMATTER)
    }
    val heroShape = RoundedCornerShape(22.dp)

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.ELEVATED,
        shape = heroShape,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .shadow(
                elevation = 10.dp,
                shape = heroShape,
                ambientColor = palette.ambientShadow,
                spotColor = palette.ambientShadow
            )
            .testTag("today_dashboard_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isCardExpanded = !isCardExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Today Overview",
                            fontFamily = appFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Text(
                            text = "· $dateHeader",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            color = secondaryTextColor,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (dashboard.isVacationActive) {
                            DashboardStatChip(
                                label = "🌴 Vacation",
                                bg = primaryColor.copy(alpha = 0.16f),
                                fg = primaryAccentTextColor,
                                appFont = appFont
                            )
                        }
                        if (dashboard.isTodayFrozen) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(primaryColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "🧊 Frozen",
                                    fontFamily = appFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAccentTextColor
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            dashboard.totalActiveCount == 0 -> "No active habits yet"
                            dashboard.dueTotalCount == 0 -> "No habits due right now · All clear"
                            dashboard.dueCompletedCount >= dashboard.dueTotalCount ->
                                "All ${dashboard.dueTotalCount} due habits complete!"
                            else ->
                                "${dashboard.dueCompletedCount} of ${dashboard.dueTotalCount} due complete · ${dashboard.dueTotalCount - dashboard.dueCompletedCount} remaining"
                        },
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        color = secondaryTextColor
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(primaryColor.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("today_overall_percentage")
                    ) {
                        AnimatedNumberText(
                            value = if (dashboard.totalActiveCount == 0) 0 else progressPercent,
                            suffix = "%",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccentTextColor
                        )
                    }
                    val arrowRotation = if (reducedMotion) {
                        if (isCardExpanded) 180f else 0f
                    } else {
                        animateFloatAsState(
                            targetValue = if (isCardExpanded) 180f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "today_expand_arrow"
                        ).value
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isCardExpanded) "Collapse Today Overview" else "Expand Today Overview",
                        tint = secondaryTextColor,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowRotation)
                    )
                }
            }

            if (dashboard.totalActiveCount > 0) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .recessedWell(RoundedCornerShape(3.dp), isLight = isLight)
                        .clip(RoundedCornerShape(3.dp)),
                    color = primaryColor,
                    trackColor = borderColor.copy(alpha = 0.28f)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (filteredAttention.isNotEmpty()) {
                            DashboardStatChip(
                                label = "${filteredAttention.size} Left",
                                bg = primaryColor.copy(alpha = 0.14f),
                                fg = primaryAccentTextColor,
                                appFont = appFont
                            )
                        }
                        if (filteredCompleted.isNotEmpty()) {
                            DashboardStatChip(
                                label = "✓ ${filteredCompleted.size} Done",
                                bg = borderColor.copy(alpha = 0.22f),
                                fg = textColor,
                                appFont = appFont
                            )
                        }
                        if (filteredRest.isNotEmpty()) {
                            DashboardStatChip(
                                label = "${filteredRest.size} Rest/Safe",
                                bg = borderColor.copy(alpha = 0.18f),
                                fg = secondaryTextColor,
                                appFont = appFont
                            )
                        }
                    }

                    if (dashboard.nextReminderText != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Next scheduled reminder",
                                tint = secondaryTextColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = dashboard.nextReminderText,
                                fontFamily = appFont,
                                fontSize = 10.5.sp,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isCardExpanded,
                enter = if (reducedMotion) EnterTransition.None else expandVertically(animationSpec = MotionSpecs.CardRevealSizeSpring) + fadeIn(tween(180)),
                exit = if (reducedMotion) ExitTransition.None else shrinkVertically(animationSpec = MotionSpecs.CardRevealSizeSpring) + fadeOut(tween(130))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dashboard.totalActiveCount == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.subtleGlassSurface)
                                .clickable { onAddTrackerClick() }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Create your first habit to build your Today Dashboard.",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                color = secondaryTextColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "+ Add",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccentTextColor
                            )
                        }
                    } else {
                        if (filteredAttention.isNotEmpty()) {
                            val visibleLimit = 5
                            val shownAttention = if (showAllAttention) filteredAttention else filteredAttention.take(visibleLimit)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                shownAttention.forEach { item ->
                                    TodayAttentionHabitRow(
                                        item = item,
                                        isSelected = item.tracker.id == selectedTrackerId,
                                        themeConfig = themeConfig,
                                        isLight = isLight,
                                        reducedMotion = reducedMotion,
                                        primaryAccentTextColor = primaryAccentTextColor,
                                        onPrimaryTextColor = onPrimaryTextColor,
                                        onQuickIncrement = { onQuickIncrement(item.tracker.id) },
                                        onOpenDetails = { onOpenHabitDetail(item) }
                                    )
                                }
                                if (filteredAttention.size > visibleLimit) {
                                    TextButton(
                                        onClick = { showAllAttention = !showAllAttention },
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .heightIn(min = 36.dp)
                                    ) {
                                        Text(
                                            text = if (showAllAttention) "Show fewer" else "Show all ${filteredAttention.size} needing attention",
                                            fontFamily = appFont,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryAccentTextColor
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(primaryColor.copy(alpha = 0.09f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (selectedRoutineFilter == "all") {
                                        "✨ Nothing pending right now — great momentum today!"
                                    } else {
                                        "✨ No pending habits in this routine right now."
                                    },
                                    fontFamily = appFont,
                                    fontSize = 11.5.sp,
                                    color = primaryAccentTextColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (filteredAvoidance.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                filteredAvoidance.forEach { item ->
                                    TodayAvoidanceHabitRow(
                                        item = item,
                                        isSelected = item.tracker.id == selectedTrackerId,
                                        themeConfig = themeConfig,
                                        reducedMotion = reducedMotion,
                                        onOpenDetails = { onOpenHabitDetail(item) }
                                    )
                                }
                            }
                        }

                        if (filteredCompleted.isNotEmpty()) {
                            CollapsibleDashboardGroup(
                                title = "✓ Completed today (${filteredCompleted.size})",
                                expanded = showCompletedGroup,
                                onToggle = { showCompletedGroup = !showCompletedGroup },
                                items = filteredCompleted,
                                themeConfig = themeConfig,
                                reducedMotion = reducedMotion,
                                primaryAccentTextColor = primaryAccentTextColor,
                                testTagName = "dashboard_completed_toggle",
                                onItemClick = onOpenHabitDetail
                            )
                        }

                        if (filteredRest.isNotEmpty()) {
                            CollapsibleDashboardGroup(
                                title = "🛋️ Rest, Paused & Frozen (${filteredRest.size})",
                                expanded = showRestGroup,
                                onToggle = { showRestGroup = !showRestGroup },
                                items = filteredRest,
                                themeConfig = themeConfig,
                                reducedMotion = reducedMotion,
                                primaryAccentTextColor = primaryAccentTextColor,
                                testTagName = "dashboard_rest_toggle",
                                onItemClick = onOpenHabitDetail
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatChip(
    label: String,
    bg: Color,
    fg: Color,
    appFont: FontFamily
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontFamily = appFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun TodayAttentionHabitRow(
    item: TodayHabitItem,
    isSelected: Boolean,
    themeConfig: HomeThemeConfig,
    isLight: Boolean,
    reducedMotion: Boolean,
    primaryAccentTextColor: Color,
    onPrimaryTextColor: Color,
    onQuickIncrement: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val rowShape = RoundedCornerShape(14.dp)
    val rowBg = if (isSelected) themeConfig.primaryColor.copy(alpha = 0.11f) else palette.subtleGlassSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(rowShape)
            .liquidGlassSurface(
                shape = rowShape,
                palette = palette,
                tier = LiquidGlassTier.SUBTLE,
                overrideFill = rowBg
            )
            .then(
                if (isSelected) Modifier.border(1.dp, themeConfig.primaryColor.copy(alpha = 0.55f), rowShape)
                else Modifier
            )
            .springPressScale(enabled = !reducedMotion, pressedScale = 0.985f, depressDp = 0.5.dp)
            .clickable { onOpenDetails() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("dashboard_habit_row_${item.tracker.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(themeConfig.primaryColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = item.tracker.icon, fontSize = 16.sp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.tracker.title,
                        fontFamily = themeConfig.appFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeConfig.textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.reminderSummary != null) {
                        Text(
                            text = item.reminderSummary,
                            fontFamily = themeConfig.appFont,
                            fontSize = 10.sp,
                            color = themeConfig.secondaryTextColor,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = item.statusLabel,
                    fontFamily = themeConfig.appFont,
                    fontSize = 11.sp,
                    color = if (item.status == TodayHabitStatus.IN_PROGRESS) primaryAccentTextColor else themeConfig.secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.targetCount > 1 || item.isWeeklyQuota) {
                    val barProgress = if (item.targetCount > 1) {
                        item.progressFraction
                    } else {
                        (item.weeklyCompletedDays.toFloat() / item.weeklyTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    }
                    val animatedBarProgress = if (reducedMotion) {
                        barProgress
                    } else {
                        animateFloatAsState(
                            targetValue = barProgress,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "row_progress_${item.tracker.id}"
                        ).value
                    }
                    LinearProgressIndicator(
                        progress = { animatedBarProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .recessedWell(RoundedCornerShape(2.dp), isLight = isLight)
                            .clip(RoundedCornerShape(2.dp)),
                        color = themeConfig.primaryColor,
                        trackColor = themeConfig.borderColor.copy(alpha = 0.25f)
                    )
                }
            }
        }

        val actionLabel = if (item.targetCount > 1 || item.tracker.type == "misc") "+1" else "Check In"
        Button(
            onClick = onQuickIncrement,
            colors = ButtonDefaults.buttonColors(
                containerColor = themeConfig.primaryColor,
                contentColor = onPrimaryTextColor
            ),
            shape = DesignTokens.ControlShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .widthIn(min = 84.dp)
                .heightIn(min = DesignTokens.ActionButtonHeight)
                .defaultMinSize(minWidth = 84.dp, minHeight = DesignTokens.ActionButtonHeight)
                .springPressScale(enabled = !reducedMotion, pressedScale = 0.94f)
                .testTag("dashboard_action_${item.tracker.id}")
        ) {
            Text(
                text = actionLabel,
                fontFamily = themeConfig.appFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TodayAvoidanceHabitRow(
    item: TodayHabitItem,
    isSelected: Boolean,
    themeConfig: HomeThemeConfig,
    reducedMotion: Boolean,
    onOpenDetails: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val isSlip = item.status == TodayHabitStatus.BAD_SLIP
    val dangerColor = themeConfig.dangerColor
    val rowShape = RoundedCornerShape(14.dp)
    val rowBg = when {
        isSlip -> dangerColor.copy(alpha = 0.11f)
        isSelected -> themeConfig.primaryColor.copy(alpha = 0.10f)
        else -> palette.subtleGlassSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(rowShape)
            .liquidGlassSurface(
                shape = rowShape,
                palette = palette,
                tier = LiquidGlassTier.SUBTLE,
                overrideFill = rowBg
            )
            .then(
                if (isSlip) Modifier.border(0.8.dp, dangerColor.copy(alpha = 0.45f), rowShape)
                else Modifier
            )
            .springPressScale(enabled = !reducedMotion, pressedScale = 0.985f)
            .clickable { onOpenDetails() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("dashboard_habit_row_${item.tracker.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = item.tracker.icon, fontSize = 18.sp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.tracker.title,
                    fontFamily = themeConfig.appFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeConfig.textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.statusLabel,
                    fontFamily = themeConfig.appFont,
                    fontSize = 11.sp,
                    color = if (isSlip) dangerColor else themeConfig.secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isSlip) dangerColor.copy(alpha = 0.14f)
                    else themeConfig.primaryColor.copy(alpha = 0.14f)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isSlip) "Slip logged" else "🛡️ Clean",
                fontFamily = themeConfig.appFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSlip) dangerColor else themeConfig.accentTextColor
            )
        }
    }
}

@Composable
private fun CollapsibleDashboardGroup(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    items: List<TodayHabitItem>,
    themeConfig: HomeThemeConfig,
    reducedMotion: Boolean,
    primaryAccentTextColor: Color,
    testTagName: String,
    onItemClick: (TodayHabitItem) -> Unit
) {
    val palette = LocalEtchaPalette.current
    val isLightTray = !palette.isDark
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .recessedWell(RoundedCornerShape(12.dp), isLight = isLightTray)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.subtleGlassSurface)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        val groupArrowRot = if (reducedMotion) {
            if (expanded) 180f else 0f
        } else {
            animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = MotionSpecs.BouncyPopSpring,
                label = "group_arrow_$testTagName"
            ).value
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .clickable { onToggle() }
                .padding(vertical = 4.dp)
                .testTag(testTagName),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = themeConfig.appFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = themeConfig.secondaryTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = title,
                tint = themeConfig.secondaryTextColor,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(groupArrowRot)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) EnterTransition.None else expandVertically(animationSpec = MotionSpecs.CardRevealSizeSpring) + fadeIn(tween(180)),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically(animationSpec = MotionSpecs.CardRevealSizeSpring) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier.padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onItemClick(item) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("dashboard_habit_row_${item.tracker.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = item.tracker.icon, fontSize = 14.sp)
                            Column {
                                Text(
                                    text = item.tracker.title,
                                    fontFamily = themeConfig.appFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = themeConfig.textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.statusLabel,
                                    fontFamily = themeConfig.appFont,
                                    fontSize = 10.5.sp,
                                    color = themeConfig.secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (item.status == TodayHabitStatus.COMPLETED) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Completed",
                                tint = primaryAccentTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
