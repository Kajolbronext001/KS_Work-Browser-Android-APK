package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BrowserProfileEntity::class,
        ProxyConfigEntity::class,
        BrowserTabEntity::class,
        BookmarkEntity::class,
        WebsiteNoteEntity::class,
        BrowsingHistoryEntity::class,
        DownloadItemEntity::class,
        SecurityLogEntity::class,
        VaultEntryEntity::class,
        ApiIntegrationEntity::class,
        CloudBackupEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KsWorkDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun proxyDao(): ProxyDao
    abstract fun tabDao(): BrowserTabDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun noteDao(): WebsiteNoteDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun securityLogDao(): SecurityLogDao
    abstract fun vaultDao(): VaultDao
    abstract fun apiIntegrationDao(): ApiIntegrationDao
    abstract fun cloudBackupDao(): CloudBackupDao

    companion object {
        @Volatile
        private var INSTANCE: KsWorkDatabase? = null

        fun getInstance(context: Context): KsWorkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KsWorkDatabase::class.java,
                    "ks_work_pro_secure.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
