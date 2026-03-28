package com.apkportfolio.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM app_entries ORDER BY lastModified DESC")
    fun getAllApps(): Flow<List<AppEntry>>

    @Query("""
        SELECT * FROM app_entries 
        WHERE name LIKE '%' || :query || '%' 
        OR description LIKE '%' || :query || '%'
        ORDER BY lastModified DESC
    """)
    fun searchApps(query: String): Flow<List<AppEntry>>

    @Query("SELECT * FROM app_entries WHERE id = :id")
    suspend fun getAppById(id: String): AppEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(app: AppEntry)

    @Update
    suspend fun update(app: AppEntry)

    @Delete
    suspend fun delete(app: AppEntry)

    @Query("DELETE FROM app_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM app_entries ORDER BY name ASC")
    fun getAllAppsSortedByName(): Flow<List<AppEntry>>

    @Query("SELECT * FROM app_entries ORDER BY buildDate DESC")
    fun getAllAppsSortedByDate(): Flow<List<AppEntry>>

    @Query("SELECT * FROM app_entries ORDER BY lastModified DESC")
    fun getAllAppsSortedByModified(): Flow<List<AppEntry>>
}
