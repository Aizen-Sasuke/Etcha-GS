package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HabitEntry
import com.example.ui.HabitViewModel
import com.example.ui.ThemeStyles
import com.example.ui.components.AnimatedNumberText
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.recessedWell
import com.example.ui.components.rememberFloatingContentBottomPadding
import com.example.worker.ReminderManager
import java.time.LocalDate

@Composable
fun UsageScreen(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier,
    isTwoPane: Boolean = false
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle(initialValue = emptyList())
    val allTrackers by viewModel.trackers.collectAsStateWithLifecycle()
    val activeTracker by viewModel.activeTracker.collectAsStateWithLifecycle()
    val selectedTrackerId by viewModel.selectedTrackerId.collectAsStateWithLifecycle()

    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val cardBgColor = palette.cardSurface
    val modalBgColor = palette.modalSurface
    val borderColor = palette.border
    val cardStroke = ThemeStyles.getGlassBorderStroke(selectedTheme, customBgHex)
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary
    val primaryColor = palette.primary
    val onPrimaryColor = palette.onPrimary
    val accentTextColor = palette.accentOnSurface
    val dangerColor = palette.danger
    val onDangerColor = palette.onDanger
    val neutralWell = palette.neutralWell

    val rolloverHour by viewModel.dayRolloverHour.collectAsStateWithLifecycle()
    val today = remember(rolloverHour) { ReminderManager.getEffectiveToday(rolloverHour) }
    val trackersById = remember(allTrackers) { allTrackers.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var selectedRangeTab by remember { mutableStateOf("All Time") }
    var filterNotesOnly by remember { mutableStateOf(false) }
    var selectedMoodFilter by remember { mutableStateOf<String?>(null) }

    var showJournalModal by remember { mutableStateOf(false) }
    var journalTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    var entryToEdit by remember { mutableStateOf<HabitEntry?>(null) }
    var entryToDelete by remember { mutableStateOf<HabitEntry?>(null) }
    var showAddPastLogDialog by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, searchQuery, selectedRangeTab, filterNotesOnly, selectedMoodFilter, today) {
        entries.filter { entry ->
            val parsedDate = try { LocalDate.parse(entry.dateString) } catch (_: Exception) { null }

            val matchesRange = when (selectedRangeTab) {
                "This Month" -> parsedDate != null && parsedDate.year == today.year && parsedDate.monthValue == today.monthValue
                "Last 30 Days" -> parsedDate != null && !parsedDate.isBefore(today.minusDays(30)) && !parsedDate.isAfter(today)
                "This Year" -> parsedDate != null && parsedDate.year == today.year
                else -> true
            }

            val matchesSearch = if (searchQuery.isBlank()) true else {
                val notes = entry.notes ?: ""
                notes.contains(searchQuery, ignoreCase = true) || entry.dateString.contains(searchQuery, ignoreCase = true)
            }

            val matchesNotesOnly = if (!filterNotesOnly) true else !entry.notes.isNullOrBlank()
            val matchesMood = if (selectedMoodFilter == null) true else {
                val notes = entry.notes ?: ""
                notes.contains("[MOOD:${selectedMoodFilter}]")
            }

            matchesRange && matchesSearch && matchesNotesOnly && matchesMood
        }.sortedByDescending { it.dateString }
    }

    val totalLoggedCount = remember(filteredEntries) { filteredEntries.sumOf { it.count } }
    val totalActiveDays = remember(filteredEntries) { filteredEntries.map { it.dateString }.distinct().size }
    val totalNotesCount = remember(filteredEntries) { filteredEntries.count { !it.notes.isNullOrBlank() } }

    val listBottomClearance = rememberFloatingContentBottomPadding()

    CompositionLocalProvider(LocalEtchaPalette provides palette) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isTwoPane) 1040.dp else 640.dp)
                    .align(Alignment.TopCenter)
                    .imePadding()
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Title Header & Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "📜", fontSize = 24.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "History & Logs",
                                fontFamily = appFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = textColor
                            )
                            Text(
                                text = "${filteredEntries.size} logs · ${activeTracker.title}",
                                fontFamily = appFont,
                                fontSize = 11.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    palette = palette,
                                    tier = LiquidGlassTier.SUBTLE,
                                    accentGlow = false
                                )
                        ) {
                            IconButton(
                                onClick = { showAddPastLogDialog = true },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add Past Log",
                                    tint = accentTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { showJournalModal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "✍️ Journal",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = onPrimaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Habits Filter Carousel
                val trackerScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(trackerScroll)
                        .padding(vertical = 6.dp)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allTrackers.forEach { tracker ->
                        val isSelected = tracker.id == selectedTrackerId
                        LiquidGlassPill(
                            selected = isSelected,
                            palette = palette,
                            shape = RoundedCornerShape(12.dp),
                            onClick = { viewModel.selectTracker(tracker.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(text = tracker.icon, fontSize = 14.sp)
                                Text(
                                    text = tracker.title,
                                    fontFamily = appFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) onPrimaryColor else textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Search Bar framed in a recessed glass well
                val searchShape = RoundedCornerShape(16.dp)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search logs, notes, reflections...",
                            fontFamily = appFont,
                            fontSize = 12.5.sp,
                            color = secondaryTextColor
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = if (searchQuery.isNotEmpty()) accentTextColor else secondaryTextColor,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Clear Search",
                                    tint = secondaryTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = searchShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.neutralWell,
                        unfocusedContainerColor = palette.subtleGlassSurface,
                        focusedBorderColor = primaryColor,
                        unfocusedBorderColor = borderColor.copy(alpha = 0.65f),
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        cursorColor = primaryColor
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = appFont, fontSize = 13.5.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .recessedWell(searchShape, isLight = !palette.isDark)
                )

                // Date Range Tabs
                val rangeScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rangeScroll)
                        .padding(top = 4.dp, bottom = 2.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("All Time", "This Month", "Last 30 Days", "This Year").forEach { tab ->
                        val isSelected = selectedRangeTab == tab
                        LiquidGlassPill(
                            selected = isSelected,
                            palette = palette,
                            shape = RoundedCornerShape(10.dp),
                            onClick = { selectedRangeTab = tab },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Text(
                                text = tab,
                                fontFamily = appFont,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) onPrimaryColor else secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Notes & Mood Filter Chips (always visible up-front so Notes Only never hides off-screen)
                val moodScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(moodScroll)
                        .padding(vertical = 4.dp)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        selected = filterNotesOnly,
                        palette = palette,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { filterNotesOnly = !filterNotesOnly },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = "📝 Notes Only",
                            fontFamily = appFont,
                            fontSize = 11.5.sp,
                            fontWeight = if (filterNotesOnly) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (filterNotesOnly) onPrimaryColor else textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(borderColor.copy(alpha = 0.45f))
                    )

                    listOf("😊", "🔥", "⚡", "🧘", "🌧️", "🎯").forEach { mood ->
                        val isMoodActive = selectedMoodFilter == mood
                        LiquidGlassPill(
                            selected = isMoodActive,
                            palette = palette,
                            shape = RoundedCornerShape(10.dp),
                            onClick = { selectedMoodFilter = if (isMoodActive) null else mood },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        ) {
                            Text(text = mood, fontSize = 14.sp)
                        }
                    }
                }

                // Summary Metric Bar (Elevated tier for crisp visual separation from entries)
                LiquidGlassCard(
                    palette = palette,
                    tier = LiquidGlassTier.ELEVATED,
                    shape = DesignTokens.CardShape,
                    accentGlow = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        ) {
                            Text("Active Days", fontFamily = appFont, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = secondaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AnimatedNumberText(value = totalActiveDays, fontFamily = appFont, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(borderColor.copy(alpha = 0.45f)))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        ) {
                            Text("Total Check-ins", fontFamily = appFont, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = secondaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AnimatedNumberText(value = totalLoggedCount, fontFamily = appFont, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accentTextColor)
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(borderColor.copy(alpha = 0.45f)))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        ) {
                            Text("Journals & Notes", fontFamily = appFont, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = secondaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AnimatedNumberText(value = totalNotesCount, fontFamily = appFont, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TIMELINE ENTRIES",
                        fontFamily = appFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = secondaryTextColor
                    )
                    Text(
                        text = "${filteredEntries.size} showing",
                        fontFamily = appFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTextColor
                    )
                }

                // Timeline List
                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = listBottomClearance),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text("📜", fontSize = 42.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isNotEmpty() || selectedMoodFilter != null || filterNotesOnly) "No matching logs found" else "No habit logs yet",
                                fontFamily = appFont,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (searchQuery.isNotEmpty()) "Try adjusting your search terms or filters." else "Log your first check-in from the Home tab or tap '✍️ Journal' to add reflections!",
                                fontFamily = appFont,
                                color = secondaryTextColor,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = listBottomClearance)
                    ) {
                        items(filteredEntries, key = { "${it.dateString}_${it.trackerId}_${it.id}" }) { entry ->
                            val tracker = trackersById[entry.trackerId] ?: activeTracker
                            EnhancedTimelineCard(
                                appFont = appFont,
                                entry = entry,
                                habitTitle = tracker.title,
                                habitIcon = tracker.icon,
                                primaryColor = primaryColor,
                                accentTextColor = accentTextColor,
                                cardBgColor = cardBgColor,
                                borderColor = borderColor,
                                borderStroke = cardStroke,
                                textColor = textColor,
                                secondaryTextColor = secondaryTextColor,
                                onEdit = { entryToEdit = entry },
                                onDelete = { entryToDelete = entry },
                                onOpenJournal = {
                                    try {
                                        journalTargetDate = LocalDate.parse(entry.dateString)
                                        showJournalModal = true
                                    } catch (_: Exception) {
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (showJournalModal) {
                DailyJournalModal(
                    viewModel = viewModel,
                    initialDate = journalTargetDate ?: today,
                    onDismiss = {
                        showJournalModal = false
                        journalTargetDate = null
                    }
                )
            }

            entryToEdit?.let { entry ->
                var editCount by remember(entry) { mutableIntStateOf(entry.count) }
                var editNotes by remember(entry) { mutableStateOf(entry.notes ?: "") }

                LiquidGlassDialog(
                    onDismissRequest = { entryToEdit = null },
                    palette = palette,
                    title = {
                        Text("Edit Log (${entry.dateString})", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.insertEntry(
                                    HabitEntry(
                                        dateString = entry.dateString,
                                        count = editCount,
                                        timestamp = entry.timestamp,
                                        notes = editNotes.ifBlank { null },
                                        trackerId = entry.trackerId
                                    )
                                )
                                entryToEdit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Save Changes", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { entryToEdit = null },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", fontFamily = appFont, color = secondaryTextColor, fontSize = 12.sp)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Check-in Count:", fontFamily = appFont, fontSize = 13.sp, color = textColor)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { if (editCount > 1) editCount-- },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(neutralWell)
                            ) {
                                Text("-", fontSize = 18.sp, color = textColor, fontWeight = FontWeight.Bold)
                            }
                            Text("$editCount", fontFamily = appFont, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accentTextColor)
                            IconButton(
                                onClick = { editCount++ },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(neutralWell)
                            ) {
                                Text("+", fontSize = 18.sp, color = textColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Reflection / Notes", fontFamily = appFont, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = appFont, fontSize = 12.sp, color = textColor),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )
                }
            }

            entryToDelete?.let { entry ->
                LiquidGlassDialog(
                    onDismissRequest = { entryToDelete = null },
                    palette = palette,
                    title = { Text("Delete Log?", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor) },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteEntry(entry)
                                entryToDelete = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = dangerColor, contentColor = onDangerColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Delete", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { entryToDelete = null },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", fontFamily = appFont, color = secondaryTextColor, fontSize = 12.sp)
                        }
                    }
                ) {
                    Text(
                        "Are you sure you want to delete the log for ${entry.dateString} (${entry.count} counts)?",
                        fontFamily = appFont,
                        fontSize = 13.sp,
                        color = textColor
                    )
                }
            }

            if (showAddPastLogDialog) {
                var selectedDateText by remember { mutableStateOf(today.toString()) }
                var pastCount by remember { mutableIntStateOf(1) }
                var pastNotes by remember { mutableStateOf("") }

                LiquidGlassDialog(
                    onDismissRequest = { showAddPastLogDialog = false },
                    palette = palette,
                    title = { Text("Log Past Check-in", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor) },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (selectedDateText.isNotBlank()) {
                                    viewModel.insertEntry(
                                        HabitEntry(
                                            dateString = selectedDateText.trim(),
                                            count = pastCount,
                                            notes = pastNotes.ifBlank { null },
                                            trackerId = selectedTrackerId
                                        )
                                    )
                                    showAddPastLogDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Add Log", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showAddPastLogDialog = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", fontFamily = appFont, color = secondaryTextColor, fontSize = 12.sp)
                        }
                    }
                ) {
                    Text("Backfill a missed habit check-in with notes:", fontFamily = appFont, fontSize = 12.sp, color = secondaryTextColor)
                    OutlinedTextField(
                        value = selectedDateText,
                        onValueChange = { selectedDateText = it },
                        label = { Text("Date (YYYY-MM-DD)", fontFamily = appFont, fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = appFont, fontSize = 13.sp, color = textColor),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Count:", fontFamily = appFont, fontSize = 13.sp, color = textColor)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { if (pastCount > 1) pastCount-- },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(neutralWell)
                            ) {
                                Text("-", fontSize = 18.sp, color = textColor, fontWeight = FontWeight.Bold)
                            }
                            Text("$pastCount", fontFamily = appFont, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accentTextColor)
                            IconButton(
                                onClick = { pastCount++ },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(neutralWell)
                            ) {
                                Text("+", fontSize = 18.sp, color = textColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = pastNotes,
                        onValueChange = { pastNotes = it },
                        label = { Text("Notes (Optional)", fontFamily = appFont, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = appFont, fontSize = 12.sp, color = textColor),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )
                }
            }
        }
    }
}
