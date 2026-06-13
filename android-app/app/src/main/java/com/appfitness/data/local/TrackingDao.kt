package com.appfitness.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackingEntry(entry: TrackingEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackingEntries(entries: List<TrackingEntryEntity>)

    @Query("SELECT * FROM tracking_entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<TrackingEntryEntity>>

    @Query("SELECT * FROM tracking_entries ORDER BY date DESC LIMIT 1")
    fun getLatestEntry(): Flow<TrackingEntryEntity?>

    @Query("SELECT * FROM tracking_entries WHERE isSynced = 0")
    suspend fun getUnsyncedEntries(): List<TrackingEntryEntity>

    @Query("UPDATE tracking_entries SET isSynced = 1 WHERE id = :entryId")
    suspend fun markEntrySynced(entryId: String)

    @Query("DELETE FROM tracking_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: String)
}
