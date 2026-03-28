package com.apkportfolio.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.apkportfolio.app.data.local.AppDao
import com.apkportfolio.app.data.local.AppDatabase
import com.apkportfolio.app.data.local.AppEntryHistoryDao
import com.apkportfolio.app.data.local.ApkVersionDao
import com.apkportfolio.app.data.local.SampleData
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        var database: AppDatabase? = null
        val callback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    database?.appDao()?.let { dao ->
                        SampleData.getSampleEntries().forEach { dao.insert(it) }
                    }
                }
            }
        }
        database = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .addCallback(callback)
            .build()
        return database
    }

    @Provides
    fun provideAppDao(db: AppDatabase): AppDao = db.appDao()

    @Provides
    fun provideApkVersionDao(db: AppDatabase): ApkVersionDao = db.apkVersionDao()

    @Provides
    fun provideAppEntryHistoryDao(db: AppDatabase): AppEntryHistoryDao = db.appEntryHistoryDao()
}
