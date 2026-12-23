package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.DeviceCatalog
import com.example.data.catalog.DevicePreset
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DevicePresetsScreen(
    onUsePresetForNewProfile: (DevicePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedManufacturer by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(selectedManufacturer, search) {
        DeviceCatalog.presets.filter { preset ->
            val matchMfr = selectedManufacturer == "All" || preset.manufacturer == selectedManufacturer
            val q = search.trim().lowercase()
            val matchQ = q.isEmpty() || preset.model.lowercase().contains(q) || preset.manufacturer.lowercase().contains(q) || preset.category.lowercase().contains(q)
            matchMfr && matchQ
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Device Presets", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                "${DeviceCatalog.presets.size} verified specs across ${DeviceCatalog.manufacturers.size} manufacturers",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Filter models (e.g., Ultra, iPhone, Fold)...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextMuted) },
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (listOf("All") + DeviceCatalog.manufacturers).forEach { mfr ->
                FilterChip(
                    selected = selectedManufacturer == mfr,
                    onClick = { selectedManufacturer = mfr },
                    label = { Text(mfr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanSoft,
                        selectedLabelColor = CyanPulse,
                        containerColor = NavySurface,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DisclosureNoticeCard(
                    title = "Hardware Separation & iOS Note",
                    body = "All presets are independent virtual specifications — your physical phone model is never copied. Apple iPhone presets simulate viewport & UA compatibility only; real iOS Safari testing requires an iOS device or cloud lab.",
                    icon = Icons.Rounded.VerifiedUser,
                    accent = CyanPulse
                )
            }
            items(filtered, key = { it.id }) { preset ->
                DevicePresetCard(preset = preset, onUsePreset = { onUsePresetForNewProfile(preset) })
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DevicePresetCard(
    preset: DevicePreset,
    onUsePreset: () -> Unit
) {
    KsCard(
        borderColor = if (preset.isIosCompatibilityOnly) StatusAmber.copy(alpha = 0.28f) else NavyBorderSubtle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.manufacturer.uppercase(), style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                Text(preset.model, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(preset.osCompatibilityTarget, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            StatusPill(
                label = if (preset.isIosCompatibilityOnly) "COMPAT SIM" else preset.category.uppercase(),
                color = if (preset.isIosCompatibilityOnly) StatusAmber else BlueBright
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpecChip("Res", preset.resolutionLabel, Modifier.weight(1f))
            SpecChip("Viewport", preset.viewportLabel, Modifier.weight(1f))
            SpecChip("DPR", preset.densityLabel, Modifier.weight(0.7f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            preset.supportedCapabilities.forEach { cap ->
                StatusPill(cap, TextSecondary, NavySurfaceElevated)
            }
        }
        if (preset.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(preset.notes, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onUsePreset,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("use_preset_${preset.id}"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavySurfaceHigh, contentColor = CyanPulse)
        ) {
            Icon(Icons.Rounded.AddCircleOutline, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Create Profile With Preset", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SpecChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = NavySurfaceElevated,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}
