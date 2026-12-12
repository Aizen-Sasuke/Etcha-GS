package com.example.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import androidx.core.content.ContextCompat
import com.example.ui.ResolvedThemePalette
import com.example.ui.ThemeData
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.recessedWell
import com.example.worker.ReminderManager

private val SHAPE_OPTIONS = listOf(
    "rounded_square" to "Rounded",
    "square" to "Square",
    "circle" to "Circle",
    "squircle" to "Squircle",
    "pill" to "Pill",
    "diamond" to "Diamond"
)

private val CHECK_OPTIONS = listOf(
    "tick" to "Tick",
    "cross" to "Cross",
    "dot" to "Dot",
    "number" to "Number",
    "filled" to "Filled",
    "ring" to "Ring",
    "bar" to "Bar"
)

private val ROLLOVER_HOURS = listOf(
    0 to "12 AM",
    1 to "1 AM",
    2 to "2 AM",
    3 to "3 AM",
    4 to "4 AM"
)

@Composable
fun PrefAppearanceSection(
    selectedTheme: String,
    selectedFont: String,
    ambientMotionEnabled: Boolean,
    customHex: String?,
    customBgHex: String?,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onOpenThemePicker: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onToggleAmbientMotion: (Boolean) -> Unit,
    onCustomPrimaryHex: (String) -> Unit,
    onCustomBackgroundHex: (String) -> Unit
) {
    val neutralStroke = palette.border.copy(alpha = 0.45f)
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val currentThemeName = ThemeData.ALL_THEMES.find { it.id == selectedTheme }?.name ?: "Custom"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(onClick = onOpenThemePicker)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.16f))
                    .border(0.75.dp, palette.primary.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    "Theme Studio",
                    fontFamily = appFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    "47 palettes & custom colors",
                    fontFamily = appFont,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
            }
            Text(
                currentThemeName,
                fontFamily = appFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accentOnSurface
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open Theme Studio",
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)

        val currentFontName = ThemeStyles.getFontDisplayName(selectedFont)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(onClick = onOpenFontPicker)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.subtleGlassSurface)
                    .border(0.75.dp, neutralStroke, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aa",
                    fontFamily = appFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentOnSurface
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    "Font",
                    fontFamily = appFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    "App-wide typography style",
                    fontFamily = appFont,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
            }
            Text(
                currentFontName,
                fontFamily = appFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Select Font",
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.subtleGlassSurface)
                        .border(0.75.dp, neutralStroke, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "✨", fontSize = 14.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Ambient Background Motion",
                        fontFamily = appFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Animate ambient backdrops & shader motion on glass themes (off keeps scrolling crisp)",
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = palette.textSecondary
                    )
                }
            }
            Switch(
                checked = ambientMotionEnabled,
                onCheckedChange = onToggleAmbientMotion,
                modifier = Modifier.testTag("pref_ambient_motion_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.neutralWell
                )
            )
        }

        if (selectedTheme == "custom") {
            HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Text("Accent Color", fontFamily = appFont, fontSize = 13.sp, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                CustomColorPicker(
                    appFont = appFont,
                    initialHex = customHex,
                    textColor = palette.textPrimary,
                    secondaryTextColor = palette.textSecondary,
                    borderColor = palette.border,
                    isLightSurface = !palette.isDark,
                    onColorChanged = onCustomPrimaryHex
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text("Background Color", fontFamily = appFont, fontSize = 13.sp, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                CustomColorPicker(
                    appFont = appFont,
                    initialHex = customBgHex,
                    textColor = palette.textPrimary,
                    secondaryTextColor = palette.textSecondary,
                    borderColor = palette.border,
                    isLightSurface = !palette.isDark,
                    onColorChanged = onCustomBackgroundHex
                )
            }
        }
    }
}

@Composable
fun PrefCalendarVisualsSection(
    calendarCellShapeName: String,
    checkmarkStyleName: String,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onSelectCellShape: (String) -> Unit,
    onSelectCheckmarkStyle: (String) -> Unit
) {
    val isLight = !palette.isDark
    val neutralStroke = palette.border.copy(alpha = 0.45f)
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Calendar Visuals",
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontFamily = appFont,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Swipe options →",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontFamily = appFont
            )
        }

        Text(
            "Cell Shape",
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = appFont,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SHAPE_OPTIONS.forEach { (sKey, sLabel) ->
                val isSelected = calendarCellShapeName == sKey
                val shapeObj = ThemeStyles.getCalendarCellShape(sKey)
                val pillShape = RoundedCornerShape(14.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .widthIn(min = 66.dp)
                        .heightIn(min = 78.dp)
                        .clip(pillShape)
                        .background(if (isSelected) palette.primary.copy(alpha = 0.14f) else palette.subtleGlassSurface)
                        .border(
                            width = if (isSelected) 1.4.dp else 0.75.dp,
                            color = if (isSelected) palette.primary.copy(alpha = 0.72f) else neutralStroke,
                            shape = pillShape
                        )
                        .clickable { onSelectCellShape(sKey) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(shapeObj)
                            .background(if (isSelected) palette.primary.copy(alpha = 0.22f) else palette.neutralWell)
                            .border(
                                width = if (isSelected) 1.8.dp else 1.1.dp,
                                color = if (isSelected) palette.primary else neutralStroke,
                                shape = shapeObj
                            )
                    )
                    Text(
                        sLabel,
                        color = if (isSelected) palette.accentOnSurface else palette.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = appFont,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            color = neutralStroke,
            thickness = 0.5.dp,
            modifier = Modifier.padding(top = 14.dp)
        )

        Text(
            "Checkmark Style",
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = appFont,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CHECK_OPTIONS.size, key = { CHECK_OPTIONS[it].first }) { index ->
                val (cKey, cLabel) = CHECK_OPTIONS[index]
                val isSelected = checkmarkStyleName == cKey
                val cellShapeObj = ThemeStyles.getCalendarCellShape(calendarCellShapeName)
                val pillShape = RoundedCornerShape(14.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .widthIn(min = 66.dp)
                        .heightIn(min = 78.dp)
                        .clip(pillShape)
                        .background(if (isSelected) palette.primary.copy(alpha = 0.14f) else palette.subtleGlassSurface)
                        .border(
                            width = if (isSelected) 1.4.dp else 0.75.dp,
                            color = if (isSelected) palette.primary.copy(alpha = 0.72f) else neutralStroke,
                            shape = pillShape
                        )
                        .clickable { onSelectCheckmarkStyle(cKey) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(cellShapeObj)
                            .background(palette.primary.copy(alpha = if (cKey == "filled") 0.22f else 0.15f))
                            .completedCellCornerGlow(palette.primary)
                            .border(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) palette.primary else neutralStroke,
                                shape = cellShapeObj
                            )
                    ) {
                        CalendarCompletionIndicator(
                            dayNumber = 14,
                            totalSum = 2,
                            targetCount = 1,
                            isCompleted = true,
                            isPartial = false,
                            isToday = false,
                            isCurrentMonth = true,
                            hasNotes = false,
                            moodTag = null,
                            cellShapeKey = calendarCellShapeName,
                            cellShape = cellShapeObj,
                            checkmarkStyleName = cKey,
                            primaryColor = palette.primary,
                            textColor = palette.textPrimary,
                            secondaryTextColor = palette.textSecondary,
                            appFont = appFont,
                            accentTextColor = palette.accentOnSurface
                        )
                    }
                    Text(
                        cLabel,
                        color = if (isSelected) palette.accentOnSurface else palette.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = appFont,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PrefBehaviorSection(
    dayRolloverHour: Int,
    celebrationsEnabled: Boolean,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onSelectRolloverHour: (Int) -> Unit,
    onToggleCelebrations: (Boolean) -> Unit
) {
    val isLight = !palette.isDark
    val neutralStroke = palette.border.copy(alpha = 0.45f)
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Behavior & Night Owl Mode",
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontFamily = appFont,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Day Rollover Cutoff",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (dayRolloverHour == 0) "Midnight (12 AM)" else "$dayRolloverHour:00 AM",
                        color = palette.accentOnSurface,
                        fontSize = 12.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Habits logged before this hour count towards the previous day. Perfect for late-night routines!",
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontFamily = appFont
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .recessedWell(RoundedCornerShape(10.dp), isLight = isLight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.neutralWell)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ROLLOVER_HOURS.forEach { (h, label) ->
                        val isSelected = dayRolloverHour == h
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSelected) palette.primary else Color.Transparent)
                                .clickable { onSelectRolloverHour(h) }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) palette.onPrimary else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Celebration Effects",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Play confetti & haptic feedback on streak milestones and logs",
                        color = palette.textSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontFamily = appFont
                    )
                }
                Switch(
                    checked = celebrationsEnabled,
                    onCheckedChange = onToggleCelebrations,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onPrimary,
                        checkedTrackColor = palette.primary,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.neutralWell
                    )
                )
            }
        }
    }
}

@Composable
fun PrefRemindersSection(
    context: Context,
    remindersEnabled: Boolean,
    reminderTime: String,
    customReminderCount: Int,
    permissionLauncher: ManagedActivityResultLauncher<String, Boolean>,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onOpenTimeDialog: () -> Unit
) {
    val isLight = !palette.isDark
    val neutralStroke = palette.border.copy(alpha = 0.45f)
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Daily Reminder Notifications",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontFamily = appFont,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (customReminderCount > 0) {
                        "Covers active habits without custom alerts ($customReminderCount custom active)"
                    } else {
                        "Global fallback alert when habits have no custom reminder"
                    },
                    color = palette.textSecondary,
                    fontFamily = appFont,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            }
            Switch(
                checked = remindersEnabled,
                onCheckedChange = { isChecked ->
                    if (isChecked) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPermission) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetRemindersEnabled(true)
                                ReminderManager.scheduleReminder(context, reminderTime)
                            }
                        } else {
                            onSetRemindersEnabled(true)
                            ReminderManager.scheduleReminder(context, reminderTime)
                        }
                    } else {
                        onSetRemindersEnabled(false)
                        ReminderManager.cancelReminder(context)
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.neutralWell
                )
            )
        }

        if (remindersEnabled) {
            HorizontalDivider(color = neutralStroke, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .recessedWell(RoundedCornerShape(10.dp), isLight = isLight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.neutralWell)
                    .clickable(onClick = onOpenTimeDialog)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Global Reminder Time:", color = palette.textPrimary, fontSize = 13.sp, fontFamily = appFont)
                Text(
                    text = "$reminderTime ⏰",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontFamily = appFont,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if ((remindersEnabled || customReminderCount > 0) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !ReminderManager.canScheduleExactAlarms(context)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.neutralWell)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Using approximate timing. Allow Exact Alarms for precise reminder delivery.",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = appFont,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                TextButton(
                    onClick = { ReminderManager.openExactAlarmSettings(context) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Settings",
                        color = palette.accentOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = appFont
                    )
                }
            }
        }
    }
}
