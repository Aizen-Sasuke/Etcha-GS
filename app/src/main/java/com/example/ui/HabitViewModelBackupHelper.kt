package com.example.ui

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.HabitEntry
import com.example.data.HabitRepository
import com.example.data.SnapshotFileStore
import com.example.data.Tracker
import com.example.worker.ReminderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

internal class HabitViewModelBackupHelper(
    private val application: Application,
    private val appDb: AppDatabase,
    private val repository: HabitRepository,
    private val snapshotStore: SnapshotFileStore
) {
    companion object {
        private val SNAPSHOT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy · hh:mm a")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
    }

    suspend fun loadInitialSnapshots(): List<CloudBackupSnapshot> {
        val legacySnapshotRaw = repository.getPreference("cloud_backup_history")
        return if (!legacySnapshotRaw.isNullOrBlank()) {
            val migrated = snapshotStore.migrateLegacyPreferenceJson(legacySnapshotRaw)
            repository.setPreference("cloud_backup_history", "")
            migrated
        } else {
            snapshotStore.loadAllSnapshots()
        }
    }

    suspend fun buildCsvExport(filterTrackerId: String?): Pair<String, String> {
        val allT = repository.getAllTrackersList()
        val allE = repository.getAllEntriesSnapshot()
        val csv = CsvExportCodec.encodeEntriesCsv(
            trackers = allT,
            entries = allE,
            filterTrackerId = filterTrackerId
        )
        val slug = if (filterTrackerId.isNullOrBlank()) {
            "all-habits"
        } else {
            allT.find { it.id == filterTrackerId }?.title
                ?.lowercase()
                ?.replace(NON_ALNUM_REGEX, "-")
                ?.trim('-')
                ?.ifBlank { "habit" } ?: "habit"
        }
        return csv to "etchags-$slug-${LocalDate.now()}.csv"
    }

    suspend fun buildFullExportJsonPayload(): Triple<String, Int, Int> {
        val allT = repository.getAllTrackersList()
        val allE = repository.getAllEntriesSnapshot()
        val currentP = repository.getAllPreferencesSnapshot()
        val json = BackupJsonCodec.encodeFullBackupJson(
            trackers = allT,
            entries = allE,
            preferences = currentP
        )
        return Triple(json, allT.size, allE.size)
    }

    fun exportSyncFallbackJson(
        allTrackers: List<TrackerConfig>,
        currentEntries: List<HabitEntry>,
        preferences: Map<String, String>
    ): String {
        return try {
            val entities = allTrackers.mapIndexed { idx, tc ->
                Tracker(
                    id = tc.id,
                    title = tc.title,
                    icon = tc.icon,
                    sortOrder = idx,
                    accentColor = tc.accentColor,
                    type = tc.type,
                    frequencyType = tc.frequencyType,
                    targetDays = tc.targetDays,
                    targetCount = tc.targetCount,
                    timeOfDay = tc.timeOfDay,
                    weeklyTarget = tc.weeklyTarget,
                    isArchived = tc.isArchived,
                    reminderEnabled = tc.reminderEnabled,
                    reminderTime = tc.reminderTime,
                    pausedUntilDate = tc.pausedUntilDate,
                    defaultFocusMinutes = tc.defaultFocusMinutes
                )
            }
            BackupJsonCodec.encodeFullBackupJson(
                trackers = entities,
                entries = currentEntries,
                preferences = preferences
            )
        } catch (_: Exception) {
            "{}"
        }
    }

    suspend fun applyBackupImport(
        preview: BackupPreview,
        mode: BackupImportMode,
        onSelectTracker: suspend (String) -> Unit,
        onAfterChange: () -> Unit
    ): Pair<Boolean, String> {
        return try {
            val preRestoreIds = repository.getAllTrackersList().map { it.id }
            if (mode == BackupImportMode.REPLACE) {
                val trackersToRestore = preview.trackers.ifEmpty { repository.getAllTrackersList() }
                repository.restoreDatabaseTransaction(
                    trackers = trackersToRestore,
                    entries = preview.entries,
                    preferences = preview.preferences
                )
                for (oldId in preRestoreIds) {
                    ReminderManager.cancelTrackerReminder(application, oldId)
                }
                val firstActive = trackersToRestore.firstOrNull { !it.isArchived } ?: trackersToRestore.firstOrNull()
                if (firstActive != null) {
                    onSelectTracker(firstActive.id)
                }
            } else {
                repository.mergeDatabaseTransaction(
                    trackers = preview.trackers,
                    entries = preview.entries,
                    preferences = preview.preferences
                )
            }
            ReminderManager.rescheduleAllFromDatabase(application, appDb)
            onAfterChange()
            val verb = if (mode == BackupImportMode.REPLACE) "Restored" else "Merged"
            true to "$verb ${preview.habitCount} habits and ${preview.entryCount} entries successfully."
        } catch (e: Exception) {
            false to "Import failed: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    suspend fun createSnapshot(): Result<Pair<List<CloudBackupSnapshot>, String>> {
        return try {
            val allT = repository.getAllTrackersList()
            val allE = repository.getAllEntriesSnapshot()
            val currentP = repository.getAllPreferencesSnapshot()
            val dataJson = BackupJsonCodec.encodeFullBackupJson(
                trackers = allT,
                entries = allE,
                preferences = currentP,
                prettyIndentSpaces = 0
            )
            val nowTime = System.currentTimeMillis()
            val displayDate = LocalDateTime.now().format(SNAPSHOT_DATE_FMT)
            val newSnapshot = CloudBackupSnapshot(
                id = "snap_$nowTime",
                timestamp = nowTime,
                displayDate = displayDate,
                deviceName = android.os.Build.MODEL ?: "Android Device",
                totalTrackers = allT.size,
                totalEntries = allE.size,
                dataJson = dataJson
            )
            val updatedList = snapshotStore.saveSnapshot(newSnapshot)
            repository.setPreference("last_cloud_backup_time", displayDate)
            Result.success(updatedList to "Device snapshot created ($displayDate)")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreSnapshot(snapshot: CloudBackupSnapshot, onAfterChange: () -> Unit): Boolean {
        return try {
            val parsed = BackupJsonCodec.parseAndValidate(snapshot.dataJson)
            if (parsed !is BackupParseResult.Valid) return false
            val preview = parsed.preview
            val preRestoreIds = repository.getAllTrackersList().map { it.id }
            repository.restoreDatabaseTransaction(
                trackers = preview.trackers,
                entries = preview.entries,
                preferences = preview.preferences
            )
            for (oldId in preRestoreIds) {
                ReminderManager.cancelTrackerReminder(application, oldId)
            }
            ReminderManager.rescheduleAllFromDatabase(application, appDb)
            onAfterChange()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun deleteSnapshot(snapshotId: String): List<CloudBackupSnapshot> =
        withContext(Dispatchers.IO) {
            snapshotStore.deleteSnapshot(snapshotId)
        }
}
