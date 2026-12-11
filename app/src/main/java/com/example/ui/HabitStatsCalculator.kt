package com.example.ui

import com.example.data.HabitEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.EnumSet
import java.util.Locale
import kotlin.math.abs

/**
 * High-performance Kotlin calculator for habit streaks, strength score, and monthly summary stats.
 * Parses entry dates and vacation bounds once per invocation and shares intermediate maps across strength & streak passes.
 */
object HabitStatsCalculator {
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val ALL_DAYS_SET: Set<DayOfWeek> = EnumSet.allOf(DayOfWeek::class.java)
    private val WEEKDAYS_SET: Set<DayOfWeek> = EnumSet.of(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    )
    private val SHORT_MONTHS_LOWER = arrayOf(
        "jan", "feb", "mar", "apr", "may", "jun",
        "jul", "aug", "sep", "oct", "nov", "dec"
    )

    fun getScheduledDaysOfWeek(tracker: TrackerConfig): Set<DayOfWeek> {
        return when (tracker.frequencyType) {
            "weekdays" -> WEEKDAYS_SET
            "custom_days", "weekly" -> {
                val set = EnumSet.noneOf(DayOfWeek::class.java)
                val raw = tracker.targetDays
                var start = 0
                while (start <= raw.length) {
                    val comma = raw.indexOf(',', start)
                    val end = if (comma < 0) raw.length else comma
                    val token = raw.substring(start, end).trim().uppercase(Locale.US)
                    when (token) {
                        "MON" -> set.add(DayOfWeek.MONDAY)
                        "TUE" -> set.add(DayOfWeek.TUESDAY)
                        "WED" -> set.add(DayOfWeek.WEDNESDAY)
                        "THU" -> set.add(DayOfWeek.THURSDAY)
                        "FRI" -> set.add(DayOfWeek.FRIDAY)
                        "SAT" -> set.add(DayOfWeek.SATURDAY)
                        "SUN" -> set.add(DayOfWeek.SUNDAY)
                    }
                    if (comma < 0) break
                    start = comma + 1
                }
                if (set.isEmpty()) ALL_DAYS_SET else set
            }
            else -> ALL_DAYS_SET
        }
    }

    private class ParsedEntryAggregate(
        val totalSum: Int,
        val thisYearSum: Int,
        val thisMonthSum: Int,
        val lastMonthSum: Int,
        val minEntryDate: LocalDate?,
        val maxEntryDate: LocalDate?,
        val countsByDate: HashMap<LocalDate, Int>
    )

    private fun aggregateEntriesSinglePass(
        list: List<HabitEntry>,
        today: LocalDate
    ): ParsedEntryAggregate {
        val currentYear = today.year
        val currentMonth = today.monthValue
        val lastMonthDate = today.minusMonths(1)
        val lastYear = lastMonthDate.year
        val lastMonth = lastMonthDate.monthValue

        var totalSum = 0
        var thisYearSum = 0
        var thisMonthSum = 0
        var lastMonthSum = 0
        var minDate: LocalDate? = null
        var maxDate: LocalDate? = null
        val countsByDate = HashMap<LocalDate, Int>((list.size * 4) / 3 + 1)

        for (entry in list) {
            val c = entry.count
            totalSum += c
            val date = parseLocalDateOrNull(entry.dateString) ?: continue
            if (date.year == currentYear) {
                thisYearSum += c
                if (date.monthValue == currentMonth) {
                    thisMonthSum += c
                }
            }
            if (date.year == lastYear && date.monthValue == lastMonth) {
                lastMonthSum += c
            }
            if (minDate == null || date.isBefore(minDate)) minDate = date
            if (maxDate == null || date.isAfter(maxDate)) maxDate = date
            countsByDate[date] = (countsByDate[date] ?: 0) + c
        }

        return ParsedEntryAggregate(
            totalSum = totalSum,
            thisYearSum = thisYearSum,
            thisMonthSum = thisMonthSum,
            lastMonthSum = lastMonthSum,
            minEntryDate = minDate,
            maxEntryDate = maxDate,
            countsByDate = countsByDate
        )
    }

    fun calculateStats(
        list: List<HabitEntry>,
        freezeActive: String?,
        freezeHist: String,
        tracker: TrackerConfig,
        today: LocalDate,
        vacation: VacationPauseState = VacationPauseState()
    ): HabitStats {
        if (list.isEmpty()) return HabitStats()

        val agg = aggregateEntriesSinglePass(list, today)
        val bounds = VacationPauseHelper.parseBounds(vacation, tracker.pausedUntilDate)
        val targetCount = tracker.targetCount.coerceAtLeast(1)
        val scheduledDays = getScheduledDaysOfWeek(tracker)

        // Collect completion dates once for both strength and streak calculators
        val completionDates = HashSet<LocalDate>((agg.countsByDate.size * 4) / 3 + 1)
        var minCompletionDate: LocalDate? = null
        for ((d, sum) in agg.countsByDate) {
            if (sum >= targetCount) {
                completionDates.add(d)
                if (minCompletionDate == null || d.isBefore(minCompletionDate)) {
                    minCompletionDate = d
                }
            }
        }

        val (strengthScore, strengthStatus) = calculateHabitStrengthFast(
            completionDates = completionDates,
            minEntryDate = agg.minEntryDate,
            today = today,
            tracker = tracker,
            scheduledDays = scheduledDays,
            bounds = bounds
        )

        val percentageChange: Double
        val percentageIsDecrease: Boolean
        val percentageText: String
        if (agg.lastMonthSum == 0) {
            percentageChange = if (agg.thisMonthSum > 0) 100.0 else 0.0
            percentageIsDecrease = false
            percentageText = if (agg.thisMonthSum > 0) "↑100%" else "0%"
        } else {
            val diff = agg.thisMonthSum - agg.lastMonthSum
            percentageChange = (diff.toDouble() / agg.lastMonthSum.toDouble()) * 100.0
            percentageIsDecrease = diff < 0
            val absVal = abs(percentageChange)
            val sign = if (diff < 0) "↓" else "↑"
            percentageText = String.format(Locale.US, "%s%.1f%%", sign, absVal)
        }

        if (tracker.type == "misc") {
            return HabitStats(
                totalCount = agg.totalSum,
                thisYearCount = agg.thisYearSum,
                thisMonthCount = agg.thisMonthSum,
                lastMonthCount = agg.lastMonthSum,
                percentageChange = percentageChange,
                percentageText = percentageText,
                percentageIsDecrease = percentageIsDecrease,
                currentStreak = 0,
                bestStreak = 0,
                bestStreakTimeline = null,
                habitStrengthScore = strengthScore,
                habitStrengthStatus = strengthStatus
            )
        }

        if (tracker.type == "bad") {
            val firstDate = agg.minEntryDate
            val maxEntryDate = agg.maxEntryDate
            if (firstDate == null || maxEntryDate == null) {
                return HabitStats(
                    totalCount = agg.totalSum,
                    thisYearCount = agg.thisYearSum,
                    thisMonthCount = agg.thisMonthSum,
                    lastMonthCount = agg.lastMonthSum,
                    percentageChange = percentageChange,
                    percentageText = percentageText,
                    percentageIsDecrease = percentageIsDecrease,
                    currentStreak = 0,
                    bestStreak = 0,
                    bestStreakTimeline = null,
                    habitStrengthScore = strengthScore,
                    habitStrengthStatus = strengthStatus
                )
            }

            val upperBoundary = if (maxEntryDate.isAfter(today)) maxEntryDate else today
            val activeSlipDates = ArrayList<LocalDate>()
            for ((d, cnt) in agg.countsByDate) {
                if (cnt > 0) activeSlipDates.add(d)
            }
            activeSlipDates.sort()

            val currentStreak = if (activeSlipDates.isNotEmpty()) {
                val slipDiff = ChronoUnit.DAYS.between(activeSlipDates.last(), upperBoundary).toInt()
                maxOf(0, slipDiff)
            } else {
                ChronoUnit.DAYS.between(firstDate, upperBoundary).toInt() + 1
            }

            var maxLen = 0
            var bestStart: LocalDate? = null
            var bestEnd: LocalDate? = null
            if (activeSlipDates.isEmpty()) {
                if (!firstDate.isAfter(upperBoundary)) {
                    maxLen = ChronoUnit.DAYS.between(firstDate, upperBoundary).toInt() + 1
                    bestStart = firstDate
                    bestEnd = upperBoundary
                }
            } else {
                if (firstDate.isBefore(activeSlipDates.first())) {
                    val end = activeSlipDates.first().minusDays(1)
                    val len = ChronoUnit.DAYS.between(firstDate, end).toInt() + 1
                    if (len > maxLen) {
                        maxLen = len
                        bestStart = firstDate
                        bestEnd = end
                    }
                }
                for (i in 1 until activeSlipDates.size) {
                    val s1 = activeSlipDates[i - 1]
                    val s2 = activeSlipDates[i]
                    if (s1.plusDays(1).isBefore(s2)) {
                        val start = s1.plusDays(1)
                        val end = s2.minusDays(1)
                        val len = ChronoUnit.DAYS.between(start, end).toInt() + 1
                        if (len > maxLen) {
                            maxLen = len
                            bestStart = start
                            bestEnd = end
                        }
                    }
                }
                if (activeSlipDates.last().isBefore(upperBoundary)) {
                    val start = activeSlipDates.last().plusDays(1)
                    val len = ChronoUnit.DAYS.between(start, upperBoundary).toInt() + 1
                    if (len > maxLen) {
                        maxLen = len
                        bestStart = start
                        bestEnd = upperBoundary
                    }
                }
            }

            return HabitStats(
                totalCount = agg.totalSum,
                thisYearCount = agg.thisYearSum,
                thisMonthCount = agg.thisMonthSum,
                lastMonthCount = agg.lastMonthSum,
                percentageChange = percentageChange,
                percentageText = percentageText,
                percentageIsDecrease = percentageIsDecrease,
                currentStreak = currentStreak,
                bestStreak = maxLen,
                bestStreakTimeline = formatStreakTimeline(bestStart, bestEnd),
                habitStrengthScore = strengthScore,
                habitStrengthStatus = strengthStatus
            )
        }

        if (tracker.frequencyType == "weekly_quota") {
            val streakRes = calculateWeeklyQuotaStreaksFast(
                completedDates = completionDates,
                minCompletedDate = minCompletionDate,
                today = today,
                tracker = tracker,
                bounds = bounds
            )
            return HabitStats(
                totalCount = agg.totalSum,
                thisYearCount = agg.thisYearSum,
                thisMonthCount = agg.thisMonthSum,
                lastMonthCount = agg.lastMonthSum,
                percentageChange = percentageChange,
                percentageText = percentageText,
                percentageIsDecrease = percentageIsDecrease,
                currentStreak = streakRes.currentStreak,
                bestStreak = streakRes.bestStreak,
                bestStreakTimeline = formatStreakTimeline(streakRes.bestStreakStart, streakRes.bestStreakEnd),
                habitStrengthScore = strengthScore,
                habitStrengthStatus = strengthStatus
            )
        }

        val streakRes = calculateStreaksFast(
            completedDates = completionDates,
            frozenHist = freezeHist,
            activeFreeze = freezeActive,
            today = today,
            scheduledDays = scheduledDays,
            bounds = bounds
        )

        return HabitStats(
            totalCount = agg.totalSum,
            thisYearCount = agg.thisYearSum,
            thisMonthCount = agg.thisMonthSum,
            lastMonthCount = agg.lastMonthSum,
            percentageChange = percentageChange,
            percentageText = percentageText,
            percentageIsDecrease = percentageIsDecrease,
            currentStreak = streakRes.currentStreak,
            bestStreak = streakRes.bestStreak,
            bestStreakTimeline = formatStreakTimeline(streakRes.bestStreakStart, streakRes.bestStreakEnd),
            habitStrengthScore = strengthScore,
            habitStrengthStatus = strengthStatus
        )
    }

    fun calculateHabitStrength(
        list: List<HabitEntry>,
        today: LocalDate,
        tracker: TrackerConfig,
        vacation: VacationPauseState = VacationPauseState()
    ): Pair<Int, String> {
        if (list.isEmpty()) return Pair(0, "Starting 🌱")
        val target = tracker.targetCount.coerceAtLeast(1)
        val countsByDate = HashMap<LocalDate, Int>((list.size * 4) / 3 + 1)
        var minEntryDate: LocalDate? = null
        for (entry in list) {
            val parsed = parseLocalDateOrNull(entry.dateString) ?: continue
            if (minEntryDate == null || parsed.isBefore(minEntryDate)) minEntryDate = parsed
            countsByDate[parsed] = (countsByDate[parsed] ?: 0) + entry.count
        }
        if (minEntryDate == null) return Pair(0, "Starting 🌱")
        val completionDates = HashSet<LocalDate>()
        for ((d, sum) in countsByDate) {
            if (sum >= target) completionDates.add(d)
        }
        return calculateHabitStrengthFast(
            completionDates = completionDates,
            minEntryDate = minEntryDate,
            today = today,
            tracker = tracker,
            scheduledDays = getScheduledDaysOfWeek(tracker),
            bounds = VacationPauseHelper.parseBounds(vacation, tracker.pausedUntilDate)
        )
    }

    private fun calculateHabitStrengthFast(
        completionDates: Set<LocalDate>,
        minEntryDate: LocalDate?,
        today: LocalDate,
        tracker: TrackerConfig,
        scheduledDays: Set<DayOfWeek>,
        bounds: ParsedVacationBounds
    ): Pair<Int, String> {
        if (minEntryDate == null) return Pair(0, "Starting 🌱")

        if (tracker.frequencyType == "weekly_quota") {
            val weeklyTarget = tracker.weeklyTarget.coerceIn(1, 7)
            val startMonday = minEntryDate.with(DayOfWeek.MONDAY)
            val currentMonday = today.with(DayOfWeek.MONDAY)

            var strength = 0.0
            val alpha = 0.15
            val beta = 0.12

            var weekMon = startMonday
            while (!weekMon.isAfter(currentMonday)) {
                var distinctCompletedDays = 0
                var pausedDaysInWeek = 0
                for (d in 0..6) {
                    val day = weekMon.plusDays(d.toLong())
                    if (day in completionDates) distinctCompletedDays++
                    if (bounds.isPausedOn(day)) pausedDaysInWeek++
                }
                val isSuccessfulWeek = distinctCompletedDays >= weeklyTarget
                val isProtectedWeek = pausedDaysInWeek >= 4
                val isCurrentWeek = weekMon == currentMonday

                if (isSuccessfulWeek) {
                    strength += alpha * (1.0 - strength)
                } else if (!isCurrentWeek && !isProtectedWeek) {
                    strength *= (1.0 - beta)
                }
                weekMon = weekMon.plusWeeks(1)
            }

            val score = (strength * 100.0).toInt().coerceIn(0, 100)
            return Pair(score, strengthStatusForScore(score))
        }

        val minBound = today.minusDays(180)
        val startDate = if (minEntryDate.isBefore(minBound)) minBound else minEntryDate

        var strength = 0.0
        val alpha = 0.05
        val beta = 0.035

        var cur = startDate
        val isBad = tracker.type == "bad"
        while (!cur.isAfter(today)) {
            val isPaused = bounds.isPausedOn(cur)
            if (isBad) {
                val hadSlip = cur in completionDates
                if (!hadSlip && !isPaused) {
                    strength += alpha * (1.0 - strength)
                } else if (hadSlip) {
                    strength *= (1.0 - beta * 2.5)
                }
            } else if (cur.dayOfWeek in scheduledDays) {
                if (cur in completionDates) {
                    strength += alpha * (1.0 - strength)
                } else if (cur.isBefore(today) && !isPaused) {
                    strength *= (1.0 - beta)
                }
            }
            cur = cur.plusDays(1)
        }

        val score = (strength * 100.0).toInt().coerceIn(0, 100)
        return Pair(score, strengthStatusForScore(score))
    }

    private fun strengthStatusForScore(score: Int): String = when {
        score >= 85 -> "Ironclad 💎"
        score >= 65 -> "Established 🏆"
        score >= 45 -> "Building 🚀"
        score >= 20 -> "Developing ⚡"
        else -> "Starting 🌱"
    }

    fun calculateWeeklyQuotaStreaks(
        list: List<HabitEntry>,
        today: LocalDate,
        tracker: TrackerConfig,
        vacation: VacationPauseState = VacationPauseState()
    ): StreakResult {
        val targetCount = tracker.targetCount.coerceAtLeast(1)
        val countsByDate = HashMap<LocalDate, Int>()
        for (entry in list) {
            val d = parseLocalDateOrNull(entry.dateString) ?: continue
            countsByDate[d] = (countsByDate[d] ?: 0) + entry.count
        }
        val completedDates = HashSet<LocalDate>()
        var minDate: LocalDate? = null
        for ((d, sum) in countsByDate) {
            if (sum >= targetCount) {
                completedDates.add(d)
                if (minDate == null || d.isBefore(minDate)) minDate = d
            }
        }
        return calculateWeeklyQuotaStreaksFast(
            completedDates = completedDates,
            minCompletedDate = minDate,
            today = today,
            tracker = tracker,
            bounds = VacationPauseHelper.parseBounds(vacation, tracker.pausedUntilDate)
        )
    }

    private fun calculateWeeklyQuotaStreaksFast(
        completedDates: Set<LocalDate>,
        minCompletedDate: LocalDate?,
        today: LocalDate,
        tracker: TrackerConfig,
        bounds: ParsedVacationBounds
    ): StreakResult {
        if (completedDates.isEmpty() || minCompletedDate == null) return StreakResult(0, 0, null, null)

        val weeklyTarget = tracker.weeklyTarget.coerceIn(1, 7)
        val startMonday = minCompletedDate.with(DayOfWeek.MONDAY)
        val currentMonday = today.with(DayOfWeek.MONDAY)

        val completedWeeks = HashSet<LocalDate>()
        val protectedWeeks = HashSet<LocalDate>()
        var weekCursor = startMonday
        while (!weekCursor.isAfter(currentMonday)) {
            var distinctCompletedDays = 0
            var pausedDays = 0
            for (d in 0..6) {
                val day = weekCursor.plusDays(d.toLong())
                if (day in completedDates) distinctCompletedDays++
                if (bounds.isPausedOn(day)) pausedDays++
            }
            if (distinctCompletedDays >= weeklyTarget) {
                completedWeeks.add(weekCursor)
            } else if (pausedDays >= 4) {
                protectedWeeks.add(weekCursor)
            }
            weekCursor = weekCursor.plusWeeks(1)
        }

        var currentStreak = 0
        var checkWeek = if (currentMonday in completedWeeks) {
            currentStreak++
            currentMonday.minusWeeks(1)
        } else {
            currentMonday.minusWeeks(1)
        }

        while (!checkWeek.isBefore(startMonday)) {
            if (checkWeek in completedWeeks) {
                currentStreak++
                checkWeek = checkWeek.minusWeeks(1)
            } else if (checkWeek in protectedWeeks) {
                checkWeek = checkWeek.minusWeeks(1)
            } else {
                break
            }
        }

        var bestStreak = 0
        var bestStart: LocalDate? = null
        var bestEnd: LocalDate? = null
        var tempStreak = 0
        var tempStart: LocalDate? = null

        var iterWeek = startMonday
        while (!iterWeek.isAfter(currentMonday)) {
            if (iterWeek in completedWeeks) {
                if (tempStreak == 0) tempStart = iterWeek
                tempStreak++
                val tempEnd = iterWeek.plusDays(6)
                if (tempStreak > bestStreak) {
                    bestStreak = tempStreak
                    bestStart = tempStart
                    bestEnd = tempEnd
                }
            } else if (iterWeek !in protectedWeeks) {
                tempStreak = 0
                tempStart = null
            }
            iterWeek = iterWeek.plusWeeks(1)
        }

        if (bestStreak < currentStreak) bestStreak = currentStreak
        return StreakResult(currentStreak, bestStreak, bestStart, bestEnd)
    }

    fun calculateStreaks(
        list: List<HabitEntry>,
        frozenDates: Set<String>,
        activeFreeze: String?,
        today: LocalDate,
        tracker: TrackerConfig,
        vacation: VacationPauseState = VacationPauseState()
    ): StreakResult {
        val target = tracker.targetCount.coerceAtLeast(1)
        val countsByDate = HashMap<LocalDate, Int>()
        for (entry in list) {
            val d = parseLocalDateOrNull(entry.dateString) ?: continue
            countsByDate[d] = (countsByDate[d] ?: 0) + entry.count
        }
        val completedDates = HashSet<LocalDate>()
        for ((d, sum) in countsByDate) {
            if (sum >= target) completedDates.add(d)
        }
        val dateSet = HashSet<LocalDate>(completedDates.size + frozenDates.size + 2)
        dateSet.addAll(completedDates)
        for (f in frozenDates) {
            parseLocalDateOrNull(f)?.let { dateSet.add(it) }
        }
        activeFreeze?.let { parseLocalDateOrNull(it)?.let { d -> dateSet.add(d) } }
        return calculateStreaksFromDateSet(
            dateSet = dateSet,
            today = today,
            scheduledDays = getScheduledDaysOfWeek(tracker),
            bounds = VacationPauseHelper.parseBounds(vacation, tracker.pausedUntilDate)
        )
    }

    private fun calculateStreaksFast(
        completedDates: Set<LocalDate>,
        frozenHist: String,
        activeFreeze: String?,
        today: LocalDate,
        scheduledDays: Set<DayOfWeek>,
        bounds: ParsedVacationBounds
    ): StreakResult {
        val dateSet = HashSet<LocalDate>(completedDates.size + 8)
        dateSet.addAll(completedDates)
        if (frozenHist.isNotBlank()) {
            var start = 0
            while (start <= frozenHist.length) {
                val comma = frozenHist.indexOf(',', start)
                val end = if (comma < 0) frozenHist.length else comma
                if (end > start) {
                    parseLocalDateOrNull(frozenHist.substring(start, end))?.let { dateSet.add(it) }
                }
                if (comma < 0) break
                start = comma + 1
            }
        }
        activeFreeze?.let { parseLocalDateOrNull(it)?.let { d -> dateSet.add(d) } }
        return calculateStreaksFromDateSet(
            dateSet = dateSet,
            today = today,
            scheduledDays = scheduledDays,
            bounds = bounds
        )
    }

    private fun calculateStreaksFromDateSet(
        dateSet: Set<LocalDate>,
        today: LocalDate,
        scheduledDays: Set<DayOfWeek>,
        bounds: ParsedVacationBounds
    ): StreakResult {
        if (dateSet.isEmpty()) return StreakResult(0, 0, null, null)
        var firstDate: LocalDate? = null
        for (d in dateSet) {
            if (firstDate == null || d.isBefore(firstDate)) firstDate = d
        }
        val startDate: LocalDate = firstDate ?: return StreakResult(0, 0, null, null)

        var currentStreak = 0
        var checkDate = if (today.dayOfWeek in scheduledDays && today in dateSet) {
            currentStreak++
            today.minusDays(1)
        } else {
            today.minusDays(1)
        }

        val lowerBound = startDate.minusDays(7)
        while (!checkDate.isBefore(lowerBound)) {
            if (checkDate.dayOfWeek in scheduledDays) {
                if (checkDate in dateSet) {
                    currentStreak++
                    checkDate = checkDate.minusDays(1)
                } else if (bounds.isPausedOn(checkDate)) {
                    checkDate = checkDate.minusDays(1)
                } else {
                    break
                }
            } else {
                checkDate = checkDate.minusDays(1)
            }
        }

        var bestStreak = 0
        var bestStart: LocalDate? = null
        var bestEnd: LocalDate? = null
        var tempStreak = 0
        var tempStart: LocalDate? = null

        var cur: LocalDate = startDate
        while (!cur.isAfter(today)) {
            if (cur.dayOfWeek in scheduledDays) {
                if (cur in dateSet) {
                    if (tempStreak == 0) tempStart = cur
                    tempStreak++
                    if (tempStreak > bestStreak) {
                        bestStreak = tempStreak
                        bestStart = tempStart
                        bestEnd = cur
                    }
                } else if (!bounds.isPausedOn(cur)) {
                    tempStreak = 0
                    tempStart = null
                }
            }
            cur = cur.plusDays(1)
        }

        if (bestStreak < currentStreak) bestStreak = currentStreak
        return StreakResult(currentStreak, bestStreak, bestStart, bestEnd)
    }

    fun formatStreakTimeline(start: LocalDate?, end: LocalDate?): String? {
        if (start == null || end == null) return null
        val startDay = start.dayOfMonth
        val startMonth = SHORT_MONTHS_LOWER[start.monthValue - 1]
        val startYear = start.year
        val endDay = end.dayOfMonth
        val endMonth = SHORT_MONTHS_LOWER[end.monthValue - 1]
        val endYear = end.year

        return if (startYear == endYear) {
            if (startMonth == endMonth) {
                if (startDay == endDay) "$startDay $startMonth $startYear"
                else "$startDay–$endDay $startMonth $startYear"
            } else {
                "$startDay $startMonth – $endDay $endMonth $startYear"
            }
        } else {
            "$startDay $startMonth $startYear – $endDay $endMonth $endYear"
        }
    }

    private fun parseLocalDateOrNull(dateString: String): LocalDate? {
        val clean = dateString.trim()
        if (clean.isEmpty()) return null
        return try {
            LocalDate.parse(clean, DATE_FORMATTER)
        } catch (_: Exception) {
            null
        }
    }
}
