package com.example.data.catalog

import android.content.Context
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

enum class BrowserEngineMode(
    val code: String,
    val displayName: String,
    val shortLabel: String,
    val engineCore: String,
    val description: String,
    val isLocallyExecutable: Boolean,
    val disclaimer: String
) {
    CHROMIUM(
        code = "CHROMIUM",
        displayName = "Chrome / Chromium Mode",
        shortLabel = "Chromium",
        engineCore = "Android System WebView (Blink / V8)",
        description = "Standards-compliant Chromium rendering engine with Multi-Profile storage isolation and proxy routing support.",
        isLocallyExecutable = true,
        disclaimer = "Uses the installed Android System WebView engine. Engine binary version is controlled by OS updates."
    ),
    OPERA_STYLE(
        code = "OPERA_STYLE",
        displayName = "Opera-Style Mode",
        shortLabel = "Opera-Style",
        engineCore = "Chromium Core + Custom Workspace UI",
        description = "Chromium-based rendering with an Opera-inspired Speed Dial, Quick Access rail, Sidebar tools, and Downloads bar.",
        isLocallyExecutable = true,
        disclaimer = "Independent Opera-inspired interface powered by Chromium WebView — not the official Opera application."
    ),
    FIREFOX_GECKO(
        code = "FIREFOX_GECKO",
        displayName = "Firefox Mode (GeckoView)",
        shortLabel = "GeckoView",
        engineCore = "Mozilla GeckoView (Gecko / SpiderMonkey)",
        description = "Independent Gecko rendering engine integration slot with separate profile storage architecture.",
        isLocallyExecutable = false,
        disclaimer = "Requires bundling Mozilla GeckoView (~120 MB native AAR via maven.mozilla.org). KS_Work_PRO never spoofs Firefox using only a Chromium User-Agent string."
    );

    companion object {
        fun fromCode(code: String): BrowserEngineMode =
            entries.firstOrNull { it.code == code } ?: CHROMIUM
    }
}

data class BrowserVersionEntry(
    val engineCode: String,
    val version: String,
    val channelLabel: String, // Latest, Previous 1..4
    val releaseDate: String,
    val securityStatus: String,
    val compatibilityNote: String,
    val isInstalledRuntime: Boolean = false
)

data class RuntimeEngineStatus(
    val webViewPackageName: String,
    val webViewVersionName: String,
    val multiProfileSupported: Boolean,
    val proxyOverrideSupported: Boolean,
    val safeBrowsingSupported: Boolean,
    val algorithmicDarkeningSupported: Boolean,
    val geckoViewInstalled: Boolean = false
)

object EngineCatalog {

    fun inspectRuntime(context: Context): RuntimeEngineStatus {
        val pkg = runCatching { WebViewCompat.getCurrentWebViewPackage(context) }.getOrNull()
        return RuntimeEngineStatus(
            webViewPackageName = pkg?.packageName ?: "com.google.android.webview",
            webViewVersionName = pkg?.versionName ?: "Unavailable",
            multiProfileSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }.getOrDefault(false),
            proxyOverrideSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) }.getOrDefault(false),
            safeBrowsingSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE) }.getOrDefault(false),
            algorithmicDarkeningSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING) }.getOrDefault(false),
            geckoViewInstalled = false
        )
    }

    /**
     * Up to 5 latest reference versions per engine.
     * Clearly labels which build is genuinely installed on the device vs catalog reference.
     */
    fun getVersionsForEngine(engineCode: String, installedWebViewVersion: String): List<BrowserVersionEntry> {
        val installedMajor = installedWebViewVersion.substringBefore(".")
        return when (engineCode) {
            BrowserEngineMode.FIREFOX_GECKO.code -> listOf(
                BrowserVersionEntry(engineCode, "135.0.1", "Latest", "2025-02", "Security Current", "GeckoView AAR required to execute natively"),
                BrowserVersionEntry(engineCode, "134.0.2", "Previous 1", "2025-01", "Maintenance", "Reference spec — not installed"),
                BrowserVersionEntry(engineCode, "133.0.3", "Previous 2", "2024-12", "Superseded", "Reference spec — not installed"),
                BrowserVersionEntry(engineCode, "132.0.2", "Previous 3", "2024-11", "Superseded", "Reference spec — not installed"),
                BrowserVersionEntry(engineCode, "131.0.3", "Previous 4", "2024-10", "End of Support", "Legacy reference only — not emulated via UA")
            )
            BrowserEngineMode.OPERA_STYLE.code -> listOf(
                BrowserVersionEntry(engineCode, "134.0.6998", "Latest (Chromium)", "2025-03", "Security Current", "Runs on active system WebView core", installedMajor == "134" || installedWebViewVersion != "Unavailable"),
                BrowserVersionEntry(engineCode, "133.0.6943", "Previous 1", "2025-02", "Maintenance", "Catalog reference — system WebView controls binary", installedMajor == "133"),
                BrowserVersionEntry(engineCode, "132.0.6834", "Previous 2", "2025-01", "Superseded", "Catalog reference — not spoofed", installedMajor == "132"),
                BrowserVersionEntry(engineCode, "131.0.6778", "Previous 3", "2024-12", "Superseded", "Catalog reference — not spoofed", installedMajor == "131"),
                BrowserVersionEntry(engineCode, "130.0.6723", "Previous 4", "2024-11", "End of Support", "Catalog reference — not spoofed", installedMajor == "130")
            )
            else -> listOf(
                BrowserVersionEntry(engineCode, if (installedWebViewVersion != "Unavailable") installedWebViewVersion else "134.0.6998", "Latest / Active", "System", "Security Managed", "Genuine installed Android System WebView runtime", isInstalledRuntime = true),
                BrowserVersionEntry(engineCode, "133.0.6943", "Previous 1", "2025-02", "Maintenance", "Reference build — requires dedicated APK/cloud lab", installedMajor == "133"),
                BrowserVersionEntry(engineCode, "132.0.6834", "Previous 2", "2025-01", "Superseded", "Reference build — never faked via UA", installedMajor == "132"),
                BrowserVersionEntry(engineCode, "131.0.6778", "Previous 3", "2024-12", "Superseded", "Reference build — never faked via UA", installedMajor == "131"),
                BrowserVersionEntry(engineCode, "130.0.6723", "Previous 4", "2024-11", "End of Support", "Legacy reference only", installedMajor == "130")
            )
        }
    }
}
