package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.BrowserEngineMode
import com.example.data.catalog.DeviceCatalog
import com.example.data.catalog.EngineCatalog
import com.example.data.catalog.RuntimeEngineStatus
import com.example.data.local.BrowserProfileEntity
import com.example.data.local.ProxyConfigEntity
import com.example.ui.components.DisclosureNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import java.util.UUID

/**
 * Full 10-step Create / Edit Profile Wizard matching the specification:
 * 1: Profile Name
 * 2: Device Manufacturer
 * 3: Device Model
 * 4: Browser Engine
 * 5: Browser Version
 * 6: Display Configuration
 * 7: Language & Time Zone
 * 8: Proxy Configuration
 * 9: Privacy Settings
 * 10: Review & Save Profile
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileWizardSheet(
    editingProfile: BrowserProfileEntity?,
    preselectedPreset: Pair<String, String>?,
    proxies: List<ProxyConfigEntity>,
    runtimeStatus: RuntimeEngineStatus,
    onSave: (BrowserProfileEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultPreset = preselectedPreset?.let { (m, mdl) -> DeviceCatalog.find(m, mdl) }
        ?: DeviceCatalog.presets.first()

    var step by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf(editingProfile?.name ?: "") }
    var groupName by remember { mutableStateOf(editingProfile?.groupName ?: "QA Testing") }
    var notes by remember { mutableStateOf(editingProfile?.notes ?: "") }
    var manufacturer by remember { mutableStateOf(editingProfile?.manufacturer ?: defaultPreset.manufacturer) }
    var model by remember { mutableStateOf(editingProfile?.deviceModel ?: defaultPreset.model) }
    var engineCode by remember { mutableStateOf(editingProfile?.browserEngine ?: BrowserEngineMode.CHROMIUM.code) }
    var browserVersion by remember {
        mutableStateOf(
            editingProfile?.browserVersion
                ?: runtimeStatus.webViewVersionName.takeIf { it != "Unavailable" }
                ?: "134.0.6998"
        )
    }
    var viewportWidth by remember { mutableStateOf((editingProfile?.viewportWidth ?: defaultPreset.viewportWidthDp).toString()) }
    var viewportHeight by remember { mutableStateOf((editingProfile?.viewportHeight ?: defaultPreset.viewportHeightDp).toString()) }
    var density by remember { mutableStateOf((editingProfile?.screenDensity ?: defaultPreset.pixelRatio).toString()) }
    var orientation by remember { mutableStateOf(editingProfile?.orientation ?: "Portrait") }
    var colorScheme by remember { mutableStateOf(editingProfile?.colorScheme ?: "Dark") }
    var touchEnabled by remember { mutableStateOf(editingProfile?.touchEnabled ?: true) }
    var language by remember { mutableStateOf(editingProfile?.language ?: "en-US") }
    var timeZone by remember { mutableStateOf(editingProfile?.timeZone ?: "UTC") }
    var reducedMotion by remember { mutableStateOf(editingProfile?.reducedMotion ?: false) }
    var networkProfile by remember { mutableStateOf(editingProfile?.networkProfile ?: "Wi-Fi (Standard)") }
    var selectedProxyId by remember { mutableStateOf(editingProfile?.proxyId) }
    var trackerProtection by remember { mutableStateOf(editingProfile?.trackerProtection ?: true) }
    var adBlocking by remember { mutableStateOf(editingProfile?.adBlocking ?: true) }
    var httpsOnly by remember { mutableStateOf(editingProfile?.httpsOnly ?: true) }
    var block3pCookies by remember { mutableStateOf(editingProfile?.blockThirdPartyCookies ?: true) }
    var autoCleanup by remember { mutableStateOf(editingProfile?.autoCleanupOnExit ?: false) }

    val stepTitles = listOf(
        "Profile Name", "Manufacturer", "Device Model", "Browser Engine",
        "Browser Version", "Display Config", "Language & TZ", "Proxy Setup",
        "Privacy Controls", "Review & Save"
    )

    val modelsForMfr = remember(manufacturer) { DeviceCatalog.byManufacturer(manufacturer) }
    val selectedPresetObj = remember(manufacturer, model) {
        DeviceCatalog.find(manufacturer, model) ?: modelsForMfr.firstOrNull() ?: defaultPreset
    }
    val versionOptions = remember(engineCode, runtimeStatus.webViewVersionName) {
        EngineCatalog.getVersionsForEngine(engineCode, runtimeStatus.webViewVersionName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NavyBase,
        contentColor = TextPrimary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Wizard Header + progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (editingProfile != null) "Edit Virtual Profile" else "Create Profile Wizard",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Step $step of 10 · ${stepTitles[step - 1]}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPulse
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close wizard", tint = TextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { step / 10f },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = CyanPulse,
                trackColor = NavySurfaceHigh
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Animated Step Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(targetState = step, label = "wizardStep") { current ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (current) {
                            1 -> {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("Profile Name") },
                                    placeholder = { Text("e.g., Client QA — Mobile Store") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("wizard_name_input")
                                )
                                OutlinedTextField(
                                    value = groupName,
                                    onValueChange = { groupName = it },
                                    label = { Text("Workspace Group") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text("Profile Notes (optional)") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            2 -> {
                                Text("Select virtual manufacturer (never reads physical phone model).", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                DeviceCatalog.manufacturers.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { mfr ->
                                            WizardChoiceCard(
                                                title = mfr,
                                                subtitle = "${DeviceCatalog.byManufacturer(mfr).size} models",
                                                selected = manufacturer == mfr,
                                                onClick = {
                                                    manufacturer = mfr
                                                    val first = DeviceCatalog.byManufacturer(mfr).firstOrNull()
                                                    if (first != null) {
                                                        model = first.model
                                                        viewportWidth = first.viewportWidthDp.toString()
                                                        viewportHeight = first.viewportHeightDp.toString()
                                                        density = first.pixelRatio.toString()
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            3 -> {
                                modelsForMfr.forEach { preset ->
                                    WizardChoiceCard(
                                        title = preset.model,
                                        subtitle = "${preset.resolutionLabel} · Viewport ${preset.viewportLabel} · ${preset.densityLabel}",
                                        selected = model == preset.model,
                                        onClick = {
                                            model = preset.model
                                            viewportWidth = preset.viewportWidthDp.toString()
                                            viewportHeight = preset.viewportHeightDp.toString()
                                            density = preset.pixelRatio.toString()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (selectedPresetObj.isIosCompatibilityOnly) {
                                    DisclosureNoticeCard(
                                        title = "iOS Compatibility Simulation",
                                        body = "Genuine iOS Safari execution requires an iOS device or cloud testing lab. This preset simulates viewport & UA compatibility on Chromium.",
                                        icon = Icons.Rounded.Info,
                                        accent = StatusAmber
                                    )
                                }
                            }
                            4 -> {
                                BrowserEngineMode.entries.forEach { eng ->
                                    WizardChoiceCard(
                                        title = eng.displayName,
                                        subtitle = "${eng.engineCore} — ${if (eng.isLocallyExecutable) "Available now" else "Module integration slot"}",
                                        selected = engineCode == eng.code,
                                        onClick = {
                                            engineCode = eng.code
                                            browserVersion = EngineCatalog.getVersionsForEngine(eng.code, runtimeStatus.webViewVersionName).first().version
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            5 -> {
                                Text("Up to 5 latest verified releases. Older engine binaries are never faked via UA spoofing.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                versionOptions.forEach { v ->
                                    WizardChoiceCard(
                                        title = "${v.version} (${v.channelLabel})",
                                        subtitle = "${v.securityStatus} · ${v.compatibilityNote}",
                                        selected = browserVersion == v.version,
                                        onClick = { browserVersion = v.version },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            6 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = viewportWidth,
                                        onValueChange = { viewportWidth = it.filter(Char::isDigit) },
                                        label = { Text("Width (dp)") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = viewportHeight,
                                        onValueChange = { viewportHeight = it.filter(Char::isDigit) },
                                        label = { Text("Height (dp)") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = density,
                                    onValueChange = { density = it },
                                    label = { Text("Pixel Ratio (DPR)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Portrait", "Landscape").forEach { o ->
                                        FilterChip(selected = orientation == o, onClick = { orientation = o }, label = { Text(o) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Dark", "Light", "System").forEach { cs ->
                                        FilterChip(selected = colorScheme == cs, onClick = { colorScheme = cs }, label = { Text(cs) })
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Touch Input Simulation", color = TextPrimary)
                                    Switch(checked = touchEnabled, onCheckedChange = { touchEnabled = it })
                                }
                            }
                            7 -> {
                                Text("Language & Locale", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                listOf("en-US", "en-GB", "de-DE", "fr-FR", "es-ES", "ja-JP", "hi-IN").chunked(4).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        row.forEach { lang ->
                                            FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                                        }
                                    }
                                }
                                Text("Time Zone", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                listOf("UTC", "America/New_York", "America/Los_Angeles", "Europe/London", "Europe/Berlin", "Asia/Tokyo", "Asia/Kolkata").forEach { tz ->
                                    WizardChoiceCard(title = tz, subtitle = "Configured virtual timezone", selected = timeZone == tz, onClick = { timeZone = tz }, modifier = Modifier.fillMaxWidth())
                                }
                                Text("Network Profile Label", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Wi-Fi (Standard)", "5G", "4G LTE").forEach { np ->
                                        FilterChip(selected = networkProfile == np, onClick = { networkProfile = np }, label = { Text(np) })
                                    }
                                }
                            }
                            8 -> {
                                WizardChoiceCard(
                                    title = "Direct Connection (No Proxy)",
                                    subtitle = "Uses standard network interface",
                                    selected = selectedProxyId == null,
                                    onClick = { selectedProxyId = null },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                proxies.forEach { p ->
                                    WizardChoiceCard(
                                        title = "${p.name} (${p.protocol})",
                                        subtitle = "${p.host}:${p.port} · ${p.status} · Score ${p.qualityScore}/100",
                                        selected = selectedProxyId == p.id,
                                        onClick = { selectedProxyId = p.id },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (proxies.isEmpty()) {
                                    DisclosureNoticeCard(
                                        title = "No Proxies Saved",
                                        body = "You can bind a proxy later from the Proxy Manager tab.",
                                        icon = Icons.Rounded.Hub,
                                        accent = BlueBright
                                    )
                                }
                            }
                            9 -> {
                                WizardToggleRow("Tracker Protection", "Blocks known analytics/tracker domains", trackerProtection) { trackerProtection = it }
                                WizardToggleRow("Ad Blocking", "Filters common ad network requests", adBlocking) { adBlocking = it }
                                WizardToggleRow("HTTPS Enforcement", "Upgrades & prefers encrypted TLS connections", httpsOnly) { httpsOnly = it }
                                WizardToggleRow("Block 3rd-Party Cookies", "Restricts cross-site tracking cookies", block3pCookies) { block3pCookies = it }
                                WizardToggleRow("Reduced Motion", "Sets prefers-reduced-motion hint", reducedMotion) { reducedMotion = it }
                                WizardToggleRow("Auto-Cleanup on Exit", "Flag session for cleanup after closing", autoCleanup) { autoCleanup = it }
                            }
                            10 -> {
                                val resolvedName = name.trim().ifBlank { "${selectedPresetObj.model} Workspace" }
                                Surface(color = NavySurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(resolvedName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        StatusPill(selectedPresetObj.manufacturer + " · " + selectedPresetObj.model, CyanPulse)
                                        Text("Engine: ${BrowserEngineMode.fromCode(engineCode).displayName} ($browserVersion)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text("Viewport: ${viewportWidth}×${viewportHeight} @${density}x · $orientation · $colorScheme", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text("Locale: $language · TZ: $timeZone · $networkProfile", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text("Proxy: ${proxies.firstOrNull { it.id == selectedProxyId }?.name ?: "Direct"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text("Privacy: Trackers=${if (trackerProtection) "On" else "Off"}, Ads=${if (adBlocking) "On" else "Off"}, HTTPS=${if (httpsOnly) "On" else "Off"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                DisclosureNoticeCard(
                                    title = "Isolation Scope",
                                    body = "This profile creates an independent storage container inside KS_Work_PRO. Virtual presets do not alter your phone's real hardware.",
                                    icon = Icons.Rounded.VerifiedUser,
                                    accent = CyanPulse
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (step > 1) step-- else onDismiss() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (step > 1) "Back" else "Cancel")
                }
                Button(
                    onClick = {
                        if (step < 10) {
                            step++
                        } else {
                            val id = editingProfile?.id ?: "prof_${UUID.randomUUID().toString().take(8)}"
                            val resolvedName = name.trim().ifBlank { "${selectedPresetObj.model} Workspace" }
                            val profile = BrowserProfileEntity(
                                id = id,
                                profileKey = editingProfile?.profileKey ?: "p_${id.takeLast(8)}_${System.currentTimeMillis() % 9999}",
                                name = resolvedName,
                                groupName = groupName.trim().ifBlank { "Default" },
                                manufacturer = manufacturer,
                                deviceModel = model,
                                osCompatibilityTarget = selectedPresetObj.osCompatibilityTarget,
                                browserEngine = engineCode,
                                browserVersion = browserVersion,
                                viewportWidth = viewportWidth.toIntOrNull()?.coerceIn(280, 2560) ?: selectedPresetObj.viewportWidthDp,
                                viewportHeight = viewportHeight.toIntOrNull()?.coerceIn(480, 2560) ?: selectedPresetObj.viewportHeightDp,
                                screenDensity = density.toFloatOrNull()?.coerceIn(1f, 5f) ?: selectedPresetObj.pixelRatio,
                                orientation = orientation,
                                touchEnabled = touchEnabled,
                                colorScheme = colorScheme,
                                language = language,
                                locale = language.replace("-", "_"),
                                timeZone = timeZone,
                                reducedMotion = reducedMotion,
                                networkProfile = networkProfile,
                                proxyId = selectedProxyId,
                                notes = notes.trim(),
                                trackerProtection = trackerProtection,
                                adBlocking = adBlocking,
                                httpsOnly = httpsOnly,
                                blockThirdPartyCookies = block3pCookies,
                                autoCleanupOnExit = autoCleanup,
                                userAgentOverride = selectedPresetObj.buildUserAgent(browserVersion),
                                isActive = true,
                                lastActiveAt = System.currentTimeMillis(),
                                lastUrl = editingProfile?.lastUrl ?: "https://www.wikipedia.org"
                            )
                            onSave(profile)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(if (step < 10) "wizard_next_btn" else "wizard_save_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) {
                    Text(if (step < 10) "Next" else "Save Profile", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(6.dp))
                    Icon(if (step < 10) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun WizardChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick),
        color = if (selected) CyanSoft else NavySurface,
        border = BorderStroke(1.dp, if (selected) CyanPulse else NavyBorderSubtle),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) CyanPulse else TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = CyanPulse, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun WizardToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = NavySurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
}
