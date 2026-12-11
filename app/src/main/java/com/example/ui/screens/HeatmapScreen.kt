package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HabitEntry
import com.example.ui.HabitViewModel
import com.example.ui.ResolvedThemePalette
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalFloatingDockBottomPadding
import com.example.worker.ReminderManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEATMAP_MODAL_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US)
private val HEATMAP_MODAL_TIME_FMT = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val HEATMAP_MOOD_CAPTURE_REGEX = Regex("\\[MOOD:([^\\]]+)\\]")
private val HEATMAP_MOOD_STRIP_REGEX = Regex("\\[MOOD:[^\\]]+\\]")

@Composable
fun HeatmapScreen(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier
) {
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val isLight = !palette.isDark
    val modalBgColor = palette.modalSurface
    val borderColor = palette.border
    val primaryColor = palette.primary
    val accentTextColor = palette.accentOnSurface
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary
    val onPrimaryColor = palette.onPrimary
    val emptyCellColor = borderColor.copy(alpha = if (isLight) 0.22f else 0.28f)

    val activeTracker by viewModel.reportTracker.collectAsStateWithLifecycle()
    val entries by viewModel.reportEntries.collectAsStateWithLifecycle(initialValue = emptyList())
    val freezeActive by viewModel.streakFreezeDate.collectAsStateWithLifecycle()
    val freezeHistory by viewModel.streakFreezeHistory.collectAsStateWithLifecycle()
    val rolloverHour by viewModel.dayRolloverHour.collectAsStateWithLifecycle()
    val today = remember(rolloverHour) { ReminderManager.getEffectiveToday(rolloverHour) }

    val availablePeriods = remember(entries, today) {
        buildAvailableHeatmapPeriods(entries, today)
    }
    var selectedPeriodKey by remember { mutableStateOf(HEATMAP_PERIOD_ROLLING_12M) }
    LaunchedEffect(availablePeriods) {
        if (availablePeriods.none { it.first == selectedPeriodKey }) {
            selectedPeriodKey = HEATMAP_PERIOD_ROLLING_12M
        }
    }

    val entriesByDate = remember(entries) {
        entries.groupBy { it.dateString }
    }
    val countsByDate = remember(entriesByDate) {
        entriesByDate.mapValues { (_, dayList) -> dayList.sumOf { it.count } }
    }

    val gridModel = remember(entries, activeTracker, freezeActive, freezeHistory, selectedPeriodKey, today) {
        buildHeatmapGridModel(
            entries = entries,
            tracker = activeTracker,
            freezeActive = freezeActive,
            freezeHist = freezeHistory,
            periodKey = selectedPeriodKey,
            today = today
        )
    }

    var showCellDetails by remember { mutableStateOf(false) }
    var selectedCellDate by remember { mutableStateOf<LocalDate?>(null) }
    var selectedCellEntries by remember { mutableStateOf<List<HabitEntry>>(emptyList()) }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomClearance = LocalFloatingDockBottomPadding.current + navBottomInset

    CompositionLocalProvider(LocalEtchaPalette provides palette) {
        if (showCellDetails && selectedCellDate != null) {
            @OptIn(ExperimentalMaterial3Api::class)
            ModalBottomSheet(
                onDismissRequest = { showCellDetails = false },
                containerColor = modalBgColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val formattedDate = selectedCellDate!!.format(HEATMAP_MODAL_DATE_FMT)
                    val totalCount = selectedCellEntries.sumOf { it.count }

                    Text(
                        fontFamily = appFont,
                        text = formattedDate,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )

                    Text(
                        fontFamily = appFont,
                        text = if (totalCount > 0) {
                            "Total signals logged: $totalCount"
                        } else {
                            "No check-ins recorded on this day"
                        },
                        fontSize = 14.sp,
                        color = if (totalCount > 0) accentTextColor else secondaryTextColor,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (selectedCellEntries.isNotEmpty()) {
                        Text(
                            fontFamily = appFont,
                            text = "Log Details:",
                            color = secondaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        selectedCellEntries.sortedBy { it.timestamp }.forEach { entry ->
                            val timeStr = Instant.ofEpochMilli(entry.timestamp)
                                .atZone(ZoneId.systemDefault())
                                .format(HEATMAP_MODAL_TIME_FMT)

                            val moodMatch = entry.notes?.let {
                                HEATMAP_MOOD_CAPTURE_REGEX.find(it)?.groupValues?.get(1)
                            }
                            val cleanNote = entry.notes?.replace(HEATMAP_MOOD_STRIP_REGEX, "")?.trim()

                            LiquidGlassCard(
                                palette = palette,
                                tier = LiquidGlassTier.SUBTLE,
                                shape = RoundedCornerShape(12.dp),
                                accentGlow = false,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (moodMatch != null) {
                                            Text(text = moodMatch, fontSize = 13.sp)
                                        }
                                        Text(
                                            fontFamily = appFont,
                                            text = timeStr,
                                            color = textColor,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text(
                                        fontFamily = appFont,
                                        text = "+${entry.count}",
                                        color = accentTextColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (!cleanNote.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = cleanNote,
                                        fontFamily = appFont,
                                        fontSize = 12.sp,
                                        color = secondaryTextColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = DesignTokens.ScreenHorizontalPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = listBottomClearance),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "heatmap_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Activity Heatmap",
                                fontFamily = appFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = textColor
                            )
                            Text(
                                fontFamily = appFont,
                                text = "${activeTracker.icon} ${activeTracker.title} · Tap any day cell to inspect logs",
                                fontSize = 12.sp,
                                color = secondaryTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item(key = "heatmap_periods") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        availablePeriods.forEach { (key, label) ->
                            val isSelected = selectedPeriodKey == key
                            LiquidGlassPill(
                                selected = isSelected,
                                palette = palette,
                                shape = RoundedCornerShape(12.dp),
                                onClick = { selectedPeriodKey = key },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("heatmap_period_$key")
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = appFont,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) onPrimaryColor else secondaryTextColor
                                )
                            }
                        }
                    }
                }

                item(key = "heatmap_kpi_strip") {
                    val streakUnit = if (activeTracker.frequencyType == "weekly_quota") "wks" else "days"
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeatmapStatCard(
                                title = "Active Days",
                                value = "${gridModel.summary.activeDays}",
                                appFont = appFont,
                                palette = palette,
                                accentColor = accentTextColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 76.dp)
                                    .testTag("heatmap_stat_active_days")
                            )
                            HeatmapStatCard(
                                title = "Best Streak",
                                value = "${gridModel.summary.bestStreak} $streakUnit",
                                appFont = appFont,
                                palette = palette,
                                accentColor = textColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 76.dp)
                                    .testTag("heatmap_stat_best_streak")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeatmapStatCard(
                                title = "Total Signals",
                                value = "${gridModel.summary.totalSignals}",
                                appFont = appFont,
                                palette = palette,
                                accentColor = textColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 76.dp)
                                    .testTag("heatmap_stat_total_signals")
                            )
                            HeatmapStatCard(
                                title = "Best Day",
                                value = gridModel.summary.bestDayLabel,
                                appFont = appFont,
                                palette = palette,
                                accentColor = accentTextColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 76.dp)
                                    .testTag("heatmap_stat_best_day")
                            )
                        }
                    }
                }

                // Canvas-backed Heatmap Grid replacing ~371 nested Box composables
                item(key = "heatmap_grid_card") {
                    LiquidGlassCard(
                        palette = palette,
                        tier = LiquidGlassTier.CARD,
                        shape = DesignTokens.CardShape,
                        contentPadding = PaddingValues(DesignTokens.CardPadding),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val weekdayColWidth = 34.dp
                            val colGap = 4.dp
                            val rowGap = 4.dp
                            val availableGridWidth = (maxWidth - weekdayColWidth - 8.dp).coerceAtLeast(180.dp)
                            val fitCellSize = ((availableGridWidth - colGap * (gridModel.weeks - 1).coerceAtLeast(1)) / gridModel.weeks.coerceAtLeast(1))
                            val cellSize = maxOf(14.dp, minOf(22.dp, fitCellSize))
                            val rowCellHeight = maxOf(cellSize, 16.dp)
                            val colPitch = cellSize + colGap
                            val totalGridWidth = cellSize * gridModel.weeks + colGap * (gridModel.weeks - 1).coerceAtLeast(0)
                            val totalGridHeight = cellSize * 7 + rowGap * 6

                            val horizontalScrollState = rememberScrollState()
                            LaunchedEffect(selectedPeriodKey, gridModel.weeks) {
                                horizontalScrollState.scrollTo(
                                    if (selectedPeriodKey == HEATMAP_PERIOD_ROLLING_12M) {
                                        horizontalScrollState.maxValue
                                    } else {
                                        0
                                    }
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    // Sticky Left Weekday Labels
                                    Column(
                                        modifier = Modifier
                                            .width(weekdayColWidth)
                                            .padding(top = 24.dp, end = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(rowGap)
                                    ) {
                                        listOf("", "Mon", "", "Wed", "", "Fri", "").forEach { day ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(rowCellHeight),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Text(
                                                    fontFamily = appFont,
                                                    text = day,
                                                    color = secondaryTextColor,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                        }
                                    }

                                    // Scrollable Month Header + High-FPS Canvas Cell Grid
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(horizontalScrollState)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(totalGridWidth)
                                                .height(22.dp)
                                                .padding(bottom = 4.dp)
                                        ) {
                                            gridModel.monthHeaders.forEach { (weekIdx, monthName) ->
                                                Text(
                                                    fontFamily = appFont,
                                                    text = monthName,
                                                    color = secondaryTextColor,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    modifier = Modifier.offset(x = colPitch * weekIdx)
                                                )
                                            }
                                        }

                                        Canvas(
                                            modifier = Modifier
                                                .width(totalGridWidth)
                                                .height(totalGridHeight)
                                                .pointerInput(gridModel, entriesByDate, cellSize, colGap, rowGap) {
                                                    detectTapGestures { offset ->
                                                        val cellPx = cellSize.toPx()
                                                        val pitchXPx = (cellSize + colGap).toPx()
                                                        val pitchYPx = (cellSize + rowGap).toPx()
                                                        val w = (offset.x / pitchXPx).toInt()
                                                        val d = (offset.y / pitchYPx).toInt()
                                                        val localX = offset.x - w * pitchXPx
                                                        val localY = offset.y - d * pitchYPx
                                                        if (w in 0 until gridModel.weeks &&
                                                            d in 0..6 &&
                                                            localX <= cellPx &&
                                                            localY <= cellPx
                                                        ) {
                                                            val cellDate = gridModel.gridStart.plusDays((w * 7 + d).toLong())
                                                            val inPeriod = !cellDate.isBefore(gridModel.rangeStart) &&
                                                                !cellDate.isAfter(gridModel.rangeEnd)
                                                            if (inPeriod) {
                                                                selectedCellDate = cellDate
                                                                selectedCellEntries = entriesByDate[cellDate.toString()] ?: emptyList()
                                                                showCellDetails = true
                                                            }
                                                        }
                                                    }
                                                }
                                        ) {
                                            val cellPx = cellSize.toPx()
                                            val pitchXPx = (cellSize + colGap).toPx()
                                            val pitchYPx = (cellSize + rowGap).toPx()
                                            val radiusPx = 4.dp.toPx()
                                            val cornerRadius = CornerRadius(radiusPx, radiusPx)
                                            val rectSize = Size(cellPx, cellPx)
                                            val todayStroke = Stroke(width = 1.2.dp.toPx())

                                            val fill0 = emptyCellColor
                                            val fill1 = primaryColor.copy(alpha = 0.28f)
                                            val fill2 = primaryColor.copy(alpha = 0.48f)
                                            val fill3 = primaryColor.copy(alpha = 0.68f)
                                            val fill4 = primaryColor.copy(alpha = 0.88f)

                                            for (w in 0 until gridModel.weeks) {
                                                val x = w * pitchXPx
                                                val weekBase = w * 7
                                                for (d in 0..6) {
                                                    val cellDate = gridModel.gridStart.plusDays((weekBase + d).toLong())
                                                    if (!cellDate.isBefore(gridModel.rangeStart) &&
                                                        !cellDate.isAfter(gridModel.rangeEnd)
                                                    ) {
                                                        val y = d * pitchYPx
                                                        val count = countsByDate[cellDate.toString()] ?: 0
                                                        val cellColor = when {
                                                            count <= 0 -> fill0
                                                            count == 1 -> fill1
                                                            count == 2 -> fill2
                                                            count == 3 -> fill3
                                                            else -> fill4
                                                        }
                                                        drawRoundRect(
                                                            color = cellColor,
                                                            topLeft = Offset(x, y),
                                                            size = rectSize,
                                                            cornerRadius = cornerRadius
                                                        )
                                                        if (cellDate == today) {
                                                            drawRoundRect(
                                                                color = primaryColor,
                                                                topLeft = Offset(x, y),
                                                                size = rectSize,
                                                                cornerRadius = cornerRadius,
                                                                style = todayStroke
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Footer Legend Row
                                Row(
                                    modifier = Modifier
                                        .padding(top = 14.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        fontFamily = appFont,
                                        text = if (selectedPeriodKey == HEATMAP_PERIOD_ROLLING_12M) {
                                            "Last 52 weeks"
                                        } else {
                                            "Jan – Dec $selectedPeriodKey"
                                        },
                                        color = secondaryTextColor,
                                        fontSize = 11.sp
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            fontFamily = appFont,
                                            text = "Less",
                                            color = secondaryTextColor,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                        listOf(0f, 0.28f, 0.48f, 0.68f, 0.88f).forEach { intensity ->
                                            val color = if (intensity == 0f) emptyCellColor else primaryColor.copy(alpha = intensity)
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 2.dp)
                                                    .size(12.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(color)
                                            )
                                        }
                                        Text(
                                            fontFamily = appFont,
                                            text = "More",
                                            color = secondaryTextColor,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(start = 4.dp)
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

@Composable
private fun HeatmapStatCard(
    title: String,
    value: String,
    appFont: FontFamily,
    palette: ResolvedThemePalette,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val resolvedAccent = ThemeStyles.accentOnSurface(
        accentColor,
        palette.cardSurface.copy(alpha = 1f),
        fallbackInk = palette.textPrimary
    )
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.SUBTLE,
        shape = DesignTokens.CardShape,
        accentGlow = false,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = appFont,
                fontSize = 11.5.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = appFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = resolvedAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
