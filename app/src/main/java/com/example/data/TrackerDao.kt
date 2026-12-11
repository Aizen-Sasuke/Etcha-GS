package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM trackers ORDER BY sortOrder ASC")
    fun getAllTrackersFlow(): Flow<List<Tracker>>

    @Query("SELECT * FROM trackers ORDER BY sortOrder ASC")
    suspend fun getAllTrackersList(): List<Tracker>

    @Query("SELECT * FROM trackers WHERE id = :id LIMIT 1")
    suspend fun getTrackerById(id: String): Tracker?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracker(tracker: Tracker)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackers(trackers: List<Tracker>)

    @Update
    suspend fun updateTracker(tracker: Tracker)

    @Update
    suspend fun updateTrackers(trackers: List<Tracker>)

    @Query("UPDATE trackers SET isArchived = :isArchived WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean)

    @Query("UPDATE trackers SET pausedUntilDate = :pausedUntilDate WHERE id = :id")
    suspend fun updatePausedUntil(id: String, pausedUntilDate: String?)

    @Query("UPDATE trackers SET reminderEnabled = :enabled, reminderTime = :time WHERE id = :id")
    suspend fun updateReminder(id: String, enabled: Boolean, time: String)

    @Delete
    suspend fun deleteTracker(tracker: Tracker)

    @Query("DELETE FROM trackers WHERE id = :id")
    suspend fun deleteTrackerById(id: String)

    @Query("DELETE FROM trackers")
    suspend fun deleteAllTrackers()
}
