package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TodayHabitItem
import com.example.ui.TodayHabitStatus
import com.example.ui.TrackerConfig
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayHabitDetailSheet(
    item: TodayHabitItem?,
    themeConfig: HomeThemeConfig,
    onDismiss: () -> Unit,
    onFocusOnCalendar: (String) -> Unit,
    onQuickIncrement: (String) -> Unit,
    onOpenJournal: (String) -> Unit,
    onOpenEdit: (TodayHabitItem) -> Unit,
    onViewHistory: (String) -> Unit,
    onViewReports: (String) -> Unit,
    onStartFocus: (TrackerConfig) -> Unit = {}
) {
    if (item == null) return
    val palette = LocalEtchaPalette.current
    val tracker = item.tracker
    val primaryAccent = themeConfig.accentTextColor
    val onPrimary = themeConfig.onPrimaryColor
    val dangerColor = themeConfig.dangerColor
    val isBad = tracker.type == "bad"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.modalSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(themeConfig.primaryColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = tracker.icon, fontSize = 24.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tracker.title,
                        fontFamily = themeConfig.appFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeConfig.textColor
                    )
                    Text(
                        text = item.statusLabel,
                        fontFamily = themeConfig.appFont,
                        fontSize = 12.sp,
                        color = if (item.status == TodayHabitStatus.BAD_SLIP) dangerColor else themeConfig.secondaryTextColor
                    )
                }
            }

            if (item.targetCount > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Today's Progress: ${item.todayCount} / ${item.targetCount}",
                        fontFamily = themeConfig.appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeConfig.textColor
                    )
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = themeConfig.primaryColor,
                        trackColor = themeConfig.borderColor.copy(alpha = 0.28f)
                    )
                }
            }

            if (item.isWeeklyQuota) {
                val quotaFraction = (item.weeklyCompletedDays.toFloat() / item.weeklyTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "This Week: ${item.weeklyCompletedDays} / ${item.weeklyTarget} days",
                        fontFamily = themeConfig.appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeConfig.textColor
                    )
                    LinearProgressIndicator(
                        progress = { quotaFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = themeConfig.primaryColor,
                        trackColor = themeConfig.borderColor.copy(alpha = 0.28f)
                    )
                }
            }

            LiquidGlassCard(
                palette = palette,
                tier = LiquidGlassTier.SUBTLE,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val freqDesc = when (tracker.frequencyType) {
                    "weekdays" -> "Weekdays (Mon–Fri)"
                    "custom_days", "weekly" -> "Custom Days (${tracker.targetDays})"
                    "weekly_quota", "3x_week" -> "Weekly Quota (${item.weeklyTarget} days/wk)"
                    else -> "Daily"
                }
                val remDesc = if (tracker.reminderEnabled) {
                    "Reminder On · ${tracker.reminderTime}"
                } else {
                    "Individual reminder Off"
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Schedule: $freqDesc",
                        fontFamily = themeConfig.appFont,
                        fontSize = 12.sp,
                        color = themeConfig.textColor
                    )
                    Text(
                        text = remDesc,
                        fontFamily = themeConfig.appFont,
                        fontSize = 11.5.sp,
                        color = themeConfig.secondaryTextColor
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onQuickIncrement(tracker.id)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBad) dangerColor.copy(alpha = 0.14f) else themeConfig.primaryColor,
                        contentColor = if (isBad) dangerColor else onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("detail_quick_action_button")
                ) {
                    Text(
                        text = when {
                            isBad -> "Log Slip"
                            item.targetCount > 1 || tracker.type == "misc" || item.status == TodayHabitStatus.COMPLETED -> "+1 Log"
                            else -> "Check In"
                        },
                        fontFamily = themeConfig.appFont,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        onOpenJournal(tracker.id)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, themeConfig.borderColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "✍️ Journal",
                        fontFamily = themeConfig.appFont,
                        color = themeConfig.textColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isBad) {
                OutlinedButton(
                    onClick = {
                        onStartFocus(tracker)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, themeConfig.primaryColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_focus_button")
                ) {
                    Text(
                        text = "⏱️ Start Focus Session (${tracker.defaultFocusMinutes}m)",
                        fontFamily = themeConfig.appFont,
                        color = primaryAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onViewHistory(tracker.id)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, themeConfig.borderColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("detail_view_history_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(16.dp))
                        Text("History", fontFamily = themeConfig.appFont, color = themeConfig.textColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onViewReports(tracker.id)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, themeConfig.borderColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("detail_view_reports_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(16.dp))
                        Text("Reports", fontFamily = themeConfig.appFont, color = themeConfig.textColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = {
                        onFocusOnCalendar(tracker.id)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Show on Calendar",
                        fontFamily = themeConfig.appFont,
                        color = primaryAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenEdit(item)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = themeConfig.secondaryTextColor, modifier = Modifier.size(15.dp))
                        Text("Edit Habit", fontFamily = themeConfig.appFont, color = themeConfig.secondaryTextColor)
                    }
                }
            }
        }
    }
}
