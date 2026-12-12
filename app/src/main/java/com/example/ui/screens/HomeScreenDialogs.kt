package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.components.LiquidGlassBottomSheet
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.worker.ReminderManager
import java.util.Locale

private val TIME_PRESETS = listOf("08:00", "13:00", "18:00", "21:00")

@Composable
fun ReminderTimePickerDialog(
    initialTime: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    isLight: Boolean
) {
    val palette = LocalEtchaPalette.current
    val parsed = ReminderManager.parseTime(initialTime) ?: (21 to 0)
    var hourIn by remember(initialTime) { mutableIntStateOf(parsed.first) }
    var minIn by remember(initialTime) { mutableIntStateOf(parsed.second) }
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val accentTextColor = ThemeStyles.accentOnSurface(primaryColor, cardBgColor, fallbackInk = textColor)

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        palette = palette,
        title = {
            Text(
                text = "Set Reminder Time",
                color = textColor,
                fontSize = 18.sp,
                fontFamily = appFont,
                fontWeight = FontWeight.Bold
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = "Cancel", color = secondaryTextColor, fontFamily = appFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(String.format(Locale.US, "%02d:%02d", hourIn, minIn))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = onPrimaryColor
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = "Set Time", fontWeight = FontWeight.Bold, fontFamily = appFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Hour (0-23)", fontSize = 10.sp, color = secondaryTextColor, fontFamily = appFont)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { hourIn = (hourIn - 1 + 24) % 24 },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, "Decrease Hour", tint = secondaryTextColor)
                    }
                    Text(
                        text = String.format(Locale.US, "%02d", hourIn),
                        fontSize = 28.sp,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontFamily = appFont
                    )
                    IconButton(
                        onClick = { hourIn = (hourIn + 1) % 24 },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, "Increase Hour", tint = secondaryTextColor)
                    }
                }
            }

            Text(
                text = ":",
                color = textColor,
                fontFamily = appFont,
                fontSize = 28.sp,
                modifier = Modifier.padding(horizontal = 10.dp)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Minute (0-59)", fontSize = 10.sp, color = secondaryTextColor, fontFamily = appFont)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { minIn = (minIn - 5 + 60) % 60 },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, "Decrease Minute", tint = secondaryTextColor)
                    }
                    Text(
                        text = String.format(Locale.US, "%02d", minIn),
                        fontSize = 28.sp,
                        color = textColor,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { minIn = (minIn + 5) % 60 },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, "Increase Minute", tint = secondaryTextColor)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TIME_PRESETS.forEach { preset ->
                val isPreset = String.format(Locale.US, "%02d:%02d", hourIn, minIn) == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isPreset) primaryColor.copy(alpha = 0.2f) else borderColor.copy(alpha = 0.18f))
                        .border(0.6.dp, if (isPreset) accentTextColor else borderColor, RoundedCornerShape(10.dp))
                        .clickable {
                            val p = ReminderManager.parseTime(preset)
                            if (p != null) {
                                hourIn = p.first
                                minIn = p.second
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset,
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        fontWeight = if (isPreset) FontWeight.Bold else FontWeight.Medium,
                        color = if (isPreset) accentTextColor else secondaryTextColor
                    )
                }
            }
        }
    }
}

@Composable
fun ArchiveTrackerDialog(
    tracker: TrackerConfig?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (tracker == null) return
    val palette = LocalEtchaPalette.current
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        palette = palette,
        title = {
            Text(
                fontFamily = appFont,
                text = "Archive ${tracker.icon} ${tracker.title}?",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = textColor
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(tracker.id)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = onPrimaryColor
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    fontFamily = appFont,
                    text = "Archive habit",
                    color = onPrimaryColor,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(fontFamily = appFont, text = "Cancel")
            }
        }
    ) {
        Text(
            fontFamily = appFont,
            fontSize = 13.5.sp,
            color = secondaryTextColor,
            text = "This habit will leave your active dashboard, routine list, and daily reminders. All past check-ins, journal notes, and streak records will be safely preserved in reports. You can unarchive it at any time."
        )
    }
}

@Composable
fun DeleteTrackerDialog(
    tracker: TrackerConfig?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (tracker == null) return
    val palette = LocalEtchaPalette.current
    val isLight = !palette.isDark
    val dangerColor = ThemeStyles.semanticDangerColor(isLight)
    val onDangerColor = ThemeStyles.contrastOn(dangerColor)

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        palette = palette,
        title = {
            Text(
                fontFamily = appFont,
                text = "Permanently Delete ${tracker.icon} ${tracker.title}?",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = dangerColor
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(tracker.id)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = dangerColor,
                    contentColor = onDangerColor
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(fontFamily = appFont, text = "Delete Permanently", color = onDangerColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(fontFamily = appFont, text = "Cancel")
            }
        }
    ) {
        Text(
            fontFamily = appFont,
            fontSize = 13.5.sp,
            color = secondaryTextColor,
            text = "Are you sure? This will PERMANENTLY erase this habit and all its past logs, notes, and streak history. This cannot be undone.\n\nTip: To safely remove this habit from active use while keeping your history, use 'Archive habit' instead."
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedHabitsSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    archivedTrackers: List<TrackerConfig>,
    onUnarchive: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    if (!visible) return
    val palette = LocalEtchaPalette.current
    val accentTextColor = ThemeStyles.accentOnSurface(primaryColor, cardBgColor, fallbackInk = textColor)

    LiquidGlassBottomSheet(
        onDismissRequest = onDismiss,
        palette = palette
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📦", fontSize = 20.sp)
                    Text(
                        text = "Archived Habits",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        fontFamily = appFont
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(borderColor.copy(alpha = 0.25f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${archivedTrackers.size} retired",
                        fontFamily = appFont,
                        fontSize = 11.sp,
                        color = secondaryTextColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (archivedTrackers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "✨", fontSize = 32.sp)
                        Text(
                            text = "No archived habits",
                            fontFamily = appFont,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Archived habits will be safely kept here with all historical records intact.",
                            fontFamily = appFont,
                            color = secondaryTextColor,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    archivedTrackers.forEach { tracker ->
                        LiquidGlassCard(
                            palette = palette,
                            tier = LiquidGlassTier.SUBTLE,
                            shape = RoundedCornerShape(14.dp),
                            accentGlow = false,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(borderColor.copy(alpha = 0.3f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = tracker.icon, fontSize = 20.sp)
                                    }
                                    Column {
                                        Text(
                                            text = tracker.title,
                                            fontFamily = appFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = textColor
                                        )
                                        val freqDesc = when (tracker.frequencyType) {
                                            "weekly_quota" -> "${tracker.weeklyTarget}x per week quota"
                                            "weekdays" -> "Weekdays"
                                            "custom_days" -> tracker.targetDays
                                            else -> "Daily"
                                        }
                                        Text(
                                            text = "$freqDesc · History preserved",
                                            fontFamily = appFont,
                                            fontSize = 11.sp,
                                            color = secondaryTextColor
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onUnarchive(tracker.id) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = primaryColor.copy(alpha = 0.18f),
                                            contentColor = accentTextColor
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Unarchive", modifier = Modifier.size(16.dp))
                                            Text(
                                                fontFamily = appFont,
                                                text = "Unarchive",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDeletePermanently(tracker.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete permanently",
                                            tint = secondaryTextColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(fontFamily = appFont, text = "Close", color = secondaryTextColor)
            }
        }
    }
}
