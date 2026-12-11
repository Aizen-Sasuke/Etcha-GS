package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.data.HabitEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@Immutable
data class WeekdayDropOffInsight(
    val trackerId: String,
    val trackerTitle: String,
    val trackerIcon: String,
    val weakestDayName: String,
    val weakestDayRatePercent: Int,
    val weeklyAverageRatePercent: Int,
    val dropPercentPoints: Int
)

@Immutable
data class HabitCorrelationInsight(
    val sourceTrackerId: String,
    val sourceTitle: String,
    val sourceIcon: String,
    val targetTrackerId: String,
    val targetTitle: String,
    val targetIcon: String,
    val withRatePercent: Int,
    val withoutRatePercent: Int,
    val liftPercentPoints: Int,
    val isPositive: Boolean
)

@Immutable
data class CorrelationInsightsSnapshot(
    val hasEnoughData: Boolean = false,
    val loggedDaysCount: Int = 0,
    val requiredDaysCount: Int = 14,
    val weekdayDropOff: WeekdayDropOffInsight? = null,
    val topPairings: List<HabitCorrelationInsight> = emptyList()
)

/**
 * High-performance behavioral insights calculator analyzing a 90-day window of completions
 * using compact bitmask arrays and zero inner-loop heap allocations.
 */
object HabitCorrelationEngine {
    const val MIN_LOGGED_DAYS = 14
    private const val LOOKBACK_DAYS = 90L
    private const val LOOKBACK_DAYS_INT = 90
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val FULL_DOW_NAMES = arrayOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )

    fun build(
        trackers: List<TrackerConfig>,
        allEntries: List<HabitEntry>,
        today: LocalDate = LocalDate.now(),
        vacation: VacationPauseState = VacationPauseState()
    ): CorrelationInsightsSnapshot {
        val activeTrackers = trackers.filter { !it.isArchived }
        if (activeTrackers.isEmpty() || allEntries.isEmpty()) {
            return CorrelationInsightsSnapshot(hasEnoughData = false, loggedDaysCount = 0)
        }

        val startDate = today.minusDays(LOOKBACK_DAYS - 1)
        val startEpoch = startDate.toEpochDay()
        val maxDayIdx = (today.toEpochDay() - startEpoch).toInt() // 89

        val trackerIndexMap = HashMap<String, Int>(activeTrackers.size * 2)
        activeTrackers.forEachIndexed { idx, tracker -> trackerIndexMap[tracker.id] = idx }

        val countsPerTracker = Array(activeTrackers.size) { IntArray(LOOKBACK_DAYS_INT) }
        val loggedDaysSeen = BooleanArray(LOOKBACK_DAYS_INT)
        var loggedDaysCount = 0
        var earliestDayIdx = Int.MAX_VALUE

        for (entry in allEntries) {
            if (entry.count <= 0) continue
            val parsed = try {
                LocalDate.parse(entry.dateString, DATE_FORMATTER)
            } catch (_: Exception) {
                null
            } ?: continue
            val dayIdx = (parsed.toEpochDay() - startEpoch).toInt()
            if (dayIdx < 0 || dayIdx > maxDayIdx) continue

            if (!loggedDaysSeen[dayIdx]) {
                loggedDaysSeen[dayIdx] = true
                loggedDaysCount++
                if (dayIdx < earliestDayIdx) earliestDayIdx = dayIdx
            }
            val tIdx = trackerIndexMap[entry.trackerId] ?: continue
            countsPerTracker[tIdx][dayIdx] += entry.count
        }

        if (loggedDaysCount < MIN_LOGGED_DAYS) {
            return CorrelationInsightsSnapshot(
                hasEnoughData = false,
                loggedDaysCount = loggedDaysCount,
                requiredDaysCount = MIN_LOGGED_DAYS
            )
        }

        val effectiveStartIdx = if (earliestDayIdx in 0..maxDayIdx) earliestDayIdx else 0
        val startDowOrdinal = startDate.plusDays(effectiveStartIdx.toLong()).dayOfWeek.value - 1 // 0..6 (Mon..Sun)
        val trackerCount = activeTrackers.size

        // Bitmasks over 90 days fit in 2 Longs (lo: days 0..63, hi: days 64..89)
        val eligibleLo = LongArray(trackerCount)
        val eligibleHi = LongArray(trackerCount)
        val completedLo = LongArray(trackerCount)
        val completedHi = LongArray(trackerCount)
        val eligibleCounts = IntArray(trackerCount)
        val completedCounts = IntArray(trackerCount)

        var bestDropOff: WeekdayDropOffInsight? = null

        for (tIdx in 0 until trackerCount) {
            val tracker = activeTrackers[tIdx]
            val target = tracker.targetCount.coerceAtLeast(1)
            val counts = countsPerTracker[tIdx]
            val bounds = VacationPauseHelper.parseBounds(vacation, tracker.pausedUntilDate)

            val isBad = tracker.type == "bad"
            val alwaysScheduled = isBad ||
                tracker.frequencyType == "weekly_quota" ||
                tracker.frequencyType == "3x_week"
            val scheduledDays = if (alwaysScheduled) emptySet() else HabitStatsCalculator.getScheduledDaysOfWeek(tracker)
            val scheduledDowMask = BooleanArray(7)
            if (!alwaysScheduled) {
                for (d in scheduledDays) scheduledDowMask[d.value - 1] = true
            }

            val eligibleByDow = IntArray(7)
            val completedByDow = IntArray(7)
            var eLo = 0L
            var eHi = 0L
            var cLo = 0L
            var cHi = 0L
            var totalEligible = 0
            var totalCompleted = 0

            var curDate = startDate.plusDays(effectiveStartIdx.toLong())
            var dowIdx = startDowOrdinal
            for (dayIdx in effectiveStartIdx..maxDayIdx) {
                if ((alwaysScheduled || scheduledDowMask[dowIdx]) && !bounds.isPausedOn(curDate)) {
                    totalEligible++
                    eligibleByDow[dowIdx]++
                    if (dayIdx < 64) {
                        eLo = eLo or (1L shl dayIdx)
                    } else {
                        eHi = eHi or (1L shl (dayIdx - 64))
                    }
                    val count = counts[dayIdx]
                    val isSuccess = if (isBad) count == 0 else count >= target
                    if (isSuccess) {
                        totalCompleted++
                        completedByDow[dowIdx]++
                        if (dayIdx < 64) {
                            cLo = cLo or (1L shl dayIdx)
                        } else {
                            cHi = cHi or (1L shl (dayIdx - 64))
                        }
                    }
                }
                curDate = curDate.plusDays(1)
                dowIdx = if (dowIdx == 6) 0 else dowIdx + 1
            }

            eligibleLo[tIdx] = eLo
            eligibleHi[tIdx] = eHi
            completedLo[tIdx] = cLo
            completedHi[tIdx] = cHi
            eligibleCounts[tIdx] = totalEligible
            completedCounts[tIdx] = totalCompleted

            // 1. Weekday drop-off analysis
            if (!isBad && totalEligible >= MIN_LOGGED_DAYS) {
                val overallRate = (totalCompleted.toDouble() / totalEligible.toDouble()) * 100.0
                if (overallRate >= 25.0) {
                    var weakestDowIdx = -1
                    var weakestRate = 101.0
                    for (d in 0..6) {
                        val elOnDow = eligibleByDow[d]
                        if (elOnDow < 2) continue
                        val rate = (completedByDow[d].toDouble() / elOnDow.toDouble()) * 100.0
                        if (rate < weakestRate) {
                            weakestRate = rate
                            weakestDowIdx = d
                        }
                    }
                    if (weakestDowIdx >= 0) {
                        val drop = (overallRate - weakestRate).roundToInt()
                        if (drop >= 12) {
                            val candidate = WeekdayDropOffInsight(
                                trackerId = tracker.id,
                                trackerTitle = tracker.title,
                                trackerIcon = tracker.icon,
                                weakestDayName = FULL_DOW_NAMES[weakestDowIdx],
                                weakestDayRatePercent = weakestRate.roundToInt().coerceIn(0, 100),
                                weeklyAverageRatePercent = overallRate.roundToInt().coerceIn(0, 100),
                                dropPercentPoints = drop
                            )
                            if (bestDropOff == null || candidate.dropPercentPoints > bestDropOff.dropPercentPoints) {
                                bestDropOff = candidate
                            }
                        }
                    }
                }
            }
        }

        // 2. Cross-habit correlation pairings via bitwise intersection
        val pairings = mutableListOf<HabitCorrelationInsight>()
        if (trackerCount >= 2) {
            for (s in 0 until trackerCount) {
                if (completedCounts[s] < 4 || eligibleCounts[s] < 10) continue
                val source = activeTrackers[s]
                val sELo = eligibleLo[s]
                val sEHi = eligibleHi[s]
                val sCLo = completedLo[s]
                val sCHi = completedHi[s]

                for (t in 0 until trackerCount) {
                    if (s == t) continue
                    val sharedLo = sELo and eligibleLo[t]
                    val sharedHi = sEHi and eligibleHi[t]
                    val sharedCount = java.lang.Long.bitCount(sharedLo) + java.lang.Long.bitCount(sharedHi)
                    if (sharedCount < 12) continue

                    val withSourceLo = sharedLo and sCLo
                    val withSourceHi = sharedHi and sCHi
                    val daysWithSource = java.lang.Long.bitCount(withSourceLo) + java.lang.Long.bitCount(withSourceHi)
                    val daysWithoutSource = sharedCount - daysWithSource
                    if (daysWithSource < 4 || daysWithoutSource < 4) continue

                    val tCLo = completedLo[t]
                    val tCHi = completedHi[t]
                    val targetWithSource = java.lang.Long.bitCount(withSourceLo and tCLo) +
                        java.lang.Long.bitCount(withSourceHi and tCHi)

                    val withoutSourceLo = sharedLo and sCLo.inv()
                    val withoutSourceHi = sharedHi and sCHi.inv()
                    val targetWithoutSource = java.lang.Long.bitCount(withoutSourceLo and tCLo) +
                        java.lang.Long.bitCount(withoutSourceHi and tCHi)

                    val rateWith = (targetWithSource.toDouble() / daysWithSource.toDouble()) * 100.0
                    val rateWithout = (targetWithoutSource.toDouble() / daysWithoutSource.toDouble()) * 100.0
                    val lift = (rateWith - rateWithout).roundToInt()

                    if (kotlin.math.abs(lift) >= 12) {
                        val target = activeTrackers[t]
                        pairings.add(
                            HabitCorrelationInsight(
                                sourceTrackerId = source.id,
                                sourceTitle = source.title,
                                sourceIcon = source.icon,
                                targetTrackerId = target.id,
                                targetTitle = target.title,
                                targetIcon = target.icon,
                                withRatePercent = rateWith.roundToInt().coerceIn(0, 100),
                                withoutRatePercent = rateWithout.roundToInt().coerceIn(0, 100),
                                liftPercentPoints = lift,
                                isPositive = lift > 0
                            )
                        )
                    }
                }
            }
        }

        val topPairings = pairings
            .sortedByDescending { kotlin.math.abs(it.liftPercentPoints) }
            .distinctBy { setOf(it.sourceTrackerId, it.targetTrackerId) }
            .take(3)

        return CorrelationInsightsSnapshot(
            hasEnoughData = true,
            loggedDaysCount = loggedDaysCount,
            requiredDaysCount = MIN_LOGGED_DAYS,
            weekdayDropOff = bestDropOff,
            topPairings = topPairings
        )
    }
}
