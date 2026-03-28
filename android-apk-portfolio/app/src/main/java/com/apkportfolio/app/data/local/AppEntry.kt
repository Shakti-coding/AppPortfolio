package com.apkportfolio.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.util.Date
import java.util.UUID

@Entity(tableName = "app_entries")
data class AppEntry(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String? = null,
    val buildDate: Long? = null,
    val githubUrl: String,
    val readmeContent: String? = null,
    val iconPath: String? = null,
    val notes: String? = null,
    val lastModified: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val owner: String? = null,
    val repoName: String? = null,
    val defaultBranch: String? = null,
    val stars: Int = 0,
    val forks: Int = 0,
    val language: String? = null,
    val topics: String? = null,
    val tags: String? = null,
    val commitId: String? = null
)

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? = value?.let { Date(it) }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? = date?.time
}
