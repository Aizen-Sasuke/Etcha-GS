package com.example

import com.example.data.HabitEntry
import com.example.ui.HabitAnalyticsEngine
import com.example.ui.HabitCorrelationEngine
import com.example.ui.HabitStatsCalculator
import com.example.ui.ThemeData
import com.example.ui.ThemeStyles
import com.example.ui.TodayDashboardCalculator
import com.example.ui.TrackerConfig
import com.example.ui.VacationPauseState
import com.example.ui.screens.HEATMAP_PERIOD_ROLLING_12M
import com.example.ui.screens.buildHeatmapGridModel
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.system.measureNanoTime

class PerformanceBaselineBenchmarkTest {

    @Test
    fun benchmarkCoreEnginesAndThemeResolution() {
        val today = LocalDate.of(2026, 11, 14)
        val now = LocalDateTime.of(2026, 11, 14, 18, 30)

        val trackers = (0 until 12).map { idx ->
            TrackerConfig(
                id = "habit_$idx",
                title = "Habit $idx",
                icon = "🌱",
                type = if (idx == 11) "bad" else "good",
                frequencyType = when (idx % 4) {
                    0 -> "daily"
                    1 -> "weekdays"
                    2 -> "weekly_quota"
                    else -> "custom_days"
                },
                targetDays = if (idx % 4 == 3) "MON,WED,FRI,SUN" else "MON,TUE,WED,THU,FRI,SAT,SUN",
                targetCount = if (idx % 3 == 0) 2 else 1,
                weeklyTarget = 4,
                pausedUntilDate = if (idx == 5) today.plusDays(2).toString() else null,
                reminderEnabled = idx % 2 == 0,
                reminderTime = "08:30"
            )
        }

        val singleHabitEntries = (0 until 365).map { d ->
            val date = today.minusDays(d.toLong())
            HabitEntry(
                id = d + 1,
                dateString = date.toString(),
                count = if (d % 5 == 0) 2 else 1,
                timestamp = 1_760_000_000_000L + d * 86_400_000L,
                notes = if (d % 4 == 0) "[MOOD:😊] Felt strong on day $d" else null,
                trackerId = "habit_0"
            )
        }

        val multiHabitEntries = ArrayList<HabitEntry>(12 * 90)
        var nextId = 1
        for (tIdx in 0 until 12) {
            for (d in 0 until 90) {
                if ((d + tIdx) % 3 != 0) {
                    multiHabitEntries.add(
                        HabitEntry(
                            id = nextId++,
                            dateString = today.minusDays(d.toLong()).toString(),
                            count = 1,
                            timestamp = 1_760_000_000_000L + d * 86_400_000L,
                            notes = null,
                            trackerId = "habit_$tIdx"
                        )
                    )
                }
            }
        }

        val recentWeekEntries = multiHabitEntries.filter {
            LocalDate.parse(it.dateString) >= today.minusDays(7)
        }

        val vacation = VacationPauseState(
            globalEnabled = true,
            globalStartDate = today.minusDays(30).toString(),
            globalEndDate = today.minusDays(27).toString()
        )
        val prefs = mapOf(
            "day_rollover_hour" to "0",
            "streak_freeze_date" to today.minusDays(1).toString(),
            "vacation_enabled" to "true",
            "vacation_start_date" to vacation.globalStartDate.orEmpty(),
            "vacation_end_date" to vacation.globalEndDate.orEmpty(),
            "reminders_enabled" to "true",
            "reminder_time" to "21:00"
        )

        // Warmup
        repeat(10) {
            HabitStatsCalculator.calculateStats(singleHabitEntries, today.minusDays(1).toString(), "", trackers[0], today, vacation)
            HabitCorrelationEngine.build(trackers, multiHabitEntries, today, vacation)
            HabitAnalyticsEngine.build(singleHabitEntries, trackers[0], today)
            TodayDashboardCalculator.build(trackers, recentWeekEntries, prefs, now)
            buildHeatmapGridModel(singleHabitEntries, trackers[0], null, "", HEATMAP_PERIOD_ROLLING_12M, today)
            ThemeData.ALL_THEMES.forEach { ThemeStyles.resolvePalette(it.id, "#C32021", "#EBE4D3") }
        }

        val statsNs = measureNanoTime {
            repeat(100) {
                HabitStatsCalculator.calculateStats(singleHabitEntries, today.minusDays(1).toString(), "", trackers[0], today, vacation)
            }
        }
        val corrNs = measureNanoTime {
            repeat(40) {
                HabitCorrelationEngine.build(trackers, multiHabitEntries, today, vacation)
            }
        }
        val analyticsNs = measureNanoTime {
            repeat(100) {
                HabitAnalyticsEngine.build(singleHabitEntries, trackers[0], today)
            }
        }
        val dashboardNs = measureNanoTime {
            repeat(200) {
                TodayDashboardCalculator.build(trackers, recentWeekEntries, prefs, now)
            }
        }
        val heatmapNs = measureNanoTime {
            repeat(50) {
                buildHeatmapGridModel(singleHabitEntries, trackers[0], null, "", HEATMAP_PERIOD_ROLLING_12M, today)
            }
        }
        val themeNs = measureNanoTime {
            repeat(200) {
                ThemeData.ALL_THEMES.forEach { ThemeStyles.resolvePalette(it.id, "#C32021", "#EBE4D3") }
            }
        }

        println("BENCHMARK_STATS_100x_MS=${statsNs / 1_000_000.0}")
        println("BENCHMARK_CORR_40x_MS=${corrNs / 1_000_000.0}")
        println("BENCHMARK_ANALYTICS_100x_MS=${analyticsNs / 1_000_000.0}")
        println("BENCHMARK_DASHBOARD_200x_MS=${dashboardNs / 1_000_000.0}")
        println("BENCHMARK_HEATMAP_50x_MS=${heatmapNs / 1_000_000.0}")
        println("BENCHMARK_THEMES_200x39_MS=${themeNs / 1_000_000.0}")

        assertTrue(statsNs > 0)
    }
}
