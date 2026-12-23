package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun PrivacyCenterScreen(
    preferences: AppPreferences,
    activeProfile: BrowserProfileEntity?,
    runtimeStatus: RuntimeEngineStatus,
    vaultEntries: List<VaultEntryEntity>,
    securityLogs: List<SecurityLogEntity>,
    onUpdatePrivacy: (httpsOnly: Boolean?, trackerBlock: Boolean?, adBlock: Boolean?, safeBrowsing: Boolean?, secureDns: String?, webrtcPolicy: String?, telemetryConsent: Boolean?) -> Unit,
    onClearActiveSession: (BrowserProfileEntity) -> Unit,
    onSaveVaultEntry: (profileId: String?, label: String, domain: String, user: String, password: String) -> Unit,
    onDeleteVaultEntry: (String) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showVaultDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("privacy_center_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Shield Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, CyanPulse.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_privacy_shield),
                    contentDescription = "Privacy & Security Shield",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
                Box(
                    modifier = Modifier.matchParentSize().background(
                        Brush.horizontalGradient(
                            listOf(NavyVoid.copy(alpha = 0.92f), NavyDeep.copy(alpha = 0.55f))
                        )
                    )
                )
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill("ZERO HARDWARE ID ACCESS", StatusEmerald, showDot = true)
                    Text("Privacy & Security Center", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "TLS strict validation • Keystore AES-256-GCM • Session Isolation",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Core Protection Toggles
        item {
            SectionHeader(title = "Network & Content Shields")
            Spacer(Modifier.height(8.dp))
            KsCard {
                PrivacyToggle("Tracker Protection", "Blocks known analytics & pixel hosts", preferences.globalTrackerBlock) {
                    onUpdatePrivacy(null, it, null, null, null, null, null)
                }
                HorizontalDivider(color = NavyBorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                PrivacyToggle("Ad Blocking", "Filters common advertising request domains", preferences.globalAdBlock) {
                    onUpdatePrivacy(null, null, it, null, null, null, null)
                }
                HorizontalDivider(color = NavyBorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                PrivacyToggle("HTTPS Enforcement", "Upgrades HTTP URLs & enforces strict TLS", preferences.globalHttpsOnly) {
                    onUpdatePrivacy(it, null, null, null, null, null, null)
                }
                HorizontalDivider(color = NavyBorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                PrivacyToggle("Safe Browsing", "Uses WebView Safe Browsing when supported", preferences.safeBrowsingEnabled) {
                    onUpdatePrivacy(null, null, null, it, null, null, null)
                }
            }
        }

        // Secure DNS & WebRTC Controls
        item {
            KsCard {
                Text("Secure DNS Profile", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Cloudflare (1.1.1.1)", "Quad9 (9.9.9.9)", "System").forEach { dns ->
                        FilterChip(
                            selected = preferences.secureDnsProvider == dns,
                            onClick = { onUpdatePrivacy(null, null, null, null, dns, null, null) },
                            label = { Text(dns.substringBefore(" "), maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("WebRTC Diagnostics Policy", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Restrict Non-Proxied", "Disable ICE", "Default").forEach { policy ->
                        FilterChip(
                            selected = preferences.webrtcPolicy == policy,
                            onClick = { onUpdatePrivacy(null, null, null, null, null, policy, null) },
                            label = { Text(policy.substringBefore(" "), maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Certificate validation is always enforced. Runtime Multi-Profile store: ${if (runtimeStatus.multiProfileSupported) "Active" else "Upgrade WebView 116+"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        // One-Tap Session Cleanup
        if (activeProfile != null) {
            item {
                KsCard(borderColor = StatusAmber.copy(alpha = 0.30f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Session Cleanup", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Wipes cookies, cache, storage & history for '${activeProfile.name}'", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Button(
                            onClick = { onClearActiveSession(activeProfile) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = TextInverse),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Wipe Now")
                        }
                    }
                }
            }
        }

        // Secure Password Vault
        item {
            SectionHeader(
                title = "Secure Password Vault",
                subtitle = "AES-256-GCM via Android Keystore",
                actionLabel = "+ Add",
                onAction = { showVaultDialog = true }
            )
        }
        if (vaultEntries.isEmpty()) {
            item {
                KsCard {
                    Text("No credentials stored. Entries are encrypted locally with hardware-backed Android Keystore when available.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        } else {
            items(vaultEntries, key = { it.id }) { entry ->
                Surface(color = NavySurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VpnKey, null, tint = CyanPulse, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.siteLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${entry.domain} · ${entry.username}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("•••••••• (Encrypted)", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                        }
                        IconButton(onClick = { onDeleteVaultEntry(entry.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete vault item", tint = StatusRose, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }

        // 100% Local Storage & RAM Isolation Notice
        item {
            DisclosureNoticeCard(
                title = "100% Phone Storage & Local RAM Mode",
                body = "Cloud backup and remote sync are disabled. All profiles, cookies, bookmarks, notes, vault credentials, and downloads stay strictly inside your phone's local isolated storage and fast RAM.",
                icon = Icons.Rounded.VerifiedUser,
                accent = StatusEmerald
            )
        }

        // Security Logs
        item {
            SectionHeader(
                title = "Security Audit Log",
                subtitle = "${securityLogs.size} recorded events",
                actionLabel = if (securityLogs.isNotEmpty()) "Clear" else null,
                onAction = onClearLogs
            )
        }
        items(securityLogs.take(15), key = { it.id }) { log ->
            ActivityLogRow(log)
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showVaultDialog) {
        var site by remember { mutableStateOf("") }
        var domain by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVaultDialog = false },
            containerColor = NavyBase,
            title = { Text("Add Encrypted Credential", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = site, onValueChange = { site = it }, label = { Text("Site Label") }, singleLine = true)
                    OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Domain") }, singleLine = true)
                    OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Username / Email") }, singleLine = true)
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (site.isNotBlank() && pass.isNotBlank()) {
                            onSaveVaultEntry(activeProfile?.id, site, domain.ifBlank { site }, user, pass)
                            showVaultDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) { Text("Encrypt & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showVaultDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun PrivacyToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
