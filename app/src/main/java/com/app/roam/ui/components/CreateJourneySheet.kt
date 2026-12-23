package com.app.roam.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.roam.data.model.Journey
import com.app.roam.data.model.JourneyCategory
import com.app.roam.media.LocationHelper
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.GlassFill
import com.app.roam.ui.theme.GlassFillStrong
import com.app.roam.ui.theme.ObsidianBase
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.TextSecondary
import com.app.roam.ui.theme.TextTertiary
import com.app.roam.ui.util.accentColor
import com.app.roam.ui.util.formatCoordinates
import com.app.roam.ui.util.icon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateJourneySheet(
    locationHelper: LocationHelper,
    existingJourney: Journey? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        category: JourneyCategory,
        isWishlist: Boolean,
        latitude: Double?,
        longitude: Double?,
        locationName: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var title by remember { mutableStateOf(existingJourney?.title.orEmpty()) }
    var description by remember { mutableStateOf(existingJourney?.description.orEmpty()) }
    var category by remember { mutableStateOf(existingJourney?.category ?: JourneyCategory.TRIP) }
    var isWishlist by remember { mutableStateOf(existingJourney?.isWishlist ?: false) }
    var latitude by remember { mutableStateOf(existingJourney?.latitude) }
    var longitude by remember { mutableStateOf(existingJourney?.longitude) }
    var locationName by remember { mutableStateOf(existingJourney?.locationName.orEmpty()) }

    var isLocating by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var showLocationRationale by remember { mutableStateOf(false) }

    fun fetchLocation() {
        scope.launch {
            isLocating = true
            locationError = null
            val tagged = locationHelper.getCurrentLocation(reverseGeocode = true)
            isLocating = false
            if (tagged != null) {
                latitude = tagged.latitude
                longitude = tagged.longitude
                if (locationName.isBlank()) {
                    locationName = tagged.locationName
                        ?: formatCoordinates(tagged.latitude, tagged.longitude)
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                locationError = "Couldn't read GPS right now. Try again outdoors or type a place name."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocation()
        } else {
            locationError = "Location permission denied — you can still name the place manually."
        }
    }

    if (showLocationRationale) {
        GlassPermissionDialog(
            icon = Icons.Rounded.MyLocation,
            title = "Pin your current spot?",
            message = "Roam uses precise location only when you tap Auto-tag so this journey appears on your personal map. Your coordinates never leave your device.",
            confirmLabel = "Enable GPS",
            accentColor = AccentTeal,
            onConfirm = {
                showLocationRationale = false
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onDismiss = { showLocationRationale = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF00D1118),
        contentColor = TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
        },
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingJourney == null) "New Journey" else "Edit Journey",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (existingJourney == null) {
                            "Creates an isolated photo & note folder"
                        } else {
                            "Update folder details and map pin"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    onClick = onDismiss,
                    size = 38.dp
                )
            }

            // Title Field
            GlassInputField(
                label = "Journey title",
                value = title,
                onValueChange = { title = it },
                placeholder = "Pacific Coast sunset drive",
                singleLine = true
            )

            // Description Field
            GlassInputField(
                label = "Short story or note (optional)",
                value = description,
                onValueChange = { description = it },
                placeholder = "Salt air, golden fog rolling over the cliffs...",
                singleLine = false,
                minHeight = 76.dp
            )

            // Category Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JourneyCategory.entries.forEach { cat ->
                        GlassChip(
                            label = cat.label,
                            selected = category == cat,
                            icon = cat.icon(),
                            accentColor = cat.accentColor(),
                            onClick = { category = cat }
                        )
                    }
                }
            }

            // Location Pin Section
            GlassCard(
                shape = RoundedCornerShape(20.dp),
                fillColor = GlassFill,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (latitude != null) AccentTeal else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Map Location",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        GlassChip(
                            label = if (isLocating) "Locating..." else "Auto-tag GPS",
                            selected = latitude != null,
                            icon = if (isLocating) null else Icons.Rounded.MyLocation,
                            accentColor = AccentTeal,
                            onClick = {
                                if (!isLocating) {
                                    if (locationHelper.hasLocationPermission()) {
                                        fetchLocation()
                                    } else {
                                        showLocationRationale = true
                                    }
                                }
                            }
                        )
                    }

                    if (isLocating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = AccentTeal,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Fetching precise GPS coordinates...",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    GlassInputField(
                        label = null,
                        value = locationName,
                        onValueChange = { locationName = it },
                        placeholder = "Place name (e.g., Big Sur Overlook)",
                        singleLine = true
                    )

                    if (latitude != null && longitude != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatCoordinates(latitude!!, longitude!!),
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentTeal
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.pressScaleClickable {
                                    latitude = null
                                    longitude = null
                                }
                            )
                        }
                    }

                    locationError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentAmber
                        )
                    }
                }
            }

            // Wishlist Toggle
            GlassCard(
                shape = RoundedCornerShape(20.dp),
                fillColor = if (isWishlist) AccentAmber.copy(alpha = 0.12f) else GlassFill,
                tint = if (isWishlist) AccentAmber else Color.White,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                onClick = { isWishlist = !isWishlist }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isWishlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = if (isWishlist) AccentAmber else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mark as Wishlist",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = "Pin as a spot you want to visit later",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isWishlist,
                        onCheckedChange = { isWishlist = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBase,
                            checkedTrackColor = AccentAmber,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = GlassFillStrong,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            // Save Button
            Spacer(Modifier.height(4.dp))
            GlassActionButton(
                label = if (existingJourney == null) "Create Journey Folder" else "Save Changes",
                enabled = title.isNotBlank(),
                accentColor = if (isWishlist) AccentAmber else AccentTeal,
                onClick = {
                    if (title.isNotBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            title.trim(),
                            description.trim(),
                            category,
                            isWishlist,
                            latitude,
                            longitude,
                            locationName.trim().ifBlank { null }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp
            )
        }
    }
}

@Composable
fun GlassInputField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: androidx.compose.ui.unit.Dp = 48.dp
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(
                    width = 1.dp,
                    brush = glassBorderBrush(topAlpha = 0.18f, bottomAlpha = 0.04f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .height(if (singleLine) 22.dp else minHeight),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                cursorBrush = SolidColor(AccentTeal),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
