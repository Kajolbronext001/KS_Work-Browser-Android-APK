package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ksWorkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ks_work_pro_prefs"
)

data class AppPreferences(
    val activeProfileId: String = "",
    val globalHttpsOnly: Boolean = true,
    val globalTrackerBlock: Boolean = true,
    val globalAdBlock: Boolean = true,
    val secureDnsProvider: String = "Cloudflare (1.1.1.1)",
    val safeBrowsingEnabled: Boolean = true,
    val webrtcPolicy: String = "Restrict Non-Proxied",
    val telemetryConsent: Boolean = false,
    val disclosureDismissed: Boolean = false,
    val fpsTargetMode: String = "Smooth 40-80", // Eco 40, Smooth 40-80, Ultra 60-80+
    val ramMode: String = "High Speed RAM", // Balanced, High Speed RAM
    val hardwareAccelEnabled: Boolean = true,
    val showFpsBadge: Boolean = true
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val HTTPS_ONLY = booleanPreferencesKey("https_only")
        val TRACKER_BLOCK = booleanPreferencesKey("tracker_block")
        val AD_BLOCK = booleanPreferencesKey("ad_block")
        val SECURE_DNS = stringPreferencesKey("secure_dns")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val WEBRTC_POLICY = stringPreferencesKey("webrtc_policy")
        val TELEMETRY_CONSENT = booleanPreferencesKey("telemetry_consent")
        val DISCLOSURE_DISMISSED = booleanPreferencesKey("disclosure_dismissed")
        val FPS_TARGET_MODE = stringPreferencesKey("fps_target_mode")
        val RAM_MODE = stringPreferencesKey("ram_mode")
        val HW_ACCEL = booleanPreferencesKey("hw_accel")
        val SHOW_FPS_BADGE = booleanPreferencesKey("show_fps_badge")
    }

    val preferencesFlow: Flow<AppPreferences> = context.ksWorkDataStore.data.map { prefs ->
        AppPreferences(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "",
            globalHttpsOnly = prefs[Keys.HTTPS_ONLY] ?: true,
            globalTrackerBlock = prefs[Keys.TRACKER_BLOCK] ?: true,
            globalAdBlock = prefs[Keys.AD_BLOCK] ?: true,
            secureDnsProvider = prefs[Keys.SECURE_DNS] ?: "Cloudflare (1.1.1.1)",
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
            webrtcPolicy = prefs[Keys.WEBRTC_POLICY] ?: "Restrict Non-Proxied",
            telemetryConsent = prefs[Keys.TELEMETRY_CONSENT] ?: false,
            disclosureDismissed = prefs[Keys.DISCLOSURE_DISMISSED] ?: false,
            fpsTargetMode = prefs[Keys.FPS_TARGET_MODE] ?: "Smooth 40-80",
            ramMode = prefs[Keys.RAM_MODE] ?: "High Speed RAM",
            hardwareAccelEnabled = prefs[Keys.HW_ACCEL] ?: true,
            showFpsBadge = prefs[Keys.SHOW_FPS_BADGE] ?: true
        )
    }

    suspend fun setActiveProfileId(id: String) {
        context.ksWorkDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    }

    suspend fun updateGlobalPrivacy(
        httpsOnly: Boolean? = null,
        trackerBlock: Boolean? = null,
        adBlock: Boolean? = null,
        safeBrowsing: Boolean? = null,
        secureDns: String? = null,
        webrtcPolicy: String? = null,
        telemetryConsent: Boolean? = null
    ) {
        context.ksWorkDataStore.edit { prefs ->
            httpsOnly?.let { prefs[Keys.HTTPS_ONLY] = it }
            trackerBlock?.let { prefs[Keys.TRACKER_BLOCK] = it }
            adBlock?.let { prefs[Keys.AD_BLOCK] = it }
            safeBrowsing?.let { prefs[Keys.SAFE_BROWSING] = it }
            secureDns?.let { prefs[Keys.SECURE_DNS] = it }
            webrtcPolicy?.let { prefs[Keys.WEBRTC_POLICY] = it }
            telemetryConsent?.let { prefs[Keys.TELEMETRY_CONSENT] = it }
        }
    }

    suspend fun updatePerformancePrefs(
        fpsTargetMode: String? = null,
        ramMode: String? = null,
        hardwareAccelEnabled: Boolean? = null,
        showFpsBadge: Boolean? = null
    ) {
        context.ksWorkDataStore.edit { prefs ->
            fpsTargetMode?.let { prefs[Keys.FPS_TARGET_MODE] = it }
            ramMode?.let { prefs[Keys.RAM_MODE] = it }
            hardwareAccelEnabled?.let { prefs[Keys.HW_ACCEL] = it }
            showFpsBadge?.let { prefs[Keys.SHOW_FPS_BADGE] = it }
        }
    }

    suspend fun dismissDisclosure() {
        context.ksWorkDataStore.edit { it[Keys.DISCLOSURE_DISMISSED] = true }
    }
}
