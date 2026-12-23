package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY lastActiveAt DESC")
    fun observeAll(): Flow<List<BrowserProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BrowserProfileEntity?

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<BrowserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: BrowserProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(profiles: List<BrowserProfileEntity>)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE profiles SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END, lastActiveAt = CASE WHEN id = :activeId THEN :now ELSE lastActiveAt END")
    suspend fun setActiveProfile(activeId: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE profiles SET lastUrl = :url, lastActiveAt = :now WHERE id = :profileId")
    suspend fun updateLastUrl(profileId: String, url: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE profiles SET isLocked = :locked WHERE id = :profileId")
    suspend fun setLocked(profileId: String, locked: Boolean)

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int
}

@Dao
interface ProxyDao {
    @Query("SELECT * FROM proxy_configs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ProxyConfigEntity>>

    @Query("SELECT * FROM proxy_configs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProxyConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(proxy: ProxyConfigEntity)

    @Query("DELETE FROM proxy_configs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM proxy_configs")
    suspend fun count(): Int
}

@Dao
interface BrowserTabDao {
    @Query("SELECT * FROM browser_tabs WHERE profileId = :profileId ORDER BY isPinned DESC, updatedAt ASC")
    fun observeForProfile(profileId: String): Flow<List<BrowserTabEntity>>

    @Query("SELECT * FROM browser_tabs WHERE profileId = :profileId")
    suspend fun getForProfile(profileId: String): List<BrowserTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tab: BrowserTabEntity)

    @Query("UPDATE browser_tabs SET isSelected = CASE WHEN id = :tabId THEN 1 ELSE 0 END WHERE profileId = :profileId")
    suspend fun selectTab(profileId: String, tabId: String)

    @Query("DELETE FROM browser_tabs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM browser_tabs WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY isSpeedDial DESC, createdAt DESC")
    fun observeForProfile(profileId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String)
}

@Dao
interface WebsiteNoteDao {
    @Query("SELECT * FROM website_notes WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observeForProfile(profileId: String): Flow<List<WebsiteNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: WebsiteNoteEntity)

    @Query("DELETE FROM website_notes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM browsing_sessions WHERE profileId = :profileId ORDER BY visitedAt DESC LIMIT 150")
    fun observeForProfile(profileId: String): Flow<List<BrowsingHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BrowsingHistoryEntity)

    @Query("DELETE FROM browsing_sessions WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM downloads WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeForProfile(profileId: String): Flow<List<DownloadItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadItemEntity)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String)
}

@Dao
interface SecurityLogDao {
    @Query("SELECT * FROM security_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<SecurityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SecurityLogEntity)

    @Query("DELETE FROM security_logs")
    suspend fun clearAll()
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: VaultEntryEntity)

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ApiIntegrationDao {
    @Query("SELECT * FROM api_integrations ORDER BY category ASC, displayName ASC")
    fun observeAll(): Flow<List<ApiIntegrationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(integration: ApiIntegrationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(integrations: List<ApiIntegrationEntity>)
}

@Dao
interface CloudBackupDao {
    @Query("SELECT * FROM cloud_backups ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CloudBackupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(backup: CloudBackupEntity)

    @Query("DELETE FROM cloud_backups WHERE id = :id")
    suspend fun deleteById(id: String)
}
