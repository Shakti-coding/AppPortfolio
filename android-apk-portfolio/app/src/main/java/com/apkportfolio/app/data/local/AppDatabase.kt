package com.apkportfolio.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AppEntry::class, ApkVersion::class, AppEntryHistory::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun apkVersionDao(): ApkVersionDao
    abstract fun appEntryHistoryDao(): AppEntryHistoryDao

    companion object {
        const val DATABASE_NAME = "apk_portfolio_db"
    }
}
