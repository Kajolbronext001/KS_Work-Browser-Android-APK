package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "profiles",
    indices = [Index(value = ["profileKey"], unique = true)]
)
data class BrowserProfileEntity(
    @PrimaryKey val id: String,
    val profileKey: String,
    val name: String,
    val groupName: String = "Default",
    val manufacturer: String,
    val deviceModel: String,
    val osCompatibilityTarget: String,
    val browserEngine: String, // CHROMIUM, FIREFOX_GECKO, OPERA_STYLE
    val browserVersion: String,
    val viewportWidth: Int,
    val viewportHeight: Int,
    val screenDensity: Float,
    val orientation: String = "Portrait", // Portrait / Landscape
    val touchEnabled: Boolean = true,
    val colorScheme: String = "Dark", // Dark / Light / System
    val language: String = "en-US",
    val locale: String = "en_US",
    val timeZone: String = "UTC",
    val reducedMotion: Boolean = false,
    val networkProfile: String = "Wi-Fi (Standard)",
    val locationPermission: String = "Deny", // Deny / Ask / Simulated
    val proxyId: String? = null,
    val isLocked: Boolean = false,
    val lockPinHash: String = "",
    val notes: String = "",
    val isActive: Boolean = false,
    val trackerProtection: Boolean = true,
    val adBlocking: Boolean = true,
    val httpsOnly: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val desktopMode: Boolean = false,
    val privateBrowsing: Boolean = false,
    val autoCleanupOnExit: Boolean = false,
    val userAgentOverride: String = "",
    val lastActiveAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val lastUrl: String = "https://www.wikipedia.org"
)

@Entity(tableName = "proxy_configs")
data class ProxyConfigEntity(
    @PrimaryKey val id: String,
    val name: String,
    val protocol: String, // HTTP, HTTPS, SOCKS5
    val host: String,
    val port: Int,
    val authEnabled: Boolean = false,
    val username: String = "",
    val encryptedPassword: String = "",
    val status: String = "Untested", // Untested, Connected, Failed, Timeout, Auth Error
    val lastIp: String = "",
    val country: String = "",
    val city: String = "",
    val isp: String = "",
    val asn: String = "",
    val ipv4Supported: Boolean = false,
    val ipv6Supported: Boolean = false,
    val latencyMs: Long = 0L,
    val stabilityPct: Int = 0,
    val qualityScore: Int = 0,
    val dnsLeakStatus: String = "Not tested",
    val webrtcStatus: String = "Not tested",
    val lastTestedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "browser_tabs",
    indices = [Index(value = ["profileId"])]
)
data class BrowserTabEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val groupName: String = "General",
    val title: String,
    val url: String,
    val isSelected: Boolean = false,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["profileId"])]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val title: String,
    val url: String,
    val folder: String = "Speed Dial",
    val isSpeedDial: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "website_notes",
    indices = [Index(value = ["profileId"])]
)
data class WebsiteNoteEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val url: String,
    val domain: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "browsing_sessions",
    indices = [Index(value = ["profileId"])]
)
data class BrowsingHistoryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["profileId"])]
)
data class DownloadItemEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val fileName: String,
    val sourceUrl: String,
    val localPath: String,
    val mimeType: String,
    val itemType: String, // DOWNLOAD / CAPTURE
    val sizeBytes: Long = 0L,
    val status: String = "Pending", // Pending, Downloading, Completed, Failed
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_logs")
data class SecurityLogEntity(
    @PrimaryKey val id: String,
    val profileId: String? = null,
    val category: String, // ISOLATION, PROXY, PRIVACY, ENGINE, BACKUP, CERT
    val severity: String, // INFO, WARN, ERROR, SUCCESS
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey val id: String,
    val profileId: String?,
    val siteLabel: String,
    val domain: String,
    val username: String,
    val encryptedPassword: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "api_integrations")
data class ApiIntegrationEntity(
    @PrimaryKey val providerId: String,
    val displayName: String,
    val category: String, // IP_INFO, SECURITY, CLOUD, MONITORING, DEVICE_CLOUD
    val baseEndpoint: String,
    val encryptedApiKey: String = "",
    val isEnabled: Boolean = false,
    val consentGranted: Boolean = false,
    val status: String = "Not configured",
    val lastCheckedAt: Long = 0L,
    val pricingNote: String = ""
)

@Entity(tableName = "cloud_backups")
data class CloudBackupEntity(
    @PrimaryKey val id: String,
    val label: String,
    val profileCount: Int,
    val sizeBytes: Long,
    val localPath: String,
    val includesSecrets: Boolean = false,
    val destination: String = "Local Encrypted File",
    val createdAt: Long = System.currentTimeMillis()
)
