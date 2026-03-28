package com.apkportfolio.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppEntryHistoryDao {
    @Query("SELECT * FROM app_entry_history WHERE appEntryId = :appEntryId ORDER BY snapshotAt DESC")
    fun getHistoryForApp(appEntryId: String): Flow<List<AppEntryHistory>>

    @Query("SELECT * FROM app_entry_history WHERE id = :id")
    suspend fun getHistoryById(id: String): AppEntryHistory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: AppEntryHistory)

    @Delete
    suspend fun delete(history: AppEntryHistory)

    @Query("DELETE FROM app_entry_history WHERE appEntryId = :appEntryId")
    suspend fun deleteAllForApp(appEntryId: String)

    @Query("SELECT COUNT(*) FROM app_entry_history WHERE appEntryId = :appEntryId")
    suspend fun countForApp(appEntryId: String): Int

    @Query("SELECT * FROM app_entry_history WHERE appEntryId = :appEntryId ORDER BY snapshotAt DESC")
    suspend fun getAllForApp(appEntryId: String): List<AppEntryHistory>
}
