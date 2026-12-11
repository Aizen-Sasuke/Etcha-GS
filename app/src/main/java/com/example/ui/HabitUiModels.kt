package com.example.ui

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class CloudBackupSnapshot(
    val id: String,
    val timestamp: Long,
    val displayDate: String,
    val deviceName: String,
    val totalTrackers: Int,
    val totalEntries: Int,
    val dataJson: String
)

@Immutable
data class HabitStats(
    val totalCount: Int = 0,
    val thisYearCount: Int = 0,
    val thisMonthCount: Int = 0,
    val lastMonthCount: Int = 0,
    val percentageChange: Double = 0.0,
    val percentageText: String = "0%",
    val percentageIsDecrease: Boolean = false,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val bestStreakTimeline: String? = null,
    val habitStrengthScore: Int = 0,
    val habitStrengthStatus: String = "Starting 🌱"
)

@Immutable
data class StreakResult(
    val currentStreak: Int,
    val bestStreak: Int,
    val bestStreakStart: LocalDate?,
    val bestStreakEnd: LocalDate?
)

@Immutable
data class TrackerConfig(
    val id: String,
    val title: String,
    val icon: String,
    val accentColor: String? = null,
    val type: String = "good",
    val frequencyType: String = "daily",
    val targetDays: String = "MON,TUE,WED,THU,FRI,SAT,SUN",
    val targetCount: Int = 1,
    val timeOfDay: String = "anytime",
    val weeklyTarget: Int = 0,
    val isArchived: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "21:00",
    val pausedUntilDate: String? = null,
    val defaultFocusMinutes: Int = 25
)

@Immutable
data class QuickCheckInRecord(
    val token: Long = System.nanoTime(),
    val trackerId: String,
    val dateString: String,
    val previousCount: Int,
    val newCount: Int,
    val previousNotes: String?,
    val entryId: Int?
)
