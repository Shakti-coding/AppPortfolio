package com.apkportfolio.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ApkVersionDao {
    @Query("SELECT * FROM apk_versions WHERE appEntryId = :appEntryId ORDER BY addedAt DESC")
    fun getVersionsForApp(appEntryId: String): Flow<List<ApkVersion>>

    @Query("SELECT * FROM apk_versions WHERE id = :id")
    suspend fun getVersionById(id: String): ApkVersion?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(version: ApkVersion)

    @Update
    suspend fun update(version: ApkVersion)

    @Delete
    suspend fun delete(version: ApkVersion)

    @Query("DELETE FROM apk_versions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM apk_versions WHERE appEntryId = :appEntryId")
    suspend fun countVersionsForApp(appEntryId: String): Int

    @Query("SELECT * FROM apk_versions WHERE appEntryId = :appEntryId ORDER BY addedAt DESC")
    suspend fun getAllForApp(appEntryId: String): List<ApkVersion>
}
