package com.apkportfolio.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "app_entry_history",
    foreignKeys = [
        ForeignKey(
            entity = AppEntry::class,
            parentColumns = ["id"],
            childColumns = ["appEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("appEntryId")]
)
data class AppEntryHistory(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val appEntryId: String,
    val name: String,
    val description: String? = null,
    val githubUrl: String,
    val readmeContent: String? = null,
    val notes: String? = null,
    val iconPath: String? = null,
    val owner: String? = null,
    val repoName: String? = null,
    val defaultBranch: String? = null,
    val stars: Int = 0,
    val forks: Int = 0,
    val language: String? = null,
    val topics: String? = null,
    val tags: String? = null,
    val commitId: String? = null,
    val buildDate: Long? = null,
    val snapshotAt: Long = System.currentTimeMillis()
)
