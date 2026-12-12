package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.HabitViewModel
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassBottomSheet
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.worker.ReminderManager

private val DAY_ORDER_KEYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private val DAY_SHORT_LABELS = mapOf(
    "MON" to "Mon", "TUE" to "Tue", "WED" to "Wed",
    "THU" to "Thu", "FRI" to "Fri", "SAT" to "Sat", "SUN" to "Sun"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTrackerSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    viewModel: HabitViewModel,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    selectedTheme: String
) {
    if (!visible) return

    val palette = LocalEtchaPalette.current
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val accentTextColor = ThemeStyles.accentOnSurface(primaryColor, cardBgColor, fallbackInk = textColor)
    val isLight = !palette.isDark
    val wellColor = palette.neutralWell

    var newTitle by remember { mutableStateOf("") }
    var newIcon by remember { mutableStateOf("🎯") }
    var newTargetCount by remember { mutableIntStateOf(1) }
    var newWeeklyTarget by remember { mutableIntStateOf(3) }
    var newCustomDays by remember { mutableStateOf(setOf("MON", "WED", "FRI")) }
    var newType by remember { mutableStateOf("good") }
    var newTimeOfDay by remember { mutableStateOf("anytime") }
    var newFrequency by remember { mutableStateOf("daily") }
    var newReminderEnabled by remember { mutableStateOf(false) }
    var newReminderTime by remember { mutableStateOf("21:00") }
    var newFocusMinutes by remember { mutableIntStateOf(25) }

    LiquidGlassBottomSheet(
        onDismissRequest = onDismiss,
        palette = palette
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "New Custom Tracker",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                fontFamily = appFont
            )

            TrackerBasicsFields(
                title = newTitle,
                onTitleChange = { newTitle = it },
                icon = newIcon,
                onIconChange = { newIcon = it },
                type = newType,
                onTypeChange = { newType = it },
                targetCount = newTargetCount,
                onTargetCountChange = { newTargetCount = it },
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

            TrackerScheduleFields(
                timeOfDay = newTimeOfDay,
                onTimeOfDayChange = { newTimeOfDay = it },
                frequency = newFrequency,
                onFrequencyChange = { newFrequency = it },
                weeklyTarget = newWeeklyTarget,
                onWeeklyTargetChange = { newWeeklyTarget = it },
                customDays = newCustomDays,
                onCustomDaysChange = { newCustomDays = it },
                appFont = appFont,
                primaryColor = primaryColor,
                onPrimaryColor = onPrimaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                borderColor = borderColor,
                wellColor = wellColor,
                isLight = isLight
            )

            TrackerFocusDurationSection(
                focusMinutes = newFocusMinutes,
                onFocusMinutesChange = { newFocusMinutes = it },
                appFont = appFont,
                primaryColor = primaryColor,
                accentTextColor = accentTextColor,
                secondaryTextColor = secondaryTextColor,
                borderColor = borderColor,
                wellColor = wellColor
            )

            PerHabitReminderCard(
                enabled = newReminderEnabled,
                time = newReminderTime,
                trackerType = newType,
                frequencyType = newFrequency,
                customDays = newCustomDays,
                weeklyTarget = newWeeklyTarget,
                onEnabledChange = { newReminderEnabled = it },
                onTimeChange = { newReminderTime = it },
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                borderColor = borderColor,
                cardBgColor = cardBgColor,
                selectedTheme = selectedTheme
            )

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
                        if (newTitle.isNotBlank() && newIcon.isNotBlank()) {
                            val canonicalDays = HabitViewModel.normalizeTargetDays(newCustomDays.joinToString(","))
                            val targetDaysString = when (newFrequency) {
                                "weekdays" -> "MON,TUE,WED,THU,FRI"
                                "custom_days" -> canonicalDays
                                else -> "MON,TUE,WED,THU,FRI,SAT,SUN"
                            }
                            val finalWeeklyTarget = if (newFrequency == "weekly_quota") newWeeklyTarget else 0
                            viewModel.addTracker(
                                title = newTitle,
                                icon = newIcon,
                                accentColor = null,
                                type = newType,
                                frequencyType = newFrequency,
                                targetDays = targetDaysString,
                                targetCount = newTargetCount,
                                timeOfDay = newTimeOfDay,
                                weeklyTarget = finalWeeklyTarget,
                                reminderEnabled = newReminderEnabled,
                                reminderTime = newReminderTime,
                                defaultFocusMinutes = newFocusMinutes
                            )
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                ) {
                    Text(
                        fontFamily = appFont,
                        text = "Create",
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

@Composable
fun PerHabitReminderCard(
    enabled: Boolean,
    time: String,
    trackerType: String,
    frequencyType: String,
    customDays: Set<String>,
    weeklyTarget: Int,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (String) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    borderColor: Color,
    cardBgColor: Color,
    selectedTheme: String
) {
    val context = LocalContext.current
    val palette = LocalEtchaPalette.current
    var showTimePicker by remember { mutableStateOf(false) }
    var permissionDeniedHint by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedHint = false
            onEnabledChange(true)
        } else {
            permissionDeniedHint = true
            onEnabledChange(false)
        }
    }

    val isLight = ThemeStyles.isLightColor(cardBgColor.copy(alpha = 1f))
    val accentTextColor = ThemeStyles.accentOnSurface(primaryColor, cardBgColor, fallbackInk = textColor)
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val dangerColor = ThemeStyles.semanticDangerColor(isLight)

    val scheduleSummary = when (HabitViewModel.normalizeFrequencyType(frequencyType)) {
        "weekdays" -> "Mon – Fri"
        "custom_days" -> {
            val ordered = DAY_ORDER_KEYS.filter { it in customDays }.mapNotNull { DAY_SHORT_LABELS[it] }
            if (ordered.isEmpty()) "Selected days" else ordered.joinToString(", ")
        }
        "weekly_quota" -> "$weeklyTarget days/wk (pauses once goal met)"
        else -> "Every day"
    }

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.SUBTLE,
        shape = RoundedCornerShape(14.dp),
        accentGlow = enabled,
        overrideFill = if (enabled) primaryColor.copy(alpha = 0.11f) else palette.subtleGlassSurface,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Habit reminder",
                        tint = if (enabled) accentTextColor else secondaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Habit Reminder",
                            fontFamily = appFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = when {
                                !enabled -> "Off · Uses global reminder if enabled"
                                trackerType == "bad" -> "Mindful check-in · $scheduleSummary at $time"
                                else -> "$scheduleSummary at $time"
                            },
                            fontFamily = appFont,
                            fontSize = 11.sp,
                            color = secondaryTextColor
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    modifier = Modifier.testTag("habit_reminder_switch"),
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    permissionDeniedHint = false
                                    onEnabledChange(true)
                                }
                            } else {
                                permissionDeniedHint = false
                                onEnabledChange(true)
                            }
                        } else {
                            permissionDeniedHint = false
                            onEnabledChange(false)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = onPrimaryColor,
                        checkedTrackColor = primaryColor,
                        uncheckedThumbColor = secondaryTextColor,
                        uncheckedTrackColor = borderColor.copy(alpha = 0.25f)
                    )
                )
            }

            if (permissionDeniedHint) {
                Text(
                    text = "Notification permission was denied. Enable notifications for Etcha-GS in system settings to receive reminders.",
                    fontFamily = appFont,
                    fontSize = 11.sp,
                    color = dangerColor
                )
            }

            if (enabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardBgColor.copy(alpha = 0.9f))
                        .border(0.5.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable { showTimePicker = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("habit_reminder_time_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reminder Time",
                        fontFamily = appFont,
                        fontSize = 13.sp,
                        color = textColor
                    )
                    Text(
                        text = "$time ⏰",
                        fontFamily = appFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentTextColor
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ReminderManager.canScheduleExactAlarms(context)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(borderColor.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Exact alarm permission is off; Android may deliver alerts within a few minutes.",
                            fontFamily = appFont,
                            fontSize = 10.5.sp,
                            color = secondaryTextColor,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        TextButton(
                            onClick = { ReminderManager.openExactAlarmSettings(context) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("habit_exact_alarm_settings_button")
                        ) {
                            Text(
                                text = "Allow",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentTextColor
                            )
                        }
                    }
                }

                Text(
                    text = "Tip: If battery optimization is aggressive on your device, exempt Etcha-GS so reminders fire on time.",
                    fontFamily = appFont,
                    fontSize = 10.5.sp,
                    color = secondaryTextColor
                )
            }
        }
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialTime = time,
            onDismiss = { showTimePicker = false },
            onConfirm = { newTime ->
                onTimeChange(newTime)
                showTimePicker = false
            },
            appFont = appFont,
            primaryColor = primaryColor,
            textColor = textColor,
            secondaryTextColor = secondaryTextColor,
            cardBgColor = cardBgColor,
            borderColor = borderColor,
            isLight = isLight
        )
    }
}
