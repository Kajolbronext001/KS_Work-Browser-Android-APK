package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.catalog.BrowserEngineMode
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.*
import com.example.data.network.BrowserManager
import com.example.ui.components.DisclosureNoticeCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.viewmodel.ConsoleLogEntry
import com.example.viewmodel.DiagnosticSnapshot
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    activeProfile: BrowserProfileEntity?,
    allProfiles: List<BrowserProfileEntity>,
    tabs: List<BrowserTabEntity>,
    bookmarks: List<BookmarkEntity>,
    notes: List<WebsiteNoteEntity>,
    history: List<BrowsingHistoryEntity>,
    consoleLogs: List<ConsoleLogEntry>,
    liveFps: Int,
    runtimeStatus: RuntimeEngineStatus,
    proxyApplyStatus: String,
    preferences: AppPreferences,
    onSwitchProfile: (BrowserProfileEntity) -> Unit,
    onNewTab: (url: String, title: String, group: String) -> Unit,
    onSelectTab: (String) -> Unit,
    onUpdateTab: (BrowserTabEntity) -> Unit,
    onCloseTab: (String) -> Unit,
    onRecordVisit: (BrowserProfileEntity, String, String) -> Unit,
    onToggleDesktopMode: (BrowserProfileEntity) -> Unit,
    onTogglePrivateMode: (BrowserProfileEntity) -> Unit,
    onAddBookmark: (String, String, Boolean) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onConsoleLog: (String, String, String, Int) -> Unit,
    onClearConsoleLogs: () -> Unit,
    onOptimizeRam: () -> Unit,
    onDownloadRequested: (String, String?, String?) -> Unit,
    onSaveCapture: (String, String, Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeProfile == null) {
        Box(modifier = modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Rounded.Public,
                title = "No Active Profile",
                subtitle = "Create or select a virtual profile to launch an isolated Chromium Mod session."
            )
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val engineMode = BrowserEngineMode.fromCode(activeProfile.browserEngine)
    val selectedTab = remember(tabs) { tabs.firstOrNull { it.isSelected } ?: tabs.firstOrNull() }

    var urlInput by remember(selectedTab?.id, activeProfile.id) {
        mutableStateOf(selectedTab?.url ?: activeProfile.lastUrl.ifBlank { "https://www.wikipedia.org" })
    }
    var pageTitle by remember { mutableStateOf(selectedTab?.title ?: "Start Page") }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var blockedCount by remember(activeProfile.id) { mutableIntStateOf(0) }
    var sslWarningBanner by remember { mutableStateOf<String?>(null) }
    var isMultiProfileIsolated by remember(activeProfile.id) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Freelancer Chromium Mod Controls
    var viewportPreviewWidthDp by remember { mutableIntStateOf(0) } // 0 = Full width
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findMatches by remember { mutableStateOf("") }

    // Sheets / overlays
    var showTabsSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showProfileSwitch by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var showSnippetsSheet by remember { mutableStateOf(false) }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }
    var diagnosticsData by remember { mutableStateOf<DiagnosticSnapshot?>(null) }
    var readingModeContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showSpeedDial by remember(activeProfile.id, engineMode) {
        mutableStateOf(engineMode == BrowserEngineMode.OPERA_STYLE && (selectedTab?.url.isNullOrBlank()))
    }

    val errorCount = remember(consoleLogs) { consoleLogs.count { it.level == "ERROR" } }

    fun normalizeAndLoad(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return
        val target = when {
            trimmed.startsWith("https://") || trimmed.startsWith("http://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") ->
                if (activeProfile.httpsOnly || preferences.globalHttpsOnly) "https://$trimmed" else "http://$trimmed"
            else -> "https://duckduckgo.com/?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        val upgraded = if ((activeProfile.httpsOnly || preferences.globalHttpsOnly) && target.startsWith("http://")) {
            target.replaceFirst("http://", "https://")
        } else target
        urlInput = upgraded
        showSpeedDial = false
        webViewRef?.loadUrl(upgraded)
        selectedTab?.let { onUpdateTab(it.copy(url = upgraded)) }
    }

    fun runDiagnostics() {
        val wv = webViewRef ?: run {
            onShowMessage("Open a page in Chromium Mod or Opera-Style mode first.")
            return
        }
        wv.evaluateJavascript(BrowserManager.DIAGNOSTICS_JS) { raw ->
            runCatching {
                val decoded = JSONObject(JSONObject("{\"v\":$raw}").getString("v"))
                diagnosticsData = DiagnosticSnapshot(
                    userAgent = decoded.optString("userAgent"),
                    platform = decoded.optString("platform"),
                    language = decoded.optString("language"),
                    languages = decoded.optString("languages"),
                    timezone = decoded.optString("timezone"),
                    viewport = decoded.optString("viewport"),
                    touchPoints = decoded.optInt("touchPoints"),
                    uaData = decoded.optString("uaData"),
                    canvas = decoded.optString("canvas"),
                    webgl = decoded.optString("webgl"),
                    webgpu = decoded.optString("webgpu"),
                    fonts = decoded.optString("fonts"),
                    audio = decoded.optString("audio"),
                    media = decoded.optString("media"),
                    storage = decoded.optString("storage"),
                    cookiesEnabled = decoded.optBoolean("cookiesEnabled", true),
                    jsVersion = decoded.optString("jsVersion")
                )
                showDiagnosticsSheet = true
            }.onFailure {
                onShowMessage("Diagnostics unavailable on this page.")
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().background(NavyDeep)) {
        // Ultra Context Ribbon: Profile + Live FPS + Shield counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyBase)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showProfileSwitch = true }
                    .testTag("browser_profile_switcher"),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isMultiProfileIsolated) StatusEmerald else CyanPulse)
                    )
                    Text(
                        text = "${activeProfile.name} · ${activeProfile.deviceModel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ExpandMore, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            if (preferences.showFpsBadge) {
                val fpsColor = if (liveFps >= 55) StatusEmerald else if (liveFps >= 40) CyanPulse else StatusAmber
                StatusPill(label = "${liveFps} FPS", color = fpsColor, showDot = true)
            }
            StatusPill(
                label = if (blockedCount > 0) "$blockedCount blk" else "Chromium Mod",
                color = if (blockedCount > 0) StatusEmerald else BlueBright
            )
        }

        // Address Bar & Navigation Controls
        Surface(color = NavyBase, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = { webViewRef?.goBack() }, enabled = canGoBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack) TextPrimary else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    placeholder = { Text("Enter URL or search...", color = TextMuted, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (urlInput.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = "Connection security",
                            tint = if (urlInput.startsWith("https://")) StatusEmerald else StatusAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { if (isLoading) webViewRef?.stopLoading() else webViewRef?.reload() }) {
                            Icon(
                                if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = if (isLoading) "Stop" else "Reload",
                                tint = CyanPulse,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { normalizeAndLoad(urlInput) }),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NavySurface,
                        unfocusedContainerColor = NavySurface,
                        focusedBorderColor = CyanPulse,
                        unfocusedBorderColor = NavyBorderSubtle
                    ),
                    modifier = Modifier.weight(1f).testTag("browser_url_input")
                )
                IconButton(onClick = { showTabsSheet = true }, modifier = Modifier.testTag("browser_tabs_btn")) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyanSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tabs.size.coerceAtLeast(1).toString(), style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    }
                }
                IconButton(onClick = { showToolsSheet = true }, modifier = Modifier.testTag("browser_tools_btn")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Freelancer tools", tint = TextPrimary)
                }
            }
        }

        // Responsive Viewport Width Strip (Quick Freelancer QA Resizer)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyVoid)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0 to "Full", 360 to "360px", 390 to "390px", 412 to "412px", 768 to "768px").forEach { (w, label) ->
                val selected = viewportPreviewWidthDp == w
                Surface(
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewportPreviewWidthDp = w },
                    color = if (selected) CyanSoft else NavySurface,
                    border = BorderStroke(1.dp, if (selected) CyanPulse else NavyBorderSubtle),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) CyanPulse else TextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            StatusPill(
                label = if (errorCount > 0) "Console ($errorCount err)" else "Console",
                color = if (errorCount > 0) StatusRose else BlueBright,
                modifier = Modifier.clickable { showConsoleSheet = true }
            )
            StatusPill(
                label = "Find",
                color = TextSecondary,
                backgroundColor = NavySurface,
                modifier = Modifier.clickable { showFindBar = !showFindBar }
            )
            StatusPill(
                label = "Snippets",
                color = StatusViolet,
                backgroundColor = StatusVioletBg,
                modifier = Modifier.clickable { showSnippetsSheet = true }
            )
        }

        // Animated Find-in-Page Bar
        AnimatedVisibility(
            visible = showFindBar,
            enter = expandVertically(spring(dampingRatio = 0.8f)),
            exit = shrinkVertically(spring(dampingRatio = 0.8f))
        ) {
            Surface(color = NavySurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = {
                            findQuery = it
                            webViewRef?.findAllAsync(it)
                        },
                        placeholder = { Text("Find in page...", style = MaterialTheme.typography.bodySmall, color = TextMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                    )
                    if (findMatches.isNotBlank()) {
                        Text(findMatches, style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    }
                    IconButton(onClick = { webViewRef?.findNext(false) }) {
                        Icon(Icons.Rounded.KeyboardArrowUp, "Previous match", tint = TextPrimary)
                    }
                    IconButton(onClick = { webViewRef?.findNext(true) }) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Next match", tint = TextPrimary)
                    }
                    IconButton(onClick = {
                        showFindBar = false
                        findQuery = ""
                        findMatches = ""
                        webViewRef?.clearMatches()
                    }) {
                        Icon(Icons.Rounded.Close, "Close find bar", tint = TextMuted)
                    }
                }
            }
        }

        // Loading Progress Bar
        AnimatedVisibility(visible = isLoading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = CyanPulse,
                trackColor = NavyBase
            )
        }

        // Strict TLS Warning Banner
        sslWarningBanner?.let { warning ->
            Surface(color = StatusRoseBg, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.GppBad, null, tint = StatusRose, modifier = Modifier.size(18.dp))
                    Text(warning, style = MaterialTheme.typography.bodySmall, color = StatusRose, modifier = Modifier.weight(1f))
                    TextButton(onClick = { sslWarningBanner = null }) { Text("Dismiss", color = TextPrimary) }
                }
            }
        }

        // Main Browser Viewport Area
        if (!engineMode.isLocallyExecutable) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    DisclosureNoticeCard(
                        title = "Mozilla GeckoView Engine Not Bundled",
                        body = engineMode.disclaimer,
                        icon = Icons.Rounded.Extension,
                        accent = StatusAmber
                    )
                }
                item {
                    Button(
                        onClick = {
                            onSwitchProfile(activeProfile.copy(browserEngine = BrowserEngineMode.CHROMIUM.code))
                            onShowMessage("Switched to Chromium Mod WebView")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Launch Chromium Mod Mode", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Opera-Style Slim Quick Access Sidebar
                if (engineMode == BrowserEngineMode.OPERA_STYLE) {
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .fillMaxHeight()
                            .background(NavyVoid)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { showSpeedDial = !showSpeedDial }) {
                            Icon(Icons.Rounded.GridView, "Speed Dial", tint = if (showSpeedDial) CyanPulse else TextMuted, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showBookmarksSheet = true }) {
                            Icon(Icons.Rounded.Bookmarks, "Bookmarks", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showConsoleSheet = true }) {
                            Icon(Icons.Rounded.Terminal, "JS Console", tint = if (errorCount > 0) StatusRose else BlueBright, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showSnippetsSheet = true }) {
                            Icon(Icons.Rounded.Code, "Snippets", tint = StatusViolet, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { runDiagnostics() }) {
                            Icon(Icons.Rounded.Biotech, "Diagnostics", tint = CyanPulse, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { showTabsSheet = true }) {
                            Icon(Icons.Rounded.Tab, "Tabs", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Responsive centered frame for WebView
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().background(NavyVoid),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val frameModifier = if (viewportPreviewWidthDp > 0) {
                        Modifier.widthIn(max = viewportPreviewWidthDp.dp).fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(modifier = frameModifier) {
                        key(activeProfile.id, activeProfile.desktopMode) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize().testTag("browser_webview"),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        // Hardware Acceleration for smooth 40-80+ FPS scrolling & animation
                                        setLayerType(
                                            if (preferences.hardwareAccelEnabled) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_SOFTWARE,
                                            null
                                        )
                                        isVerticalScrollBarEnabled = true
                                        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

                                        val isolated = BrowserManager.applyProfileIsolation(this, activeProfile)
                                        isMultiProfileIsolated = isolated

                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.databaseEnabled = true
                                        settings.loadWithOverviewMode = true
                                        settings.useWideViewPort = true
                                        settings.setSupportZoom(true)
                                        settings.builtInZoomControls = true
                                        settings.displayZoomControls = false
                                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        if (activeProfile.userAgentOverride.isNotBlank() && !activeProfile.desktopMode) {
                                            settings.userAgentString = activeProfile.userAgentOverride
                                        } else if (activeProfile.desktopMode) {
                                            settings.userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
                                        }
                                        CookieManager.getInstance().setAcceptThirdPartyCookies(
                                            this,
                                            !activeProfile.blockThirdPartyCookies
                                        )

                                        setFindListener { activeOrdinal, numberOfMatches, _ ->
                                            findMatches = if (numberOfMatches > 0) "${activeOrdinal + 1}/$numberOfMatches" else "0/0"
                                        }

                                        setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                                            onDownloadRequested(url, mimeType, contentDisposition)
                                        }

                                        webChromeClient = object : WebChromeClient() {
                                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                progress = newProgress
                                                isLoading = newProgress < 100
                                            }

                                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                                if (!title.isNullOrBlank()) {
                                                    pageTitle = title
                                                    selectedTab?.let { onUpdateTab(it.copy(title = title)) }
                                                }
                                            }

                                            override fun onConsoleMessage(msg: ConsoleMessage?): Boolean {
                                                if (msg != null) {
                                                    val lvl = when (msg.messageLevel()) {
                                                        ConsoleMessage.MessageLevel.ERROR -> "ERROR"
                                                        ConsoleMessage.MessageLevel.WARNING -> "WARN"
                                                        else -> "LOG"
                                                    }
                                                    onConsoleLog(lvl, msg.message(), msg.sourceId().substringAfterLast("/"), msg.lineNumber())
                                                }
                                                return true
                                            }
                                        }

                                        webViewClient = object : WebViewClient() {
                                            override fun shouldInterceptRequest(
                                                view: WebView?,
                                                request: WebResourceRequest?
                                            ): WebResourceResponse? {
                                                val reqUrl = request?.url?.toString().orEmpty()
                                                val blockT = activeProfile.trackerProtection || preferences.globalTrackerBlock
                                                val blockA = activeProfile.adBlocking || preferences.globalAdBlock
                                                if (BrowserManager.isBlockedRequest(reqUrl, blockT, blockA)) {
                                                    blockedCount++
                                                    return WebResourceResponse("text/plain", "utf-8", "".byteInputStream())
                                                }
                                                return super.shouldInterceptRequest(view, request)
                                            }

                                            override fun shouldOverrideUrlLoading(
                                                view: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean {
                                                val target = request?.url?.toString().orEmpty()
                                                if ((activeProfile.httpsOnly || preferences.globalHttpsOnly) && target.startsWith("http://")) {
                                                    view?.loadUrl(target.replaceFirst("http://", "https://"))
                                                    return true
                                                }
                                                return false
                                            }

                                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                                if (!url.isNullOrBlank()) {
                                                    urlInput = url
                                                    sslWarningBanner = null
                                                }
                                                canGoBack = view?.canGoBack() == true
                                                canGoForward = view?.canGoForward() == true
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                canGoBack = view?.canGoBack() == true
                                                canGoForward = view?.canGoForward() == true
                                                view?.evaluateJavascript(BrowserManager.buildViewportInjectionScript(activeProfile), null)
                                                if (!url.isNullOrBlank()) {
                                                    urlInput = url
                                                    val title = view?.title?.ifBlank { url } ?: url
                                                    onRecordVisit(activeProfile, title, url)
                                                    selectedTab?.let { onUpdateTab(it.copy(title = title, url = url)) }
                                                }
                                            }

                                            override fun onReceivedSslError(
                                                view: WebView?,
                                                handler: SslErrorHandler?,
                                                error: SslError?
                                            ) {
                                                handler?.cancel()
                                                sslWarningBanner = "Blocked invalid TLS certificate (${error?.primaryError ?: "SSL error"})."
                                            }
                                        }

                                        webViewRef = this
                                        loadUrl(selectedTab?.url ?: activeProfile.lastUrl.ifBlank { "https://www.wikipedia.org" })
                                    }
                                },
                                update = { wv -> webViewRef = wv }
                            )
                        }

                        // Opera-Style Speed Dial Grid Overlay
                        if (showSpeedDial) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(NavyDeep.copy(alpha = 0.96f))
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Speed Dial", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                            Text("Chromium Mod workspace · 100% Local RAM", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                        }
                                        IconButton(onClick = { showSpeedDial = false }) {
                                            Icon(Icons.Rounded.Close, "Close Speed Dial", tint = TextSecondary)
                                        }
                                    }
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 110.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(bookmarks, key = { it.id }) { bm ->
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(86.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { normalizeAndLoad(bm.url) },
                                                color = NavySurface,
                                                border = BorderStroke(1.dp, NavyBorderSubtle),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Icon(Icons.Rounded.Language, null, tint = CyanPulse, modifier = Modifier.size(20.dp))
                                                    Text(bm.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Freelancer Productivity Bar
        Surface(color = NavyBase, border = BorderStroke(1.dp, NavyBorderSubtle), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = { webViewRef?.goForward() }, enabled = canGoForward) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward", tint = if (canGoForward) TextPrimary else TextMuted, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { onToggleDesktopMode(activeProfile) }) {
                    Icon(
                        if (activeProfile.desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.Smartphone,
                        "Toggle desktop mode",
                        tint = if (activeProfile.desktopMode) CyanPulse else TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = { showBookmarksSheet = true }) {
                    Icon(Icons.Rounded.BookmarkBorder, "Bookmarks", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = {
                    webViewRef?.evaluateJavascript(BrowserManager.READING_MODE_JS) { raw ->
                        runCatching {
                            val obj = JSONObject(JSONObject("{\"v\":$raw}").getString("v"))
                            readingModeContent = obj.optString("title") to obj.optString("content")
                        }.onFailure { onShowMessage("Reading Mode unavailable on this page.") }
                    }
                }) {
                    Icon(Icons.Rounded.MenuBook, "Reading Mode", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = {
                    val wv = webViewRef
                    if (wv != null) {
                        scope.launch {
                            val captured = BrowserManager.captureWebViewToPng(context, activeProfile.id, wv, pageTitle)
                            if (captured != null) {
                                onSaveCapture(captured.first.name, captured.first.absolutePath, captured.second)
                            } else {
                                onShowMessage("Page capture failed.")
                            }
                        }
                    }
                }) {
                    Icon(Icons.Rounded.Screenshot, "Capture page PNG", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { runDiagnostics() }, modifier = Modifier.testTag("browser_diagnostics_btn")) {
                    Icon(Icons.Rounded.Biotech, "Consistency Checker", tint = CyanPulse, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { showConsoleSheet = true }, modifier = Modifier.testTag("browser_console_btn")) {
                    Icon(Icons.Rounded.Terminal, "JS Console Inspector", tint = if (errorCount > 0) StatusRose else BlueBright, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { showNotesSheet = true }) {
                    Icon(Icons.Rounded.StickyNote2, "Website notes", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = {
                    clipboard.setText(AnnotatedString(urlInput))
                    onShowMessage("URL copied to clipboard")
                }) {
                    Icon(Icons.Rounded.ContentCopy, "Copy URL", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onOptimizeRam) {
                    Icon(Icons.Rounded.Speed, "Boost RAM & Cache", tint = StatusEmerald, modifier = Modifier.size(19.dp))
                }
            }
        }
    }

    // Live JS Console & Error Inspector Sheet
    if (showConsoleSheet) {
        var levelFilter by remember { mutableStateOf("ALL") }
        val filteredLogs = remember(consoleLogs, levelFilter) {
            if (levelFilter == "ALL") consoleLogs else consoleLogs.filter { it.level == levelFilter }
        }
        ModalBottomSheet(onDismissRequest = { showConsoleSheet = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("JS Console Inspector", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    TextButton(onClick = onClearConsoleLogs) { Text("Clear", color = StatusRose) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "ERROR", "WARN", "LOG").forEach { lvl ->
                        FilterChip(
                            selected = levelFilter == lvl,
                            onClick = { levelFilter = lvl },
                            label = { Text(lvl) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                        )
                    }
                }
                if (filteredLogs.isEmpty()) {
                    Text("No console entries captured on this session yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filteredLogs, key = { it.id }) { entry ->
                            val c = when (entry.level) {
                                "ERROR" -> StatusRose
                                "WARN" -> StatusAmber
                                else -> BlueBright
                            }
                            Surface(color = NavySurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(entry.level, style = MaterialTheme.typography.labelSmall, color = c)
                                        Text("${entry.source}:${entry.line}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Text(entry.message, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Freelancer Quick Snippets & Clipboard Hub
    if (showSnippetsSheet) {
        val nowStamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val snippets = listOf(
            "Current Page URL" to urlInput,
            "Active Device UA" to (activeProfile.userAgentOverride.ifBlank { "System Default Chromium" }),
            "Viewport Target" to "${activeProfile.viewportWidth}x${activeProfile.viewportHeight} @${activeProfile.screenDensity}x",
            "QA Timestamp" to nowStamp,
            "Test Email Format" to "qa.test+kswork@example.com",
            "HTTP Headers Check" to "https://httpbin.org/headers",
            "What Is My IP" to "https://ipwho.is/",
            "Can I Use Check" to "https://caniuse.com/"
        )
        ModalBottomSheet(onDismissRequest = { showSnippetsSheet = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Freelancer Quick Hub", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Tap to copy or launch QA resources", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                snippets.forEach { (label, value) ->
                    Surface(
                        color = NavySurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (value.startsWith("https://") && !label.startsWith("Current")) {
                                normalizeAndLoad(value)
                                showSnippetsSheet = false
                            } else {
                                clipboard.setText(AnnotatedString(value))
                                onShowMessage("Copied: $label")
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall, color = CyanPulse)
                                Text(value, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(
                                if (value.startsWith("https://") && !label.startsWith("Current")) Icons.Rounded.OpenInBrowser else Icons.Rounded.ContentCopy,
                                null,
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Tabs Sheet
    if (showTabsSheet) {
        ModalBottomSheet(onDismissRequest = { showTabsSheet = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("RAM Tabs (${tabs.size})", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Button(
                        onClick = {
                            onNewTab("https://www.wikipedia.org", "New Tab", activeProfile.groupName)
                            showTabsSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Tab")
                    }
                }
                tabs.forEach { tab ->
                    Surface(
                        color = if (tab.isSelected) CyanSoft else NavySurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (tab.isSelected) CyanPulse else NavyBorderSubtle),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSelectTab(tab.id)
                            urlInput = tab.url
                            webViewRef?.loadUrl(tab.url)
                            showTabsSheet = false
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tab.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tab.groupName} · ${tab.url}", style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (tabs.size > 1) {
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Rounded.Close, "Close tab", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Bookmarks & History Sheet
    if (showBookmarksSheet) {
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bookmarks & Speed Dial", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    TextButton(onClick = { onAddBookmark(pageTitle, urlInput, true) }) {
                        Text("+ Add Current", color = CyanPulse)
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            color = NavySurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { normalizeAndLoad(bm.url); showBookmarksSheet = false }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bookmark, null, tint = CyanPulse, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                                    Text(bm.url, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Remove", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (history.isNotEmpty()) {
                        item { Spacer(Modifier.height(6.dp)); Text("Recent History (Local Phone)", style = MaterialTheme.typography.titleSmall, color = TextSecondary) }
                        items(history.take(10), key = { it.id }) { h ->
                            Surface(
                                color = NavySurface.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().clickable { normalizeAndLoad(h.url); showBookmarksSheet = false }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.History, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(h.title, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Website Notes Sheet
    if (showNotesSheet) {
        var noteDraft by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showNotesSheet = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Website Notes (Local)", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("QA note for current site") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (noteDraft.isNotBlank()) {
                            onSaveNote(urlInput, noteDraft)
                            noteDraft = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Save Note to Phone") }
                notes.take(6).forEach { note ->
                    Surface(color = NavySurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.domain, style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                                Text(note.content, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete note", tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Tools Overflow Sheet
    if (showToolsSheet) {
        ModalBottomSheet(onDismissRequest = { showToolsSheet = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Chromium Mod Tools", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                StatusPill("Network: $proxyApplyStatus", CyanPulse)
                ListItem(
                    headlineContent = { Text("Find in Page", color = TextPrimary) },
                    leadingContent = { Icon(Icons.Rounded.Search, null, tint = CyanPulse) },
                    colors = ListItemDefaults.colors(containerColor = NavySurface),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showFindBar = true; showToolsSheet = false }
                )
                ListItem(
                    headlineContent = { Text("JS Console Inspector", color = TextPrimary) },
                    leadingContent = { Icon(Icons.Rounded.Terminal, null, tint = BlueBright) },
                    colors = ListItemDefaults.colors(containerColor = NavySurface),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showConsoleSheet = true; showToolsSheet = false }
                )
                ListItem(
                    headlineContent = { Text("Freelancer Quick Hub & Snippets", color = TextPrimary) },
                    leadingContent = { Icon(Icons.Rounded.Code, null, tint = StatusViolet) },
                    colors = ListItemDefaults.colors(containerColor = NavySurface),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showSnippetsSheet = true; showToolsSheet = false }
                )
                ListItem(
                    headlineContent = { Text("Translate Page (Google Translate)", color = TextPrimary) },
                    leadingContent = { Icon(Icons.Rounded.Translate, null, tint = CyanPulse) },
                    colors = ListItemDefaults.colors(containerColor = NavySurface),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        val enc = URLEncoder.encode(urlInput, "UTF-8")
                        normalizeAndLoad("https://translate.google.com/translate?sl=auto&tl=en&u=$enc")
                        showToolsSheet = false
                    }
                )
                ListItem(
                    headlineContent = { Text(if (activeProfile.privateBrowsing) "Disable Private Browsing" else "Enable Private Browsing", color = TextPrimary) },
                    leadingContent = { Icon(Icons.Rounded.VisibilityOff, null, tint = StatusAmber) },
                    colors = ListItemDefaults.colors(containerColor = NavySurface),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        onTogglePrivateMode(activeProfile)
                        showToolsSheet = false
                    }
                )
                ListItem(
                    headlineContent = { Text("Boost RAM & Clear Temp Cache", color = TextPrimary) },
                    leadingContent = { Icon(Icons.Rounded.Speed, null, tint = StatusEmerald) },
                    colors = ListItemDefaults.colors(containerColor = NavySurface),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        onOptimizeRam()
                        showToolsSheet = false
                    }
                )
            }
        }
    }

    // Profile Quick Switcher Sheet
    if (showProfileSwitch) {
        ModalBottomSheet(onDismissRequest = { showProfileSwitch = false }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Switch Active Profile", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                allProfiles.forEach { p ->
                    Surface(
                        color = if (p.id == activeProfile.id) CyanSoft else NavySurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (p.id == activeProfile.id) CyanPulse else NavyBorderSubtle),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSwitchProfile(p)
                            showProfileSwitch = false
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${p.manufacturer} ${p.deviceModel} · ${BrowserEngineMode.fromCode(p.browserEngine).shortLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (p.id == activeProfile.id) Icon(Icons.Rounded.CheckCircle, null, tint = CyanPulse)
                        }
                    }
                }
            }
        }
    }

    // Reading Mode Sheet
    readingModeContent?.let { (rTitle, rBody) ->
        ModalBottomSheet(onDismissRequest = { readingModeContent = null }, containerColor = NavyBase) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text("Reading Mode", style = MaterialTheme.typography.labelMedium, color = CyanPulse)
                Text(rTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                LazyColumn { item { Text(rBody, style = MaterialTheme.typography.bodyLarge, color = TextSecondary) } }
            }
        }
    }

    // Diagnostics Sheet
    if (showDiagnosticsSheet && diagnosticsData != null) {
        DiagnosticsSheet(
            profile = activeProfile,
            runtimeStatus = runtimeStatus,
            snapshot = diagnosticsData!!,
            onDismiss = { showDiagnosticsSheet = false }
        )
    }
}
