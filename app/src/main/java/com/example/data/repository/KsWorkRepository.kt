package com.example.data.repository

import android.content.Context
import com.example.data.catalog.BrowserEngineMode
import com.example.data.catalog.DeviceCatalog
import com.example.data.catalog.EngineCatalog
import com.example.data.crypto.KeystoreCrypto
import com.example.data.local.*
import com.example.data.network.ProxyTestResult
import com.example.data.network.ProxyTester
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class KsWorkRepository(
    private val context: Context,
    private val db: KsWorkDatabase,
    val preferences: PreferencesStore
) {
    val profiles: Flow<List<BrowserProfileEntity>> = db.profileDao().observeAll()
    val proxies: Flow<List<ProxyConfigEntity>> = db.proxyDao().observeAll()
    val downloads: Flow<List<DownloadItemEntity>> = db.downloadDao().observeAll()
    val securityLogs: Flow<List<SecurityLogEntity>> = db.securityLogDao().observeRecent()
    val vaultEntries: Flow<List<VaultEntryEntity>> = db.vaultDao().observeAll()
    val apiIntegrations: Flow<List<ApiIntegrationEntity>> = db.apiIntegrationDao().observeAll()
    val cloudBackups: Flow<List<CloudBackupEntity>> = db.cloudBackupDao().observeAll()

    fun tabsForProfile(profileId: String): Flow<List<BrowserTabEntity>> =
        db.tabDao().observeForProfile(profileId)

    fun bookmarksForProfile(profileId: String): Flow<List<BookmarkEntity>> =
        db.bookmarkDao().observeForProfile(profileId)

    fun notesForProfile(profileId: String): Flow<List<WebsiteNoteEntity>> =
        db.noteDao().observeForProfile(profileId)

    fun historyForProfile(profileId: String): Flow<List<BrowsingHistoryEntity>> =
        db.historyDao().observeForProfile(profileId)

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        val runtime = EngineCatalog.inspectRuntime(context)
        val version = runtime.webViewVersionName.takeIf { it != "Unavailable" } ?: "134.0.6998"

        // Seed independent virtual profiles (never copies physical Build.MODEL!)
        if (db.profileDao().count() == 0) {
            val s25 = DeviceCatalog.find("Samsung", "Galaxy S25 Ultra")!!
            val ip16 = DeviceCatalog.find("Apple", "iPhone 16 Pro")!!
            val px9 = DeviceCatalog.find("Google Pixel", "Pixel 9 Pro")!!
            val now = System.currentTimeMillis()

            val p1 = BrowserProfileEntity(
                id = "prof_qa_s25",
                profileKey = "qa_galaxy_s25_ultra",
                name = "Client QA — Galaxy S25",
                groupName = "QA Testing",
                manufacturer = s25.manufacturer,
                deviceModel = s25.model,
                osCompatibilityTarget = s25.osCompatibilityTarget,
                browserEngine = BrowserEngineMode.CHROMIUM.code,
                browserVersion = version,
                viewportWidth = s25.viewportWidthDp,
                viewportHeight = s25.viewportHeightDp,
                screenDensity = s25.pixelRatio,
                language = "en-US",
                locale = "en_US",
                timeZone = "America/New_York",
                notes = "Primary mobile responsive audit workspace.",
                isActive = true,
                userAgentOverride = s25.buildUserAgent(version),
                lastActiveAt = now,
                lastUrl = "https://www.wikipedia.org"
            )
            val p2 = BrowserProfileEntity(
                id = "prof_ios_layout",
                profileKey = "layout_iphone16_pro",
                name = "Viewport Audit — iPhone 16",
                groupName = "Client Sites",
                manufacturer = ip16.manufacturer,
                deviceModel = ip16.model,
                osCompatibilityTarget = ip16.osCompatibilityTarget,
                browserEngine = BrowserEngineMode.OPERA_STYLE.code,
                browserVersion = version,
                viewportWidth = ip16.viewportWidthDp,
                viewportHeight = ip16.viewportHeightDp,
                screenDensity = ip16.pixelRatio,
                language = "en-GB",
                locale = "en_GB",
                timeZone = "Europe/London",
                notes = "Opera-Style Speed Dial workspace. Simulated iOS layout only (Chromium core).",
                isActive = false,
                userAgentOverride = ip16.buildUserAgent(version),
                lastActiveAt = now - 3600_000L,
                lastUrl = "https://example.com"
            )
            val p3 = BrowserProfileEntity(
                id = "prof_pixel_privacy",
                profileKey = "ad_check_pixel9",
                name = "Ad Check — Pixel 9 Pro",
                groupName = "Marketing",
                manufacturer = px9.manufacturer,
                deviceModel = px9.model,
                osCompatibilityTarget = px9.osCompatibilityTarget,
                browserEngine = BrowserEngineMode.CHROMIUM.code,
                browserVersion = version,
                viewportWidth = px9.viewportWidthDp,
                viewportHeight = px9.viewportHeightDp,
                screenDensity = px9.pixelRatio,
                language = "de-DE",
                locale = "de_DE",
                timeZone = "Europe/Berlin",
                notes = "Isolated session for checking EU landing pages and ad layouts.",
                isActive = false,
                userAgentOverride = px9.buildUserAgent(version),
                lastActiveAt = now - 86_400_000L,
                lastUrl = "https://duckduckgo.com"
            )
            db.profileDao().insertAllIgnore(listOf(p1, p2, p3))
            preferences.setActiveProfileId(p1.id)

            // Seed default Speed Dial bookmarks & starting tabs
            listOf(p1.id, p2.id, p3.id).forEach { pid ->
                db.bookmarkDao().upsert(BookmarkEntity("bm_${pid}_wiki", pid, "Wikipedia", "https://www.wikipedia.org", "Speed Dial", true))
                db.bookmarkDao().upsert(BookmarkEntity("bm_${pid}_ddg", pid, "DuckDuckGo", "https://duckduckgo.com", "Speed Dial", true))
                db.bookmarkDao().upsert(BookmarkEntity("bm_${pid}_mdn", pid, "MDN Docs", "https://developer.mozilla.org", "Speed Dial", true))
                db.bookmarkDao().upsert(BookmarkEntity("bm_${pid}_httpbin", pid, "HTTPBin IP", "https://httpbin.org/headers", "QA Tools", true))
                db.bookmarkDao().upsert(BookmarkEntity("bm_${pid}_caniuse", pid, "Can I Use", "https://caniuse.com", "QA Tools", true))
                db.bookmarkDao().upsert(BookmarkEntity("bm_${pid}_example", pid, "Example", "https://example.com", "Speed Dial", true))
            }

            db.tabDao().upsert(
                BrowserTabEntity("tab_${p1.id}_1", p1.id, "General", "Wikipedia", "https://www.wikipedia.org", isSelected = true)
            )
            db.tabDao().upsert(
                BrowserTabEntity("tab_${p2.id}_1", p2.id, "Client Audit", "Example", "https://example.com", isSelected = true)
            )
            db.tabDao().upsert(
                BrowserTabEntity("tab_${p3.id}_1", p3.id, "EU Check", "DuckDuckGo", "https://duckduckgo.com", isSelected = true)
            )

            logSecurity(
                category = "ISOLATION",
                severity = "INFO",
                message = "Initialized 3 independent virtual profiles using verified presets (no physical device model copied)."
            )
            logSecurity(
                category = "ENGINE",
                severity = if (runtime.multiProfileSupported) "SUCCESS" else "WARN",
                message = if (runtime.multiProfileSupported)
                    "Chromium WebView ${runtime.webViewVersionName} supports OS-level Multi-Profile storage isolation."
                else
                    "Chromium WebView ${runtime.webViewVersionName} detected. Upgrade WebView 116+ for hardware-level Multi-Profile stores."
            )
        }

        // Seed API Integrations catalog (local-first; zero cloud backup or hardcoded keys!)
        val catalog = listOf(
            ApiIntegrationEntity("ipinfo", "IPinfo", "IP_INFO", "https://ipinfo.io/json", pricingNote = "Free tier 50k/mo; token optional"),
            ApiIntegrationEntity("maxmind", "MaxMind GeoIP", "IP_INFO", "https://geoip.maxmind.com", pricingNote = "Optional GeoLite2 / GeoIP2 key"),
            ApiIntegrationEntity("ipqs", "IPQualityScore", "IP_INFO", "https://ipqualityscore.com/api", pricingNote = "Optional fraud score API key"),
            ApiIntegrationEntity("abuseipdb", "AbuseIPDB", "IP_INFO", "https://api.abuseipdb.com/api/v2", pricingNote = "Optional abuse score API key"),
            ApiIntegrationEntity("safe_browsing", "Google Safe Browsing", "SECURITY", "https://safebrowsing.googleapis.com", pricingNote = "Optional URL reputation key"),
            ApiIntegrationEntity("cloudflare_dns", "Cloudflare DNS (DoH)", "SECURITY", "https://cloudflare-dns.com/dns-query", isEnabled = true, consentGranted = true, status = "Public DoH Ready", pricingNote = "No key required")
        )
        db.apiIntegrationDao().insertAllIgnore(catalog)
    }

    // Profiles
    suspend fun saveProfile(profile: BrowserProfileEntity) {
        db.profileDao().upsert(profile)
        val existingTabs = db.tabDao().getForProfile(profile.id)
        if (existingTabs.isEmpty()) {
            db.tabDao().upsert(
                BrowserTabEntity(
                    id = "tab_${UUID.randomUUID().toString().take(8)}",
                    profileId = profile.id,
                    groupName = profile.groupName,
                    title = "Start Page",
                    url = profile.lastUrl.ifBlank { "https://www.wikipedia.org" },
                    isSelected = true
                )
            )
        }
        logSecurity(profile.id, "ISOLATION", "SUCCESS", "Saved virtual profile '${profile.name}' (${profile.deviceModel}).")
    }

    suspend fun duplicateProfile(source: BrowserProfileEntity): BrowserProfileEntity {
        val newId = "prof_${UUID.randomUUID().toString().take(8)}"
        val copy = source.copy(
            id = newId,
            profileKey = "${source.profileKey}_copy_${System.currentTimeMillis() % 10000}",
            name = "${source.name} (Copy)",
            isActive = false,
            createdAt = System.currentTimeMillis(),
            lastActiveAt = System.currentTimeMillis()
        )
        saveProfile(copy)
        return copy
    }

    suspend fun deleteProfile(profile: BrowserProfileEntity) {
        db.tabDao().clearForProfile(profile.id)
        db.bookmarkDao().clearForProfile(profile.id)
        db.historyDao().clearForProfile(profile.id)
        db.downloadDao().clearForProfile(profile.id)
        db.profileDao().deleteById(profile.id)
        // Remove app-internal files belonging to this profile
        runCatching { File(context.filesDir, "profiles/${profile.id}").deleteRecursively() }
        logSecurity(null, "ISOLATION", "WARN", "Deleted profile '${profile.name}' and wiped its isolated local files.")
    }

    suspend fun activateProfile(profileId: String) {
        db.profileDao().setActiveProfile(profileId)
        preferences.setActiveProfileId(profileId)
    }

    suspend fun toggleProfileLock(profile: BrowserProfileEntity) {
        val target = !profile.isLocked
        db.profileDao().setLocked(profile.id, target)
        logSecurity(
            profile.id,
            "PRIVACY",
            "INFO",
            if (target) "Locked profile '${profile.name}'." else "Unlocked profile '${profile.name}'."
        )
    }

    // Export profile config (NEVER includes proxy passwords or vault secrets!)
    suspend fun exportProfileJson(profile: BrowserProfileEntity): String = withContext(Dispatchers.IO) {
        val proxy = profile.proxyId?.let { db.proxyDao().getById(it) }
        val json = JSONObject().apply {
            put("schemaVersion", 1)
            put("product", "KS_Work_PRO")
            put("exportedAt", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("name", profile.name)
                put("groupName", profile.groupName)
                put("manufacturer", profile.manufacturer)
                put("deviceModel", profile.deviceModel)
                put("osCompatibilityTarget", profile.osCompatibilityTarget)
                put("browserEngine", profile.browserEngine)
                put("browserVersion", profile.browserVersion)
                put("viewportWidth", profile.viewportWidth)
                put("viewportHeight", profile.viewportHeight)
                put("screenDensity", profile.screenDensity)
                put("orientation", profile.orientation)
                put("touchEnabled", profile.touchEnabled)
                put("colorScheme", profile.colorScheme)
                put("language", profile.language)
                put("locale", profile.locale)
                put("timeZone", profile.timeZone)
                put("reducedMotion", profile.reducedMotion)
                put("networkProfile", profile.networkProfile)
                put("trackerProtection", profile.trackerProtection)
                put("adBlocking", profile.adBlocking)
                put("httpsOnly", profile.httpsOnly)
                put("blockThirdPartyCookies", profile.blockThirdPartyCookies)
                put("notes", profile.notes)
            })
            if (proxy != null) {
                put("proxyReference", JSONObject().apply {
                    put("name", proxy.name)
                    put("protocol", proxy.protocol)
                    put("host", proxy.host)
                    put("port", proxy.port)
                    put("authEnabled", proxy.authEnabled)
                    put("hasEncryptedPassword", proxy.encryptedPassword.isNotBlank())
                    // Explicitly excluded: username/password secrets
                })
            }
        }
        json.toString(2)
    }

    suspend fun importProfileJson(rawJson: String): Result<BrowserProfileEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            val p = root.optJSONObject("profile") ?: root
            val mfr = p.optString("manufacturer", "Google Pixel")
            val model = p.optString("deviceModel", "Pixel 9 Pro")
            val id = "prof_${UUID.randomUUID().toString().take(8)}"
            val version = EngineCatalog.inspectRuntime(context).webViewVersionName.takeIf { it != "Unavailable" } ?: "134.0.6998"
            val preset = DeviceCatalog.find(mfr, model)
            val entity = BrowserProfileEntity(
                id = id,
                profileKey = "imported_${System.currentTimeMillis()}",
                name = p.optString("name", "Imported Profile").take(48),
                groupName = p.optString("groupName", "Imported"),
                manufacturer = mfr,
                deviceModel = model,
                osCompatibilityTarget = p.optString("osCompatibilityTarget", preset?.osCompatibilityTarget ?: "Android 15"),
                browserEngine = p.optString("browserEngine", BrowserEngineMode.CHROMIUM.code),
                browserVersion = p.optString("browserVersion", version),
                viewportWidth = p.optInt("viewportWidth", preset?.viewportWidthDp ?: 412),
                viewportHeight = p.optInt("viewportHeight", preset?.viewportHeightDp ?: 915),
                screenDensity = p.optDouble("screenDensity", preset?.pixelRatio?.toDouble() ?: 3.0).toFloat(),
                orientation = p.optString("orientation", "Portrait"),
                touchEnabled = p.optBoolean("touchEnabled", true),
                colorScheme = p.optString("colorScheme", "Dark"),
                language = p.optString("language", "en-US"),
                locale = p.optString("locale", "en_US"),
                timeZone = p.optString("timeZone", "UTC"),
                reducedMotion = p.optBoolean("reducedMotion", false),
                networkProfile = p.optString("networkProfile", "Wi-Fi (Standard)"),
                trackerProtection = p.optBoolean("trackerProtection", true),
                adBlocking = p.optBoolean("adBlocking", true),
                httpsOnly = p.optBoolean("httpsOnly", true),
                blockThirdPartyCookies = p.optBoolean("blockThirdPartyCookies", true),
                notes = p.optString("notes", "Imported configuration (proxy passwords never transferred)."),
                userAgentOverride = preset?.buildUserAgent(version) ?: ""
            )
            saveProfile(entity)
            logSecurity(entity.id, "BACKUP", "SUCCESS", "Imported profile '${entity.name}'.")
            entity
        }
    }

    suspend fun createWorkspaceBackup(label: String, profileList: List<BrowserProfileEntity>): CloudBackupEntity =
        withContext(Dispatchers.IO) {
            val arr = JSONArray()
            profileList.forEach { arr.put(JSONObject(exportProfileJson(it))) }
            val payload = JSONObject().apply {
                put("product", "KS_Work_PRO")
                put("label", label)
                put("createdAt", System.currentTimeMillis())
                put("secretsIncluded", false)
                put("profiles", arr)
            }.toString()

            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val file = File(dir, "backup_${System.currentTimeMillis()}.json")
            file.writeText(payload)

            val record = CloudBackupEntity(
                id = "bkp_${UUID.randomUUID().toString().take(8)}",
                label = label.ifBlank { "Local Phone Backup" },
                profileCount = profileList.size,
                sizeBytes = file.length(),
                localPath = file.absolutePath,
                includesSecrets = false,
                destination = "Phone Storage Only (No Cloud)"
            )
            db.cloudBackupDao().insert(record)
            logSecurity(null, "BACKUP", "SUCCESS", "Saved local phone backup '${record.label}' (${record.profileCount} profiles, passwords excluded).")
            record
        }

    // Proxies
    suspend fun saveProxy(
        id: String?,
        name: String,
        protocol: String,
        host: String,
        port: Int,
        authEnabled: Boolean,
        username: String,
        plainPassword: String?,
        existingEncryptedPassword: String = ""
    ): ProxyConfigEntity {
        val encrypted = when {
            !authEnabled -> ""
            !plainPassword.isNullOrBlank() -> KeystoreCrypto.encrypt(plainPassword)
            else -> existingEncryptedPassword
        }
        val entity = ProxyConfigEntity(
            id = id ?: "prx_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "$protocol Proxy" },
            protocol = protocol.uppercase(),
            host = host.trim(),
            port = port,
            authEnabled = authEnabled,
            username = username.trim(),
            encryptedPassword = encrypted
        )
        db.proxyDao().upsert(entity)
        logSecurity(null, "PROXY", "INFO", "Saved ${entity.protocol} proxy '${entity.name}' (credentials Keystore-encrypted).")
        return entity
    }

    suspend fun deleteProxy(id: String) {
        db.proxyDao().deleteById(id)
        logSecurity(null, "PROXY", "WARN", "Deleted proxy configuration.")
    }

    suspend fun runProxyTest(proxy: ProxyConfigEntity): ProxyTestResult {
        val result = ProxyTester.testProxy(proxy)
        val updated = proxy.copy(
            status = result.status,
            lastIp = result.detectedIp,
            country = result.country,
            city = result.city,
            isp = result.isp,
            asn = result.asn,
            ipv4Supported = result.ipv4Supported,
            ipv6Supported = result.ipv6Supported,
            latencyMs = result.latencyMs,
            stabilityPct = result.stabilityPct,
            qualityScore = result.qualityScore,
            dnsLeakStatus = result.dnsLeakStatus,
            webrtcStatus = result.webrtcStatus,
            lastTestedAt = System.currentTimeMillis()
        )
        db.proxyDao().upsert(updated)
        logSecurity(
            null,
            "PROXY",
            if (result.status == "Connected") "SUCCESS" else "ERROR",
            "Proxy '${proxy.name}': ${result.status} (${result.latencyMs}ms, score ${result.qualityScore}/100)."
        )
        return result
    }

    // Tabs, Bookmarks, Notes, History, Downloads
    suspend fun openTab(profileId: String, url: String, title: String = "New Tab", group: String = "General"): BrowserTabEntity {
        val tab = BrowserTabEntity(
            id = "tab_${UUID.randomUUID().toString().take(8)}",
            profileId = profileId,
            groupName = group,
            title = title,
            url = url,
            isSelected = true
        )
        db.tabDao().upsert(tab)
        db.tabDao().selectTab(profileId, tab.id)
        return tab
    }

    suspend fun selectTab(profileId: String, tabId: String) = db.tabDao().selectTab(profileId, tabId)

    suspend fun updateTab(tab: BrowserTabEntity) = db.tabDao().upsert(tab.copy(updatedAt = System.currentTimeMillis()))

    suspend fun closeTab(tabId: String) = db.tabDao().deleteById(tabId)

    suspend fun updateLastUrl(profileId: String, url: String) = db.profileDao().updateLastUrl(profileId, url)

    suspend fun addBookmark(profileId: String, title: String, url: String, folder: String = "Bookmarks", speedDial: Boolean = false) {
        db.bookmarkDao().upsert(
            BookmarkEntity(
                id = "bm_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                title = title.ifBlank { url },
                url = url,
                folder = folder,
                isSpeedDial = speedDial
            )
        )
    }

    suspend fun deleteBookmark(id: String) = db.bookmarkDao().deleteById(id)

    suspend fun saveNote(profileId: String, url: String, content: String) {
        val domain = runCatching { android.net.Uri.parse(url).host ?: url }.getOrDefault(url)
        db.noteDao().upsert(
            WebsiteNoteEntity(
                id = "note_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                url = url,
                domain = domain,
                content = content.trim()
            )
        )
    }

    suspend fun deleteNote(id: String) = db.noteDao().deleteById(id)

    suspend fun recordHistory(profileId: String, title: String, url: String) {
        if (url.isBlank() || url.startsWith("about:")) return
        db.historyDao().insert(
            BrowsingHistoryEntity(
                id = "his_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun clearHistory(profileId: String) = db.historyDao().clearForProfile(profileId)

    suspend fun saveDownload(item: DownloadItemEntity) = db.downloadDao().upsert(item)

    suspend fun deleteDownload(item: DownloadItemEntity) {
        runCatching { File(item.localPath).delete() }
        db.downloadDao().deleteById(item.id)
    }

    // Vault (Keystore encrypted)
    suspend fun saveVaultEntry(profileId: String?, siteLabel: String, domain: String, username: String, plainPassword: String) {
        db.vaultDao().upsert(
            VaultEntryEntity(
                id = "vlt_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                siteLabel = siteLabel.trim(),
                domain = domain.trim(),
                username = username.trim(),
                encryptedPassword = KeystoreCrypto.encrypt(plainPassword)
            )
        )
        logSecurity(profileId, "PRIVACY", "SUCCESS", "Stored encrypted credential for '${siteLabel.trim()}'.")
    }

    suspend fun deleteVaultEntry(id: String) = db.vaultDao().deleteById(id)

    // API Integrations
    suspend fun updateApiIntegration(
        existing: ApiIntegrationEntity,
        plainApiKey: String?,
        enabled: Boolean,
        consent: Boolean
    ) {
        val encrypted = when {
            !plainApiKey.isNullOrBlank() -> KeystoreCrypto.encrypt(plainApiKey)
            else -> existing.encryptedApiKey
        }
        val status = when {
            !enabled -> "Disabled"
            !consent -> "Consent required"
            encrypted.isNotBlank() || existing.providerId == "cloudflare_dns" -> "Configured (Encrypted)"
            else -> "Awaiting API key"
        }
        db.apiIntegrationDao().upsert(
            existing.copy(
                encryptedApiKey = encrypted,
                isEnabled = enabled,
                consentGranted = consent,
                status = status,
                lastCheckedAt = System.currentTimeMillis()
            )
        )
        logSecurity(null, "PRIVACY", "INFO", "Updated integration '${existing.displayName}': $status.")
    }

    suspend fun logSecurity(profileId: String? = null, category: String, severity: String, message: String) {
        db.securityLogDao().insert(
            SecurityLogEntity(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                category = category,
                severity = severity,
                message = message
            )
        )
    }

    suspend fun clearSecurityLogs() = db.securityLogDao().clearAll()
}
