package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.HabitViewModel
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.VacationPauseHelper
import com.example.ui.VacationPauseState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.recessedWell
import java.time.LocalDate

private val HABIT_SETTINGS_TABS = listOf("Basics", "Schedule", "Alerts & Focus")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedHabitSettingsSheet(
    tracker: TrackerConfig?,
    initialTab: Int = 0,
    today: LocalDate,
    vacationState: VacationPauseState,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onPauseUntil: (trackerId: String, pausedUntilDate: String?) -> Unit,
    onArchive: (TrackerConfig) -> Unit,
    onDelete: (TrackerConfig) -> Unit,
    viewModel: HabitViewModel,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    selectedTheme: String
) {
    if (tracker == null) return

    val customPrimaryHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val palette = remember(selectedTheme, customPrimaryHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customPrimaryHex, customBgHex)
    }
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val accentTextColor = ThemeStyles.accentOnSurface(primaryColor, cardBgColor, fallbackInk = textColor)
    val isLight = ThemeStyles.isLightColor(cardBgColor.copy(alpha = 1f))
    val wellColor = ThemeStyles.getNeutralWellColor(selectedTheme)
    val dangerColor = ThemeStyles.semanticDangerColor(isLight)

    var selectedTab by remember(tracker.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var editTitle by remember(tracker.id) { mutableStateOf(tracker.title) }
    var editIcon by remember(tracker.id) { mutableStateOf(tracker.icon) }
    var editType by remember(tracker.id) { mutableStateOf(tracker.type) }
    var editTimeOfDay by remember(tracker.id) { mutableStateOf(tracker.timeOfDay) }
    var editFrequency by remember(tracker.id) {
        mutableStateOf(HabitViewModel.normalizeFrequencyType(tracker.frequencyType))
    }
    var editTargetCount by remember(tracker.id) { mutableIntStateOf(tracker.targetCount.coerceAtLeast(1)) }
    var editWeeklyTarget by remember(tracker.id) {
        mutableIntStateOf(if (tracker.weeklyTarget in 1..7) tracker.weeklyTarget else 3)
    }
    var editCustomDays by remember(tracker.id) {
        val canonical = HabitViewModel.normalizeTargetDays(tracker.targetDays)
        mutableStateOf(canonical.split(",").toSet())
    }
    var editReminderEnabled by remember(tracker.id) { mutableStateOf(tracker.reminderEnabled) }
    var editReminderTime by remember(tracker.id) { mutableStateOf(tracker.reminderTime) }
    var editFocusMinutes by remember(tracker.id) { mutableIntStateOf(tracker.defaultFocusMinutes.coerceIn(5, 180)) }

    val pauseBadge = remember(tracker.pausedUntilDate, vacationState, today) {
        VacationPauseHelper.formatTrackerPauseBadge(tracker.pausedUntilDate, vacationState, today)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cardBgColor
    ) {
        CompositionLocalProvider(LocalEtchaPalette provides palette) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .padding(bottom = 24.dp)
                    .testTag("unified_habit_settings_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                palette = palette,
                                tier = LiquidGlassTier.SUBTLE,
                                overrideFill = primaryColor.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = editIcon.ifBlank { tracker.icon }, fontSize = 22.sp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = editTitle.ifBlank { tracker.title },
                            fontFamily = appFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val remLabel = if (editReminderEnabled) "🔔 $editReminderTime" else "🔕 No alert"
                        val freqLabel = when (editFrequency) {
                            "weekdays" -> "Mon–Fri"
                            "custom_days" -> "${editCustomDays.size}d/wk"
                            "weekly_quota" -> "${editWeeklyTarget}x/wk"
                            else -> "Daily"
                        }
                        Text(
                            text = "${editType.replaceFirstChar { it.uppercase() }} · $freqLabel · $remLabel",
                            fontFamily = appFont,
                            fontSize = 11.5.sp,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Quick Actions Strip (Pause / Archive / Delete)
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassCard(
                        palette = palette,
                        tier = LiquidGlassTier.SUBTLE,
                        shape = RoundedCornerShape(12.dp),
                        overrideFill = if (tracker.pausedUntilDate != null) primaryColor.copy(alpha = 0.16f) else wellColor,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 44.dp)
                            .testTag("habit_settings_quick_pause")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tracker.pausedUntilDate != null) "🌴 Paused" else "🌴 Pause",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tracker.pausedUntilDate != null) accentTextColor else textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    LiquidGlassCard(
                        palette = palette,
                        tier = LiquidGlassTier.SUBTLE,
                        shape = RoundedCornerShape(12.dp),
                        overrideFill = wellColor,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        onClick = {
                            onDismiss()
                            onArchive(tracker)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 44.dp)
                            .testTag("habit_settings_quick_archive")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "📦 Archive",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    LiquidGlassCard(
                        palette = palette,
                        tier = LiquidGlassTier.SUBTLE,
                        shape = RoundedCornerShape(12.dp),
                        overrideFill = if (canDelete) dangerColor.copy(alpha = 0.12f) else wellColor,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        onClick = if (canDelete) {
                            {
                                onDismiss()
                                onDelete(tracker)
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 44.dp)
                            .testTag("habit_settings_quick_delete")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Habit",
                                tint = if (canDelete) dangerColor else secondaryTextColor.copy(alpha = 0.45f),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Delete",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canDelete) dangerColor else secondaryTextColor.copy(alpha = 0.45f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Segmented 3-Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .recessedWell(RoundedCornerShape(12.dp), isLight = isLight)
                        .clip(RoundedCornerShape(12.dp))
                        .background(wellColor)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HABIT_SETTINGS_TABS.forEachIndexed { idx, label ->
                        val isSel = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSel) primaryColor else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                .testTag("habit_settings_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) onPrimaryColor else secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Tab Body
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> TrackerBasicsFields(
                            title = editTitle,
                            onTitleChange = { editTitle = it },
                            icon = editIcon,
                            onIconChange = { editIcon = it },
                            type = editType,
                            onTypeChange = { editType = it },
                            targetCount = editTargetCount,
                            onTargetCountChange = { editTargetCount = it },
                            appFont = appFont,
                            primaryColor = primaryColor,
                            onPrimaryColor = onPrimaryColor,
                            accentTextColor = accentTextColor,
                            textColor = textColor,
                            secondaryTextColor = secondaryTextColor,
                            borderColor = borderColor,
                            wellColor = wellColor,
                            isLight = isLight
                        )

                        1 -> {
                            TrackerScheduleFields(
                                timeOfDay = editTimeOfDay,
                                onTimeOfDayChange = { editTimeOfDay = it },
                                frequency = editFrequency,
                                onFrequencyChange = { editFrequency = it },
                                weeklyTarget = editWeeklyTarget,
                                onWeeklyTargetChange = { editWeeklyTarget = it },
                                customDays = editCustomDays,
                                onCustomDaysChange = { editCustomDays = it },
                                appFont = appFont,
                                primaryColor = primaryColor,
                                onPrimaryColor = onPrimaryColor,
                                textColor = textColor,
                                secondaryTextColor = secondaryTextColor,
                                borderColor = borderColor,
                                wellColor = wellColor,
                                isLight = isLight
                            )

                            LiquidGlassCard(
                                palette = palette,
                                tier = LiquidGlassTier.SUBTLE,
                                shape = RoundedCornerShape(14.dp),
                                accentGlow = false,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "🌴 Scheduled Pause & Rest",
                                        fontFamily = appFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = pauseBadge ?: "Pause temporarily without breaking streaks or Habit Strength.",
                                        fontFamily = appFont,
                                        fontSize = 11.sp,
                                        color = if (pauseBadge != null) accentTextColor else secondaryTextColor
                                    )

                                    val pauseOptions = remember(today) {
                                        listOf(
                                            "Resume" to null,
                                            "Today Only" to today.toString(),
                                            "3 Days" to today.plusDays(2).toString(),
                                            "7 Days" to today.plusDays(6).toString()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        pauseOptions.forEachIndexed { idx, (label, untilDate) ->
                                            val isCurrent = tracker.pausedUntilDate == untilDate
                                            LiquidGlassPill(
                                                selected = isCurrent,
                                                palette = palette,
                                                shape = RoundedCornerShape(10.dp),
                                                onClick = { onPauseUntil(tracker.id, untilDate) },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 42.dp)
                                                    .testTag("habit_settings_pause_$idx")
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontFamily = appFont,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCurrent) onPrimaryColor else textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            TrackerFocusDurationSection(
                                focusMinutes = editFocusMinutes,
                                onFocusMinutesChange = { editFocusMinutes = it },
                                appFont = appFont,
                                primaryColor = primaryColor,
                                accentTextColor = accentTextColor,
                                secondaryTextColor = secondaryTextColor,
                                borderColor = borderColor,
                                wellColor = wellColor
                            )

                            PerHabitReminderCard(
                                enabled = editReminderEnabled,
                                time = editReminderTime,
                                trackerType = editType,
                                frequencyType = editFrequency,
                                customDays = editCustomDays,
                                weeklyTarget = editWeeklyTarget,
                                onEnabledChange = { editReminderEnabled = it },
                                onTimeChange = { editReminderTime = it },
                                appFont = appFont,
                                primaryColor = primaryColor,
                                textColor = textColor,
                                secondaryTextColor = secondaryTextColor,
                                borderColor = borderColor,
                                cardBgColor = cardBgColor,
                                selectedTheme = selectedTheme
                            )
                        }
                    }
                }

                // Sticky Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                    ) {
                        Text(
                            fontFamily = appFont,
                            text = "Cancel",
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            if (editTitle.isNotBlank() && editIcon.isNotBlank()) {
                                val canonicalDays = HabitViewModel.normalizeTargetDays(editCustomDays.joinToString(","))
                                val targetDaysString = when (editFrequency) {
                                    "weekdays" -> "MON,TUE,WED,THU,FRI"
                                    "custom_days" -> canonicalDays
                                    else -> "MON,TUE,WED,THU,FRI,SAT,SUN"
                                }
                                val finalWeeklyTarget = if (editFrequency == "weekly_quota") editWeeklyTarget.coerceIn(1, 7) else 0
                                viewModel.updateTracker(
                                    id = tracker.id,
                                    title = editTitle,
                                    icon = editIcon,
                                    accentColor = tracker.accentColor,
                                    type = editType,
                                    frequencyType = editFrequency,
                                    targetDays = targetDaysString,
                                    targetCount = editTargetCount.coerceAtLeast(1),
                                    timeOfDay = editTimeOfDay,
                                    weeklyTarget = finalWeeklyTarget,
                                    reminderEnabled = editReminderEnabled,
                                    reminderTime = editReminderTime,
                                    defaultFocusMinutes = editFocusMinutes
                                )
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .testTag("edit_tracker_save_button")
                    ) {
                        Text(
                            fontFamily = appFont,
                            text = "Save Changes",
                            color = onPrimaryColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
