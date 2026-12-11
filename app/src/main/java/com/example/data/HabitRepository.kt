package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class HabitRepository(
    private val appDatabase: AppDatabase,
    private val habitDao: HabitDao,
    private val trackerDao: TrackerDao
) {
    val allEntries: Flow<List<HabitEntry>> = habitDao.getAllEntriesFlow()
    val allPreferences: Flow<List<PreferenceEntry>> = habitDao.getAllPreferencesFlow()
    val allTrackers: Flow<List<Tracker>> = trackerDao.getAllTrackersFlow()

    suspend fun getAllTrackersList(): List<Tracker> = trackerDao.getAllTrackersList()
    suspend fun getTrackerById(id: String): Tracker? = trackerDao.getTrackerById(id)
    suspend fun getAllEntriesSnapshot(): List<HabitEntry> = habitDao.getAllEntriesSnapshot()
    suspend fun getAllPreferencesSnapshot(): Map<String, String> =
        habitDao.getAllPreferencesSnapshot().associate { it.key to it.value }

    fun getEntriesForTracker(trackerId: String): Flow<List<HabitEntry>> = habitDao.getEntriesForTrackerFlow(trackerId)
    fun getEntriesFromDate(startDateString: String): Flow<List<HabitEntry>> = habitDao.getEntriesFromDateFlow(startDateString)

    suspend fun insertEntry(entry: HabitEntry) = habitDao.insertEntry(entry)
    suspend fun insertEntryReturningId(entry: HabitEntry): Long = habitDao.insertEntryReturningId(entry)
    suspend fun updateEntry(entry: HabitEntry) = habitDao.updateEntry(entry)
    suspend fun deleteEntry(entry: HabitEntry) = habitDao.deleteEntry(entry)
    suspend fun deleteEntryById(id: Int) = habitDao.deleteEntryById(id)
    suspend fun deleteEntriesForTrackerAndDate(trackerId: String, dateString: String) =
        habitDao.deleteEntriesForTrackerAndDate(trackerId, dateString)
    suspend fun deleteEntriesForDate(dateString: String) = habitDao.deleteEntriesForDate(dateString)
    suspend fun getEntriesForTrackerAndDate(trackerId: String, dateString: String) =
        habitDao.getEntriesForTrackerAndDate(trackerId, dateString)
    suspend fun getEntriesForDate(dateString: String) = habitDao.getEntriesForDate(dateString)

    suspend fun insertTracker(tracker: Tracker) = trackerDao.insertTracker(tracker)
    suspend fun updateTracker(tracker: Tracker) = trackerDao.updateTracker(tracker)
    suspend fun reorderTrackersTransaction(updatedTrackers: List<Tracker>) {
        if (updatedTrackers.isEmpty()) return
        appDatabase.withTransaction {
            trackerDao.updateTrackers(updatedTrackers)
        }
    }
    suspend fun setTrackerArchived(id: String, isArchived: Boolean) = trackerDao.setArchived(id, isArchived)
    suspend fun updateTrackerPausedUntil(id: String, pausedUntilDate: String?) =
        trackerDao.updatePausedUntil(id, pausedUntilDate)
    suspend fun updateTrackerReminder(id: String, enabled: Boolean, time: String) =
        trackerDao.updateReminder(id, enabled, time)
    suspend fun deleteTracker(tracker: Tracker) = trackerDao.deleteTracker(tracker)
    suspend fun deleteTrackerById(id: String) = trackerDao.deleteTrackerById(id)

    suspend fun getPreference(key: String): String? = habitDao.getPreferenceValue(key)
    suspend fun setPreference(key: String, value: String) {
        habitDao.insertPreference(PreferenceEntry(key, value))
    }

    suspend fun setPreferences(pairs: Map<String, String>) {
        if (pairs.isEmpty()) return
        habitDao.insertPreferences(pairs.map { (k, v) -> PreferenceEntry(k, v) })
    }

    /**
     * Atomically restores database state in a single SQLite transaction without duplicating data.
     */
    suspend fun restoreDatabaseTransaction(
        trackers: List<Tracker>,
        entries: List<HabitEntry>,
        preferences: Map<String, String>
    ) {
        appDatabase.withTransaction {
            if (trackers.isNotEmpty()) {
                habitDao.deleteAllHabitEntries()
                trackerDao.deleteAllTrackers()

                val knownIds = trackers.mapTo(HashSet(trackers.size * 2)) { it.id }
                var nextOrder = (trackers.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val extraTrackers = mutableListOf<Tracker>()
                for (entry in entries) {
                    if (knownIds.add(entry.trackerId)) {
                        extraTrackers.add(
                            Tracker(
                                id = entry.trackerId,
                                title = entry.trackerId.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                icon = "⭐",
                                sortOrder = nextOrder++
                            )
                        )
                    }
                }
                trackerDao.insertTrackers(if (extraTrackers.isEmpty()) trackers else trackers + extraTrackers)
            } else {
                habitDao.deleteAllHabitEntries()
                val existingTrackers = trackerDao.getAllTrackersList()
                val existingIds = existingTrackers.mapTo(HashSet(existingTrackers.size * 2)) { it.id }
                val missingTrackers = mutableListOf<Tracker>()
                var nextOrder = existingIds.size
                for (entry in entries) {
                    if (existingIds.add(entry.trackerId)) {
                        missingTrackers.add(
                            Tracker(
                                id = entry.trackerId,
                                title = entry.trackerId.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                icon = "⭐",
                                sortOrder = nextOrder++
                            )
                        )
                    }
                }
                if (missingTrackers.isNotEmpty()) {
                    trackerDao.insertTrackers(missingTrackers)
                }
            }

            if (entries.isNotEmpty()) {
                habitDao.insertEntries(entries.map { it.copy(id = 0) })
            }

            if (preferences.isNotEmpty()) {
                habitDao.deleteAllPreferencesExceptBackups()
                val prefEntries = preferences
                    .filterKeys { it != "cloud_backup_history" }
                    .map { (k, v) -> PreferenceEntry(k, v) }
                if (prefEntries.isNotEmpty()) {
                    habitDao.insertPreferences(prefEntries)
                }
            }
        }
    }

    /**
     * Merges imported trackers, entries, and missing preferences non-destructively in a single transaction
     * using pre-indexed lookups to avoid N+1 per-row queries.
     */
    suspend fun mergeDatabaseTransaction(
        trackers: List<Tracker>,
        entries: List<HabitEntry>,
        preferences: Map<String, String>
    ) {
        appDatabase.withTransaction {
            val existingTrackers = trackerDao.getAllTrackersList()
            val knownIds = existingTrackers.mapTo(HashSet(existingTrackers.size * 2)) { it.id }
            var nextSortOrder = (existingTrackers.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val trackersToInsert = mutableListOf<Tracker>()

            for (t in trackers) {
                if (knownIds.add(t.id)) {
                    trackersToInsert.add(t.copy(sortOrder = nextSortOrder++))
                }
            }
            for (entry in entries) {
                if (knownIds.add(entry.trackerId)) {
                    trackersToInsert.add(
                        Tracker(
                            id = entry.trackerId,
                            title = entry.trackerId.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            icon = "⭐",
                            sortOrder = nextSortOrder++
                        )
                    )
                }
            }
            if (trackersToInsert.isNotEmpty()) {
                trackerDao.insertTrackers(trackersToInsert)
            }

            if (entries.isNotEmpty()) {
                val existingByKey = HashMap<String, HabitEntry>()
                for (cur in habitDao.getAllEntriesSnapshot()) {
                    val key = "${cur.trackerId}|${cur.dateString}"
                    if (!existingByKey.containsKey(key)) {
                        existingByKey[key] = cur
                    }
                }
                val toInsert = ArrayList<HabitEntry>()
                val toUpdate = ArrayList<HabitEntry>()
                for (entry in entries) {
                    val key = "${entry.trackerId}|${entry.dateString}"
                    val first = existingByKey[key]
                    if (first == null) {
                        val copy = entry.copy(id = 0)
                        toInsert.add(copy)
                        existingByKey[key] = copy
                    } else {
                        val mergedNotes = when {
                            entry.notes.isNullOrBlank() -> first.notes
                            first.notes.isNullOrBlank() -> entry.notes
                            first.notes == entry.notes -> first.notes
                            else -> entry.notes
                        }
                        val updated = first.copy(
                            count = maxOf(first.count, entry.count),
                            notes = mergedNotes,
                            timestamp = maxOf(first.timestamp, entry.timestamp)
                        )
                        existingByKey[key] = updated
                        if (first.id > 0) {
                            toUpdate.add(updated)
                        }
                    }
                }
                if (toInsert.isNotEmpty()) habitDao.insertEntries(toInsert)
                if (toUpdate.isNotEmpty()) habitDao.updateEntries(toUpdate)
            }

            if (preferences.isNotEmpty()) {
                val existingPrefKeys = habitDao.getAllPreferencesSnapshot().mapTo(HashSet()) { it.key }
                val missingPrefs = preferences
                    .filter { (key, _) -> key != "cloud_backup_history" && key !in existingPrefKeys }
                    .map { (k, v) -> PreferenceEntry(k, v) }
                if (missingPrefs.isNotEmpty()) {
                    habitDao.insertPreferences(missingPrefs)
                }
            }
        }
    }

    /**
     * Imports entries without duplicates in batched SQLite inserts/updates.
     */
    suspend fun importEntriesDeduplicated(importedEntries: List<HabitEntry>) {
        if (importedEntries.isEmpty()) return
        appDatabase.withTransaction {
            val existingByKey = HashMap<String, HabitEntry>()
            for (cur in habitDao.getAllEntriesSnapshot()) {
                val key = "${cur.trackerId}|${cur.dateString}"
                if (!existingByKey.containsKey(key)) {
                    existingByKey[key] = cur
                }
            }
            val toInsert = ArrayList<HabitEntry>()
            val toUpdate = ArrayList<HabitEntry>()
            for (entry in importedEntries) {
                val key = "${entry.trackerId}|${entry.dateString}"
                val first = existingByKey[key]
                if (first == null) {
                    val copy = entry.copy(id = 0)
                    toInsert.add(copy)
                    existingByKey[key] = copy
                } else {
                    val updated = first.copy(
                        count = maxOf(first.count, entry.count),
                        notes = entry.notes ?: first.notes,
                        timestamp = maxOf(first.timestamp, entry.timestamp)
                    )
                    existingByKey[key] = updated
                    if (first.id > 0) {
                        toUpdate.add(updated)
                    }
                }
            }
            if (toInsert.isNotEmpty()) habitDao.insertEntries(toInsert)
            if (toUpdate.isNotEmpty()) habitDao.updateEntries(toUpdate)
        }
    }
}
