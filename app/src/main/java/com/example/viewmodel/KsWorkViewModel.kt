package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.KsWorkApplication
import com.example.data.catalog.EngineCatalog
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.*
import com.example.data.network.BrowserManager
import com.example.data.network.DownloadManagerHelper
import com.example.data.network.ProxyTestResult
import com.example.data.network.ProxyTester
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppRoute(val route: String, val label: String) {
    DASHBOARD("dashboard", "Dashboard"),
    PROFILES("profiles", "Profiles"),
    BROWSER("browser", "Browser"),
    PROXIES("proxies", "Proxies"),
    PRESETS("presets", "Presets"),
    PRIVACY("privacy", "Privacy"),
    DOWNLOADS("downloads", "Downloads"),
    SETTINGS("settings", "Settings")
}

data class DiagnosticSnapshot(
    val userAgent: String = "",
    val platform: String = "",
    val language: String = "",
    val languages: String = "",
    val timezone: String = "",
    val viewport: String = "",
    val touchPoints: Int = 0,
    val uaData: String = "",
    val canvas: String = "",
    val webgl: String = "",
    val webgpu: String = "",
    val fonts: String = "",
    val audio: String = "",
    val media: String = "",
    val storage: String = "",
    val cookiesEnabled: Boolean = true,
    val jsVersion: String = ""
)

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString().take(8),
    val level: String, // LOG, WARN, ERROR
    val message: String,
    val source: String,
    val line: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class KsWorkViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KsWorkApplication
    val repository = app.repository
    val perfMonitor = SystemPerformanceMonitor(application)

    private val _perfMetrics = MutableStateFlow(perfMonitor.sampleMemoryAndStorage())
    val perfMetrics: StateFlow<PerformanceMetrics> = _perfMetrics.asStateFlow()

    val liveFps: StateFlow<Int> = perfMonitor.liveFps

    private val _consoleLogs = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())
    val consoleLogs: StateFlow<List<ConsoleLogEntry>> = _consoleLogs.asStateFlow()

    private val _currentRoute = MutableStateFlow(AppRoute.DASHBOARD)
    val currentRoute: StateFlow<AppRoute> = _currentRoute.asStateFlow()

    private val _runtimeStatus = MutableStateFlow(EngineCatalog.inspectRuntime(application))
    val runtimeStatus: StateFlow<RuntimeEngineStatus> = _runtimeStatus.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _testingProxyId = MutableStateFlow<String?>(null)
    val testingProxyId: StateFlow<String?> = _testingProxyId.asStateFlow()

    private val _directIpResult = MutableStateFlow<ProxyTestResult?>(null)
    val directIpResult: StateFlow<ProxyTestResult?> = _directIpResult.asStateFlow()

    private val _isCheckingDirectIp = MutableStateFlow(false)
    val isCheckingDirectIp: StateFlow<Boolean> = _isCheckingDirectIp.asStateFlow()

    private val _lastExportedJson = MutableStateFlow<String?>(null)
    val lastExportedJson: StateFlow<String?> = _lastExportedJson.asStateFlow()

    private val _proxyApplyStatus = MutableStateFlow("Direct connection")
    val proxyApplyStatus: StateFlow<String> = _proxyApplyStatus.asStateFlow()

    val preferences: StateFlow<AppPreferences> = repository.preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val profiles: StateFlow<List<BrowserProfileEntity>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proxies: StateFlow<List<ProxyConfigEntity>> = repository.proxies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItemEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityLogs: StateFlow<List<SecurityLogEntity>> = repository.securityLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultEntries: StateFlow<List<VaultEntryEntity>> = repository.vaultEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val apiIntegrations: StateFlow<List<ApiIntegrationEntity>> = repository.apiIntegrations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudBackups: StateFlow<List<CloudBackupEntity>> = repository.cloudBackups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<BrowserProfileEntity?> = combine(profiles, preferences) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeProfileId }
            ?: list.firstOrNull { it.isActive }
            ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTabs: StateFlow<List<BrowserTabEntity>> = activeProfile
        .flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else repository.tabsForProfile(profile.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeBookmarks: StateFlow<List<BookmarkEntity>> = activeProfile
        .flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else repository.bookmarksForProfile(profile.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeNotes: StateFlow<List<WebsiteNoteEntity>> = activeProfile
        .flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else repository.notesForProfile(profile.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeHistory: StateFlow<List<BrowsingHistoryEntity>> = activeProfile
        .flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else repository.historyForProfile(profile.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _preselectedPreset = MutableStateFlow<Pair<String, String>?>(null)
    val preselectedPreset: StateFlow<Pair<String, String>?> = _preselectedPreset.asStateFlow()

    init {
        perfMonitor.startFpsMonitor()
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            _runtimeStatus.value = EngineCatalog.inspectRuntime(app)
        }
        viewModelScope.launch {
            while (true) {
                _perfMetrics.value = perfMonitor.sampleMemoryAndStorage()
                kotlinx.coroutines.delay(2000L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        perfMonitor.stopFpsMonitor()
    }

    fun optimizeRamAndCache() {
        viewModelScope.launch {
            val freedBytes = perfMonitor.trimCacheAndMemory()
            _perfMetrics.value = perfMonitor.sampleMemoryAndStorage()
            val freedMb = freedBytes / (1024f * 1024f)
            repository.logSecurity(null, "ENGINE", "SUCCESS", "RAM Boost completed (freed ${"%.1f".format(freedMb)} MB cache).")
            showMessage("RAM Boosted • Freed ${"%.1f".format(freedMb)} MB cache")
        }
    }

    fun recordConsoleLog(level: String, message: String, source: String, line: Int) {
        val current = _consoleLogs.value
        val next = (listOf(ConsoleLogEntry(level = level, message = message, source = source, line = line)) + current).take(80)
        _consoleLogs.value = next
    }

    fun clearConsoleLogs() {
        _consoleLogs.value = emptyList()
    }

    fun updatePerformancePrefs(
        fpsTargetMode: String? = null,
        ramMode: String? = null,
        hardwareAccelEnabled: Boolean? = null,
        showFpsBadge: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.preferences.updatePerformancePrefs(
                fpsTargetMode, ramMode, hardwareAccelEnabled, showFpsBadge
            )
            showMessage("Performance engine updated")
        }
    }

    fun navigate(route: AppRoute) {
        _currentRoute.value = route
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun clearMessage() {
        _statusBanner.value = null
    }

    fun setPreselectedPreset(manufacturer: String, model: String) {
        _preselectedPreset.value = manufacturer to model
    }

    fun clearPreselectedPreset() {
        _preselectedPreset.value = null
    }

    fun launchProfileInBrowser(profile: BrowserProfileEntity, navigateToBrowser: Boolean = true) {
        viewModelScope.launch {
            repository.activateProfile(profile.id)
            val boundProxy = profile.proxyId?.let { pid -> proxies.value.firstOrNull { it.id == pid } }
            BrowserManager.applyProxyOverride(boundProxy) { ok, msg ->
                _proxyApplyStatus.value = if (ok) msg else "Proxy unavailable: $msg"
            }
            if (navigateToBrowser) _currentRoute.value = AppRoute.BROWSER
            showMessage("Active profile: ${profile.name}")
        }
    }

    fun saveProfile(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            repository.activateProfile(profile.id)
            showMessage("Saved profile '${profile.name}'")
        }
    }

    fun duplicateProfile(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            val copy = repository.duplicateProfile(profile)
            showMessage("Duplicated as '${copy.name}'")
        }
    }

    fun deleteProfile(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
            showMessage("Deleted '${profile.name}' and isolated storage")
        }
    }

    fun toggleProfileLock(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            repository.toggleProfileLock(profile)
        }
    }

    fun exportProfile(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            _lastExportedJson.value = repository.exportProfileJson(profile)
            repository.logSecurity(profile.id, "BACKUP", "INFO", "Exported config JSON for '${profile.name}' (passwords stripped).")
        }
    }

    fun clearExportedJson() {
        _lastExportedJson.value = null
    }

    fun importProfile(rawJson: String) {
        viewModelScope.launch {
            repository.importProfileJson(rawJson)
                .onSuccess { showMessage("Imported '${it.name}'") }
                .onFailure { showMessage("Import failed: ${it.message ?: "Invalid JSON"}") }
        }
    }

    fun toggleProfileDesktopMode(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(desktopMode = !profile.desktopMode))
        }
    }

    fun toggleProfilePrivateMode(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(privateBrowsing = !profile.privateBrowsing))
        }
    }

    fun clearProfileSessionData(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            val isolatedCleared = BrowserManager.clearProfileStorage(profile)
            repository.clearHistory(profile.id)
            repository.logSecurity(
                profile.id,
                "PRIVACY",
                "SUCCESS",
                if (isolatedCleared) "Wiped isolated cookies, cache, storage & history for '${profile.name}'."
                else "Wiped shared WebView cookies, cache & history for '${profile.name}'."
            )
            showMessage("Session data cleared for ${profile.name}")
        }
    }

    // Proxies
    fun saveProxy(
        id: String?,
        name: String,
        protocol: String,
        host: String,
        port: Int,
        authEnabled: Boolean,
        username: String,
        plainPassword: String?,
        existingEncryptedPassword: String = ""
    ) {
        viewModelScope.launch {
            repository.saveProxy(id, name, protocol, host, port, authEnabled, username, plainPassword, existingEncryptedPassword)
            showMessage("Saved $protocol proxy '$name'")
        }
    }

    fun deleteProxy(id: String) {
        viewModelScope.launch {
            repository.deleteProxy(id)
            showMessage("Proxy deleted")
        }
    }

    fun testProxy(proxy: ProxyConfigEntity) {
        if (_testingProxyId.value != null) return
        viewModelScope.launch {
            _testingProxyId.value = proxy.id
            val result = repository.runProxyTest(proxy)
            _testingProxyId.value = null
            showMessage("${proxy.name}: ${result.status} (${result.qualityScore}/100)")
        }
    }

    fun checkDirectNetworkIp() {
        if (_isCheckingDirectIp.value) return
        viewModelScope.launch {
            _isCheckingDirectIp.value = true
            _directIpResult.value = ProxyTester.checkDirectIp()
            _isCheckingDirectIp.value = false
        }
    }

    // Tabs, Bookmarks, Notes, History
    fun openNewTab(profileId: String, url: String = "https://www.wikipedia.org", title: String = "New Tab", group: String = "General") {
        viewModelScope.launch {
            repository.openTab(profileId, url, title, group)
        }
    }

    fun selectTab(profileId: String, tabId: String) {
        viewModelScope.launch {
            repository.selectTab(profileId, tabId)
        }
    }

    fun updateTab(tab: BrowserTabEntity) {
        viewModelScope.launch {
            repository.updateTab(tab)
        }
    }

    fun closeTab(tabId: String) {
        viewModelScope.launch {
            repository.closeTab(tabId)
        }
    }

    fun recordPageVisit(profile: BrowserProfileEntity, title: String, url: String) {
        viewModelScope.launch {
            repository.updateLastUrl(profile.id, url)
            if (!profile.privateBrowsing) {
                repository.recordHistory(profile.id, title, url)
            }
        }
    }

    fun addBookmark(profileId: String, title: String, url: String, speedDial: Boolean = true) {
        viewModelScope.launch {
            repository.addBookmark(profileId, title, url, if (speedDial) "Speed Dial" else "Bookmarks", speedDial)
            showMessage("Bookmarked '$title'")
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun saveNote(profileId: String, url: String, content: String) {
        viewModelScope.launch {
            repository.saveNote(profileId, url, content)
            showMessage("Website note saved")
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun triggerDownload(profileId: String, url: String, mimeType: String?, contentDisposition: String?) {
        viewModelScope.launch {
            val pendingId = "dl_${UUID.randomUUID().toString().take(8)}"
            val initialName = url.substringAfterLast("/").substringBefore("?").ifBlank { "download" }
            repository.saveDownload(
                DownloadItemEntity(
                    id = pendingId,
                    profileId = profileId,
                    fileName = initialName,
                    sourceUrl = url,
                    localPath = "",
                    mimeType = mimeType ?: "application/octet-stream",
                    itemType = "DOWNLOAD",
                    status = "Downloading"
                )
            )
            DownloadManagerHelper.downloadFile(app, profileId, url, mimeType, contentDisposition)
                .onSuccess { (fileName, file, size) ->
                    repository.saveDownload(
                        DownloadItemEntity(
                            id = pendingId,
                            profileId = profileId,
                            fileName = fileName,
                            sourceUrl = url,
                            localPath = file.absolutePath,
                            mimeType = mimeType ?: "application/octet-stream",
                            itemType = "DOWNLOAD",
                            sizeBytes = size,
                            status = "Completed"
                        )
                    )
                    showMessage("Downloaded $fileName")
                }
                .onFailure { err ->
                    repository.saveDownload(
                        DownloadItemEntity(
                            id = pendingId,
                            profileId = profileId,
                            fileName = initialName,
                            sourceUrl = url,
                            localPath = "",
                            mimeType = mimeType ?: "application/octet-stream",
                            itemType = "DOWNLOAD",
                            status = "Failed"
                        )
                    )
                    showMessage("Download failed: ${err.message}")
                }
        }
    }

    fun savePageCaptureRecord(profileId: String, fileName: String, path: String, sizeBytes: Long) {
        viewModelScope.launch {
            repository.saveDownload(
                DownloadItemEntity(
                    id = "cap_${UUID.randomUUID().toString().take(8)}",
                    profileId = profileId,
                    fileName = fileName,
                    sourceUrl = "local://capture",
                    localPath = path,
                    mimeType = "image/png",
                    itemType = "CAPTURE",
                    sizeBytes = sizeBytes,
                    status = "Completed"
                )
            )
            showMessage("Page capture saved: $fileName")
        }
    }

    fun deleteDownload(item: DownloadItemEntity) {
        viewModelScope.launch {
            repository.deleteDownload(item)
            showMessage("Removed ${item.fileName}")
        }
    }

    // Privacy, Vault, API Integrations, Backups
    fun updateGlobalPrivacy(
        httpsOnly: Boolean? = null,
        trackerBlock: Boolean? = null,
        adBlock: Boolean? = null,
        safeBrowsing: Boolean? = null,
        secureDns: String? = null,
        webrtcPolicy: String? = null,
        telemetryConsent: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.preferences.updateGlobalPrivacy(
                httpsOnly, trackerBlock, adBlock, safeBrowsing, secureDns, webrtcPolicy, telemetryConsent
            )
        }
    }

    fun saveVaultEntry(profileId: String?, siteLabel: String, domain: String, username: String, password: String) {
        viewModelScope.launch {
            repository.saveVaultEntry(profileId, siteLabel, domain, username, password)
            showMessage("Saved encrypted credential")
        }
    }

    fun deleteVaultEntry(id: String) {
        viewModelScope.launch { repository.deleteVaultEntry(id) }
    }

    fun updateApiIntegration(existing: ApiIntegrationEntity, apiKey: String?, enabled: Boolean, consent: Boolean) {
        viewModelScope.launch {
            repository.updateApiIntegration(existing, apiKey, enabled, consent)
            showMessage("Updated ${existing.displayName}")
        }
    }

    fun createBackup(label: String) {
        viewModelScope.launch {
            repository.createWorkspaceBackup(label, profiles.value)
            showMessage("Backup created (secrets excluded)")
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearSecurityLogs()
            showMessage("Security logs cleared")
        }
    }
}
