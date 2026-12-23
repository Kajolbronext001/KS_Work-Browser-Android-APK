package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.BrowserEngineMode
import com.example.data.catalog.DeviceCatalog
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.AppPreferences
import com.example.data.local.BrowserProfileEntity
import com.example.data.local.PerformanceMetrics
import com.example.data.local.ProxyConfigEntity
import com.example.data.local.SecurityLogEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(
    profiles: List<BrowserProfileEntity>,
    activeProfile: BrowserProfileEntity?,
    proxies: List<ProxyConfigEntity>,
    logs: List<SecurityLogEntity>,
    runtimeStatus: RuntimeEngineStatus,
    preferences: AppPreferences,
    perfMetrics: PerformanceMetrics,
    liveFps: Int,
    onOptimizeRam: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onLaunchProfile: (BrowserProfileEntity) -> Unit,
    onOpenNewProfileWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCount = profiles.count { it.isActive }
    val connectedProxies = proxies.count { it.status == "Connected" }
    val securityChecksPassed = listOf(
        preferences.globalHttpsOnly,
        preferences.globalTrackerBlock,
        preferences.globalAdBlock,
        preferences.safeBrowsingEnabled,
        runtimeStatus.multiProfileSupported
    ).count { it }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, CyanPulse.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_dashboard_hero),
                    contentDescription = "KS_Work_PRO virtual browser architecture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    NavyVoid.copy(alpha = 0.45f),
                                    NavyVoid.copy(alpha = 0.88f),
                                    NavyDeep.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = "CHROMIUM MOD · ${liveFps} FPS",
                            color = if (liveFps >= 40) StatusEmerald else StatusAmber,
                            showDot = true
                        )
                        StatusPill(
                            label = "LOCAL ULTRA",
                            color = CyanPulse,
                            backgroundColor = CyanSoft
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GradientPrimaryButton(
                            text = "Open Browser",
                            icon = Icons.Rounded.Public,
                            onClick = { onNavigate(AppRoute.BROWSER) },
                            modifier = Modifier.weight(1f).testTag("hero_open_browser")
                        )
                        OutlinedButton(
                            onClick = onOpenNewProfileWizard,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("hero_new_profile"),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CyanPulse.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanPulse)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Profile", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Live RAM + Phone Storage + Smooth FPS Telemetry Card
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

        // Active Workspace Card
        if (activeProfile != null) {
            item {
                val engine = BrowserEngineMode.fromCode(activeProfile.browserEngine)
                val boundProxy = activeProfile.proxyId?.let { id -> proxies.firstOrNull { it.id == id } }
                KsCard(
                    borderColor = CyanPulse.copy(alpha = 0.35f),
                    containerColor = NavySurfaceElevated.copy(alpha = 0.90f),
                    onClick = { onLaunchProfile(activeProfile) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Brush.linearGradient(listOf(BlueCore, CyanBright))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = TextInverse)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ACTIVE WORKSPACE", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                                Text(
                                    activeProfile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${activeProfile.manufacturer} ${activeProfile.deviceModel} • ${activeProfile.viewportWidth}×${activeProfile.viewportHeight}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onLaunchProfile(activeProfile) }) {
                            Icon(Icons.Rounded.ArrowOutward, contentDescription = "Launch profile", tint = CyanPulse)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(label = engine.shortLabel, color = BlueBright)
                        StatusPill(
                            label = if (boundProxy != null) "${boundProxy.protocol}: ${boundProxy.status}" else "Direct Network",
                            color = if (boundProxy?.status == "Connected") StatusEmerald else TextMuted
                        )
                        StatusPill(label = activeProfile.timeZone.substringAfter("/").replace("_", " "), color = StatusViolet)
                    }
                }
            }
        }

        // Core Telemetry Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Total Profiles",
                        value = profiles.size.toString(),
                        sublabel = "$activeCount Active",
                        accent = CyanPulse,
                        icon = Icons.Rounded.SwitchAccount,
                        modifier = Modifier.weight(1f).testTag("metric_profiles"),
                        onClick = { onNavigate(AppRoute.PROFILES) }
                    )
                    MetricTile(
                        label = "Device Presets",
                        value = DeviceCatalog.presets.size.toString(),
                        sublabel = "${DeviceCatalog.manufacturers.size} Brands",
                        accent = BlueBright,
                        icon = Icons.Rounded.Devices,
                        modifier = Modifier.weight(1f).testTag("metric_presets"),
                        onClick = { onNavigate(AppRoute.PRESETS) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Proxy Connections",
                        value = proxies.size.toString(),
                        sublabel = "$connectedProxies Verified",
                        accent = if (connectedProxies > 0) StatusEmerald else StatusAmber,
                        icon = Icons.Rounded.Hub,
                        modifier = Modifier.weight(1f).testTag("metric_proxies"),
                        onClick = { onNavigate(AppRoute.PROXIES) }
                    )
                    MetricTile(
                        label = "Security Controls",
                        value = "$securityChecksPassed/5",
                        sublabel = if (securityChecksPassed >= 4) "Hardened" else "Review",
                        accent = if (securityChecksPassed >= 4) StatusEmerald else StatusAmber,
                        icon = Icons.Rounded.Shield,
                        modifier = Modifier.weight(1f).testTag("metric_security"),
                        onClick = { onNavigate(AppRoute.PRIVACY) }
                    )
                }
            }
        }

        // Browser Engine Status
        item {
            SectionHeader(
                title = "Browser Engine Status",
                subtitle = "Verified runtime availability",
                actionLabel = "Versions",
                onAction = { onNavigate(AppRoute.SETTINGS) }
            )
            Spacer(modifier = Modifier.height(10.dp))
            KsCard {
                EngineStatusRow(
                    name = "Chrome / Chromium Mode",
                    detail = "WebView ${runtimeStatus.webViewVersionName}",
                    badge = "Installed",
                    badgeColor = StatusEmerald,
                    dotColor = EngineChrome
                )
                HorizontalDivider(color = NavyBorderSubtle, modifier = Modifier.padding(vertical = 10.dp))
                EngineStatusRow(
                    name = "Opera-Style Mode",
                    detail = "Chromium core + Speed Dial & Sidebar",
                    badge = "Active UI",
                    badgeColor = CyanPulse,
                    dotColor = EngineOpera
                )
                HorizontalDivider(color = NavyBorderSubtle, modifier = Modifier.padding(vertical = 10.dp))
                EngineStatusRow(
                    name = "Firefox Mode (GeckoView)",
                    detail = "Requires Mozilla Maven AAR module",
                    badge = "Module Ready",
                    badgeColor = StatusAmber,
                    dotColor = EngineFirefox
                )
            }
        }

        // Quick Workspace Actions
        item {
            SectionHeader(title = "Freelancer Quick Tools")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard("Presets", Icons.Rounded.Devices, BlueBright, Modifier.weight(1f)) {
                    onNavigate(AppRoute.PRESETS)
                }
                QuickActionCard("Privacy", Icons.Rounded.Shield, StatusEmerald, Modifier.weight(1f)) {
                    onNavigate(AppRoute.PRIVACY)
                }
                QuickActionCard("Downloads", Icons.Rounded.Download, CyanPulse, Modifier.weight(1f)) {
                    onNavigate(AppRoute.DOWNLOADS)
                }
                QuickActionCard("Settings", Icons.Rounded.Tune, StatusViolet, Modifier.weight(1f)) {
                    onNavigate(AppRoute.SETTINGS)
                }
            }
        }

        // Original Device Protection Disclosure
        item {
            DisclosureNoticeCard(
                title = stringResource(R.string.disclosure_banner_title),
                body = stringResource(R.string.disclosure_banner_body),
                icon = Icons.Rounded.VerifiedUser,
                accent = CyanPulse
            )
        }

        // Recent Activity
        item {
            SectionHeader(
                title = "Recent Activity",
                subtitle = "Isolation, proxy & engine events",
                actionLabel = "Security Center",
                onAction = { onNavigate(AppRoute.PRIVACY) }
            )
        }
        if (logs.isEmpty()) {
            item {
                Text("No events recorded yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        } else {
            items(logs.take(5), key = { it.id }) { log ->
                ActivityLogRow(log)
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun EngineStatusRow(
    name: String,
    detail: String,
    badge: String,
    badgeColor: Color,
    dotColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        StatusPill(label = badge, color = badgeColor)
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = NavySurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, NavyBorderSubtle),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
fun ActivityLogRow(log: SecurityLogEntity) {
    val color = when (log.severity) {
        "SUCCESS" -> StatusEmerald
        "WARN" -> StatusAmber
        "ERROR" -> StatusRose
        else -> BlueBright
    }
    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(log.timestamp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = NavySurface.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(1.dp, NavyBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(log.category, style = MaterialTheme.typography.labelSmall, color = color)
                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(log.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
