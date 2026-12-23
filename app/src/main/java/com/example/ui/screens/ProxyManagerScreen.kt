package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.crypto.KeystoreCrypto
import com.example.data.local.ProxyConfigEntity
import com.example.data.network.ProxyTestResult
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ProxyManagerScreen(
    proxies: List<ProxyConfigEntity>,
    testingProxyId: String?,
    directIpResult: ProxyTestResult?,
    isCheckingDirectIp: Boolean,
    onSaveProxy: (id: String?, name: String, protocol: String, host: String, port: Int, authEnabled: Boolean, username: String, password: String?, existingEnc: String) -> Unit,
    onDeleteProxy: (String) -> Unit,
    onTestProxy: (ProxyConfigEntity) -> Unit,
    onCheckDirectIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingProxy by remember { mutableStateOf<ProxyConfigEntity?>(null) }

    val bestScore = proxies.maxOfOrNull { it.qualityScore } ?: (directIpResult?.qualityScore ?: 0)
    val connectedCount = proxies.count { it.status == "Connected" }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("proxy_manager_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Proxy Manager", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("HTTP · HTTPS · SOCKS5 with Keystore encryption", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Button(
                    onClick = { editingProxy = null; showEditor = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("add_proxy_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Proxy")
                }
            }
        }

        // IP Quality Dashboard Card
        item {
            KsCard(borderColor = CyanPulse.copy(alpha = 0.30f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("IP QUALITY DASHBOARD", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                        Text(
                            text = if (bestScore > 0) "$bestScore / 100" else "Not tested",
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary
                        )
                    }
                    StatusPill(
                        label = "$connectedCount Connected",
                        color = if (connectedCount > 0) StatusEmerald else StatusAmber,
                        showDot = true
                    )
                }
                Spacer(Modifier.height(10.dp))
                ScoreGaugeBar(score = bestScore, label = "Reliability, Latency, DNS & Geo Consistency")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = directIpResult?.let {
                                "Direct IP: ${it.detectedIp.ifBlank { "Offline" }} (${it.country.ifBlank { "—" }})"
                            } ?: "Check current egress IP without proxy",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        directIpResult?.let {
                            if (it.isp.isNotBlank()) {
                                Text("${it.isp} ${it.asn}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onCheckDirectIp,
                        enabled = !isCheckingDirectIp,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("check_direct_ip_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isCheckingDirectIp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanPulse)
                        } else {
                            Text("Check IP", color = CyanPulse)
                        }
                    }
                }
            }
        }

        item {
            DisclosureNoticeCard(
                title = "Security & Anonymity Notice",
                body = "Proxy credentials are encrypted using Android Keystore (AES-256-GCM) and are never logged or exported. IP Quality scores reflect connection reliability and consistency — never 100% anonymity.",
                icon = Icons.Rounded.Lock,
                accent = CyanPulse
            )
        }

        if (proxies.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Hub,
                    title = "No Proxies Configured",
                    subtitle = "Add an HTTP, HTTPS, or SOCKS5 endpoint to test latency, IP geolocation, DNS consistency, and bind it to profiles.",
                    actionLabel = "Add First Proxy",
                    onAction = { editingProxy = null; showEditor = true }
                )
            }
        } else {
            items(proxies, key = { it.id }) { proxy ->
                ProxyCard(
                    proxy = proxy,
                    isTesting = testingProxyId == proxy.id,
                    onTest = { onTestProxy(proxy) },
                    onEdit = { editingProxy = proxy; showEditor = true },
                    onDelete = { onDeleteProxy(proxy.id) }
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showEditor) {
        ProxyEditorSheet(
            existing = editingProxy,
            onSave = { id, name, proto, host, port, auth, user, pass, enc ->
                onSaveProxy(id, name, proto, host, port, auth, user, pass, enc)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun ProxyCard(
    proxy: ProxyConfigEntity,
    isTesting: Boolean,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (proxy.status) {
        "Connected" -> StatusEmerald
        "Failed", "Timeout", "Auth Error" -> StatusRose
        else -> StatusAmber
    }
    KsCard(borderColor = statusColor.copy(alpha = 0.25f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(proxy.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("${proxy.protocol}://${proxy.host}:${proxy.port}", style = MaterialTheme.typography.labelMedium, color = CyanPulse)
            }
            StatusPill(proxy.status, statusColor, showDot = true)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(if (proxy.authEnabled) "Auth: Encrypted" else "No Auth", if (proxy.authEnabled) StatusEmerald else TextMuted)
            if (proxy.latencyMs > 0) StatusPill("${proxy.latencyMs} ms", BlueBright)
            if (proxy.ipv4Supported) StatusPill("IPv4", TextSecondary, NavySurfaceElevated)
            if (proxy.ipv6Supported) StatusPill("IPv6", CyanPulse, CyanSoft)
        }
        if (proxy.lastIp.isNotBlank() || proxy.country.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "IP: ${proxy.lastIp} · ${listOf(proxy.city, proxy.country).filter { it.isNotBlank() }.joinToString(", ")} · ${proxy.isp} ${proxy.asn}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = "DNS: ${proxy.dnsLeakStatus} · WebRTC: ${proxy.webrtcStatus} · Stability: ${proxy.stabilityPct}%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        if (proxy.qualityScore > 0) {
            Spacer(Modifier.height(8.dp))
            ScoreGaugeBar(score = proxy.qualityScore, label = "IP Quality Score")
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, "Edit proxy", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete proxy", tint = StatusRose, modifier = Modifier.size(19.dp))
                }
            }
            Button(
                onClick = onTest,
                enabled = !isTesting,
                modifier = Modifier.heightIn(min = 48.dp).testTag("test_proxy_${proxy.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavySurfaceHigh, contentColor = CyanPulse)
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanPulse)
                    Spacer(Modifier.width(8.dp))
                    Text("Testing...")
                } else {
                    Icon(Icons.Rounded.NetworkCheck, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test Connection")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProxyEditorSheet(
    existing: ProxyConfigEntity?,
    onSave: (String?, String, String, String, Int, Boolean, String, String?, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var protocol by remember { mutableStateOf(existing?.protocol ?: "HTTP") }
    var host by remember { mutableStateOf(existing?.host ?: "") }
    var portText by remember { mutableStateOf(existing?.port?.toString() ?: "8080") }
    var authEnabled by remember { mutableStateOf(existing?.authEnabled ?: false) }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NavyBase, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (existing != null) "Edit Proxy" else "Add Proxy Connection", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("HTTP", "HTTPS", "SOCKS5").forEach { proto ->
                    FilterChip(
                        selected = protocol == proto,
                        onClick = { protocol = proto },
                        label = { Text(proto) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                    )
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Proxy Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("IP / Hostname") }, singleLine = true, modifier = Modifier.weight(2f))
                OutlinedTextField(value = portText, onValueChange = { portText = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Authentication Required", color = TextPrimary)
                Switch(checked = authEnabled, onCheckedChange = { authEnabled = it })
            }
            if (authEnabled) {
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (existing?.encryptedPassword?.isNotBlank() == true) "New Password (leave blank to keep)" else "Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = { Text(KeystoreCrypto.maskForDisplay(existing?.encryptedPassword?.isNotBlank() == true)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            validationError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = StatusRose) }
            Button(
                onClick = {
                    val port = portText.toIntOrNull()
                    when {
                        host.isBlank() -> validationError = "Hostname or IP address is required."
                        port == null || port !in 1..65535 -> validationError = "Port must be between 1 and 65535."
                        else -> onSave(existing?.id, name, protocol, host, port, authEnabled, username, password.ifBlank { null }, existing?.encryptedPassword.orEmpty())
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_proxy_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
            ) {
                Text("Save Encrypted Proxy", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
