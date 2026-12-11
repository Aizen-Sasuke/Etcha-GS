package com.example.ui.screens

import com.example.data.HabitEntry
import com.example.ui.HabitStatsCalculator
import com.example.ui.TrackerConfig
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

const val HEATMAP_PERIOD_ROLLING_12M = "rolling_12m"

private val HEATMAP_BEST_DAY_FMT = DateTimeFormatter.ofPattern("MMM d", Locale.US)

data class HeatmapSummaryStats(
    val activeDays: Int,
    val bestStreak: Int,
    val totalSignals: Int,
    val bestDayLabel: String
)

data class HeatmapGridModel(
    val rangeStart: LocalDate,
    val rangeEnd: LocalDate,
    val gridStart: LocalDate,
    val gridEnd: LocalDate,
    val weeks: Int,
    val monthHeaders: List<Pair<Int, String>>,
    val summary: HeatmapSummaryStats
)

fun buildAvailableHeatmapPeriods(
    entries: List<HabitEntry>,
    today: LocalDate
): List<Pair<String, String>> {
    val years = HashSet<Int>()
    for (entry in entries) {
        val year = entry.dateString.take(4).toIntOrNull()
        if (year != null) {
            years.add(year)
        } else {
            try {
                years.add(LocalDate.parse(entry.dateString).year)
            } catch (_: Exception) {
            }
        }
    }
    years.add(today.year)

    val result = ArrayList<Pair<String, String>>(years.size + 1)
    result.add(HEATMAP_PERIOD_ROLLING_12M to "Rolling 12M")
    years.sortedDescending().forEach { year ->
        result.add(year.toString() to year.toString())
    }
    return result
}

fun buildHeatmapGridModel(
    entries: List<HabitEntry>,
    tracker: TrackerConfig,
    freezeActive: String?,
    freezeHist: String,
    periodKey: String,
    today: LocalDate
): HeatmapGridModel {
    val selectedYear = periodKey.toIntOrNull()
    val rangeStart: LocalDate
    val rangeEnd: LocalDate

    if (selectedYear != null) {
        rangeStart = LocalDate.of(selectedYear, 1, 1)
        rangeEnd = LocalDate.of(selectedYear, 12, 31)
    } else {
        rangeEnd = today
        rangeStart = today.minusDays(364)
    }

    val startOffset = rangeStart.dayOfWeek.value % 7 // 0 = Sunday
    val gridStart = rangeStart.minusDays(startOffset.toLong())
    val endOffset = 6 - (rangeEnd.dayOfWeek.value % 7) // Saturday = 6
    val gridEnd = rangeEnd.plusDays(endOffset.toLong())

    val totalDaysInGrid = ChronoUnit.DAYS.between(gridStart, gridEnd).toInt().coerceAtLeast(0)
    val weeks = (totalDaysInGrid / 7) + 1

    // Align month labels to the exact week column containing the 1st of that month
    val monthHeaders = ArrayList<Pair<Int, String>>(14)
    var lastLabeledWeek = -10
    for (w in 0 until weeks) {
        val weekSunday = gridStart.plusDays((w * 7).toLong())
        var labelForWeek: String? = null
        for (d in 0..6) {
            val day = weekSunday.plusDays(d.toLong())
            if (!day.isBefore(rangeStart) && !day.isAfter(rangeEnd)) {
                if (day.dayOfMonth == 1 || (w == 0 && d == startOffset)) {
                    labelForWeek = day.month.getDisplayName(TextStyle.SHORT, Locale.US)
                    if (day.dayOfMonth == 1) break
                }
            }
        }
        if (labelForWeek != null && (w - lastLabeledWeek >= 3 || w == 0)) {
            monthHeaders.add(w to labelForWeek)
            lastLabeledWeek = w
        }
    }

    // Single-pass period filtering & aggregation without intermediate groupBy lists where possible
    val filteredEntries = ArrayList<HabitEntry>(entries.size)
    val dailySums = HashMap<String, Int>()
    val parsedDatesByStr = HashMap<String, LocalDate>()
    var totalSignals = 0

    for (entry in entries) {
        if (entry.count <= 0) continue
        val parsed = parsedDatesByStr[entry.dateString] ?: try {
            LocalDate.parse(entry.dateString).also { parsedDatesByStr[entry.dateString] = it }
        } catch (_: Exception) {
            null
        } ?: continue
        if (!parsed.isBefore(rangeStart) && !parsed.isAfter(rangeEnd)) {
            filteredEntries.add(entry)
            totalSignals += entry.count
            dailySums[entry.dateString] = (dailySums[entry.dateString] ?: 0) + entry.count
        }
    }

    val activeDays = dailySums.size
    var bestDayStr: String? = null
    var bestDaySum = -1
    for ((dateStr, sum) in dailySums) {
        if (sum > bestDaySum) {
            bestDaySum = sum
            bestDayStr = dateStr
        }
    }
    val bestDayLabel = if (bestDayStr != null) {
        val bestDate = parsedDatesByStr[bestDayStr]
        if (bestDate != null) {
            "${bestDate.format(HEATMAP_BEST_DAY_FMT)} · $bestDaySum"
        } else {
            "$bestDaySum"
        }
    } else {
        "—"
    }

    val effectiveRefToday = if (today.isAfter(rangeEnd)) rangeEnd else today
    val periodStats = HabitStatsCalculator.calculateStats(
        list = filteredEntries,
        freezeActive = freezeActive,
        freezeHist = freezeHist,
        tracker = tracker,
        today = effectiveRefToday
    )

    return HeatmapGridModel(
        rangeStart = rangeStart,
        rangeEnd = rangeEnd,
        gridStart = gridStart,
        gridEnd = gridEnd,
        weeks = weeks,
        monthHeaders = monthHeaders,
        summary = HeatmapSummaryStats(
            activeDays = activeDays,
            bestStreak = periodStats.bestStreak,
            totalSignals = totalSignals,
            bestDayLabel = bestDayLabel
        )
    )
}
