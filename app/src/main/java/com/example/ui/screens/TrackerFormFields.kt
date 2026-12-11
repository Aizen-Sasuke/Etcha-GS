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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.recessedWell

private val TRACKER_TYPE_OPTIONS = listOf(
    Triple("good", "Good", "Streak breaks on missed days"),
    Triple("misc", "Misc", "Counting only, no streaks"),
    Triple("bad", "Bad", "Avoidance, logging breaks streak")
)

private val ROUTINE_TIME_OPTIONS = listOf(
    "anytime" to "Anytime",
    "morning" to "🌅 Morning",
    "afternoon" to "☀️ Afternoon",
    "evening" to "🌙 Evening"
)

private val FREQUENCY_OPTIONS = listOf(
    "daily" to "Daily",
    "weekdays" to "Weekdays (M-F)",
    "custom_days" to "Custom Days",
    "weekly_quota" to "Weekly Target"
)

private val CUSTOM_DAY_KEYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private val FOCUS_DURATION_PRESETS = listOf(15, 25, 45, 60)

@Composable
internal fun TrackerBasicsFields(
    title: String,
    onTitleChange: (String) -> Unit,
    icon: String,
    onIconChange: (String) -> Unit,
    type: String,
    onTypeChange: (String) -> Unit,
    targetCount: Int,
    onTargetCountChange: (Int) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    onPrimaryColor: Color,
    accentTextColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    borderColor: Color,
    wellColor: Color,
    isLight: Boolean
) {
    val palette = LocalEtchaPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text(fontFamily = appFont, text = "Tracker Name", color = secondaryTextColor) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentTextColor,
                unfocusedBorderColor = borderColor,
                focusedLabelColor = accentTextColor,
                unfocusedLabelColor = secondaryTextColor,
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                cursorColor = accentTextColor
            ),
            placeholder = {
                Text(
                    fontFamily = appFont,
                    text = "e.g. Drink Water",
                    color = secondaryTextColor.copy(alpha = 0.55f)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tracker_title_input")
        )

        OutlinedTextField(
            value = icon,
            onValueChange = onIconChange,
            label = { Text(fontFamily = appFont, text = "Icon / Emoji", color = secondaryTextColor) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentTextColor,
                unfocusedBorderColor = borderColor,
                focusedLabelColor = accentTextColor,
                unfocusedLabelColor = secondaryTextColor,
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                cursorColor = accentTextColor
            ),
            placeholder = {
                Text(
                    fontFamily = appFont,
                    text = "e.g. 🎯",
                    color = secondaryTextColor.copy(alpha = 0.55f)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tracker_icon_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                fontFamily = appFont,
                text = "Tracker Type",
                color = secondaryTextColor,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .recessedWell(RoundedCornerShape(12.dp), isLight = isLight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(wellColor)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TRACKER_TYPE_OPTIONS.forEach { (typeId, label, _) ->
                    val isSelected = type == typeId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) primaryColor else Color.Transparent)
                            .clickable { onTypeChange(typeId) }
                            .padding(vertical = 8.dp)
                            .testTag("tracker_type_$typeId"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            fontFamily = appFont,
                            text = label,
                            color = if (isSelected) onPrimaryColor else secondaryTextColor,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            val selectedTypeDesc = TRACKER_TYPE_OPTIONS.firstOrNull { it.first == type }?.third ?: ""
            if (selectedTypeDesc.isNotEmpty()) {
                Text(
                    fontFamily = appFont,
                    text = selectedTypeDesc,
                    color = secondaryTextColor,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    fontFamily = appFont,
                    text = "Daily Target Count",
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    fontFamily = appFont,
                    text = "e.g. 1 per day, or 8 cups of water",
                    color = secondaryTextColor,
                    fontSize = 11.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { if (targetCount > 1) onTargetCountChange(targetCount - 1) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.subtleGlassSurface)
                        .border(0.6.dp, palette.specularTopEdge, CircleShape)
                ) {
                    Text(text = "−", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                }
                Text(
                    text = "$targetCount",
                    fontFamily = appFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                IconButton(
                    onClick = { if (targetCount < 50) onTargetCountChange(targetCount + 1) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.subtleGlassSurface)
                        .border(0.6.dp, palette.specularTopEdge, CircleShape)
                ) {
                    Text(text = "+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                }
            }
        }
    }
}

@Composable
internal fun TrackerScheduleFields(
    timeOfDay: String,
    onTimeOfDayChange: (String) -> Unit,
    frequency: String,
    onFrequencyChange: (String) -> Unit,
    weeklyTarget: Int,
    onWeeklyTargetChange: (Int) -> Unit,
    customDays: Set<String>,
    onCustomDaysChange: (Set<String>) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    onPrimaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    borderColor: Color,
    wellColor: Color,
    isLight: Boolean
) {
    val palette = LocalEtchaPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            fontFamily = appFont,
            text = "Routine (Time of Day)",
            color = secondaryTextColor,
            fontSize = 12.sp
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .recessedWell(RoundedCornerShape(12.dp), isLight = isLight)
                .clip(RoundedCornerShape(12.dp))
                .background(wellColor)
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ROUTINE_TIME_OPTIONS.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowItems.forEach { (rKey, rLabel) ->
                        val isSelected = timeOfDay == rKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) primaryColor else Color.Transparent)
                                .clickable { onTimeOfDayChange(rKey) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                fontFamily = appFont,
                                text = rLabel,
                                color = if (isSelected) onPrimaryColor else secondaryTextColor,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Text(
            fontFamily = appFont,
            text = "Target Frequency",
            color = secondaryTextColor,
            fontSize = 12.sp
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .recessedWell(RoundedCornerShape(12.dp), isLight = isLight)
                .clip(RoundedCornerShape(12.dp))
                .background(wellColor)
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FREQUENCY_OPTIONS.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowItems.forEach { (fKey, fLabel) ->
                        val isSelected = frequency == fKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) primaryColor else Color.Transparent)
                                .clickable { onFrequencyChange(fKey) }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("tracker_freq_$fKey"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                fontFamily = appFont,
                                text = fLabel,
                                color = if (isSelected) onPrimaryColor else secondaryTextColor,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        if (frequency == "weekly_quota") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        fontFamily = appFont,
                        text = "Weekly Target Days",
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        fontFamily = appFont,
                        text = "Complete on $weeklyTarget distinct days per week",
                        color = secondaryTextColor,
                        fontSize = 11.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (weeklyTarget > 1) onWeeklyTargetChange(weeklyTarget - 1) },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.subtleGlassSurface)
                            .border(0.6.dp, palette.specularTopEdge, CircleShape)
                    ) {
                        Text(text = "−", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                    }
                    Text(
                        text = "$weeklyTarget d/wk",
                        fontFamily = appFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    IconButton(
                        onClick = { if (weeklyTarget < 7) onWeeklyTargetChange(weeklyTarget + 1) },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.subtleGlassSurface)
                            .border(0.6.dp, palette.specularTopEdge, CircleShape)
                    ) {
                        Text(text = "+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                    }
                }
            }
        } else if (frequency == "custom_days") {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    fontFamily = appFont,
                    text = "Select Active Days",
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CUSTOM_DAY_KEYS.forEach { dKey ->
                        val isDaySelected = dKey in customDays
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDaySelected) primaryColor else palette.subtleGlassSurface)
                                .border(0.6.dp, if (isDaySelected) primaryColor else palette.specularTopEdge, CircleShape)
                                .clickable {
                                    val updated = if (isDaySelected) {
                                        if (customDays.size > 1) customDays - dKey else customDays
                                    } else {
                                        customDays + dKey
                                    }
                                    onCustomDaysChange(updated)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dKey.take(1),
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDaySelected) onPrimaryColor else secondaryTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackerFocusDurationSection(
    focusMinutes: Int,
    onFocusMinutesChange: (Int) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    accentTextColor: Color,
    secondaryTextColor: Color,
    borderColor: Color,
    wellColor: Color
) {
    val palette = LocalEtchaPalette.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            fontFamily = appFont,
            text = "Default Focus Session",
            color = secondaryTextColor,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FOCUS_DURATION_PRESETS.forEach { mins ->
                val isSel = focusMinutes == mins
                LiquidGlassPill(
                    selected = isSel,
                    palette = palette,
                    shape = RoundedCornerShape(10.dp),
                    onClick = { onFocusMinutesChange(mins) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                ) {
                    Text(
                        text = "${mins}m",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) palette.onPrimary else secondaryTextColor
                    )
                }
            }
        }
    }
}
