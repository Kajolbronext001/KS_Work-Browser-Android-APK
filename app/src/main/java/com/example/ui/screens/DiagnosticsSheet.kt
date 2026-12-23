package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.BrowserProfileEntity
import com.example.ui.components.DisclosureNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.viewmodel.DiagnosticSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsSheet(
    profile: BrowserProfileEntity,
    runtimeStatus: RuntimeEngineStatus,
    snapshot: DiagnosticSnapshot,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NavyBase,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Biotech, null, tint = CyanPulse)
                Text("Device Consistency Checker", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
            Text("Live JS inspection inside active WebView", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            Spacer(Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    DisclosureNoticeCard(
                        title = "Simulated vs Engine-Controlled",
                        body = "Badges indicate whether each property is configured by your virtual profile or governed directly by the Chromium engine & Android OS.",
                        icon = Icons.Rounded.VerifiedUser,
                        accent = CyanPulse
                    )
                }
                item { DiagItem("Storage Isolation", if (runtimeStatus.multiProfileSupported) "OS-level Multi-Profile Store active" else "Standard WebView store (upgrade 116+)", "ENGINE / OS", if (runtimeStatus.multiProfileSupported) StatusEmerald else StatusAmber) }
                item { DiagItem("User-Agent Header", snapshot.userAgent, "CONFIGURABLE", CyanPulse) }
                item { DiagItem("Client Hints (UA-CH)", snapshot.uaData, "ENGINE / OS", StatusAmber) }
                item { DiagItem("Viewport / DPR", "${snapshot.viewport} (Target: ${profile.viewportWidth}×${profile.viewportHeight} @${profile.screenDensity}x)", "SIMULATED", BlueBright) }
                item { DiagItem("Platform String", snapshot.platform, "ENGINE / OS", StatusAmber) }
                item { DiagItem("Language / Locales", "${snapshot.language} (${snapshot.languages})", "ENGINE / OS", StatusAmber) }
                item { DiagItem("Time Zone", "${snapshot.timezone} (Preset: ${profile.timeZone})", "ENGINE / OS", StatusAmber) }
                item { DiagItem("Canvas Rendering", snapshot.canvas, "ENGINE / OS", BlueBright) }
                item { DiagItem("WebGL Renderer", snapshot.webgl, "ENGINE / OS", StatusAmber) }
                item { DiagItem("WebGPU Capability", snapshot.webgpu, "ENGINE / OS", BlueBright) }
                item { DiagItem("Font Availability", snapshot.fonts, "ENGINE / OS", BlueBright) }
                item { DiagItem("Audio API", snapshot.audio, "ENGINE / OS", StatusEmerald) }
                item { DiagItem("Media Devices API", snapshot.media, "ENGINE / OS", StatusEmerald) }
                item { DiagItem("Storage APIs", snapshot.storage, "ISOLATED", StatusEmerald) }
                item { DiagItem("Touch Points", snapshot.touchPoints.toString(), "ENGINE / OS", BlueBright) }
                item { DiagItem("JavaScript Features", snapshot.jsVersion, "ENGINE / OS", StatusEmerald) }
            }
        }
    }
}

@Composable
private fun DiagItem(label: String, value: String, sourceTag: String, tagColor: Color) {
    Surface(
        color = NavySurface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                StatusPill(sourceTag, tagColor)
            }
            Text(value.ifBlank { "Unavailable" }, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
