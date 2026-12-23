package com.example.data.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.data.local.BrowserProfileEntity
import com.example.data.local.ProxyConfigEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

/**
 * Manages genuine per-profile WebView storage isolation (androidx.webkit Multi-Profile),
 * ProxyController routing, curated tracker/ad domain blocking, JS consistency diagnostics,
 * Reading Mode extraction, and PNG page capture.
 */
object BrowserManager {

    private val proxyExecutor = Executors.newSingleThreadExecutor()

    private val trackerHosts = setOf(
        "doubleclick.net", "googlesyndication.com", "google-analytics.com",
        "googletagmanager.com", "facebook.net", "connect.facebook.net",
        "analytics.tiktok.com", "ads.twitter.com", "pixel.advertising.com",
        "scorecardresearch.com", "taboola.com", "outbrain.com",
        "adservice.google.com", "criteo.com", "quantserve.com",
        "mixpanel.com", "hotjar.com", "segment.io", "clarity.ms"
    )

    private val adHosts = setOf(
        "pagead2.googlesyndication.com", "adnxs.com", "pubmatic.com",
        "rubiconproject.com", "openx.net", "casalemedia.com",
        "moatads.com", "adsafeprotected.com", "amazon-adsystem.com",
        "media.net", "popads.net", "propellerads.com"
    )

    fun isBlockedRequest(url: String, blockTrackers: Boolean, blockAds: Boolean): Boolean {
        val host = runCatching { Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")
        if (host.isBlank()) return false
        if (blockTrackers && trackerHosts.any { host == it || host.endsWith(".$it") }) return true
        if (blockAds && adHosts.any { host == it || host.endsWith(".$it") }) return true
        return false
    }

    /**
     * Attaches an isolated WebView Profile (separate cookies, localStorage, IndexedDB, cache,
     * and permissions) when supported by the installed Android System WebView (116+).
     * Returns true if OS-level Multi-Profile isolation was genuinely activated.
     */
    fun applyProfileIsolation(webView: WebView, profile: BrowserProfileEntity): Boolean {
        return runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                val safeKey = "ksp_${profile.profileKey.replace(Regex("[^a-zA-Z0-9_]"), "_")}"
                ProfileStore.getInstance().getOrCreateProfile(safeKey)
                WebViewCompat.setProfile(webView, safeKey)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun clearProfileStorage(profile: BrowserProfileEntity, webView: WebView? = null): Boolean {
        return runCatching {
            webView?.clearCache(true)
            webView?.clearHistory()
            webView?.clearFormData()
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                val safeKey = "ksp_${profile.profileKey.replace(Regex("[^a-zA-Z0-9_]"), "_")}"
                val store = ProfileStore.getInstance()
                val profileObj = store.getProfile(safeKey)
                if (profileObj != null) {
                    profileObj.cookieManager.removeAllCookies(null)
                    profileObj.cookieManager.flush()
                    profileObj.webStorage.deleteAllData()
                }
                true
            } else {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Applies or clears a real Chromium proxy override via androidx.webkit.ProxyController.
     * Note: ProxyController is process-scoped on Android WebView.
     */
    fun applyProxyOverride(
        proxyConfig: ProxyConfigEntity?,
        onComplete: (Boolean, String) -> Unit
    ) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            onComplete(false, "Proxy override not supported by this WebView runtime.")
            return
        }
        val controller = ProxyController.getInstance()
        if (proxyConfig == null || proxyConfig.host.isBlank() || proxyConfig.port !in 1..65535) {
            runCatching {
                controller.clearProxyOverride(proxyExecutor) {
                    onComplete(true, "Direct connection active.")
                }
            }.onFailure { onComplete(false, it.message ?: "Failed to clear proxy.") }
            return
        }

        val scheme = when (proxyConfig.protocol.uppercase()) {
            "SOCKS5", "SOCKS" -> "socks5"
            "HTTPS" -> "https"
            else -> "http"
        }
        val ruleUrl = "$scheme://${proxyConfig.host.trim()}:${proxyConfig.port}"
        runCatching {
            val config = ProxyConfig.Builder()
                .addProxyRule(ruleUrl)
                .addDirect()
                .build()
            controller.setProxyOverride(config, proxyExecutor) {
                onComplete(true, "Proxy routed via $ruleUrl")
            }
        }.onFailure {
            onComplete(false, it.message ?: "Failed to apply proxy rule.")
        }
    }

    fun buildViewportInjectionScript(profile: BrowserProfileEntity): String {
        val colorScheme = profile.colorScheme.lowercase()
        val reducedMotion = if (profile.reducedMotion) "reduce" else "no-preference"
        return """
            (function() {
              try {
                let meta = document.querySelector('meta[name="viewport"]');
                if (!meta) {
                  meta = document.createElement('meta');
                  meta.name = 'viewport';
                  document.head && document.head.appendChild(meta);
                }
                meta.content = 'width=${if (profile.desktopMode) 1280 else profile.viewportWidth}, initial-scale=1.0';
                document.documentElement.setAttribute('data-ks-profile', '${profile.deviceModel.replace("'", "")}');
                document.documentElement.setAttribute('data-ks-scheme', '$colorScheme');
                document.documentElement.setAttribute('data-ks-motion', '$reducedMotion');
              } catch (e) {}
            })();
        """.trimIndent()
    }

    /**
     * Evaluates genuine live browser capabilities & consistency checks inside the active WebView.
     */
    const val DIAGNOSTICS_JS = """
        (function() {
          function testCanvas() {
            try {
              const c = document.createElement('canvas');
              const ctx = c.getContext('2d');
              if (!ctx) return 'Unavailable';
              ctx.fillStyle = '#22D3EE';
              ctx.fillRect(0, 0, 12, 12);
              return '2D Canvas OK (' + c.toDataURL().length + 'B)';
            } catch (e) { return 'Blocked'; }
          }
          function testWebGL() {
            try {
              const c = document.createElement('canvas');
              const gl = c.getContext('webgl2') || c.getContext('webgl');
              if (!gl) return 'Unavailable';
              const dbg = gl.getExtension('WEBGL_debug_renderer_info');
              return dbg ? gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) : 'WebGL Active';
            } catch (e) { return 'Restricted'; }
          }
          function testFonts() {
            const sample = ['Roboto', 'Arial', 'Helvetica', 'Georgia', 'Times New Roman', 'Courier New', 'Inter', 'monospace'];
            const found = sample.filter(f => document.fonts && Array.from(document.fonts).some(df => df.family.includes(f)));
            return found.length > 0 ? found.join(', ') : (document.fonts ? document.fonts.size + ' loaded' : 'Font API unavailable');
          }
          const uaData = navigator.userAgentData ? {
            mobile: navigator.userAgentData.mobile,
            platform: navigator.userAgentData.platform,
            brands: (navigator.userAgentData.brands || []).map(b => b.brand + ' ' + b.version).join(', ')
          } : null;
          return JSON.stringify({
            userAgent: navigator.userAgent,
            platform: navigator.platform,
            language: navigator.language,
            languages: (navigator.languages || []).join(', '),
            timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
            viewport: window.innerWidth + 'x' + window.innerHeight + ' @' + window.devicePixelRatio + 'x',
            touchPoints: navigator.maxTouchPoints,
            uaData: uaData ? uaData.brands + ' | ' + uaData.platform + ' | mobile=' + uaData.mobile : 'Not exposed',
            canvas: testCanvas(),
            webgl: testWebGL(),
            webgpu: ('gpu' in navigator) ? 'API Present' : 'Not Supported',
            fonts: testFonts(),
            audio: (window.AudioContext || window.webkitAudioContext) ? 'AudioContext Supported' : 'Unavailable',
            media: (navigator.mediaDevices) ? 'MediaDevices API Available' : 'Restricted (requires HTTPS)',
            storage: ('indexedDB' in window ? 'IndexedDB' : '') + ('localStorage' in window ? ' + LocalStorage' : ''),
            cookiesEnabled: navigator.cookieEnabled,
            jsVersion: (typeof Promise !== 'undefined' && typeof BigInt !== 'undefined' && typeof structuredClone !== 'undefined') ? 'ES2022+' : 'ES6+'
          });
        })();
    """

    const val READING_MODE_JS = """
        (function() {
          const title = document.title || location.hostname;
          const article = document.querySelector('article') || document.querySelector('main') || document.body;
          if (!article) return JSON.stringify({ title: title, content: 'No readable content detected.' });
          const paragraphs = Array.from(article.querySelectorAll('h1,h2,h3,p,li'))
            .map(el => el.innerText.trim())
            .filter(t => t.length > 25)
            .slice(0, 60);
          const body = paragraphs.length > 0 ? paragraphs.join('\n\n') : (article.innerText || '').slice(0, 4000);
          return JSON.stringify({ title: title, content: body.slice(0, 12000) });
        })();
    """

    suspend fun captureWebViewToPng(
        context: Context,
        profileId: String,
        webView: WebView,
        titleHint: String
    ): Pair<File, Long>? = withContext(Dispatchers.Main) {
        runCatching {
            val w = webView.width.coerceAtLeast(1)
            val h = webView.height.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            webView.draw(canvas)

            withContext(Dispatchers.IO) {
                val safeName = titleHint.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "page" }
                val dir = File(context.filesDir, "profiles/$profileId/captures").apply { mkdirs() }
                val outFile = File(dir, "capture_${safeName}_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
                }
                bitmap.recycle()
                outFile to outFile.length()
            }
        }.getOrNull()
    }
}
