package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.BrowserEngineMode
import com.example.data.local.BrowserProfileEntity
import com.example.data.local.ProxyConfigEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfilesScreen(
    profiles: List<BrowserProfileEntity>,
    proxies: List<ProxyConfigEntity>,
    exportedJson: String?,
    onClearExportedJson: () -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (BrowserProfileEntity) -> Unit,
    onLaunch: (BrowserProfileEntity) -> Unit,
    onDuplicate: (BrowserProfileEntity) -> Unit,
    onDelete: (BrowserProfileEntity) -> Unit,
    onToggleLock: (BrowserProfileEntity) -> Unit,
    onExport: (BrowserProfileEntity) -> Unit,
    onImportJson: (String) -> Unit,
    onClearSession: (BrowserProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("All") }
    var showImportDialog by remember { mutableStateOf(false) }
    var profilePendingDelete by remember { mutableStateOf<BrowserProfileEntity?>(null) }
    val clipboard = LocalClipboardManager.current

    val groups = remember(profiles) {
        listOf("All") + profiles.map { it.groupName }.distinct().sorted()
    }
    val filtered = remember(profiles, searchQuery, selectedGroup) {
        profiles.filter { p ->
            val matchGroup = selectedGroup == "All" || p.groupName.equals(selectedGroup, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.deviceModel.lowercase().contains(q) ||
                p.manufacturer.lowercase().contains(q) ||
                p.groupName.lowercase().contains(q)
            matchGroup && matchQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Profiles", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("${profiles.size} isolated virtual containers", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            IconButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.testTag("import_profile_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = "Import profile JSON", tint = CyanPulse)
            }
            Button(
                onClick = onCreateNew,
                modifier = Modifier.heightIn(min = 48.dp).testTag("create_profile_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search profiles, devices, groups...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NavySurface,
                unfocusedContainerColor = NavySurface,
                focusedBorderColor = CyanPulse,
                unfocusedBorderColor = NavyBorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("profile_search_input")
        )

        // Group Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            groups.forEach { group ->
                val selected = selectedGroup == group
                FilterChip(
                    selected = selected,
                    onClick = { selectedGroup = group },
                    label = { Text(group) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanSoft,
                        selectedLabelColor = CyanPulse,
                        containerColor = NavySurface,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        // Profile Cards List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.SwitchAccount,
                        title = "No matching profiles",
                        subtitle = "Create a new isolated browser profile using the 10-step wizard.",
                        actionLabel = "Launch Wizard",
                        onAction = onCreateNew
                    )
                }
            } else {
                items(filtered, key = { it.id }) { profile ->
                    val boundProxy = profile.proxyId?.let { id -> proxies.firstOrNull { it.id == id } }
                    ProfileCard(
                        profile = profile,
                        proxy = boundProxy,
                        onLaunch = { onLaunch(profile) },
                        onEdit = { onEdit(profile) },
                        onDuplicate = { onDuplicate(profile) },
                        onDelete = { profilePendingDelete = profile },
                        onToggleLock = { onToggleLock(profile) },
                        onExport = { onExport(profile) },
                        onClearSession = { onClearSession(profile) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Export JSON Modal
    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onClearExportedJson,
            containerColor = NavyBase,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Exported Profile JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        label = "Proxy passwords stripped for security",
                        color = StatusEmerald,
                        icon = Icons.Rounded.Lock
                    )
                    Surface(
                        color = NavyVoid,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        Text(
                            text = exportedJson.take(1500),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(exportedJson))
                        onClearExportedJson()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) {
                    Text("Copy JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = onClearExportedJson) { Text("Close", color = TextSecondary) }
            }
        )
    }

    // Import JSON Dialog
    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = NavyBase,
            titleContentColor = TextPrimary,
            title = { Text("Import Profile JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("Paste exported KS_Work_PRO JSON here...") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanPulse,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (jsonInput.isNotBlank()) {
                            onImportJson(jsonInput)
                            showImportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Delete Confirmation
    profilePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            containerColor = NavyBase,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete Profile?") },
            text = {
                Text("This permanently deletes '${target.name}' along with its isolated bookmarks, history, tabs, and saved captures.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target)
                        profilePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRose, contentColor = TextPrimary)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { profilePendingDelete = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun ProfileCard(
    profile: BrowserProfileEntity,
    proxy: ProxyConfigEntity?,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit,
    onExport: () -> Unit,
    onClearSession: () -> Unit
) {
    val engine = BrowserEngineMode.fromCode(profile.browserEngine)
    val lastActive = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(profile.lastActiveAt))
    var menuExpanded by remember { mutableStateOf(false) }

    KsCard(
        borderColor = if (profile.isActive) CyanPulse.copy(alpha = 0.5f) else NavyBorderSubtle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (profile.isActive) CyanSoft else NavySurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (profile.isLocked) Icons.Rounded.Lock else Icons.Rounded.Smartphone,
                    contentDescription = null,
                    tint = if (profile.isActive) CyanPulse else BlueBright,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (profile.isActive) {
                        StatusPill("ACTIVE", StatusEmerald, showDot = true)
                    }
                }
                Text(
                    text = "${profile.manufacturer} ${profile.deviceModel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = TextSecondary)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = NavySurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("Duplicate", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = CyanPulse) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (profile.isLocked) "Unlock Profile" else "Lock Profile", color = TextPrimary) },
                        leadingIcon = { Icon(if (profile.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null, tint = StatusAmber) },
                        onClick = { menuExpanded = false; onToggleLock() }
                    )
                    DropdownMenuItem(
                        text = { Text("Export Config JSON", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.FileDownload, null, tint = BlueBright) },
                        onClick = { menuExpanded = false; onExport() }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear Session Data", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.CleaningServices, null, tint = StatusAmber) },
                        onClick = { menuExpanded = false; onClearSession() }
                    )
                    HorizontalDivider(color = NavyBorder)
                    DropdownMenuItem(
                        text = { Text("Delete", color = StatusRose) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = StatusRose) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(label = engine.shortLabel, color = BlueBright)
            StatusPill(label = "v${profile.browserVersion.substringBefore(".")}", color = CyanPulse)
            StatusPill(
                label = if (proxy != null) "${proxy.protocol} · ${proxy.status}" else "Direct",
                color = if (proxy?.status == "Connected") StatusEmerald else TextMuted
            )
            StatusPill(label = profile.groupName, color = StatusViolet)
        }

        if (profile.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = profile.notes,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = NavyBorderSubtle)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Active $lastActive • ${profile.viewportWidth}×${profile.viewportHeight}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Edit", color = TextSecondary)
                }
                Button(
                    onClick = onLaunch,
                    enabled = !profile.isLocked,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_profile_${profile.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = TextInverse)
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (profile.isLocked) "Locked" else "Open", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
