package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.HabitEntry
import com.example.data.HabitRepository
import com.example.data.SampleTrackerSeeder
import com.example.data.SnapshotFileStore
import com.example.data.Tracker
import com.example.worker.AutoBackupScheduler
import com.example.worker.HabitQuickSettingsTileService
import com.example.worker.ReminderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

open class HabitViewModel(application: Application) : AndroidViewModel(application) {
    private val appDb = AppDatabase.getDatabase(application)
    private val repository: HabitRepository = HabitRepository(appDb, appDb.habitDao(), appDb.trackerDao())
    private val snapshotStore = SnapshotFileStore(application)
    private val backupHelper = HabitViewModelBackupHelper(application, appDb, repository, snapshotStore)

    companion object {
        private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
        private val CANONICAL_DAYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
        private val MOOD_TAG_REGEX = Regex("\\[MOOD:[^\\]]+\\]")
        private val FALLBACK_TRACKER = TrackerConfig(
            id = SampleTrackerSeeder.SAMPLE_TRACKER_ID,
            title = SampleTrackerSeeder.SAMPLE_TRACKER_TITLE,
            icon = SampleTrackerSeeder.SAMPLE_TRACKER_ICON,
            accentColor = SampleTrackerSeeder.SAMPLE_ACCENT_HEX,
            type = "good",
            frequencyType = "daily",
            targetDays = "MON,TUE,WED,THU,FRI,SAT,SUN",
            targetCount = 1,
            timeOfDay = "morning",
            weeklyTarget = 0,
            isArchived = false
        )

        fun normalizeFrequencyType(raw: String): String = when (raw.trim().lowercase()) {
            "weekly" -> "custom_days"
            "3x_week" -> "weekly_quota"
            "weekdays" -> "weekdays"
            "custom_days" -> "custom_days"
            "weekly_quota" -> "weekly_quota"
            else -> "daily"
        }

        fun normalizeTargetDays(raw: String): String {
            val selected = raw.split(",").map { it.trim().uppercase() }.filter { it in CANONICAL_DAYS }.toSet()
            return if (selected.isEmpty()) CANONICAL_DAYS.joinToString(",")
            else CANONICAL_DAYS.filter { it in selected }.joinToString(",")
        }
    }

    private val rawEntries: SharedFlow<List<HabitEntry>> = repository.allEntries
        .flowOn(Dispatchers.IO)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    private val rawPreferencesFlow: SharedFlow<Map<String, String>> = repository.allPreferences
        .map { list -> list.associate { it.key to it.value } }
        .flowOn(Dispatchers.IO)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val preferences: StateFlow<Map<String, String>> = rawPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private inline fun <T> prefState(initial: T, crossinline mapper: (Map<String, String>) -> T): StateFlow<T> =
        rawPreferencesFlow.map { mapper(it) }.distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    private val rawTrackersFlow: SharedFlow<List<Tracker>> = repository.allTrackers
        .flowOn(Dispatchers.IO)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val allTrackers: StateFlow<List<TrackerConfig>> = rawTrackersFlow.map { list ->
        list.sortedBy { it.sortOrder }.map {
            val normalizedFreq = normalizeFrequencyType(it.frequencyType)
            val normalizedDays = when (normalizedFreq) {
                "weekdays" -> "MON,TUE,WED,THU,FRI"
                "custom_days" -> normalizeTargetDays(it.targetDays)
                else -> "MON,TUE,WED,THU,FRI,SAT,SUN"
            }
            TrackerConfig(
                id = it.id, title = it.title, icon = it.icon, accentColor = it.accentColor,
                type = it.type, frequencyType = normalizedFreq, targetDays = normalizedDays,
                targetCount = it.targetCount.coerceAtLeast(1), timeOfDay = it.timeOfDay,
                weeklyTarget = if (normalizedFreq == "weekly_quota") it.weeklyTarget.coerceIn(1, 7) else 0,
                isArchived = it.isArchived, reminderEnabled = it.reminderEnabled,
                reminderTime = it.reminderTime, pausedUntilDate = it.pausedUntilDate,
                defaultFocusMinutes = it.defaultFocusMinutes
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trackers: StateFlow<List<TrackerConfig>> = allTrackers.map { it.filter { t -> !t.isArchived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val archivedTrackers: StateFlow<List<TrackerConfig>> = allTrackers.map { it.filter { t -> t.isArchived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedTrackerId = prefState(SampleTrackerSeeder.SAMPLE_TRACKER_ID) { it["selected_tracker_id"] ?: SampleTrackerSeeder.SAMPLE_TRACKER_ID }
    val activeTracker: StateFlow<TrackerConfig> = combine(trackers, selectedTrackerId) { list, activeId ->
        list.find { it.id == activeId } ?: list.firstOrNull() ?: FALLBACK_TRACKER
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FALLBACK_TRACKER)

    val streakFreezeDate = prefState<String?>(null) { it["streak_freeze_date"]?.takeIf(String::isNotEmpty) }
    val streakFreezeHistory = prefState("") { it["streak_freeze_history"] ?: "" }
    val habitTitle: StateFlow<String> = activeTracker.map { it.title }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SampleTrackerSeeder.SAMPLE_TRACKER_TITLE)
    val habitIcon: StateFlow<String> = activeTracker.map { it.icon }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SampleTrackerSeeder.SAMPLE_TRACKER_ICON)

    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: Flow<List<HabitEntry>> = activeTracker.map { it.id }.distinctUntilChanged()
        .flatMapLatest { repository.getEntriesForTracker(it) }

    val selectedTheme = prefState(ThemeStyles.DEFAULT_THEME_ID) { it["selected_theme"] ?: ThemeStyles.DEFAULT_THEME_ID }
    val favoriteThemes = prefState(emptySet<String>()) { prefs ->
        prefs["favorite_themes"].orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val customPrimaryColor = prefState("#C32021") { it["custom_primary_color"] ?: "#C32021" }
    val customBackgroundColor = prefState("#EBE4D3") { it["custom_background_color"] ?: "#EBE4D3" }
    val selectedFont = prefState(ThemeStyles.DEFAULT_FONT_ID) { it["selected_font"] ?: ThemeStyles.DEFAULT_FONT_ID }
    val calendarCellShape = prefState("rounded_square") { it["calendar_cell_shape"] ?: "rounded_square" }
    val checkmarkStyle = prefState("tick") { it["checkmark_style"] ?: "tick" }
    val swipeHintShown = prefState(false) { it["swipe_hint_shown"] == "true" }
    val reminderTime = prefState("21:00") { it["reminder_time"] ?: "21:00" }
    val remindersEnabled = prefState(false) { it["reminders_enabled"] == "true" }
    val dayRolloverHour = prefState(0) { it["day_rollover_hour"]?.toIntOrNull() ?: 0 }
    val celebrationsEnabled = prefState(true) { it["celebrations_enabled"] != "false" }
    val ambientMotionEnabled = prefState(false) { it["ambient_motion_enabled"] == "true" }
    val hasSeenOnboarding = prefState(true) { it["has_seen_onboarding"] != "false" }
    val isSupporter = prefState(false) { it["is_supporter"] == "true" }
    val supporterVaultFreezes = prefState(3) { it["supporter_vault_freezes"]?.toIntOrNull() ?: 3 }
    val supporterBadgeEnabled = prefState(true) { it["supporter_badge_enabled"] != "false" }
    val googleAccountEmail = prefState<String?>(null) { it["google_account_email"]?.takeIf(String::isNotBlank) }
    val googleAccountName = prefState<String?>(null) { it["google_account_name"]?.takeIf(String::isNotBlank) }
    val lastCloudBackupTime = prefState<String?>(null) { it["last_cloud_backup_time"]?.takeIf(String::isNotBlank) }
    val autoCloudBackupEnabled = prefState(true) { it["auto_cloud_backup_enabled"] != "false" }
    val vacationState = prefState(VacationPauseState()) { VacationPauseHelper.fromPreferences(it) }
    val autoBackupCadence = prefState(AutoBackupScheduler.CADENCE_OFF) {
        it[AutoBackupScheduler.KEY_AUTO_BACKUP_CADENCE] ?: AutoBackupScheduler.CADENCE_OFF
    }
    val quickTileTrackerId = prefState<String?>(null) {
        it[HabitQuickSettingsTileService.KEY_QUICK_TILE_TRACKER_ID]?.takeIf(String::isNotBlank)
    }
    val isDemoTrackerLoaded: StateFlow<Boolean> = allTrackers
        .map { list -> list.any { it.id == SampleTrackerSeeder.SAMPLE_TRACKER_ID } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    private val demoBannerDismissed = prefState(false) { it["demo_banner_dismissed"] == "true" }
    val showDemoBanner: StateFlow<Boolean> = combine(isDemoTrackerLoaded, demoBannerDismissed) { loaded, dismissed ->
        loaded && !dismissed
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _cloudBackupSnapshots = MutableStateFlow<List<CloudBackupSnapshot>>(emptyList())
    val cloudBackupSnapshots: StateFlow<List<CloudBackupSnapshot>> = _cloudBackupSnapshots.asStateFlow()

    private val focusHelper: HabitViewModelFocusHelper = HabitViewModelFocusHelper(
        scope = viewModelScope, awaitInit = { initJob.join() }, repository = repository,
        effectiveTodayProvider = { getEffectiveToday() }, onWidgetUpdate = { updateWidget() }
    )
    val focusSession: StateFlow<FocusSessionState> = focusHelper.focusSession

    private val initJob: Job = viewModelScope.launch(Dispatchers.IO) {
        if (repository.getAllTrackersList().isEmpty()) {
            SampleTrackerSeeder.seedViaRepository(repository)
        }
        _cloudBackupSnapshots.value = backupHelper.loadInitialSnapshots()
        focusHelper.restoreSavedSession()

        val cadence = repository.getPreference(AutoBackupScheduler.KEY_AUTO_BACKUP_CADENCE)
            ?: AutoBackupScheduler.CADENCE_OFF
        AutoBackupScheduler.syncSchedule(getApplication(), cadence)

        val freezeActive = repository.getPreference("streak_freeze_date")?.takeIf { it.isNotBlank() }
        if (freezeActive != null) {
            val rollover = repository.getPreference("day_rollover_hour")?.toIntOrNull() ?: 0
            val today = ReminderManager.getEffectiveToday(rollover)
            val freezeDate = try { LocalDate.parse(freezeActive, DATE_FORMATTER) } catch (_: Exception) { null }
            if (freezeDate != null && freezeDate.isBefore(today)) {
                val activeId = repository.getPreference("selected_tracker_id") ?: SampleTrackerSeeder.SAMPLE_TRACKER_ID
                val hasEntry = repository.getEntriesForTrackerAndDate(activeId, freezeActive).any { it.count > 0 }
                val batch = HashMap<String, String>(2)
                if (!hasEntry) {
                    val hist = repository.getPreference("streak_freeze_history") ?: ""
                    batch["streak_freeze_history"] = if (hist.isEmpty()) freezeActive else "$hist,$freezeActive"
                }
                batch["streak_freeze_date"] = ""
                repository.setPreferences(batch)
            }
        }
        try {
            ReminderManager.rescheduleAllFromDatabase(getApplication(), appDb)
        } catch (_: Exception) {}
    }

    internal suspend fun awaitInitialized() { initJob.join() }
    internal fun clearForTest() { onCleared() }

    private fun updatePref(key: String, value: String, refreshWidget: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPreference(key, value)
            if (refreshWidget) updateWidget()
        }
    }

    fun setHasSeenOnboarding(seen: Boolean) = updatePref("has_seen_onboarding", seen.toString())
    fun dismissDemoBanner() = updatePref("demo_banner_dismissed", "true")
    fun setSupporterBadgeEnabled(enabled: Boolean) = updatePref("supporter_badge_enabled", enabled.toString())
    fun setAutoCloudBackup(enabled: Boolean) = updatePref("auto_cloud_backup_enabled", enabled.toString())
    fun setDayRolloverHour(hour: Int) = updatePref("day_rollover_hour", hour.toString())
    fun setCelebrationsEnabled(enabled: Boolean) = updatePref("celebrations_enabled", enabled.toString())
    fun selectTracker(id: String) = updatePref("selected_tracker_id", id, refreshWidget = true)
    fun setSelectedTheme(theme: String) = updatePref("selected_theme", theme, refreshWidget = true)
    fun setCustomPrimaryColorHex(hex: String) = updatePref("custom_primary_color", hex, refreshWidget = true)
    fun setCustomBackgroundColorHex(hex: String) = updatePref("custom_background_color", hex, refreshWidget = true)
    fun setSelectedFont(font: String) = updatePref("selected_font", font)
    fun setCalendarCellShape(shape: String) = updatePref("calendar_cell_shape", shape)
    fun setCheckmarkStyle(style: String) = updatePref("checkmark_style", style)
    fun setSwipeHintShown() = updatePref("swipe_hint_shown", "true")
    fun setReminderTime(time: String) = updatePref("reminder_time", time)
    fun setRemindersEnabled(enabled: Boolean) = updatePref("reminders_enabled", enabled.toString())
    fun setAmbientMotionEnabled(enabled: Boolean) = updatePref("ambient_motion_enabled", enabled.toString())

    fun clearDemoTracker() {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            ReminderManager.cancelTrackerReminder(getApplication(), SampleTrackerSeeder.SAMPLE_TRACKER_ID)
            repository.deleteTrackerById(SampleTrackerSeeder.SAMPLE_TRACKER_ID)
            repository.setPreference("demo_banner_dismissed", "true")
            val remaining = repository.getAllTrackersList().filter { !it.isArchived }
            if (selectedTrackerId.value == SampleTrackerSeeder.SAMPLE_TRACKER_ID && remaining.isNotEmpty()) {
                repository.setPreference("selected_tracker_id", remaining.first().id)
            }
            updateWidget()
        }
    }

    fun loadDemoTracker() {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            if (repository.getTrackerById(SampleTrackerSeeder.SAMPLE_TRACKER_ID) == null) {
                repository.insertTracker(SampleTrackerSeeder.buildSampleTracker())
                for (entry in SampleTrackerSeeder.buildSampleEntries(getEffectiveToday())) {
                    repository.insertEntry(entry)
                }
            }
            repository.setPreferences(mapOf("demo_banner_dismissed" to "false", "selected_tracker_id" to SampleTrackerSeeder.SAMPLE_TRACKER_ID))
            updateWidget()
        }
    }

    fun setSupporter(supporter: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (supporter) {
                val batch = mutableMapOf("is_supporter" to "true", "supporter_badge_enabled" to "true")
                if (repository.getPreference("supporter_vault_freezes")?.toIntOrNull() == null) {
                    batch["supporter_vault_freezes"] = "3"
                }
                repository.setPreferences(batch)
            } else {
                repository.setPreference("is_supporter", "false")
            }
            updateWidget()
        }
    }

    fun connectGoogleAccount(email: String, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPreferences(mapOf("google_account_email" to email.trim(), "google_account_name" to name.trim()))
            performCloudBackup()
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPreferences(mapOf("google_account_email" to "", "google_account_name" to ""))
        }
    }

    fun useVaultFreeze(onComplete: ((Boolean, String) -> Unit)? = null): Boolean {
        val todayStr = getEffectiveToday().format(DATE_FORMATTER)
        if (streakFreezeDate.value == todayStr) {
            onComplete?.invoke(false, "Today is already protected by a Streak Freeze."); return false
        }
        if (supporterVaultFreezes.value <= 0) {
            onComplete?.invoke(false, "Your Freeze Vault is empty. Refill it from Supporter Vault."); return false
        }
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            if (repository.getPreference("is_supporter") != "true") {
                withContext(Dispatchers.Main) { onComplete?.invoke(false, "Activate Supporter Edition to unlock the Streak Freeze Vault.") }
                return@launch
            }
            val rollover = repository.getPreference("day_rollover_hour")?.toIntOrNull() ?: 0
            val effectiveTodayStr = ReminderManager.getEffectiveToday(rollover).format(DATE_FORMATTER)
            val latestCount = repository.getPreference("supporter_vault_freezes")?.toIntOrNull() ?: 3
            if (repository.getPreference("streak_freeze_date") == effectiveTodayStr) {
                withContext(Dispatchers.Main) { onComplete?.invoke(false, "Today is already protected by a Streak Freeze.") }
                return@launch
            }
            if (latestCount <= 0) {
                withContext(Dispatchers.Main) { onComplete?.invoke(false, "Your Freeze Vault is empty. Refill it from Supporter Vault.") }
                return@launch
            }
            val historySet = (repository.getPreference("streak_freeze_history") ?: "").split(",").filter { it.isNotBlank() }.toMutableSet()
            historySet.add(effectiveTodayStr)
            val remaining = (latestCount - 1).coerceAtLeast(0)
            repository.setPreferences(
                mapOf(
                    "streak_freeze_date" to effectiveTodayStr,
                    "streak_freeze_history" to historySet.joinToString(","),
                    "supporter_vault_freezes" to remaining.toString()
                )
            )
            updateWidget()
            withContext(Dispatchers.Main) { onComplete?.invoke(true, "Vault Freeze activated for today ($remaining left).") }
        }
        return true
    }

    fun refillVaultFreezes() {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            repository.setPreference("supporter_vault_freezes", "5")
            updateWidget()
        }
    }

    fun saveDailyJournal(dateString: String, journalText: String, moodTag: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentId = selectedTrackerId.value
            val existing = repository.getEntriesForTrackerAndDate(currentId, dateString)
            val formattedMood = moodTag?.let { "[MOOD:$it]" }
            val combinedNote = if (formattedMood != null) {
                if (journalText.isNotBlank()) "$formattedMood $journalText" else formattedMood
            } else journalText.ifBlank { null }

            if (existing.isEmpty()) {
                if (!combinedNote.isNullOrBlank()) {
                    repository.insertEntry(HabitEntry(dateString = dateString, count = 1, trackerId = currentId, notes = combinedNote))
                }
            } else {
                repository.insertEntry(existing.last().copy(notes = combinedNote))
            }
            val prefBatch = mutableMapOf("journal_$dateString" to journalText)
            if (moodTag != null) prefBatch["mood_$dateString"] = moodTag
            repository.setPreferences(prefBatch)
            updateWidget()
        }
    }

    open fun getEffectiveToday(): LocalDate {
        val rollover = dayRolloverHour.value
        val now = LocalDateTime.now()
        return if (now.hour < rollover) now.toLocalDate().minusDays(1) else now.toLocalDate()
    }

    val completionsByDate: StateFlow<Map<String, List<HabitEntry>>> = entries.map { list ->
        list.groupBy { it.dateString }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalCount: StateFlow<Int> = entries.map { list ->
        list.sumOf { it.count }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val stats: StateFlow<HabitStats> = combine(
        entries, activeTracker, streakFreezeDate, streakFreezeHistory, vacationState
    ) { list, tracker, freezeActive, freezeHist, vac ->
        calculateStats(list, freezeActive, freezeHist, tracker, vac)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitStats())

    private val _reportSelectedTrackerId = MutableStateFlow<String?>(null)
    val reportSelectedTrackerId: StateFlow<String?> = _reportSelectedTrackerId.asStateFlow()
    fun selectReportTracker(id: String?) { _reportSelectedTrackerId.value = id }

    val reportTracker: StateFlow<TrackerConfig> = combine(allTrackers, _reportSelectedTrackerId, activeTracker) { all, reportId, active ->
        if (reportId != null) all.find { it.id == reportId } ?: active else active
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FALLBACK_TRACKER)

    @OptIn(ExperimentalCoroutinesApi::class)
    val reportEntries: Flow<List<HabitEntry>> = reportTracker.map { it.id }.distinctUntilChanged()
        .flatMapLatest { repository.getEntriesForTracker(it) }

    val reportStats: StateFlow<HabitStats> = combine(
        reportEntries, reportTracker, streakFreezeDate, streakFreezeHistory, vacationState
    ) { list, tracker, freezeActive, freezeHist, vac ->
        calculateStats(list, freezeActive, freezeHist, tracker, vac)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitStats())

    val reportAnalytics: StateFlow<ReportAnalyticsSnapshot> = combine(reportEntries, reportTracker, dayRolloverHour) { entries, tracker, rollover ->
        HabitAnalyticsEngine.build(entries = entries, tracker = tracker, today = ReminderManager.getEffectiveToday(rollover))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportAnalyticsSnapshot())

    val correlationInsights: StateFlow<CorrelationInsightsSnapshot> = combine(
        rawEntries, trackers, vacationState, dayRolloverHour
    ) { allE, activeT, vac, rollover ->
        HabitCorrelationEngine.build(trackers = activeT, allEntries = allE, today = ReminderManager.getEffectiveToday(rollover), vacation = vac)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(1500), CorrelationInsightsSnapshot())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val recentWeekEntriesFlow: Flow<List<HabitEntry>> = dayRolloverHour.flatMapLatest { rolloverHour ->
        val minDate = ReminderManager.getEffectiveToday(rolloverHour).with(DayOfWeek.MONDAY).minusDays(1).toString()
        repository.getEntriesFromDate(minDate)
    }

    private val dashboardRelevantPrefsFlow: Flow<Map<String, String>> = rawPreferencesFlow.map { prefs ->
        buildMap(8) {
            prefs["day_rollover_hour"]?.let { put("day_rollover_hour", it) }
            prefs["streak_freeze_date"]?.let { put("streak_freeze_date", it) }
            prefs["streak_freeze_history"]?.let { put("streak_freeze_history", it) }
            prefs[VacationPauseHelper.KEY_VACATION_ENABLED]?.let { put(VacationPauseHelper.KEY_VACATION_ENABLED, it) }
            prefs[VacationPauseHelper.KEY_VACATION_START]?.let { put(VacationPauseHelper.KEY_VACATION_START, it) }
            prefs[VacationPauseHelper.KEY_VACATION_END]?.let { put(VacationPauseHelper.KEY_VACATION_END, it) }
            prefs["reminders_enabled"]?.let { put("reminders_enabled", it) }
            prefs["reminder_time"]?.let { put("reminder_time", it) }
        }
    }.distinctUntilChanged()

    val todayDashboard: StateFlow<TodayDashboardState> = combine(
        trackers, recentWeekEntriesFlow, dashboardRelevantPrefsFlow
    ) { activeTrackers, weekEntries, prefsSlice ->
        TodayDashboardCalculator.build(trackers = activeTrackers, recentEntries = weekEntries, preferences = prefsSlice)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodayDashboardState())

    fun addTracker(
        title: String, icon: String, accentColor: String? = null, type: String = "good",
        frequencyType: String = "daily", targetDays: String = "MON,TUE,WED,THU,FRI,SAT,SUN",
        targetCount: Int = 1, timeOfDay: String = "anytime", weeklyTarget: Int = 0,
        reminderEnabled: Boolean = false, reminderTime: String = "21:00", defaultFocusMinutes: Int = 25
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            val all = repository.getAllTrackersList()
            val newId = "tracker_" + System.currentTimeMillis()
            val normalizedFreq = normalizeFrequencyType(frequencyType)
            val normalizedDays = when (normalizedFreq) {
                "weekdays" -> "MON,TUE,WED,THU,FRI"
                "custom_days" -> normalizeTargetDays(targetDays)
                else -> "MON,TUE,WED,THU,FRI,SAT,SUN"
            }
            val newTracker = Tracker(
                id = newId, title = title.trim(), icon = icon.trim().ifEmpty { "🎯" }, sortOrder = all.size,
                accentColor = accentColor, type = type, frequencyType = normalizedFreq, targetDays = normalizedDays,
                targetCount = targetCount.coerceAtLeast(1), timeOfDay = timeOfDay,
                weeklyTarget = if (normalizedFreq == "weekly_quota") weeklyTarget.coerceIn(1, 7) else 0,
                reminderEnabled = reminderEnabled, reminderTime = reminderTime,
                defaultFocusMinutes = defaultFocusMinutes.coerceIn(5, 180)
            )
            repository.insertTracker(newTracker)
            repository.setPreference("selected_tracker_id", newId)
            ReminderManager.syncTrackerReminder(getApplication(), newTracker)
            updateWidget()
        }
    }

    fun updateTracker(
        id: String, title: String, icon: String, accentColor: String? = null, type: String = "good",
        frequencyType: String = "daily", targetDays: String = "MON,TUE,WED,THU,FRI,SAT,SUN",
        targetCount: Int = 1, timeOfDay: String = "anytime", weeklyTarget: Int = 0,
        reminderEnabled: Boolean? = null, reminderTime: String? = null, defaultFocusMinutes: Int? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            val existing = repository.getTrackerById(id) ?: return@launch
            val normalizedFreq = normalizeFrequencyType(frequencyType)
            val normalizedDays = when (normalizedFreq) {
                "weekdays" -> "MON,TUE,WED,THU,FRI"
                "custom_days" -> normalizeTargetDays(targetDays)
                else -> "MON,TUE,WED,THU,FRI,SAT,SUN"
            }
            val updated = existing.copy(
                title = title.trim().ifEmpty { existing.title }, icon = icon.trim().ifEmpty { existing.icon },
                accentColor = accentColor, type = type, frequencyType = normalizedFreq, targetDays = normalizedDays,
                targetCount = targetCount.coerceAtLeast(1), timeOfDay = timeOfDay,
                weeklyTarget = if (normalizedFreq == "weekly_quota") weeklyTarget.coerceIn(1, 7) else 0,
                reminderEnabled = reminderEnabled ?: existing.reminderEnabled,
                reminderTime = reminderTime ?: existing.reminderTime,
                defaultFocusMinutes = (defaultFocusMinutes ?: existing.defaultFocusMinutes).coerceIn(5, 180)
            )
            repository.updateTracker(updated)
            ReminderManager.syncTrackerReminder(getApplication(), updated)
            updateWidget()
        }
    }

    fun setTrackerReminder(trackerId: String, enabled: Boolean, time: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            val existing = repository.getTrackerById(trackerId) ?: return@launch
            val targetTime = time ?: existing.reminderTime
            repository.updateTrackerReminder(trackerId, enabled, targetTime)
            ReminderManager.syncTrackerReminder(getApplication(), existing.copy(reminderEnabled = enabled, reminderTime = targetTime))
            updateWidget()
        }
    }

    fun reorderTrackers(reorderedList: List<TrackerConfig>) {
        viewModelScope.launch(Dispatchers.IO) {
            val allById = repository.getAllTrackersList().associateBy { it.id }
            val changed = reorderedList.mapIndexedNotNull { index, cfg ->
                val tr = allById[cfg.id]
                if (tr != null && tr.sortOrder != index) tr.copy(sortOrder = index) else null
            }
            if (changed.isNotEmpty()) {
                repository.reorderTrackersTransaction(changed)
                updateWidget()
            }
        }
    }

    fun archiveTracker(trackerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            val target = repository.getTrackerById(trackerId) ?: return@launch
            if (target.isArchived) return@launch
            repository.setTrackerArchived(trackerId, true)
            ReminderManager.cancelTrackerReminder(getApplication(), trackerId)
            if (selectedTrackerId.value == trackerId) {
                val nextActive = repository.getAllTrackersList().firstOrNull { it.id != trackerId && !it.isArchived }
                if (nextActive != null) repository.setPreference("selected_tracker_id", nextActive.id)
            }
            updateWidget()
        }
    }

    fun unarchiveTracker(trackerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            val target = repository.getTrackerById(trackerId) ?: return@launch
            if (!target.isArchived) return@launch
            repository.setTrackerArchived(trackerId, false)
            ReminderManager.syncTrackerReminder(getApplication(), target.copy(isArchived = false))
            updateWidget()
        }
    }

    fun deleteTracker(trackerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            ReminderManager.cancelTrackerReminder(getApplication(), trackerId)
            repository.deleteTrackerById(trackerId)
            if (selectedTrackerId.value == trackerId) {
                val nextActive = repository.getAllTrackersList().firstOrNull { !it.isArchived }
                if (nextActive != null) repository.setPreference("selected_tracker_id", nextActive.id)
            }
            updateWidget()
        }
    }

    fun insertEntry(entry: HabitEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.getTrackerById(entry.trackerId)?.isArchived == true) return@launch
            repository.insertEntry(entry)
            updateWidget()
        }
    }

    fun insertEntry(dateString: String, count: Int = 1, notes: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentId = selectedTrackerId.value
            if (repository.getTrackerById(currentId)?.isArchived == true) return@launch
            repository.insertEntry(HabitEntry(dateString = dateString, count = count, notes = notes, trackerId = currentId))
            updateWidget()
        }
    }

    private val _lastQuickCheckIn = MutableStateFlow<QuickCheckInRecord?>(null)
    val lastQuickCheckIn: StateFlow<QuickCheckInRecord?> = _lastQuickCheckIn.asStateFlow()

    fun quickIncrement(dateString: String, moodTag: String? = null, onLogged: ((QuickCheckInRecord) -> Unit)? = null) =
        quickIncrementForTracker(selectedTrackerId.value, dateString, moodTag, onLogged)

    fun quickIncrementForTracker(
        trackerId: String, dateString: String, moodTag: String? = null, onLogged: ((QuickCheckInRecord) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            if (repository.getTrackerById(trackerId)?.isArchived == true) return@launch
            val existing = repository.getEntriesForTrackerAndDate(trackerId, dateString)
            val formattedMood = moodTag?.let { "[MOOD:$it]" }
            val token = System.nanoTime()
            val record: QuickCheckInRecord = if (existing.isEmpty()) {
                val rowId = repository.insertEntryReturningId(
                    HabitEntry(dateString = dateString, count = 1, trackerId = trackerId, notes = formattedMood)
                ).toInt()
                QuickCheckInRecord(token, trackerId, dateString, 0, 1, null, if (rowId > 0) rowId else null)
            } else {
                val last = existing.last()
                val updatedNotes = if (formattedMood != null) {
                    val clean = last.notes?.replace(MOOD_TAG_REGEX, "")?.trim() ?: ""
                    if (clean.isNotEmpty()) "$formattedMood $clean" else formattedMood
                } else last.notes
                val newCount = last.count + 1
                repository.insertEntry(last.copy(count = newCount, notes = updatedNotes))
                QuickCheckInRecord(token, trackerId, dateString, last.count, newCount, last.notes, last.id)
            }
            _lastQuickCheckIn.value = record
            updateWidget()
            onLogged?.invoke(record)
        }
    }

    fun undoQuickCheckIn(token: Long? = null, onComplete: ((Boolean) -> Unit)? = null) {
        val record = _lastQuickCheckIn.value ?: run { onComplete?.invoke(false); return }
        if (token != null && record.token != token) { onComplete?.invoke(false); return }
        _lastQuickCheckIn.value = null
        viewModelScope.launch(Dispatchers.IO) {
            if (record.previousCount == 0) {
                if (record.entryId != null && record.entryId > 0) repository.deleteEntryById(record.entryId)
                else repository.deleteEntriesForTrackerAndDate(record.trackerId, record.dateString)
            } else {
                val existing = repository.getEntriesForTrackerAndDate(record.trackerId, record.dateString)
                val target = record.entryId?.let { id -> existing.find { it.id == id } } ?: existing.lastOrNull()
                if (target != null) repository.insertEntry(target.copy(count = record.previousCount, notes = record.previousNotes))
            }
            updateWidget()
            onComplete?.invoke(true)
        }
    }

    fun clearUndoRecord() { _lastQuickCheckIn.value = null }

    fun updateWidget() {
        try {
            val app = getApplication<Application>()
            app.sendBroadcast(Intent("com.example.ACTION_UPDATE_HABIT_WIDGET").setPackage(app.packageName))
        } catch (_: Exception) {}
        HabitQuickSettingsTileService.requestListeningRefresh(getApplication())
    }

    fun deleteEntry(entry: HabitEntry) {
        clearUndoRecord()
        viewModelScope.launch(Dispatchers.IO) { repository.deleteEntry(entry) }
    }

    fun deleteEntryById(id: Int) {
        clearUndoRecord()
        viewModelScope.launch(Dispatchers.IO) { repository.deleteEntryById(id) }
    }

    fun clearEntriesForDate(dateString: String) {
        clearUndoRecord()
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteEntriesForTrackerAndDate(selectedTrackerId.value, dateString)
            updateWidget()
        }
    }

    fun toggleFavoriteTheme(themeId: String) {
        val cleanId = themeId.trim()
        if (cleanId.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = (repository.getPreference("favorite_themes").orEmpty())
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            if (!updated.add(cleanId)) updated.remove(cleanId)
            repository.setPreference("favorite_themes", updated.sorted().joinToString(","))
        }
    }

    fun applyStreakFreeze() {
        val today = getEffectiveToday().format(DATE_FORMATTER)
        viewModelScope.launch(Dispatchers.IO) {
            val historySet = (repository.getPreference("streak_freeze_history") ?: "")
                .split(",").filter { it.isNotBlank() }.toMutableSet()
            historySet.add(today)
            repository.setPreferences(mapOf("streak_freeze_date" to today, "streak_freeze_history" to historySet.joinToString(",")))
            updateWidget()
        }
    }

    // Reflection-tested private stats overloads
    private fun calculateStats(list: List<HabitEntry>, freezeActive: String?, freezeHist: String, tracker: TrackerConfig): HabitStats =
        calculateStats(list, freezeActive, freezeHist, tracker, VacationPauseState())

    private fun calculateStats(
        list: List<HabitEntry>, freezeActive: String?, freezeHist: String, tracker: TrackerConfig, vacation: VacationPauseState
    ): HabitStats = HabitStatsCalculator.calculateStats(list, freezeActive, freezeHist, tracker, getEffectiveToday(), vacation)

    fun setGlobalVacation(enabled: Boolean, startDate: String?, endDate: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            repository.setPreferences(
                mapOf(
                    VacationPauseHelper.KEY_VACATION_ENABLED to enabled.toString(),
                    VacationPauseHelper.KEY_VACATION_START to startDate.orEmpty(),
                    VacationPauseHelper.KEY_VACATION_END to endDate.orEmpty()
                )
            )
            updateWidget()
        }
    }

    fun setTrackerPausedUntil(trackerId: String, pausedUntilDate: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            repository.updateTrackerPausedUntil(trackerId, pausedUntilDate?.takeIf { it.isNotBlank() })
            updateWidget()
        }
    }

    fun setAutoBackupCadence(cadence: String) {
        val clean = when (cadence.lowercase()) {
            AutoBackupScheduler.CADENCE_DAILY -> AutoBackupScheduler.CADENCE_DAILY
            AutoBackupScheduler.CADENCE_WEEKLY -> AutoBackupScheduler.CADENCE_WEEKLY
            else -> AutoBackupScheduler.CADENCE_OFF
        }
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            repository.setPreference(AutoBackupScheduler.KEY_AUTO_BACKUP_CADENCE, clean)
            AutoBackupScheduler.syncSchedule(getApplication(), clean)
        }
    }

    fun setQuickTileTrackerId(trackerId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            repository.setPreference(HabitQuickSettingsTileService.KEY_QUICK_TILE_TRACKER_ID, trackerId.orEmpty())
            HabitQuickSettingsTileService.requestListeningRefresh(getApplication())
        }
    }

    fun openFocusSheet(tracker: TrackerConfig) = focusHelper.openFocusSheet(tracker)
    fun dismissFocusSheet() = focusHelper.dismissFocusSheet()
    fun setFocusMode(mode: FocusMode) = focusHelper.setFocusMode(mode)
    fun setFocusDurationMinutes(minutes: Int) = focusHelper.setFocusDurationMinutes(minutes)
    fun startOrResumeFocus() = focusHelper.startOrResumeFocus()
    fun pauseFocus() = focusHelper.pauseFocus()
    fun resetFocus() = focusHelper.resetFocus()
    fun completeFocusAndLog(manualElapsedMinutes: Int? = null, onLogged: ((Int) -> Unit)? = null) =
        focusHelper.completeFocusAndLog(manualElapsedMinutes, onLogged)

    fun getEntriesForExport(): Flow<List<HabitEntry>> = entries

    fun prepareCsvExport(filterTrackerId: String?, onReady: (csvContent: String, suggestedFilename: String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            val (csv, filename) = backupHelper.buildCsvExport(filterTrackerId)
            withContext(Dispatchers.Main) { onReady(csv, filename) }
        }
    }

    suspend fun buildFullExportJson(): String = backupHelper.buildFullExportJsonPayload().first

    fun prepareFullExportJson(onReady: (json: String, habitCount: Int, entryCount: Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val (json, habitCount, entryCount) = backupHelper.buildFullExportJsonPayload()
            withContext(Dispatchers.Main) { onReady(json, habitCount, entryCount) }
        }
    }

    fun exportBackupJson(currentEntries: List<HabitEntry>): String =
        backupHelper.exportSyncFallbackJson(allTrackers.value, currentEntries, preferences.value)

    fun previewBackupImport(jsonString: String): BackupParseResult =
        BackupJsonCodec.parseAndValidate(jsonString, fallbackTrackerId = selectedTrackerId.value.ifBlank { "sobriety" })

    fun applyBackupImport(preview: BackupPreview, mode: BackupImportMode, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val (ok, msg) = backupHelper.applyBackupImport(preview, mode, { repository.setPreference("selected_tracker_id", it) }, { updateWidget() })
            withContext(Dispatchers.Main) { onComplete(ok, msg) }
        }
    }

    fun importBackupJson(jsonString: String, onComplete: (Boolean) -> Unit = {}): Boolean {
        val parsed = previewBackupImport(jsonString)
        if (parsed !is BackupParseResult.Valid) { onComplete(false); return false }
        applyBackupImport(parsed.preview, BackupImportMode.MERGE) { ok, _ -> onComplete(ok) }
        return true
    }

    fun performCloudBackup(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            initJob.join()
            backupHelper.createSnapshot().fold(
                onSuccess = { (snapshots, msg) ->
                    _cloudBackupSnapshots.value = snapshots
                    withContext(Dispatchers.Main) { onComplete(true, msg) }
                },
                onFailure = { e ->
                    withContext(Dispatchers.Main) { onComplete(false, "Snapshot failed: ${e.localizedMessage ?: "Unknown error"}") }
                }
            )
        }
    }

    fun restoreFromCloudSnapshot(snapshot: CloudBackupSnapshot, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = backupHelper.restoreSnapshot(snapshot) { updateWidget() }
            withContext(Dispatchers.Main) { onComplete(ok) }
        }
    }

    fun deleteCloudSnapshot(snapshotId: String) {
        viewModelScope.launch(Dispatchers.IO) { _cloudBackupSnapshots.value = backupHelper.deleteSnapshot(snapshotId) }
    }
}
