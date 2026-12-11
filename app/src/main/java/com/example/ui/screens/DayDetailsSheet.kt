package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.HabitEntry
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_KEY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
private val DAY_QUICK_ADD_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US)
private val DAY_FULL_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US)
private val DAY_TIME_FMT = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val MONTH_NAMES_SHORT = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

@Composable
fun MonthPickerDialog(
    visible: Boolean,
    currentYearMonth: YearMonth,
    onYearMonthSelected: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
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
    var displayedYearMonth by remember(currentYearMonth) { mutableStateOf(currentYearMonth) }
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val wellColor = ThemeStyles.getNeutralWellColor(selectedTheme)

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            palette = palette,
            tier = LiquidGlassTier.MODAL,
            overrideFill = cardBgColor,
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Select Month",
                    fontFamily = appFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { displayedYearMonth = displayedYearMonth.minusYears(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev Year", tint = secondaryTextColor)
                    }
                    Text(
                        fontFamily = appFont,
                        text = "${displayedYearMonth.year}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    IconButton(onClick = { displayedYearMonth = displayedYearMonth.plusYears(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Year", tint = secondaryTextColor)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(12) { mIndex ->
                        val monthValue = mIndex + 1
                        val isSelected = displayedYearMonth.monthValue == monthValue
                        Button(
                            onClick = {
                                val selectedYM = YearMonth.of(displayedYearMonth.year, monthValue)
                                onYearMonthSelected(selectedYM)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) primaryColor else wellColor,
                                contentColor = if (isSelected) onPrimaryColor else textColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(fontFamily = appFont, text = MONTH_NAMES_SHORT[mIndex], fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text(text = "Close", color = secondaryTextColor, fontFamily = appFont)
                }
            }
        }
    }
}

@Composable
fun QuickAddDialog(
    visible: Boolean,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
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
    var quickNote by remember { mutableStateOf("") }
    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val wellColor = ThemeStyles.getNeutralWellColor(selectedTheme)

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            palette = palette,
            tier = LiquidGlassTier.MODAL,
            overrideFill = cardBgColor,
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Log Habit for Today",
                    fontFamily = appFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    fontFamily = appFont,
                    text = "Log that you avoided or completed your habit on standard schedule: ${today.format(DAY_QUICK_ADD_FMT)}",
                    fontSize = 12.sp,
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                TextField(
                    value = quickNote,
                    onValueChange = { quickNote = it },
                    placeholder = {
                        Text(
                            fontFamily = appFont,
                            text = "Add a quick note...",
                            fontSize = 13.sp,
                            color = secondaryTextColor.copy(alpha = 0.55f)
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = wellColor,
                        unfocusedContainerColor = wellColor,
                        disabledContainerColor = wellColor,
                        cursorColor = textColor,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    textStyle = TextStyle(color = textColor, fontSize = 14.sp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(fontFamily = appFont, text = "Cancel", color = secondaryTextColor)
                    }
                    Button(
                        onClick = {
                            onConfirm(if (quickNote.isEmpty()) null else quickNote)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(fontFamily = appFont, text = "Confirm Habit Log", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailsBottomSheet(
    selectedDate: LocalDate?,
    completionsByDate: Map<String, List<HabitEntry>>,
    activeTracker: TrackerConfig,
    onDismiss: () -> Unit,
    onDeleteEntry: (HabitEntry) -> Unit,
    onClearDate: (String) -> Unit,
    onQuickLog: (String) -> Unit,
    onOpenJournal: (LocalDate) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    selectedTheme: String
) {
    if (selectedDate == null) return

    val palette = LocalEtchaPalette.current
    val sDateString = selectedDate.format(DAY_KEY_FMT)
    val dayEntries = completionsByDate[sDateString] ?: emptyList()
    val totalCount = dayEntries.sumOf { it.count }

    val onPrimaryColor = ThemeStyles.contrastOn(primaryColor)
    val accentTextColor = ThemeStyles.accentOnSurface(primaryColor, cardBgColor, fallbackInk = textColor)
    val isLight = ThemeStyles.isLightColor(cardBgColor.copy(alpha = 1f))
    val dangerColor = ThemeStyles.semanticDangerColor(isLight)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cardBgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val formattedDate = selectedDate.format(DAY_FULL_FMT)

            Text(
                text = formattedDate,
                fontFamily = appFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$totalCount",
                    fontFamily = appFont,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    color = accentTextColor
                )
                Text(
                    text = "times logged",
                    fontFamily = appFont,
                    fontSize = 12.sp,
                    color = secondaryTextColor
                )
            }

            HorizontalDivider(color = borderColor, thickness = 0.5.dp)

            if (dayEntries.isNotEmpty()) {
                Text(
                    text = "Log History",
                    fontFamily = appFont,
                    color = secondaryTextColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                LiquidGlassCard(
                    palette = palette,
                    tier = LiquidGlassTier.SUBTLE,
                    shape = RoundedCornerShape(14.dp),
                    accentGlow = false,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        dayEntries.sortedBy { it.timestamp }.forEachIndexed { idx, entry ->
                            val timeDisplay = Instant.ofEpochMilli(entry.timestamp)
                                .atZone(ZoneId.systemDefault())
                                .toLocalTime()
                                .format(DAY_TIME_FMT)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        text = "Log #${idx + 1} at $timeDisplay",
                                        fontFamily = appFont,
                                        color = textColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (!entry.notes.isNullOrEmpty()) {
                                        Text(
                                            text = "Notes: ${entry.notes}",
                                            fontFamily = appFont,
                                            color = secondaryTextColor,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        onDeleteEntry(entry)
                                        if (dayEntries.size <= 1) {
                                            onDismiss()
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete entry",
                                        tint = dangerColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Nothing logged on this day.",
                    fontFamily = appFont,
                    color = secondaryTextColor,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                    textAlign = TextAlign.Center
                )
            }

            HorizontalDivider(color = borderColor, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onOpenJournal(selectedDate)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, accentTextColor.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentTextColor),
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        fontFamily = appFont,
                        text = "✍️ Journal",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (dayEntries.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            onClearDate(sDateString)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, dangerColor.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = dangerColor),
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            fontFamily = appFont,
                            text = "Clear",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = {
                        onQuickLog(sDateString)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        fontFamily = appFont,
                        text = if (activeTracker.type == "bad") "Log Slip" else "+1 Log",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
