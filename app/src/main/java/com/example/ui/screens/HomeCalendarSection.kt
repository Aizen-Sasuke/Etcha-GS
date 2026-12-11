@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HabitEntry
import com.example.ui.TrackerConfig
import com.example.ui.components.AnimatedNumberText
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.MotionSpecs
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.recessedWell
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val WEEK_VIEW_DATE_FORMATTER = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)
private val MOOD_TAG_STRIP_REGEX = Regex("\\[MOOD:[^\\]]+\\]")
private val MOOD_TAG_CAPTURE_REGEX = Regex("\\[MOOD:([^\\]]+)\\]")
private val DAYS_OF_WEEK_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@Immutable
data class CalendarCell(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val dateString: String
)

fun generateCalendarCells(yearMonth: YearMonth): List<CalendarCell> {
    val firstOfMonth = yearMonth.atDay(1)
    val dayOfWeek = firstOfMonth.dayOfWeek.value
    val leadingEmptyDays = dayOfWeek % 7

    val cells = mutableListOf<CalendarCell>()

    val prevMonth = yearMonth.minusMonths(1)
    val prevMonthDays = prevMonth.lengthOfMonth()
    for (i in (prevMonthDays - leadingEmptyDays + 1)..prevMonthDays) {
        val date = prevMonth.atDay(i)
        cells.add(CalendarCell(date = date, isCurrentMonth = false, dateString = date.toString()))
    }

    for (day in 1..yearMonth.lengthOfMonth()) {
        val date = yearMonth.atDay(day)
        cells.add(CalendarCell(date = date, isCurrentMonth = true, dateString = date.toString()))
    }

    val totalCells = cells.size
    val trailingDays = if (totalCells % 7 == 0) 0 else 7 - (totalCells % 7)
    val nextMonth = yearMonth.plusMonths(1)
    for (day in 1..trailingDays) {
        val date = nextMonth.atDay(day)
        cells.add(CalendarCell(date = date, isCurrentMonth = false, dateString = date.toString()))
    }

    return cells
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeCalendarSection(
    baseMonth: YearMonth,
    initialPage: Int,
    pagerState: PagerState,
    currentYearMonth: YearMonth,
    today: LocalDate,
    selectedMonthEntriesCount: Int,
    activeTracker: TrackerConfig,
    completionsByDate: Map<String, List<HabitEntry>>,
    primaryColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    appFont: FontFamily,
    cellShapeKey: String = "rounded_square",
    cellShape: Shape,
    checkmarkStyleName: String,
    selectedTheme: String,
    onMonthPickerClick: () -> Unit,
    onCellClick: (String) -> Unit,
    onCellLongClick: (LocalDate) -> Unit
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val isLightCal = !palette.isDark
    val calAccentText = palette.accentOnSurface
    var calendarViewMode by remember { mutableStateOf("month") }
    val coroutineScope = rememberCoroutineScope()

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onMonthPickerClick() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val monthName = currentYearMonth.month.getDisplayName(JavaTextStyle.FULL, Locale.US)
                        Text(
                            text = "$monthName ${currentYearMonth.year}",
                            fontSize = 17.5.sp,
                            color = textColor,
                            fontFamily = appFont,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Change Month",
                            tint = secondaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            if (reducedMotion) pagerState.scrollToPage(pagerState.currentPage - 1)
                            else pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Month",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            if (reducedMotion) pagerState.scrollToPage(pagerState.currentPage + 1)
                            else pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Month",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .height(IntrinsicSize.Max)
                        .recessedWell(RoundedCornerShape(10.dp), isLight = isLightCal)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.subtleGlassSurface)
                        .border(0.5.dp, borderColor, RoundedCornerShape(10.dp))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val monthPillBg = if (calendarViewMode == "month") primaryColor.copy(alpha = 0.22f) else Color.Transparent
                    val weekPillBg = if (calendarViewMode == "week") primaryColor.copy(alpha = 0.22f) else Color.Transparent
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(monthPillBg)
                            .clickable { calendarViewMode = "month" }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Month",
                            fontFamily = appFont,
                            fontSize = 11.5.sp,
                            fontWeight = if (calendarViewMode == "month") FontWeight.Bold else FontWeight.Normal,
                            color = if (calendarViewMode == "month") calAccentText else secondaryTextColor,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(weekPillBg)
                            .clickable { calendarViewMode = "week" }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Week",
                            fontFamily = appFont,
                            fontSize = 11.5.sp,
                            fontWeight = if (calendarViewMode == "week") FontWeight.Bold else FontWeight.Normal,
                            color = if (calendarViewMode == "week") calAccentText else secondaryTextColor,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(10.dp),
                            palette = palette,
                            tier = LiquidGlassTier.SUBTLE
                        )
                        .clickable { onMonthPickerClick() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedNumberText(
                            value = selectedMonthEntriesCount,
                            color = calAccentText,
                            fontSize = 13.sp,
                            fontFamily = appFont,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "logs",
                            fontSize = 11.sp,
                            color = secondaryTextColor,
                            fontFamily = appFont,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = calendarViewMode,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(180)) + scaleIn(MotionSpecs.SnappyFloatSpring, initialScale = 0.97f)) togetherWith
                        (fadeOut(tween(130)) + scaleOut(targetScale = 0.97f))
                }
            },
            label = "calendar_view_mode_transition"
        ) { mode ->
            if (mode == "week") {
                CalendarWeekView(
                    today = today,
                    activeTracker = activeTracker,
                    completionsByDate = completionsByDate,
                    primaryColor = primaryColor,
                    cardBgColor = cardBgColor,
                    borderColor = borderColor,
                    textColor = textColor,
                    secondaryTextColor = secondaryTextColor,
                    appFont = appFont,
                    cellShape = cellShape,
                    checkmarkStyleName = checkmarkStyleName,
                    selectedTheme = selectedTheme,
                    onCellClick = onCellClick,
                    onCellLongClick = onCellLongClick
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DAYS_OF_WEEK_LABELS.forEach { day ->
                            Text(
                                text = day,
                                color = secondaryTextColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                fontFamily = appFont,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = borderColor.copy(alpha = 0.45f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) { page ->
                        val pageMonth = baseMonth.plusMonths((page - initialPage).toLong())
                        val cells = remember(pageMonth) { generateCalendarCells(pageMonth) }
                        val rows = remember(cells) { cells.chunked(7) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            rows.forEach { rowCells ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    rowCells.forEach { cell ->
                                        CalendarDayCell(
                                            cell = cell,
                                            today = today,
                                            activeTracker = activeTracker,
                                            completionsByDate = completionsByDate,
                                            primaryColor = primaryColor,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            appFont = appFont,
                                            cellShapeKey = cellShapeKey,
                                            cellShape = cellShape,
                                            checkmarkStyleName = checkmarkStyleName,
                                            selectedTheme = selectedTheme,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onCellClick(cell.dateString) },
                                            onLongClick = { onCellLongClick(cell.date) }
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
fun CalendarWeekView(
    today: LocalDate,
    activeTracker: TrackerConfig,
    completionsByDate: Map<String, List<HabitEntry>>,
    primaryColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    appFont: FontFamily,
    cellShape: Shape,
    checkmarkStyleName: String,
    selectedTheme: String,
    onCellClick: (String) -> Unit,
    onCellLongClick: (LocalDate) -> Unit
) {
    val palette = LocalEtchaPalette.current
    val startOfWeek = remember(today) {
        val dow = today.dayOfWeek.value % 7
        today.minusDays(dow.toLong())
    }
    val weekDays = remember(startOfWeek) {
        (0..6).map { startOfWeek.plusDays(it.toLong()) }
    }

    val weekAccentText = palette.accentOnSurface
    val weekOnPrimaryText = palette.onPrimary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        weekDays.forEach { date ->
            val dateStr = date.toString()
            val entries = completionsByDate[dateStr] ?: emptyList()
            val totalCount = entries.sumOf { it.count }
            val targetCount = activeTracker.targetCount.coerceAtLeast(1)
            val isDone = totalCount >= targetCount
            val isPartial = totalCount in 1 until targetCount
            val isToday = date == today
            val isFuture = date.isAfter(today)
            val dateFormatted = remember(date) { date.format(WEEK_VIEW_DATE_FORMATTER) }

            val rowShape = RoundedCornerShape(14.dp)
            LiquidGlassCard(
                palette = palette,
                tier = if (isDone || isToday) LiquidGlassTier.ELEVATED else LiquidGlassTier.SUBTLE,
                shape = rowShape,
                overrideFill = if (isDone) primaryColor.copy(alpha = 0.14f) else null,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                onClick = { onCellClick(dateStr) },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isToday || isDone) {
                            Modifier.border(
                                width = if (isToday) 1.4.dp else 1.dp,
                                color = if (isToday) primaryColor else primaryColor.copy(alpha = 0.5f),
                                shape = rowShape
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(cellShape)
                                .background(
                                    when {
                                        isDone -> primaryColor.copy(alpha = 0.22f)
                                        isToday -> primaryColor.copy(alpha = 0.12f)
                                        else -> borderColor.copy(alpha = 0.2f)
                                    }
                                )
                                .border(
                                    0.5.dp,
                                    if (isDone || isToday) primaryColor.copy(alpha = 0.6f) else borderColor,
                                    cellShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${date.dayOfMonth}",
                                fontFamily = appFont,
                                fontWeight = if (isToday || isDone) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (isDone || isToday) weekAccentText else textColor
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = dateFormatted,
                                    fontFamily = appFont,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = if (isFuture) secondaryTextColor.copy(alpha = 0.6f) else textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isToday) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(primaryColor)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "TODAY",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = weekOnPrimaryText
                                        )
                                    }
                                }
                            }

                            val latestNote = entries.mapNotNull { it.notes }.lastOrNull()
                            val cleanNote = latestNote?.replace(MOOD_TAG_STRIP_REGEX, "")?.trim()
                            val moodTag = latestNote?.let { MOOD_TAG_CAPTURE_REGEX.find(it)?.groupValues?.get(1) }

                            if (!cleanNote.isNullOrEmpty() || moodTag != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (moodTag != null) {
                                        Text(moodTag, fontSize = 11.sp)
                                    }
                                    if (!cleanNote.isNullOrEmpty()) {
                                        Text(
                                            text = cleanNote,
                                            fontFamily = appFont,
                                            fontSize = 11.sp,
                                            color = secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = when {
                                        isDone -> if (targetCount > 1) "Completed · $totalCount/$targetCount" else "Completed"
                                        isPartial -> "In Progress · $totalCount/$targetCount"
                                        isFuture -> "Upcoming"
                                        else -> "Tap to log"
                                    },
                                    fontFamily = appFont,
                                    fontSize = 11.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }
                    }

                    CalendarWeekBadge(
                        isDone = isDone,
                        isPartial = isPartial,
                        isFuture = isFuture,
                        totalCount = totalCount,
                        targetCount = targetCount,
                        cellShape = cellShape,
                        checkmarkStyleName = checkmarkStyleName,
                        primaryColor = primaryColor,
                        textColor = textColor,
                        secondaryTextColor = secondaryTextColor,
                        borderColor = borderColor,
                        appFont = appFont,
                        accentTextColor = weekAccentText
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    cell: CalendarCell,
    today: LocalDate,
    activeTracker: TrackerConfig,
    completionsByDate: Map<String, List<HabitEntry>>,
    primaryColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    appFont: FontFamily,
    cellShapeKey: String = "rounded_square",
    cellShape: Shape,
    checkmarkStyleName: String,
    selectedTheme: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val dayEntries = completionsByDate[cell.dateString] ?: emptyList()
    val totalSum = dayEntries.sumOf { it.count }
    val isToday = cell.date == today
    val targetCount = activeTracker.targetCount.coerceAtLeast(1)
    val isCompleted = totalSum >= targetCount
    val isPartial = totalSum in 1 until targetCount

    val hasNotes = remember(dayEntries) { dayEntries.any { !it.notes.isNullOrBlank() } }
    val moodTag = remember(dayEntries) {
        dayEntries.firstOrNull { it.notes?.contains("[MOOD:") == true }?.notes?.let { note ->
            note.substringAfter("[MOOD:").substringBefore("]")
        }
    }

    val borderWidth = when {
        isToday -> 1.5.dp
        isCompleted -> 1.dp
        isPartial -> 1.dp
        else -> 0.5.dp
    }
    val cellBorderColor = remember(isToday, isCompleted, isPartial, primaryColor, borderColor) {
        when {
            isToday -> primaryColor.copy(alpha = 0.90f)
            isCompleted -> primaryColor.copy(alpha = 0.65f)
            isPartial -> primaryColor.copy(alpha = 0.35f)
            else -> borderColor
        }
    }

    val boxBgColor = remember(isCompleted, isPartial, checkmarkStyleName, totalSum, targetCount, primaryColor, palette.subtleGlassSurface) {
        when {
            isCompleted -> {
                val fillAlpha = when (checkmarkStyleName) {
                    "filled" -> (0.20f + (totalSum - targetCount) * 0.04f).coerceIn(0.20f, 0.34f)
                    else -> 0.16f
                }
                primaryColor.copy(alpha = fillAlpha)
            }
            isPartial -> {
                val partialRatio = (totalSum.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
                primaryColor.copy(alpha = 0.06f + partialRatio * 0.06f)
            }
            else -> palette.subtleGlassSurface
        }
    }

    val isLightCell = !palette.isDark
    val cellAccentText = palette.accentOnSurface

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .then(
                when {
                    isCompleted -> Modifier.liquidGlassSurface(
                        shape = cellShape,
                        palette = palette,
                        tier = LiquidGlassTier.SUBTLE,
                        overrideFill = boxBgColor
                    )
                    !isPartial -> Modifier.recessedWell(cellShape, isLight = isLightCell, wellTint = boxBgColor)
                    else -> Modifier
                        .clip(cellShape)
                        .background(boxBgColor)
                }
            )
            .clip(cellShape)
            .then(
                if (isCompleted) Modifier.completedCellCornerGlow(primaryColor) else Modifier
            )
            .border(width = borderWidth, color = cellBorderColor, shape = cellShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        CalendarCompletionIndicator(
            dayNumber = cell.date.dayOfMonth,
            totalSum = totalSum,
            targetCount = targetCount,
            isCompleted = isCompleted,
            isPartial = isPartial,
            isToday = isToday,
            isCurrentMonth = cell.isCurrentMonth,
            hasNotes = hasNotes,
            moodTag = moodTag,
            cellShapeKey = cellShapeKey,
            cellShape = cellShape,
            checkmarkStyleName = checkmarkStyleName,
            primaryColor = primaryColor,
            textColor = textColor,
            secondaryTextColor = secondaryTextColor,
            appFont = appFont,
            accentTextColor = cellAccentText
        )
    }
}
