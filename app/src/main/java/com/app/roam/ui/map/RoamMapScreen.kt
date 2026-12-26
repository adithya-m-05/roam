package com.app.roam.ui.map

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.app.roam.ui.theme.RoamMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.model.roamMediaExists
import com.app.roam.data.model.toRoamMediaModel
import com.app.roam.data.settings.MapLayer
import com.app.roam.ui.theme.LocalRoamPalette
import com.app.roam.ui.theme.LocalRoamSettings
import com.app.roam.media.LocationHelper
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassCard
import com.app.roam.ui.components.GlassChip
import com.app.roam.ui.components.GlassIconButton
import com.app.roam.ui.components.GlassPermissionDialog
import com.app.roam.ui.components.glassBorderBrush
import com.app.roam.ui.components.glassSurface
import com.app.roam.ui.components.pressScaleClickable
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.ObsidianBase
import com.app.roam.ui.theme.ObsidianElevated
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.TextSecondary
import com.app.roam.ui.theme.TextTertiary
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.accentColor
import com.app.roam.ui.util.formatCompactDate
import com.app.roam.ui.util.icon
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

@Composable
fun RoamMapScreen(
    viewModel: MapViewModel,
    locationHelper: LocationHelper,
    initialFocusJourneyId: String?,
    onOpenJourney: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalRoamPalette.current
    val settings = LocalRoamSettings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var hasInitialFramed by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var mapLayer by remember { mutableStateOf(settings.defaultMapLayer) }
    val obsidianFilter = remember { createObsidianMapFilter() }

    LaunchedEffect(initialFocusJourneyId) {
        if (initialFocusJourneyId != null) {
            viewModel.focusJourney(initialFocusJourneyId)
        }
    }

    fun recenterOnUser() {
        scope.launch {
            val loc = locationHelper.getCurrentLocation(reverseGeocode = false)
            if (loc != null) {
                mapViewRef?.controller?.animateTo(
                    GeoPoint(loc.latitude, loc.longitude),
                    13.5,
                    650L
                )
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) recenterOnUser()
    }

    // Properly tie osmdroid lifecycle without detaching a newly created MapView
    // when mapViewRef transitions from null -> MapView.
    val currentMapView = mapViewRef
    DisposableEffect(lifecycleOwner, currentMapView) {
        if (currentMapView != null) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> currentMapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> currentMapView.onPause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                currentMapView.onDetach()
            }
        } else {
            onDispose {}
        }
    }

    // Switch between Dark Street (OSM tinted), Light Street (OSM natural), and Satellite (Esri)
    LaunchedEffect(mapViewRef, mapLayer) {
        val map = mapViewRef ?: return@LaunchedEffect
        val tilesOverlay = map.overlayManager.tilesOverlay
        when (mapLayer) {
            MapLayer.SATELLITE -> {
                map.setTileSource(EsriSatelliteTileSource)
                tilesOverlay.setColorFilter(null)
                tilesOverlay.loadingBackgroundColor = ObsidianBase.toArgb()
                tilesOverlay.loadingLineColor = Color(0xFF1A222E).toArgb()
            }
            MapLayer.LIGHT -> {
                map.setTileSource(TileSourceFactory.MAPNIK)
                tilesOverlay.setColorFilter(null)
                tilesOverlay.loadingBackgroundColor = Color(0xFFEDEAE3).toArgb()
                tilesOverlay.loadingLineColor = Color(0xFFDCD8CF).toArgb()
            }
            MapLayer.DARK -> {
                map.setTileSource(TileSourceFactory.MAPNIK)
                tilesOverlay.setColorFilter(obsidianFilter)
                // Pre-invert placeholder colors so obsidianFilter keeps loading tiles dark
                tilesOverlay.loadingBackgroundColor = Color(0xFFEDEDED).toArgb()
                tilesOverlay.loadingLineColor = Color(0xFFDADADA).toArgb()
            }
        }
        map.invalidate()
    }

    // Update dark glowing markers whenever filtered list or selection changes
    LaunchedEffect(mapViewRef, state.pinnedJourneys, state.selectedJourney?.journey?.id) {
        val map = mapViewRef ?: return@LaunchedEffect
        map.overlays.clear()

        state.pinnedJourneys.forEach { summary ->
            val lat = summary.journey.latitude ?: return@forEach
            val lon = summary.journey.longitude ?: return@forEach
            val isSelected = summary.journey.id == state.selectedJourney?.journey?.id
            val isWishlist = summary.journey.isWishlist
            val pinColor = if (isWishlist) AccentAmber else AccentTeal

            val marker = Marker(map).apply {
                position = GeoPoint(lat, lon)
                title = summary.journey.title
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createGlowingPinDrawable(context, pinColor, isSelected)
                infoWindow = null // We show our custom frosted bottom card instead
                setOnMarkerClickListener { _, _ ->
                    viewModel.selectJourney(summary.journey.id)
                    map.controller.animateTo(position, map.zoomLevelDouble.coerceAtLeast(11.5), 450L)
                    true
                }
            }
            map.overlays.add(marker)
        }

        // Frame focus journey or all pins once
        val focusId = state.focusJourneyId
        if (focusId != null) {
            val target = state.pinnedJourneys.firstOrNull { it.journey.id == focusId }
            val lat = target?.journey?.latitude
            val lon = target?.journey?.longitude
            if (lat != null && lon != null) {
                map.controller.animateTo(GeoPoint(lat, lon), 13.0, 500L)
                hasInitialFramed = true
                viewModel.clearFocusRequest()
            }
        } else if (!hasInitialFramed && state.pinnedJourneys.isNotEmpty()) {
            val points = state.pinnedJourneys.mapNotNull {
                val lat = it.journey.latitude
                val lon = it.journey.longitude
                if (lat != null && lon != null) GeoPoint(lat, lon) else null
            }
            if (points.size == 1) {
                map.controller.setZoom(11.5)
                map.controller.setCenter(points.first())
            } else if (points.size > 1) {
                val box = BoundingBox.fromGeoPoints(points)
                map.post {
                    runCatching { map.zoomToBoundingBox(box, true, 160) }
                }
            }
            hasInitialFramed = true
        }

        map.invalidate()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        // Full-screen osmdroid MapView with custom dark obsidian color matrix
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = 2.5
                    maxZoomLevel = 19.0
                    controller.setZoom(3.5)
                    controller.setCenter(GeoPoint(28.6139, 77.2090))

                    // Apply custom obsidian dark tint ColorMatrix filter
                    overlayManager.tilesOverlay.setColorFilter(obsidianFilter)
                    overlayManager.tilesOverlay.loadingBackgroundColor = Color(0xFFEDEDED).toArgb()
                    overlayManager.tilesOverlay.loadingLineColor = Color(0xFFDADADA).toArgb()

                    // Dismiss preview card when tapping blank map area
                    setOnTouchListener { _, event ->
                        if (event.action == android.view.MotionEvent.ACTION_UP) {
                            // Markers consume their own tap
                        }
                        false
                    }
                    mapViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top vignette gradient to blend frosted bar smoothly
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusTop + 130.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xB8090B0E), Color.Transparent)
                    )
                )
        )

        // Top floating glass search & filter bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = statusTop + 12.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = Color(0xCC0C1016),
                        borderTopAlpha = 0.26f,
                        borderBottomAlpha = 0.06f,
                        elevation = 16.dp
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "Search pinned journeys...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextTertiary
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(AccentTeal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (state.searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .pressScaleClickable { viewModel.setSearchQuery("") }
                    )
                }
            }

            // Pin filter chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChip(
                    label = "All (${state.visitedCount + state.wishlistCount})",
                    selected = state.filter == MapPinFilter.ALL,
                    icon = Icons.Rounded.Explore,
                    accentColor = AccentTeal,
                    unselectedFillColor = Color(0xCC0C1016),
                    selectedFillColor = Color(0xD90E2A2B),
                    onClick = { viewModel.setFilter(MapPinFilter.ALL) }
                )
                GlassChip(
                    label = "Visited (${state.visitedCount})",
                    selected = state.filter == MapPinFilter.VISITED,
                    icon = Icons.Rounded.LocationOn,
                    accentColor = AccentTeal,
                    unselectedFillColor = Color(0xCC0C1016),
                    selectedFillColor = Color(0xD90E2A2B),
                    onClick = { viewModel.setFilter(MapPinFilter.VISITED) }
                )
                GlassChip(
                    label = "Wishlist (${state.wishlistCount})",
                    selected = state.filter == MapPinFilter.WISHLIST,
                    icon = Icons.Rounded.Bookmark,
                    accentColor = AccentAmber,
                    unselectedFillColor = Color(0xCC0C1016),
                    selectedFillColor = Color(0xD92E200E),
                    onClick = { viewModel.setFilter(MapPinFilter.WISHLIST) }
                )
            }
        }

        // Floating map style toggle (Dark Map / Satellite) + GPS recenter button
        val hasNoPins = state.visitedCount + state.wishlistCount == 0
        val targetButtonsBottom = navBottom + when {
            state.selectedJourney != null -> 252.dp
            hasNoPins -> 200.dp
            else -> 104.dp
        }
        val animatedButtonsBottom by animateDpAsState(
            targetValue = targetButtonsBottom,
            animationSpec = RoamMotion.DpSmooth,
            label = "map_buttons_bottom"
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = animatedButtonsBottom
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .pressScaleClickable(pressedScale = 0.91f, haptic = true) {
                        val all = MapLayer.entries
                        mapLayer = all[(all.indexOf(mapLayer) + 1) % all.size]
                    }
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = if (mapLayer == MapLayer.LIGHT) Color(0xE6F4F1EA) else Color(0xE6101318),
                        borderTopAlpha = 0.28f,
                        borderBottomAlpha = 0.06f
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = mapLayer,
                    transitionSpec = {
                        (fadeIn(RoamMotion.FloatSnappy) + scaleIn(initialScale = 0.72f, animationSpec = RoamMotion.FloatBouncy))
                            .togetherWith(fadeOut(RoamMotion.FloatSnappy) + scaleOut(targetScale = 0.72f))
                    },
                    label = "map_style_icon"
                ) { layer ->
                    Icon(
                        imageVector = if (layer == MapLayer.SATELLITE) Icons.Rounded.SatelliteAlt else Icons.Rounded.Map,
                        contentDescription = "Switch map layer (${layer.label})",
                        tint = when (layer) {
                            MapLayer.SATELLITE -> AccentAmber
                            MapLayer.LIGHT -> Color(0xFF16171A)
                            MapLayer.DARK -> TextPrimary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            GlassIconButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Center on my location",
                fillColor = Color(0xCC0D1117),
                tint = AccentTeal,
                size = 46.dp,
                onClick = {
                    if (locationHelper.hasLocationPermission()) {
                        recenterOnUser()
                    } else {
                        showLocationRationale = true
                    }
                }
            )
        }

        // Subtle atmospheric banner if no journeys are pinned yet
        if (state.visitedCount + state.wishlistCount == 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = navBottom + 100.dp)
            ) {
                GlassCard(
                    shape = RoundedCornerShape(22.dp),
                    fillColor = Color(0xD90D1117),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = AccentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "No map pins yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Auto-tag GPS when creating a journey or import geotagged photos.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Slide-up frosted Journey Preview Card (iOS spring glide)
        AnimatedVisibility(
            visible = state.selectedJourney != null,
            enter = fadeIn(RoamMotion.FloatSmooth) +
                slideInVertically(animationSpec = RoamMotion.OffsetSmooth) { (it * 0.75f).toInt() } +
                scaleIn(initialScale = 0.94f, animationSpec = RoamMotion.FloatSmooth),
            exit = fadeOut(RoamMotion.FloatSnappy) +
                slideOutVertically(animationSpec = RoamMotion.OffsetSmooth) { (it * 0.75f).toInt() } +
                scaleOut(targetScale = 0.96f, animationSpec = RoamMotion.FloatSnappy),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 94.dp
                )
        ) {
            state.selectedJourney?.let { selected ->
                MapJourneyPreviewCard(
                    summary = selected,
                    onOpenFolder = { onOpenJourney(selected.journey.id) },
                    onDismiss = { viewModel.selectJourney(null) }
                )
            }
        }
    }

    if (showLocationRationale) {
        GlassPermissionDialog(
            icon = Icons.Rounded.MyLocation,
            title = "Find you on the map?",
            message = "Roam uses location only when you tap recenter so the map glides to where you are right now.",
            confirmLabel = "Allow GPS",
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
}

@Composable
private fun MapJourneyPreviewCard(
    summary: JourneySummary,
    onOpenFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalRoamPalette.current
    val journey = summary.journey
    val accent = if (journey.isWishlist) AccentAmber else journey.category.accentColor()
    val coverModel = journey.coverPhotoPath?.takeIf { it.roamMediaExists() }?.toRoamMediaModel()

    GlassCard(
        shape = RoundedCornerShape(24.dp),
        fillColor = palette.glassFillDark,
        tint = accent,
        borderTopAlpha = 0.36f,
        borderBottomAlpha = 0.08f,
        elevation = 24.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cover photo thumbnail
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.elevated)
                        .border(1.dp, glassBorderBrush(topAlpha = 0.28f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(coverModel)
                                .crossfade(true)
                                .build(),
                            contentDescription = journey.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (journey.isWishlist) Icons.Rounded.Bookmark else journey.category.icon(),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (journey.isWishlist) "WISHLIST" else journey.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accent,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "· ${formatCompactDate(journey.startDate)}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = journey.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                            Text(
                                text = "${summary.mediaCount} items",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = TextSecondary
                            )
                        }
                        if (!journey.locationName.isNullOrBlank()) {
                            Text(
                                text = journey.locationName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Dismiss preview",
                    size = 34.dp,
                    iconSize = 16.dp,
                    onClick = onDismiss
                )
            }

            GlassActionButton(
                label = "Open Journey Folder",
                icon = Icons.Rounded.FolderOpen,
                accentColor = accent,
                onClick = onOpenFolder,
                modifier = Modifier.fillMaxWidth(),
                height = 44.dp
            )
        }
    }
}

/**
 * Esri World Imagery satellite tile source for osmdroid — no API key required.
 * Note: ArcGIS REST tile endpoint orders coordinates as {z}/{y}/{x}.
 */
private val EsriSatelliteTileSource = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    1,
    19,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/")
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

/**
 * Transforms standard OpenStreetMap tiles into an editorial dark obsidian map
 * with muted cool slate roads and deep charcoal backgrounds — no API key required.
 */
private fun createObsidianMapFilter(): ColorMatrixColorFilter {
    val invert = ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    val desaturateAndTint = ColorMatrix(
        floatArrayOf(
            0.30f, 0.42f, 0.14f, 0f, -14f,
            0.22f, 0.48f, 0.18f, 0f, -6f,
            0.20f, 0.40f, 0.34f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    desaturateAndTint.preConcat(invert)
    return ColorMatrixColorFilter(desaturateAndTint)
}

/**
 * Draws a luminous glowing glass-style map marker distinct for Visited vs Wishlist.
 */
private fun createGlowingPinDrawable(
    context: Context,
    accent: Color,
    isSelected: Boolean
): BitmapDrawable {
    val sizeDp = if (isSelected) 54 else 40
    val sizePx = (sizeDp * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx / 2f

    // Outer ambient glow
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(
                accent.copy(alpha = if (isSelected) 0.72f else 0.50f).toArgb(),
                accent.copy(alpha = 0.16f).toArgb(),
                Color.Transparent.toArgb()
            ),
            floatArrayOf(0.18f, 0.56f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, radius, glowPaint)

    // Obsidian halo ring
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xCC090B0E).toArgb()
    }
    canvas.drawCircle(cx, cy, radius * (if (isSelected) 0.46f else 0.42f), haloPaint)

    // Accent glass ring
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = sizePx * 0.065f
    }
    canvas.drawCircle(cx, cy, radius * (if (isSelected) 0.42f else 0.36f), ringPaint)

    // Specular inner core
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.White.toArgb()
    }
    canvas.drawCircle(cx, cy, radius * (if (isSelected) 0.18f else 0.15f), corePaint)

    return BitmapDrawable(context.resources, bitmap)
}
