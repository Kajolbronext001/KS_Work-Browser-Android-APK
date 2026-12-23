package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute

data class NavDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val primaryNavDestinations = listOf(
    NavDestination(AppRoute.DASHBOARD, "Dashboard", Icons.Rounded.SpaceDashboard, Icons.Outlined.SpaceDashboard, "nav_dashboard"),
    NavDestination(AppRoute.PROFILES, "Profiles", Icons.Rounded.SwitchAccount, Icons.Outlined.SwitchAccount, "nav_profiles"),
    NavDestination(AppRoute.BROWSER, "Browser", Icons.Rounded.Public, Icons.Outlined.Public, "nav_browser"),
    NavDestination(AppRoute.PROXIES, "Proxies", Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_proxies")
)

val allNavDestinations = listOf(
    NavDestination(AppRoute.DASHBOARD, "Dashboard", Icons.Rounded.SpaceDashboard, Icons.Outlined.SpaceDashboard, "nav_dashboard"),
    NavDestination(AppRoute.PROFILES, "Profiles", Icons.Rounded.SwitchAccount, Icons.Outlined.SwitchAccount, "nav_profiles"),
    NavDestination(AppRoute.PRESETS, "Presets", Icons.Rounded.Devices, Icons.Outlined.Devices, "nav_presets"),
    NavDestination(AppRoute.BROWSER, "Browser", Icons.Rounded.Public, Icons.Outlined.Public, "nav_browser"),
    NavDestination(AppRoute.PROXIES, "Proxies", Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_proxies"),
    NavDestination(AppRoute.PRIVACY, "Privacy", Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_privacy"),
    NavDestination(AppRoute.DOWNLOADS, "Downloads", Icons.Rounded.Download, Icons.Outlined.Download, "nav_downloads"),
    NavDestination(AppRoute.SETTINGS, "Settings", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings")
)

@Composable
fun KsBottomNavigationBar(
    currentRoute: AppRoute,
    onNavigate: (AppRoute) -> Unit,
    onOpenWorkspaceMenu: () -> Unit
) {
    val isSecondaryActive = currentRoute in listOf(
        AppRoute.PRESETS, AppRoute.PRIVACY, AppRoute.DOWNLOADS, AppRoute.SETTINGS
    )

    NavigationBar(
        containerColor = NavyBase.copy(alpha = 0.96f),
        contentColor = TextPrimary,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars
    ) {
        primaryNavDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest.route) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label
                    )
                },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CyanPulse,
                    selectedTextColor = CyanPulse,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                    indicatorColor = CyanSoft
                )
            )
        }
        NavigationBarItem(
            selected = isSecondaryActive,
            onClick = onOpenWorkspaceMenu,
            modifier = Modifier.testTag("nav_more"),
            icon = {
                Icon(
                    imageVector = if (isSecondaryActive) Icons.Rounded.GridView else Icons.Outlined.GridView,
                    contentDescription = "Workspace"
                )
            },
            label = { Text("More", maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = CyanPulse,
                selectedTextColor = CyanPulse,
                unselectedIconColor = TextMuted,
                unselectedTextColor = TextMuted,
                indicatorColor = CyanSoft
            )
        )
    }
}

@Composable
fun KsNavigationRail(
    currentRoute: AppRoute,
    onNavigate: (AppRoute) -> Unit
) {
    NavigationRail(
        containerColor = NavyBase,
        contentColor = TextPrimary,
        windowInsets = WindowInsets.systemBars,
        header = {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 12.dp)
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyanSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = "KS_Work_PRO",
                    tint = CyanPulse,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    ) {
        allNavDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest.route) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label
                    )
                },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = CyanPulse,
                    selectedTextColor = CyanPulse,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                    indicatorColor = CyanSoft
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceMenuSheet(
    currentRoute: AppRoute,
    onNavigate: (AppRoute) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetItems = listOf(
        Triple(AppRoute.PRESETS, "Device Presets", "10 manufacturers, verified specs"),
        Triple(AppRoute.PRIVACY, "Privacy & Security", "Trackers, DNS, Vault & Logs"),
        Triple(AppRoute.DOWNLOADS, "Downloads & Captures", "Profile-scoped files & PNG snapshots"),
        Triple(AppRoute.SETTINGS, "Settings & Engines", "Versions, API keys & backups")
    )
    val icons = listOf(
        Icons.Rounded.Devices,
        Icons.Rounded.Shield,
        Icons.Rounded.Download,
        Icons.Rounded.Tune
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NavyBase,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "KS_Work_PRO Workspace",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Your Virtual Workspace. Your Browser. Your Control.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            sheetItems.forEachIndexed { idx, (route, title, subtitle) ->
                val isSelected = currentRoute == route
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onNavigate(route)
                            onDismiss()
                        }
                        .testTag("sheet_${route.route}"),
                    color = if (isSelected) CyanSoft else NavySurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) CyanPulse.copy(alpha = 0.2f) else NavySurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icons[idx],
                                contentDescription = title,
                                tint = if (isSelected) CyanPulse else BlueBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }
                }
            }
        }
    }
}
