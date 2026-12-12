package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.HabitViewModel
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val JOURNAL_HEADER_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US)
private val JOURNAL_MOOD_CAPTURE_REGEX = Regex("\\[MOOD:([^\\]]+)\\]")
private val JOURNAL_MOOD_STRIP_REGEX = Regex("\\[MOOD:[^\\]]+\\]")

private val JOURNAL_PROMPTS = listOf(
    "What went well today?",
    "One small victory I'm proud of",
    "An obstacle I overcame",
    "What gave me energy today?"
)

private val JOURNAL_MOODS = listOf(
    "😊" to "Proud",
    "⚡" to "Energized",
    "🧘" to "Calm",
    "🌧️" to "Struggled",
    "🎯" to "Focused"
)

@Composable
fun DailyJournalModal(
    viewModel: HabitViewModel,
    initialDate: LocalDate? = null,
    onDismiss: () -> Unit
) {
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val allEntries by viewModel.entries.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeTracker by viewModel.activeTracker.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val archivedTrackers by viewModel.archivedTrackers.collectAsStateWithLifecycle()

    val trackerById = remember(trackers, archivedTrackers) {
        (trackers + archivedTrackers).associateBy { it.id }
    }

    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val neutralWell = palette.neutralWell
    val borderColor = palette.border
    val primaryColor = palette.primary
    val onPrimaryColor = palette.onPrimary
    val accentTextColor = palette.accentOnSurface
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary

    val targetDate = initialDate ?: viewModel.getEffectiveToday()
    val targetDateString = targetDate.toString()

    val existingEntryForDate = remember(allEntries, targetDateString, activeTracker.id) {
        allEntries.find { it.dateString == targetDateString && it.trackerId == activeTracker.id }
    }

    var hasUserEdited by remember(targetDateString, activeTracker.id) { mutableStateOf(false) }

    var selectedMood by remember(targetDateString, activeTracker.id) {
        val existingNotes = existingEntryForDate?.notes ?: ""
        val match = JOURNAL_MOOD_CAPTURE_REGEX.find(existingNotes)
        mutableStateOf(match?.groupValues?.get(1) ?: "😊")
    }

    var journalText by remember(targetDateString, activeTracker.id) {
        val existingNotes = existingEntryForDate?.notes ?: ""
        val cleanNotes = existingNotes.replace(JOURNAL_MOOD_STRIP_REGEX, "").trim()
        mutableStateOf(cleanNotes)
    }

    LaunchedEffect(existingEntryForDate) {
        if (!hasUserEdited && existingEntryForDate != null) {
            val existingNotes = existingEntryForDate.notes ?: ""
            val match = JOURNAL_MOOD_CAPTURE_REGEX.find(existingNotes)
            if (match != null) {
                selectedMood = match.groupValues[1]
            }
            journalText = existingNotes.replace(JOURNAL_MOOD_STRIP_REGEX, "").trim()
        }
    }

    var activeTab by remember { mutableStateOf("write") }

    CompositionLocalProvider(LocalEtchaPalette provides palette) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(
                    palette = palette,
                    tier = LiquidGlassTier.MODAL,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .fillMaxHeight(0.88f)
                        .testTag("daily_journal_modal")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = "✍️", fontSize = 22.sp)
                                Column {
                                    Text(
                                        text = "Daily Journal & Notes",
                                        fontFamily = appFont,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = "${activeTracker.icon} ${activeTracker.title} · ${targetDate.format(JOURNAL_HEADER_DATE_FMT)}",
                                        fontFamily = appFont,
                                        fontSize = 11.sp,
                                        color = secondaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = secondaryTextColor)
                            }
                        }

                        // Mode Switcher Tabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(neutralWell)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("write" to "✍️ Today's Entry", "timeline" to "📖 Past Reflections").forEach { (tabKey, tabLabel) ->
                                val isSelected = activeTab == tabKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) primaryColor else Color.Transparent)
                                        .clickable { activeTab = tabKey }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tabLabel,
                                        fontFamily = appFont,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) onPrimaryColor else secondaryTextColor
                                    )
                                }
                            }
                        }

                        if (activeTab == "write") {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Daily Mood & Energy",
                                    fontFamily = appFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryTextColor
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    JOURNAL_MOODS.forEach { (emoji, label) ->
                                        val isMoodSelected = selectedMood == emoji
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    selectedMood = emoji
                                                    hasUserEdited = true
                                                }
                                                .padding(2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isMoodSelected) primaryColor.copy(alpha = 0.2f) else neutralWell)
                                                    .border(
                                                        width = if (isMoodSelected) 2.dp else 0.5.dp,
                                                        color = if (isMoodSelected) primaryColor else borderColor,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = emoji, fontSize = 20.sp)
                                            }
                                            Text(
                                                text = label,
                                                fontFamily = appFont,
                                                fontSize = 10.sp,
                                                color = if (isMoodSelected) accentTextColor else secondaryTextColor,
                                                fontWeight = if (isMoodSelected) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Reflection Prompts",
                                    fontFamily = appFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryTextColor
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    JOURNAL_PROMPTS.take(2).forEach { prompt ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(primaryColor.copy(alpha = 0.08f))
                                                .border(0.5.dp, primaryColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    hasUserEdited = true
                                                    if (!journalText.contains(prompt)) {
                                                        journalText = if (journalText.isBlank()) "$prompt\n" else "$journalText\n\n$prompt\n"
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = "💡 $prompt",
                                                fontFamily = appFont,
                                                fontSize = 10.sp,
                                                color = accentTextColor,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = journalText,
                                    onValueChange = {
                                        journalText = it
                                        hasUserEdited = true
                                    },
                                    placeholder = {
                                        Text(
                                            text = "Write your thoughts, reflections, or notes for today...",
                                            fontFamily = appFont,
                                            fontSize = 13.sp,
                                            color = secondaryTextColor.copy(alpha = 0.55f)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderColor,
                                        focusedContainerColor = neutralWell,
                                        unfocusedContainerColor = neutralWell,
                                        focusedTextColor = textColor,
                                        unfocusedTextColor = textColor
                                    )
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.saveDailyJournal(targetDateString, journalText, selectedMood)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = onPrimaryColor
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "💾 Save Reflection",
                                    fontFamily = appFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onPrimaryColor
                                )
                            }
                        } else {
                            val journalEntries = remember(allEntries) {
                                allEntries.filter { !it.notes.isNullOrBlank() }
                                    .sortedByDescending { it.dateString }
                            }

                            if (journalEntries.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(text = "📖", fontSize = 36.sp)
                                        Text(
                                            text = "No journal notes logged yet.",
                                            fontFamily = appFont,
                                            fontSize = 13.sp,
                                            color = secondaryTextColor
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = journalEntries,
                                        key = { "${it.dateString}_${it.trackerId}_${it.id}" }
                                    ) { entry ->
                                        val moodMatch = JOURNAL_MOOD_CAPTURE_REGEX.find(entry.notes ?: "")
                                        val mood = moodMatch?.groupValues?.get(1) ?: "📝"
                                        val cleanContent = (entry.notes ?: "").replace(JOURNAL_MOOD_STRIP_REGEX, "").trim()
                                        val trackerInfo = trackerById[entry.trackerId]
                                        val habitLabel = if (trackerInfo != null) {
                                            "${trackerInfo.icon} ${trackerInfo.title}"
                                        } else {
                                            "${activeTracker.icon} ${activeTracker.title}"
                                        }

                                        LiquidGlassCard(
                                            palette = palette,
                                            tier = LiquidGlassTier.SUBTLE,
                                            shape = RoundedCornerShape(14.dp),
                                            accentGlow = false,
                                            contentPadding = PaddingValues(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Text(text = mood, fontSize = 16.sp)
                                                        Text(
                                                            text = entry.dateString,
                                                            fontFamily = appFont,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = textColor
                                                        )
                                                    }
                                                    Text(
                                                        text = habitLabel,
                                                        fontFamily = appFont,
                                                        fontSize = 10.5.sp,
                                                        color = secondaryTextColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (cleanContent.isNotBlank()) {
                                                    Text(
                                                        text = cleanContent,
                                                        fontFamily = appFont,
                                                        fontSize = 12.sp,
                                                        color = textColor,
                                                        lineHeight = 16.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
