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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BrowserProfileEntity
import com.example.data.local.DownloadItemEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KsCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DownloadsScreen(
    downloads: List<DownloadItemEntity>,
    profiles: List<BrowserProfileEntity>,
    onDeleteDownload: (DownloadItemEntity) -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(downloads, filter) {
        when (filter) {
            "DOWNLOAD" -> downloads.filter { it.itemType == "DOWNLOAD" }
            "CAPTURE" -> downloads.filter { it.itemType == "CAPTURE" }
            else -> downloads
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Downloads & Captures", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text("Stored privately per profile inside app-internal storage", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "DOWNLOAD" to "Downloads", "CAPTURE" to "Captures").forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanSoft, selectedLabelColor = CyanPulse)
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Download,
                        title = "No Files Yet",
                        subtitle = "Download a file or use the Page Capture icon in the Browser to save PNG snapshots per profile.",
                        actionLabel = "Open Browser",
                        onAction = onOpenBrowser
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val profileName = profiles.firstOrNull { it.id == item.profileId }?.name ?: "Profile"
                    val timeStr = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(item.createdAt))
                    val sizeKb = (item.sizeBytes / 1024L).coerceAtLeast(1L)
                    KsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (item.itemType == "CAPTURE") Icons.Rounded.Screenshot else Icons.Rounded.InsertDriveFile,
                                contentDescription = item.itemType,
                                tint = if (item.itemType == "CAPTURE") CyanPulse else BlueBright,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("$profileName · ${sizeKb} KB · $timeStr", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            StatusPill(
                                label = item.status,
                                color = when (item.status) {
                                    "Completed" -> StatusEmerald
                                    "Failed" -> StatusRose
                                    else -> StatusAmber
                                }
                            )
                            IconButton(onClick = { onDeleteDownload(item) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete file", tint = StatusRose, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
