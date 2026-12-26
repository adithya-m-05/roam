package com.app.roam.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.roam.data.settings.CoordinateFormat
import com.app.roam.data.settings.GridDensity
import com.app.roam.data.settings.ImageQuality
import com.app.roam.data.settings.MapLayer
import com.app.roam.data.settings.MediaImportMode
import com.app.roam.data.settings.ThemeMode
import com.app.roam.ui.components.AmbientCanvas
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassCard
import com.app.roam.ui.components.GlassChip
import com.app.roam.ui.components.GlassIconButton
import com.app.roam.ui.components.GlassSegmentedSwitch
import com.app.roam.ui.components.canAuthenticateDevice
import com.app.roam.ui.components.glassSurface
import com.app.roam.ui.components.pressScaleClickable
import com.app.roam.ui.theme.LocalRoamPalette
import com.app.roam.ui.theme.RoamMotion
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.formatStorageSize
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalRoamPalette.current
    val context = LocalContext.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val s = state.settings

    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(2_600)
            viewModel.clearStatus()
        }
    }

    AmbientCanvas {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = statusTop + 14.dp,
                bottom = navBottom + 44.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                    Column {
                        Text(
                            text = "PREFERENCES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.6.sp,
                                color = palette.textTertiary
                            )
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.displaySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // APPEARANCE
            item(key = "section_appearance") { SectionLabel("APPEARANCE") }
            item(key = "appearance_card") {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SettingHeader(
                            icon = Icons.Rounded.Palette,
                            title = "Theme",
                            subtitle = "Obsidian darkroom or warm archival paper"
                        )
                        GlassSegmentedSwitch(
                            options = ThemeMode.entries.map { it.label },
                            selectedIndex = ThemeMode.entries.indexOf(s.themeMode),
                            onSelect = { viewModel.setThemeMode(ThemeMode.entries[it]) }
                        )

                        SettingDivider()

                        SettingToggleRow(
                            icon = Icons.Rounded.Vibration,
                            title = "Haptic Feedback",
                            subtitle = "Subtle tactile vibrations on taps & shutter",
                            checked = s.hapticsEnabled,
                            onCheckedChange = viewModel::setHapticsEnabled
                        )

                        SettingDivider()

                        SettingHeader(
                            icon = Icons.Rounded.GridView,
                            title = "Grid Density",
                            subtitle = "Columns shown in Photos grid"
                        )
                        GlassSegmentedSwitch(
                            options = GridDensity.entries.map { it.label },
                            selectedIndex = GridDensity.entries.indexOf(s.gridDensity),
                            onSelect = { viewModel.setGridDensity(GridDensity.entries[it]) }
                        )
                    }
                }
            }

            // STORAGE & MEDIA
            item(key = "section_storage") { SectionLabel("STORAGE & MEDIA") }
            item(key = "media_card") {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SettingHeader(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = "Gallery Import Mode",
                            subtitle = s.mediaImportMode.subtitle
                        )
                        GlassSegmentedSwitch(
                            options = listOf("Copy to Roam", "Reference"),
                            selectedIndex = MediaImportMode.entries.indexOf(s.mediaImportMode),
                            onSelect = { viewModel.setMediaImportMode(MediaImportMode.entries[it]) }
                        )

                        SettingDivider()

                        SettingHeader(
                            icon = Icons.Rounded.HighQuality,
                            title = "Copy Compression",
                            subtitle = "Applied when copying photos into Roam"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageQuality.entries.forEach { q ->
                                GlassChip(
                                    label = q.label,
                                    selected = s.imageQuality == q,
                                    accentColor = palette.textPrimary,
                                    onClick = { viewModel.setImageQuality(q) }
                                )
                            }
                        }

                        SettingDivider()

                        SettingToggleRow(
                            icon = Icons.Rounded.Link,
                            title = "Show Linked Badge",
                            subtitle = "Mark referenced Gallery items in grids",
                            checked = s.showLinkedBadge,
                            onCheckedChange = viewModel::setShowLinkedBadge
                        )

                        if (state.referencedMediaCount > 0) {
                            SettingDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${state.referencedMediaCount} linked ${if (state.referencedMediaCount == 1) "item" else "items"} stored outside Roam",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = palette.accentSand
                                )
                                GlassActionButton(
                                    label = "Save All Linked Media in App",
                                    icon = Icons.Rounded.DownloadForOffline,
                                    accentColor = palette.primaryButtonBg,
                                    isPrimary = true,
                                    enabled = !state.isBusy,
                                    onClick = viewModel::convertAllReferencedToLocal,
                                    modifier = Modifier.fillMaxWidth(),
                                    height = 46.dp
                                )
                            }
                        }
                    }
                }
            }

            // STORAGE USAGE & BACKUP
            item(key = "storage_stats_card") {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Storage Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        StorageRow("Journey folders", formatStorageSize(state.storage.journeysBytes))
                        StorageRow("Map tile cache", formatStorageSize(state.storage.mapCacheBytes))
                        StorageRow("Image cache", formatStorageSize(state.storage.imageCacheBytes))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassActionButton(
                                label = "Clear Map",
                                icon = Icons.Rounded.DeleteSweep,
                                isPrimary = false,
                                onClick = viewModel::clearMapCache,
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                            GlassActionButton(
                                label = "Clear Images",
                                icon = Icons.Rounded.CleaningServices,
                                isPrimary = false,
                                onClick = viewModel::clearImageCache,
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                        }

                        SettingDivider()

                        SettingHeader(
                            icon = Icons.Rounded.Archive,
                            title = "Export Backup (.zip)",
                            subtitle = "Saves all journeys, notes, and local media"
                        )
                        GlassActionButton(
                            label = if (state.isBusy) "Working..." else "Create Backup Archive",
                            icon = Icons.Rounded.Archive,
                            isPrimary = false,
                            enabled = !state.isBusy,
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                backupLauncher.launch("Roam_Backup_$stamp.zip")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp
                        )
                    }
                }
            }

            // MAP & LOCATION
            item(key = "section_map") { SectionLabel("MAP & LOCATION") }
            item(key = "map_card") {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SettingHeader(
                            icon = Icons.Rounded.Map,
                            title = "Default Map Layer",
                            subtitle = "Initial tile style when opening Map"
                        )
                        GlassSegmentedSwitch(
                            options = listOf("Dark", "Light", "Satellite"),
                            selectedIndex = MapLayer.entries.indexOf(s.defaultMapLayer),
                            onSelect = { viewModel.setDefaultMapLayer(MapLayer.entries[it]) }
                        )

                        SettingDivider()

                        SettingToggleRow(
                            icon = Icons.Rounded.MyLocation,
                            title = "Auto-Tag GPS",
                            subtitle = "Tag CameraX photos when permission is granted",
                            checked = s.autoTagGps,
                            onCheckedChange = viewModel::setAutoTagGps
                        )

                        SettingDivider()

                        SettingHeader(
                            icon = Icons.Rounded.MyLocation,
                            title = "Coordinate Format",
                            subtitle = "Shown in Details & Lightbox overlays"
                        )
                        GlassSegmentedSwitch(
                            options = CoordinateFormat.entries.map { it.label },
                            selectedIndex = CoordinateFormat.entries.indexOf(s.coordinateFormat),
                            onSelect = { viewModel.setCoordinateFormat(CoordinateFormat.entries[it]) }
                        )
                    }
                }
            }

            // PRIVACY & ABOUT
            item(key = "section_privacy") { SectionLabel("PRIVACY & ABOUT") }
            item(key = "privacy_card") {
                val activity = context as? FragmentActivity
                val canLock = remember(activity) {
                    activity?.let { canAuthenticateDevice(it) } ?: false
                }
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingToggleRow(
                            icon = Icons.Rounded.Fingerprint,
                            title = "App Lock (Biometric / PIN)",
                            subtitle = if (canLock) {
                                "Require unlock when reopening Roam"
                            } else {
                                "Set up a screen lock in Android Settings first"
                            },
                            checked = s.appLockEnabled && canLock,
                            enabled = canLock,
                            onCheckedChange = viewModel::setAppLockEnabled
                        )

                        SettingDivider()

                        ActionRow(
                            icon = Icons.Rounded.Security,
                            title = "App Permissions",
                            subtitle = "Manage Camera & Location in Android Settings",
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        )

                        SettingDivider()

                        ActionRow(
                            icon = Icons.Rounded.OpenInNew,
                            title = "Roam on GitHub",
                            subtitle = "v$appVersion · ${state.totalJourneys} journeys · ${state.totalMedia} items",
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/adithya-m-05/roam"))
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // Transient feedback pill
        AnimatedVisibility(
            visible = state.statusMessage != null || state.isBusy,
            enter = fadeIn(RoamMotion.FloatSnappy) + slideInVertically(RoamMotion.OffsetSmooth) { it / 2 },
            exit = fadeOut(RoamMotion.FloatSnappy) + slideOutVertically(RoamMotion.OffsetSmooth) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = palette.glassFillDark,
                        tint = palette.borderTint
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = palette.textPrimary,
                        strokeWidth = 2.dp
                    )
                    Text("Processing...", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                } else {
                    Text(state.statusMessage.orEmpty(), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalRoamPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.6.sp,
            color = palette.textTertiary
        ),
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}

@Composable
private fun SettingDivider() {
    val palette = LocalRoamPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(palette.divider)
    )
}

@Composable
private fun SettingHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = LocalRoamPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = palette.textPrimary, modifier = Modifier.size(19.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalRoamPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(enabled = enabled, pressedScale = 0.99f, haptic = true) {
                onCheckedChange(!checked)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            icon,
            null,
            tint = if (enabled) palette.textPrimary else palette.textTertiary,
            modifier = Modifier.size(19.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) palette.textPrimary else palette.textTertiary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
        Spacer(Modifier.width(4.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.primaryButtonContent,
                checkedTrackColor = palette.primaryButtonBg,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surface,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun StorageRow(label: String, value: String) {
    val palette = LocalRoamPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalRoamPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(pressedScale = 0.98f, haptic = true, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = palette.textPrimary, modifier = Modifier.size(19.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        }
        Icon(
            Icons.Rounded.OpenInNew,
            null,
            tint = palette.textTertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}
