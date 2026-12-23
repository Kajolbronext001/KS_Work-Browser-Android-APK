package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.catalog.BrowserEngineMode
import com.example.data.catalog.EngineCatalog
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SettingsScreen(
    runtimeStatus: RuntimeEngineStatus,
    preferences: AppPreferences,
    perfMetrics: PerformanceMetrics,
    liveFps: Int,
    apiIntegrations: List<ApiIntegrationEntity>,
    backups: List<CloudBackupEntity>,
    onUpdatePerformancePrefs: (fpsTarget: String?, ramMode: String?, hwAccel: Boolean?, showFpsBadge: Boolean?) -> Unit,
    onOptimizeRam: () -> Unit,
    onUpdateApiIntegration: (ApiIntegrationEntity, String?, Boolean, Boolean) -> Unit,
    onCreateBackup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedEngineTab by remember { mutableStateOf(BrowserEngineMode.CHROMIUM.code) }
    var editingApi by remember { mutableStateOf<ApiIntegrationEntity?>(null) }
    var backupLabel by remember { mutableStateOf("") }

    val versions = remember(selectedEngineTab, runtimeStatus.webViewVersionName) {
        EngineCatalog.getVersionsForEngine(selectedEngineTab, runtimeStatus.webViewVersionName)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings & Engine", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("Chromium Mod · Phone RAM & Local Storage only (No Cloud)", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }

        // Live Performance Engine Card (40-80+ FPS & Local RAM)
        item {
            PerformanceTelemetryCard(
                fps = liveFps,
                appRamUsedMb = perfMetrics.appRamUsedMb,
                appRamMaxMb = perfMetrics.appRamMaxMb,
                appStorageMb = perfMetrics.appStorageMb,
                cacheStorageMb = perfMetrics.cacheStorageMb,
                freeStorageGb = perfMetrics.deviceFreeStorageGb,
                onOptimizeRam = onOptimizeRam
            )
        }

        item {
            KsCard {
                Text("FPS & RAM Tuning", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text("Target Smooth Frame Rate", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Eco 40", "Smooth 40-80", "Ultra 60-80+").forEach { mode ->
                        FilterChip(
                            selected = preferences.fpsTargetMode == mode,
                            onClick = { onUpdatePerformancePrefs(mode, null, null, null) },
                            label = { Text(mode, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hardware Acceleration", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("GPU-accelerated Chromium Mod rendering", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Switch(checked = preferences.hardwareAccelEnabled, onCheckedChange = { onUpdatePerformancePrefs(null, null, it, null) })
                }
                HorizontalDivider(color = NavyBorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live FPS Pill in Browser", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Shows real-time frame rate during browsing", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Switch(checked = preferences.showFpsBadge, onCheckedChange = { onUpdatePerformancePrefs(null, null, null, it) })
                }
            }
        }

        // Runtime Engine Summary
        item {
            KsCard(borderColor = CyanPulse.copy(alpha = 0.25f)) {
                Text("INSTALLED CHROMIUM MOD ENGINE", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                Spacer(Modifier.height(4.dp))
                Text(runtimeStatus.webViewPackageName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Version ${runtimeStatus.webViewVersionName}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        if (runtimeStatus.multiProfileSupported) "Multi-Profile OK" else "Standard Store",
                        if (runtimeStatus.multiProfileSupported) StatusEmerald else StatusAmber
                    )
                    StatusPill(
                        if (runtimeStatus.proxyOverrideSupported) "ProxyController OK" else "No Proxy API",
                        if (runtimeStatus.proxyOverrideSupported) StatusEmerald else StatusAmber
                    )
                }
            }
        }

        // Browser Version Manager (up to 5 latest versions per engine)
        item {
            SectionHeader(
                title = "Browser Version Manager",
                subtitle = "Verified 5-release catalog (never spoofed via UA)"
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BrowserEngineMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedEngineTab == mode.code,
                        onClick = { selectedEngineTab = mode.code },
                        label = { Text(mode.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                    )
                }
            }
        }
        items(versions, key = { "${it.engineCode}_${it.version}" }) { v ->
            Surface(color = NavySurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${v.version} · ${v.channelLabel}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(v.compatibilityNote, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    StatusPill(
                        label = if (v.isInstalledRuntime) "Installed" else v.securityStatus,
                        color = if (v.isInstalledRuntime) StatusEmerald else if (v.securityStatus.contains("End")) StatusRose else StatusAmber
                    )
                }
            }
        }

        // 100% Local Phone Storage Backup (No Cloud!)
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Local Phone Storage Backup",
                subtitle = "Saved strictly on this device — zero cloud upload"
            )
            Spacer(Modifier.height(8.dp))
            KsCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = backupLabel,
                        onValueChange = { backupLabel = it },
                        placeholder = { Text("Local snapshot name", color = TextMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onCreateBackup(backupLabel.ifBlank { "Local ${SimpleDateFormat("MMM d HH:mm", Locale.US).format(Date())}" })
                            backupLabel = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Save") }
                }
                if (backups.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    backups.take(4).forEach { b ->
                        Text("• ${b.label} — ${b.profileCount} profiles (${(b.sizeBytes / 1024L).coerceAtLeast(1)} KB)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // Optional Local IP & DNS API Providers (No Cloud Sync)
        item {
            SectionHeader(
                title = "IP & Security APIs (Optional)",
                subtitle = "Local Keystore-encrypted keys only"
            )
        }
        items(apiIntegrations, key = { it.providerId }) { api ->
            Surface(color = NavySurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(api.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("${api.category} · ${api.pricingNote}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            label = if (api.isEnabled) "On" else "Off",
                            color = if (api.isEnabled) StatusEmerald else TextMuted
                        )
                        TextButton(onClick = { editingApi = api }) {
                            Text("Config", color = CyanPulse)
                        }
                    }
                }
            }
        }

        item {
            DisclosureNoticeCard(
                title = "100% On-Device Architecture",
                body = "KS_Work_PRO runs exclusively on your phone's storage (Room + internal sandboxed files) and RAM with hardware-accelerated Chromium Mod rendering. No cloud backup, no cloud database, and no external telemetry.",
                icon = Icons.Rounded.VerifiedUser,
                accent = StatusEmerald
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editingApi?.let { api ->
        var keyInput by remember { mutableStateOf("") }
        var enabled by remember { mutableStateOf(api.isEnabled) }
        var consent by remember { mutableStateOf(api.consentGranted) }
        AlertDialog(
            onDismissRequest = { editingApi = null },
            containerColor = NavyBase,
            title = { Text("Configure ${api.displayName}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(api.baseEndpoint, style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("API Key / Token (Keystore Encrypted)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Provider", color = TextPrimary)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Consent", color = TextPrimary)
                        Switch(checked = consent, onCheckedChange = { consent = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateApiIntegration(api, keyInput.ifBlank { null }, enabled, consent)
                        editingApi = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingApi = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
