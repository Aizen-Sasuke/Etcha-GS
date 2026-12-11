package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.VacationPauseHelper
import com.example.ui.VacationPauseState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.liquidGlassSurface
import java.time.LocalDate

@Composable
fun GlobalVacationDialog(
    visible: Boolean,
    today: LocalDate,
    currentVacation: VacationPauseState,
    onDismiss: () -> Unit,
    onApplyVacation: (enabled: Boolean, startDate: String?, endDate: String?) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (!visible) return

    val palette = LocalEtchaPalette.current
    val primaryAccent = ThemeStyles.accentOnSurface(primaryColor, cardBgColor.copy(alpha = 1f), fallbackInk = textColor)
    val presets = remember(today) {
        listOf(
            Triple("Turn Off Vacation", false, null as LocalDate?),
            Triple("Rest Weekend (3 days)", true, today.plusDays(2)),
            Triple("Short Trip (7 days)", true, today.plusDays(6)),
            Triple("Extended Break (14 days)", true, today.plusDays(13)),
            Triple("Pause Indefinitely", true, null as LocalDate?)
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            palette = palette,
            tier = LiquidGlassTier.MODAL,
            overrideFill = cardBgColor,
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("global_vacation_dialog")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "🌴 Vacation & Rest Mode",
                    fontFamily = appFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Text(
                    text = "Protects streaks and Habit Strength across all habits and pauses daily reminders without resetting progress.",
                    fontFamily = appFont,
                    fontSize = 12.sp,
                    color = secondaryTextColor
                )

                presets.forEachIndexed { idx, (label, enabled, endLocal) ->
                    val isCurrent = if (!enabled) {
                        !currentVacation.globalEnabled
                    } else {
                        currentVacation.globalEnabled && currentVacation.globalEndDate == endLocal?.toString()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                palette = palette,
                                tier = LiquidGlassTier.SUBTLE,
                                accentGlow = isCurrent,
                                overrideFill = if (isCurrent) primaryColor.copy(alpha = 0.16f) else null
                            )
                            .clickable {
                                if (!enabled) {
                                    onApplyVacation(false, null, null)
                                } else {
                                    onApplyVacation(true, today.toString(), endLocal?.toString())
                                }
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("vacation_preset_$idx"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            fontFamily = appFont,
                            fontSize = 13.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrent) primaryAccent else textColor
                        )
                        if (endLocal != null) {
                            Text(
                                text = "Until $endLocal",
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                color = secondaryTextColor
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Close", fontFamily = appFont, color = secondaryTextColor)
                    }
                }
            }
        }
    }
}

@Composable
fun TrackerPauseDialog(
    tracker: TrackerConfig?,
    today: LocalDate,
    vacationState: VacationPauseState,
    onDismiss: () -> Unit,
    onSetPausedUntil: (trackerId: String, pausedUntilDate: String?) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (tracker == null) return

    val palette = LocalEtchaPalette.current
    val currentBadge = remember(tracker.pausedUntilDate, vacationState, today) {
        VacationPauseHelper.formatTrackerPauseBadge(tracker.pausedUntilDate, vacationState, today)
    }
    val primaryAccent = ThemeStyles.accentOnSurface(primaryColor, cardBgColor.copy(alpha = 1f), fallbackInk = textColor)
    val options = remember(today) {
        listOf(
            "Resume Active Schedule" to null,
            "Pause Today Only" to today.toString(),
            "Pause for 3 Days" to today.plusDays(2).toString(),
            "Pause for 7 Days" to today.plusDays(6).toString()
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            palette = palette,
            tier = LiquidGlassTier.MODAL,
            overrideFill = cardBgColor,
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("tracker_pause_dialog")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "🌴 Pause ${tracker.icon} ${tracker.title}",
                    fontFamily = appFont,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Text(
                    text = currentBadge ?: "Schedule rest days without breaking your streak or Habit Strength.",
                    fontFamily = appFont,
                    fontSize = 12.sp,
                    color = if (currentBadge != null) primaryAccent else secondaryTextColor
                )

                options.forEachIndexed { idx, (label, untilDate) ->
                    val isSelected = tracker.pausedUntilDate == untilDate
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                palette = palette,
                                tier = LiquidGlassTier.SUBTLE,
                                accentGlow = isSelected,
                                overrideFill = if (isSelected) primaryColor.copy(alpha = 0.16f) else null
                            )
                            .clickable {
                                onSetPausedUntil(tracker.id, untilDate)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("tracker_pause_option_$idx"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            fontFamily = appFont,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) primaryAccent else textColor
                        )
                        if (untilDate != null) {
                            Text(
                                text = untilDate,
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                color = secondaryTextColor
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Close", fontFamily = appFont, color = secondaryTextColor)
                    }
                }
            }
        }
    }
}
