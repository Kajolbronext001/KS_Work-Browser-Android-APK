package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.BrowserProfileEntity
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.KsBottomNavigationBar
import com.example.ui.components.KsNavigationRail
import com.example.ui.components.WorkspaceMenuSheet
import com.example.ui.screens.*
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.KsWorkProTheme
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.AppRoute
import com.example.viewmodel.KsWorkViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        setContent {
            KsWorkProTheme {
                KsWorkProApp()
            }
        }
    }
}

@Composable
fun KsWorkProApp(
    viewModel: KsWorkViewModel = viewModel()
) {
    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val runtimeStatus by viewModel.runtimeStatus.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()
    val tabs by viewModel.activeTabs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.activeBookmarks.collectAsStateWithLifecycle()
    val notes by viewModel.activeNotes.collectAsStateWithLifecycle()
    val history by viewModel.activeHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val securityLogs by viewModel.securityLogs.collectAsStateWithLifecycle()
    val vaultEntries by viewModel.vaultEntries.collectAsStateWithLifecycle()
    val apiIntegrations by viewModel.apiIntegrations.collectAsStateWithLifecycle()
    val backups by viewModel.cloudBackups.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val testingProxyId by viewModel.testingProxyId.collectAsStateWithLifecycle()
    val directIpResult by viewModel.directIpResult.collectAsStateWithLifecycle()
    val isCheckingDirectIp by viewModel.isCheckingDirectIp.collectAsStateWithLifecycle()
    val lastExportedJson by viewModel.lastExportedJson.collectAsStateWithLifecycle()
    val proxyApplyStatus by viewModel.proxyApplyStatus.collectAsStateWithLifecycle()
    val preselectedPreset by viewModel.preselectedPreset.collectAsStateWithLifecycle()
    val perfMetrics by viewModel.perfMetrics.collectAsStateWithLifecycle()
    val liveFps by viewModel.liveFps.collectAsStateWithLifecycle()
    val consoleLogs by viewModel.consoleLogs.collectAsStateWithLifecycle()

    var showWorkspaceMenu by remember { mutableStateOf(false) }
    var showWizard by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<BrowserProfileEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    // Return to Dashboard when pressing back on secondary routes
    BackHandler(enabled = currentRoute != AppRoute.DASHBOARD) {
        viewModel.navigate(AppRoute.DASHBOARD)
    }

    AtmosphericBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    KsNavigationRail(
                        currentRoute = currentRoute,
                        onNavigate = { viewModel.navigate(it) }
                    )
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = if (useRail) WindowInsets.safeDrawing else WindowInsets.statusBars,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = NavySurfaceElevated,
                                contentColor = TextPrimary,
                                actionColor = CyanPulse
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            KsBottomNavigationBar(
                                currentRoute = currentRoute,
                                onNavigate = { viewModel.navigate(it) },
                                onOpenWorkspaceMenu = { showWorkspaceMenu = true }
                            )
                        }
                    }
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = currentRoute,
                        label = "routeTransition",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) { route ->
                        when (route) {
                            AppRoute.DASHBOARD -> DashboardScreen(
                                profiles = profiles,
                                activeProfile = activeProfile,
                                proxies = proxies,
                                logs = securityLogs,
                                runtimeStatus = runtimeStatus,
                                preferences = preferences,
                                perfMetrics = perfMetrics,
                                liveFps = liveFps,
                                onOptimizeRam = { viewModel.optimizeRamAndCache() },
                                onNavigate = { viewModel.navigate(it) },
                                onLaunchProfile = { viewModel.launchProfileInBrowser(it) },
                                onOpenNewProfileWizard = {
                                    editingProfile = null
                                    viewModel.clearPreselectedPreset()
                                    showWizard = true
                                }
                            )
                            AppRoute.PROFILES -> ProfilesScreen(
                                profiles = profiles,
                                proxies = proxies,
                                exportedJson = lastExportedJson,
                                onClearExportedJson = { viewModel.clearExportedJson() },
                                onCreateNew = {
                                    editingProfile = null
                                    viewModel.clearPreselectedPreset()
                                    showWizard = true
                                },
                                onEdit = {
                                    editingProfile = it
                                    showWizard = true
                                },
                                onLaunch = { viewModel.launchProfileInBrowser(it) },
                                onDuplicate = { viewModel.duplicateProfile(it) },
                                onDelete = { viewModel.deleteProfile(it) },
                                onToggleLock = { viewModel.toggleProfileLock(it) },
                                onExport = { viewModel.exportProfile(it) },
                                onImportJson = { viewModel.importProfile(it) },
                                onClearSession = { viewModel.clearProfileSessionData(it) }
                            )
                            AppRoute.PRESETS -> DevicePresetsScreen(
                                onUsePresetForNewProfile = { preset ->
                                    editingProfile = null
                                    viewModel.setPreselectedPreset(preset.manufacturer, preset.model)
                                    showWizard = true
                                }
                            )
                            AppRoute.BROWSER -> BrowserScreen(
                                activeProfile = activeProfile,
                                allProfiles = profiles,
                                tabs = tabs,
                                bookmarks = bookmarks,
                                notes = notes,
                                history = history,
                                consoleLogs = consoleLogs,
                                liveFps = liveFps,
                                runtimeStatus = runtimeStatus,
                                proxyApplyStatus = proxyApplyStatus,
                                preferences = preferences,
                                onSwitchProfile = { viewModel.launchProfileInBrowser(it, navigateToBrowser = false) },
                                onNewTab = { url, title, group ->
                                    activeProfile?.let { viewModel.openNewTab(it.id, url, title, group) }
                                },
                                onSelectTab = { tabId ->
                                    activeProfile?.let { viewModel.selectTab(it.id, tabId) }
                                },
                                onUpdateTab = { viewModel.updateTab(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onRecordVisit = { prof, title, url -> viewModel.recordPageVisit(prof, title, url) },
                                onToggleDesktopMode = { viewModel.toggleProfileDesktopMode(it) },
                                onTogglePrivateMode = { viewModel.toggleProfilePrivateMode(it) },
                                onAddBookmark = { title, url, sd ->
                                    activeProfile?.let { viewModel.addBookmark(it.id, title, url, sd) }
                                },
                                onDeleteBookmark = { viewModel.deleteBookmark(it) },
                                onSaveNote = { url, content ->
                                    activeProfile?.let { viewModel.saveNote(it.id, url, content) }
                                },
                                onDeleteNote = { viewModel.deleteNote(it) },
                                onConsoleLog = { lvl, msg, src, ln -> viewModel.recordConsoleLog(lvl, msg, src, ln) },
                                onClearConsoleLogs = { viewModel.clearConsoleLogs() },
                                onOptimizeRam = { viewModel.optimizeRamAndCache() },
                                onDownloadRequested = { url, mime, disp ->
                                    activeProfile?.let { viewModel.triggerDownload(it.id, url, mime, disp) }
                                },
                                onSaveCapture = { name, path, size ->
                                    activeProfile?.let { viewModel.savePageCaptureRecord(it.id, name, path, size) }
                                },
                                onShowMessage = { viewModel.showMessage(it) }
                            )
                            AppRoute.PROXIES -> ProxyManagerScreen(
                                proxies = proxies,
                                testingProxyId = testingProxyId,
                                directIpResult = directIpResult,
                                isCheckingDirectIp = isCheckingDirectIp,
                                onSaveProxy = { id, name, proto, host, port, auth, user, pass, enc ->
                                    viewModel.saveProxy(id, name, proto, host, port, auth, user, pass, enc)
                                },
                                onDeleteProxy = { viewModel.deleteProxy(it) },
                                onTestProxy = { viewModel.testProxy(it) },
                                onCheckDirectIp = { viewModel.checkDirectNetworkIp() }
                            )
                            AppRoute.PRIVACY -> PrivacyCenterScreen(
                                preferences = preferences,
                                activeProfile = activeProfile,
                                runtimeStatus = runtimeStatus,
                                vaultEntries = vaultEntries,
                                securityLogs = securityLogs,
                                onUpdatePrivacy = { h, t, a, sb, dns, rtc, tc ->
                                    viewModel.updateGlobalPrivacy(h, t, a, sb, dns, rtc, tc)
                                },
                                onClearActiveSession = { viewModel.clearProfileSessionData(it) },
                                onSaveVaultEntry = { pid, label, dom, user, pass ->
                                    viewModel.saveVaultEntry(pid, label, dom, user, pass)
                                },
                                onDeleteVaultEntry = { viewModel.deleteVaultEntry(it) },
                                onClearLogs = { viewModel.clearLogs() }
                            )
                            AppRoute.DOWNLOADS -> DownloadsScreen(
                                downloads = downloads,
                                profiles = profiles,
                                onDeleteDownload = { viewModel.deleteDownload(it) },
                                onOpenBrowser = { viewModel.navigate(AppRoute.BROWSER) }
                            )
                            AppRoute.SETTINGS -> SettingsScreen(
                                runtimeStatus = runtimeStatus,
                                preferences = preferences,
                                perfMetrics = perfMetrics,
                                liveFps = liveFps,
                                apiIntegrations = apiIntegrations,
                                backups = backups,
                                onUpdatePerformancePrefs = { fps, ram, hw, badge ->
                                    viewModel.updatePerformancePrefs(fps, ram, hw, badge)
                                },
                                onOptimizeRam = { viewModel.optimizeRamAndCache() },
                                onUpdateApiIntegration = { api, key, en, consent ->
                                    viewModel.updateApiIntegration(api, key, en, consent)
                                },
                                onCreateBackup = { viewModel.createBackup(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWorkspaceMenu) {
        WorkspaceMenuSheet(
            currentRoute = currentRoute,
            onNavigate = { viewModel.navigate(it) },
            onDismiss = { showWorkspaceMenu = false }
        )
    }

    if (showWizard) {
        ProfileWizardSheet(
            editingProfile = editingProfile,
            preselectedPreset = preselectedPreset,
            proxies = proxies,
            runtimeStatus = runtimeStatus,
            onSave = { viewModel.saveProfile(it) },
            onDismiss = { showWizard = false }
        )
    }
}
