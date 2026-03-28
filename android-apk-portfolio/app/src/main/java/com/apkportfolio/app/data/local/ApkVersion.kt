package com.apkportfolio.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "apk_versions",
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
data class ApkVersion(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val appEntryId: String,
    val versionName: String,
    val versionCode: Long = 0,
    val packageName: String? = null,
    val apkPath: String,
    val fileSize: Long = 0,
    val apkLabel: String? = null,
    val apkIconBase64: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)
