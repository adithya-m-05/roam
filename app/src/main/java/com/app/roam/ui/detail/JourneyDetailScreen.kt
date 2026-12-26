package com.app.roam.ui.detail

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.app.roam.ui.theme.BoneWhite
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.app.roam.data.model.JournalNote
import com.app.roam.data.model.Journey
import com.app.roam.data.model.MediaItem
import com.app.roam.data.model.MediaType
import com.app.roam.data.model.roamMediaExists
import com.app.roam.data.model.toMediaModel
import com.app.roam.data.model.toRoamMediaModel
import com.app.roam.ui.theme.LocalRoamPalette
import com.app.roam.ui.theme.LocalRoamSettings
import com.app.roam.media.CameraXCaptureScreen
import com.app.roam.media.LightboxViewer
import com.app.roam.media.LocationHelper
import com.app.roam.ui.components.AmbientCanvas
import com.app.roam.ui.components.CreateJourneySheet
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassCard
import com.app.roam.ui.components.GlassConfirmDialog
import com.app.roam.ui.components.GlassEmptyState
import com.app.roam.ui.components.GlassIconButton
import com.app.roam.ui.components.GlassInputField
import com.app.roam.ui.components.GlassPermissionDialog
import com.app.roam.ui.components.GlassSegmentedSwitch
import com.app.roam.ui.components.glassBorderBrush
import com.app.roam.ui.components.glassSurface
import com.app.roam.ui.components.pressScaleClickable
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentDanger
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.ObsidianBase
import com.app.roam.ui.theme.ObsidianElevated
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.TextSecondary
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.accentColor
import com.app.roam.ui.util.formatCoordinates
import com.app.roam.ui.util.formatDateTime
import com.app.roam.ui.util.formatShortDate
import com.app.roam.ui.util.formatStorageSize
import com.app.roam.ui.util.icon
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun JourneyDetailScreen(
    viewModel: JourneyDetailViewModel,
    locationHelper: LocationHelper,
    onBack: () -> Unit,
    onOpenOnMap: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalRoamPalette.current
    val settings = LocalRoamSettings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showOptionsMenu by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }
    var showCamera by remember { mutableStateOf(false) }
    var showCameraRationale by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var lightboxIndex by remember { mutableStateOf<Int?>(null) }
    var selectedMediaIds by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedMediaIds.isNotEmpty()

    // Exit selection mode cleanly on system Back
    BackHandler(enabled = isSelectionMode) {
        selectedMediaIds = emptySet()
    }

    // Clear stale selection IDs if media items change or switching away from Photos
    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab != DetailTab.PHOTOS && selectedMediaIds.isNotEmpty()) {
            selectedMediaIds = emptySet()
        }
    }
    LaunchedEffect(state.mediaItems) {
        val validIds = state.mediaItems.map { it.id }.toSet()
        if (selectedMediaIds.any { it !in validIds }) {
            selectedMediaIds = selectedMediaIds.intersect(validIds)
        }
    }

    // Inline note composer state
    var isComposingNote by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }

    // Auto-clear transient status pill
    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(2_400)
            viewModel.clearStatusMessage()
        }
    }

    // Android System Photo Picker — NO broad storage permission needed
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.importMedia(uris)
        }
    }

    // Camera runtime permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showCamera = true
    }

    // Location runtime permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) viewModel.tagCurrentLocation()
    }

    val parallaxOffset by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset * 0.42f
            } else {
                180f
            }
        }
    }

    val journey = state.journey

    AmbientCanvas {
        if (journey == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentTeal, strokeWidth = 2.dp)
            }
        } else {
            val catAccent = if (journey.isWishlist) AccentAmber else journey.category.accentColor()

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = navBottom + 120.dp)
            ) {
                // Collapsing Parallax Cover Header
                item(key = "header") {
                    JourneyCoverHeader(
                        journey = journey,
                        mediaCount = state.mediaItems.size,
                        noteCount = state.notes.size,
                        parallaxOffset = parallaxOffset,
                        accent = catAccent,
                        statusTop = statusTop
                    )
                }

                // Segmented Glass Tab Switch
                item(key = "tabs") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        GlassSegmentedSwitch(
                            options = DetailTab.entries.map { tab ->
                                when (tab) {
                                    DetailTab.PHOTOS -> "Photos (${state.mediaItems.size})"
                                    DetailTab.NOTES -> "Notes (${state.notes.size})"
                                    DetailTab.DETAILS -> "Details"
                                }
                            },
                            selectedIndex = DetailTab.entries.indexOf(state.selectedTab),
                            onSelect = { idx -> viewModel.selectTab(DetailTab.entries[idx]) }
                        )
                    }
                }

                when (state.selectedTab) {
                    DetailTab.PHOTOS -> {
                        if (state.mediaItems.isEmpty()) {
                            item(key = "photos_empty") {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    GlassEmptyState(
                                        icon = Icons.Rounded.CameraAlt,
                                        title = "This folder is empty",
                                        subtitle = "Snap photos with CameraX or import images & videos from your gallery. Everything stays isolated offline.",
                                        actionLabel = "Import Media",
                                        accentColor = catAccent,
                                        onAction = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                        } else {
                            // Responsive 2-col or 3-col staggered rows inside LazyColumn
                            val colCount = settings.gridDensity.columns
                            val rows = state.mediaItems.chunked(colCount)
                            itemsIndexed(rows, key = { idx, pair -> "row_${pair.first().id}_$idx" }) { rowIdx, rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            fadeInSpec = RoamMotion.FloatSmooth,
                                            placementSpec = RoamMotion.OffsetSmooth,
                                            fadeOutSpec = RoamMotion.FloatSnappy
                                        )
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(if (colCount == 3) 7.dp else 10.dp)
                                ) {
                                    rowItems.forEachIndexed { colIdx, item ->
                                        val globalIndex = rowIdx * colCount + colIdx
                                        val cardHeight = when {
                                            colCount == 3 -> if ((rowIdx + colIdx) % 3 == 0) 142.dp else 124.dp
                                            rowItems.size == 1 -> 240.dp
                                            (rowIdx + colIdx) % 2 == 0 -> 212.dp
                                            else -> 178.dp
                                        }
                                        MediaGridTile(
                                            item = item,
                                            isCover = journey.coverPhotoPath == item.filePath,
                                            isSelectionMode = isSelectionMode,
                                            isSelected = item.id in selectedMediaIds,
                                            showLinkedBadge = settings.showLinkedBadge,
                                            height = cardHeight,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                if (isSelectionMode) {
                                                    selectedMediaIds = if (item.id in selectedMediaIds) {
                                                        selectedMediaIds - item.id
                                                    } else {
                                                        selectedMediaIds + item.id
                                                    }
                                                } else {
                                                    lightboxIndex = globalIndex
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedMediaIds = if (item.id in selectedMediaIds) {
                                                    selectedMediaIds - item.id
                                                } else {
                                                    selectedMediaIds + item.id
                                                }
                                            }
                                        )
                                    }
                                    repeat(colCount - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    DetailTab.NOTES -> {
                        item(key = "note_composer") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = !isComposingNote,
                                    enter = fadeIn(RoamMotion.FloatSnappy) + expandVertically(RoamMotion.snappySpring()),
                                    exit = fadeOut(RoamMotion.FloatSnappy) + shrinkVertically(RoamMotion.snappySpring())
                                ) {
                                    GlassActionButton(
                                        label = "+ Add Note",
                                        icon = Icons.Rounded.NoteAlt,
                                        isPrimary = false,
                                        onClick = { isComposingNote = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        height = 48.dp
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isComposingNote,
                                    enter = fadeIn(RoamMotion.FloatSmooth) + expandVertically(RoamMotion.snappySpring()),
                                    exit = fadeOut(RoamMotion.FloatSnappy) + shrinkVertically(RoamMotion.snappySpring())
                                ) {
                                    GlassCard(
                                        shape = RoundedCornerShape(22.dp),
                                        fillColor = Color(0x18FFFFFF),
                                        tint = AccentTeal
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            GlassInputField(
                                                label = "Title",
                                                value = noteTitle,
                                                onValueChange = { noteTitle = it },
                                                placeholder = "Roadside espresso stop",
                                                singleLine = true
                                            )
                                            GlassInputField(
                                                label = "Journal entry",
                                                value = noteContent,
                                                onValueChange = { noteContent = it },
                                                placeholder = "What stood out about this moment?",
                                                singleLine = false,
                                                minHeight = 90.dp
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                GlassActionButton(
                                                    label = "Cancel",
                                                    isPrimary = false,
                                                    onClick = {
                                                        isComposingNote = false
                                                        noteTitle = ""
                                                        noteContent = ""
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    height = 42.dp
                                                )
                                                GlassActionButton(
                                                    label = "Save Note",
                                                    accentColor = AccentTeal,
                                                    enabled = noteTitle.isNotBlank() || noteContent.isNotBlank(),
                                                    onClick = {
                                                        viewModel.addNote(noteTitle, noteContent)
                                                        noteTitle = ""
                                                        noteContent = ""
                                                        isComposingNote = false
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    height = 42.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state.notes.isEmpty() && !isComposingNote) {
                            item(key = "notes_empty") {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    GlassEmptyState(
                                        icon = Icons.Rounded.NoteAlt,
                                        title = "Capture the story",
                                        subtitle = "Jot down directions, favorite dishes, light conditions, or memories from this trip.",
                                        actionLabel = "Write first note",
                                        onAction = { isComposingNote = true }
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(state.notes, key = { _, n -> n.id }) { index, note ->
                                TimelineNoteCard(
                                    note = note,
                                    accent = catAccent,
                                    isLast = index == state.notes.lastIndex,
                                    onDelete = { viewModel.deleteNote(note) },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .animateItem(
                                            fadeInSpec = RoamMotion.FloatSmooth,
                                            placementSpec = RoamMotion.OffsetSmooth,
                                            fadeOutSpec = RoamMotion.FloatSnappy
                                        )
                                )
                            }
                        }
                    }

                    DetailTab.DETAILS -> {
                        item(key = "details_content") {
                            JourneyDetailsSection(
                                journey = journey,
                                mediaCount = state.mediaItems.size,
                                noteCount = state.notes.size,
                                folderSizeBytes = state.folderSizeBytes,
                                isTaggingLocation = state.isTaggingLocation,
                                accent = catAccent,
                                onToggleWishlist = { viewModel.toggleWishlist() },
                                onTagLocation = {
                                    if (locationHelper.hasLocationPermission()) {
                                        viewModel.tagCurrentLocation()
                                    } else {
                                        showLocationRationale = true
                                    }
                                },
                                onOpenMap = { onOpenOnMap(journey.id) },
                                onEdit = { showEditSheet = true }
                            )
                        }
                    }
                }
            }

            // Floating top navigation bar (morphs into Selection Bar on long-press)
            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    fadeIn(RoamMotion.FloatSnappy).togetherWith(fadeOut(RoamMotion.FloatSnappy))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = statusTop + 12.dp, start = 16.dp, end = 16.dp),
                label = "detail_top_bar"
            ) { selecting ->
                if (selecting) {
                    val allSelected = state.mediaItems.isNotEmpty() &&
                        selectedMediaIds.size == state.mediaItems.size
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(
                                shape = CircleShape,
                                fillColor = Color(0xE00E1014),
                                borderTopAlpha = 0.24f,
                                borderBottomAlpha = 0.06f
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Cancel selection",
                                size = 38.dp,
                                iconSize = 18.dp,
                                fillColor = Color.White.copy(alpha = 0.10f),
                                onClick = { selectedMediaIds = emptySet() }
                            )
                            Text(
                                text = "${selectedMediaIds.size} selected",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = BoneWhite
                            )
                        }
                        Text(
                            text = if (allSelected) "Clear" else "Select All",
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneWhite,
                            modifier = Modifier
                                .pressScaleClickable(haptic = true) {
                                    selectedMediaIds = if (allSelected) {
                                        emptySet()
                                    } else {
                                        state.mediaItems.map { it.id }.toSet()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            fillColor = Color(0x990B0E13),
                            onClick = onBack
                        )

                        Box {
                            GlassIconButton(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Journey options",
                                fillColor = Color(0x990B0E13),
                                onClick = { showOptionsMenu = true }
                            )
                            DropdownMenu(
                                expanded = showOptionsMenu,
                                onDismissRequest = { showOptionsMenu = false },
                                containerColor = Color(0xF012161E)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit Journey", color = TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = TextPrimary) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showEditSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (journey.isWishlist) "Mark as Visited" else "Move to Wishlist",
                                            color = TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (journey.isWishlist) Icons.Rounded.CheckCircle else Icons.Rounded.Bookmark,
                                            null,
                                            tint = if (journey.isWishlist) AccentTeal else AccentAmber
                                        )
                                    },
                                    onClick = {
                                        showOptionsMenu = false
                                        viewModel.toggleWishlist()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Journey", color = AccentDanger) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = AccentDanger) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Transient status toast pill
            AnimatedVisibility(
                visible = state.statusMessage != null || state.isImporting || state.isSavingToGallery,
                enter = fadeIn(RoamMotion.FloatSnappy) + slideInVertically(RoamMotion.OffsetSmooth) { it / 2 },
                exit = fadeOut(RoamMotion.FloatSnappy) + slideOutVertically(RoamMotion.OffsetSmooth) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 94.dp)
            ) {
                Row(
                    modifier = Modifier
                        .glassSurface(
                            shape = CircleShape,
                            fillColor = Color(0xE60E1014),
                            tint = Color.White,
                            borderTopAlpha = 0.24f,
                            borderBottomAlpha = 0.06f
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isImporting || state.isSavingToGallery) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = BoneWhite,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = if (state.isSavingToGallery) {
                                "Saving to Roam album..."
                            } else {
                                "Copying into journey folder..."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    } else {
                        Text(
                            text = state.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Floating Bottom Dock (morphs smoothly between Capture and Selection Actions)
            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    (fadeIn(RoamMotion.FloatSnappy) + slideInVertically(RoamMotion.OffsetSmooth) { it / 3 })
                        .togetherWith(fadeOut(RoamMotion.FloatSnappy) + slideOutVertically(RoamMotion.OffsetSmooth) { it / 3 })
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 20.dp, start = 20.dp, end = 20.dp),
                label = "detail_bottom_dock"
            ) { selecting ->
                if (selecting) {
                    val chosen = state.mediaItems.filter { it.id in selectedMediaIds }
                    val hasReferenced = chosen.any { it.isReferenced }
                    Row(
                        modifier = Modifier
                            .glassSurface(
                                shape = CircleShape,
                                fillColor = palette.dockFill,
                                tint = palette.borderTint,
                                borderTopAlpha = 0.24f,
                                borderBottomAlpha = 0.06f
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasReferenced) {
                            GlassActionButton(
                                label = "Copy Here",
                                icon = Icons.Rounded.DownloadForOffline,
                                accentColor = palette.primaryButtonBg,
                                isPrimary = true,
                                enabled = !state.isSavingToGallery,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.saveCopyInApp(chosen) {
                                        selectedMediaIds = emptySet()
                                    }
                                },
                                height = 46.dp
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Download,
                                contentDescription = "Save to Gallery",
                                size = 46.dp,
                                fillColor = palette.glassFillStrong,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.saveMediaToGallery(chosen) {
                                        selectedMediaIds = emptySet()
                                    }
                                }
                            )
                        } else {
                            GlassActionButton(
                                label = "Save to Gallery",
                                icon = Icons.Rounded.Download,
                                accentColor = palette.primaryButtonBg,
                                isPrimary = true,
                                enabled = !state.isSavingToGallery,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.saveMediaToGallery(chosen) {
                                        selectedMediaIds = emptySet()
                                    }
                                },
                                height = 48.dp
                            )
                        }
                        GlassIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete selected",
                            tint = palette.danger,
                            size = 46.dp,
                            fillColor = palette.glassFillStrong,
                            onClick = { showDeleteSelectedDialog = true }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .glassSurface(
                                shape = CircleShape,
                                fillColor = Color(0xE60E1014),
                                borderTopAlpha = 0.22f,
                                borderBottomAlpha = 0.06f
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassActionButton(
                            label = "Camera",
                            icon = Icons.Rounded.CameraAlt,
                            accentColor = BoneWhite,
                            isPrimary = true,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    showCamera = true
                                } else {
                                    showCameraRationale = true
                                }
                            },
                            height = 48.dp
                        )
                        GlassActionButton(
                            label = "Import",
                            icon = Icons.Rounded.PhotoLibrary,
                            isPrimary = false,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                    )
                                )
                            },
                            height = 48.dp
                        )
                    }
                }
            }
        }
    }

    // Embedded CameraX Screen
    if (showCamera && journey != null) {
        CameraXCaptureScreen(
            journeyTitle = journey.title,
            outputFileProvider = { viewModel.createPhotoOutputFile() },
            hasLocationPermission = locationHelper.hasLocationPermission(),
            onPhotoCaptured = { file -> viewModel.onPhotoCaptured(file) },
            onClose = { showCamera = false }
        )
    }

    // Full-screen Swipeable Lightbox Viewer
    lightboxIndex?.let { index ->
        if (state.mediaItems.isNotEmpty()) {
            LightboxViewer(
                mediaItems = state.mediaItems,
                initialIndex = index.coerceIn(0, state.mediaItems.lastIndex),
                currentCoverPath = journey?.coverPhotoPath,
                onSetCover = { item -> viewModel.setCoverPhoto(item) },
                onSaveCopyInApp = { item -> viewModel.saveCopyInApp(listOf(item)) },
                onUpdateCaption = { item, caption -> viewModel.updateCaption(item, caption) },
                onDelete = { item ->
                    viewModel.deleteMedia(item)
                    if (state.mediaItems.size <= 1) lightboxIndex = null
                },
                onDismiss = { lightboxIndex = null }
            )
        }
    }

    if (showEditSheet && journey != null) {
        CreateJourneySheet(
            locationHelper = locationHelper,
            existingJourney = journey,
            onDismiss = { showEditSheet = false },
            onSave = { title, desc, cat, isWishlist, lat, lon, locName ->
                viewModel.updateJourney(title, desc, cat, isWishlist, lat, lon, locName)
                showEditSheet = false
            }
        )
    }

    if (showDeleteSelectedDialog) {
        val count = selectedMediaIds.size
        GlassConfirmDialog(
            icon = Icons.Rounded.DeleteOutline,
            title = if (count == 1) "Delete this item?" else "Delete $count items?",
            message = "Are you sure you want to permanently remove the selected media from this journey folder?",
            confirmLabel = "Yes",
            dismissLabel = "No",
            accentColor = AccentDanger,
            onConfirm = {
                val chosen = state.mediaItems.filter { it.id in selectedMediaIds }
                showDeleteSelectedDialog = false
                selectedMediaIds = emptySet()
                viewModel.deleteMediaItems(chosen)
            },
            onDismiss = { showDeleteSelectedDialog = false }
        )
    }

    if (showDeleteDialog && journey != null) {
        GlassConfirmDialog(
            icon = Icons.Rounded.DeleteOutline,
            title = "Delete this journey?",
            message = "This removes \"${journey.title}\", all its journal notes, and permanently deletes its isolated media folder from this device.",
            confirmLabel = "Yes",
            dismissLabel = "No",
            accentColor = AccentDanger,
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteJourney(onDeleted = onBack)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showCameraRationale) {
        GlassPermissionDialog(
            icon = Icons.Rounded.CameraAlt,
            title = "Enable Camera?",
            message = "Roam needs camera access to snap photos directly into this journey's private offline folder.",
            confirmLabel = "Allow Camera",
            accentColor = AccentTeal,
            onConfirm = {
                showCameraRationale = false
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onDismiss = { showCameraRationale = false }
        )
    }

    if (showLocationRationale) {
        GlassPermissionDialog(
            icon = Icons.Rounded.MyLocation,
            title = "Pin your location?",
            message = "Allow location access to pin this journey on your personal exploration map. Coordinates stay locally on your device.",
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
private fun JourneyCoverHeader(
    journey: Journey,
    mediaCount: Int,
    noteCount: Int,
    parallaxOffset: Float,
    accent: Color,
    statusTop: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    val coverModel = remember(journey.coverPhotoPath) {
        journey.coverPhotoPath?.takeIf { it.roamMediaExists() }?.toRoamMediaModel()
    }
    val headerHeight = 290.dp + statusTop

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeight)
            .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            .background(ObsidianElevated)
    ) {
        if (coverModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(coverModel)
                    .crossfade(true)
                    .build(),
                contentDescription = journey.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = parallaxOffset * 0.65f
                        scaleX = 1.06f
                        scaleY = 1.06f
                    }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.34f),
                                Color(0xFF141D2E),
                                ObsidianBase
                            )
                        )
                    )
            )
        }

        // Editorial dark gradient scrim for crisp legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66090B0E),
                            Color(0x33090B0E),
                            Color(0xE8090B0E)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .glassSurface(
                            shape = CircleShape,
                            fillColor = accent.copy(alpha = 0.22f),
                            tint = accent,
                            borderTopAlpha = 0.45f,
                            borderBottomAlpha = 0.10f
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (journey.isWishlist) Icons.Rounded.Bookmark else journey.category.icon(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (journey.isWishlist) "Wishlist · ${journey.category.label}" else journey.category.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                Text(
                    text = formatShortDate(journey.startDate),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = journey.title,
                style = MaterialTheme.typography.displaySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!journey.locationName.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = journey.locationName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "$mediaCount media  ·  $noteCount notes",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = TextSecondary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridTile(
    item: MediaItem,
    isCover: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    showLinkedBadge: Boolean,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    val tileScale by animateFloatAsState(
        targetValue = if (isSelected) 0.94f else 1f,
        animationSpec = RoamMotion.FloatSnappy,
        label = "media_select_scale"
    )
    val imageRequest = remember(item.filePath, item.type) {
        ImageRequest.Builder(context)
            .data(item.toMediaModel())
            .crossfade(true)
            .apply {
                if (item.type == MediaType.VIDEO) {
                    decoderFactory(VideoFrameDecoder.Factory())
                }
            }
            .build()
    }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .clip(shape)
            .background(ObsidianElevated)
            .border(
                width = if (isSelected) 2.dp else 0.75.dp,
                brush = glassBorderBrush(
                    topAlpha = when {
                        isSelected -> 0.95f
                        isCover -> 0.45f
                        else -> 0.16f
                    },
                    bottomAlpha = when {
                        isSelected -> 0.65f
                        else -> 0.04f
                    },
                    tint = when {
                        isSelected -> BoneWhite
                        isCover -> AccentTeal
                        else -> Color.White
                    }
                ),
                shape = shape
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = item.caption.ifBlank { "Journey media" },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isSelected) Color(0x40000000) else Color(0x18000000)
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) BoneWhite else Color(0x66090B0E)
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isSelected) BoneWhite else Color.White.copy(alpha = 0.80f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = ObsidianBase,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (item.type == MediaType.VIDEO) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = Color(0x99090B0E),
                        borderTopAlpha = 0.45f,
                        borderBottomAlpha = 0.10f
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Video",
                    tint = TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (item.isReferenced && showLinkedBadge && !isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = Color(0xAA090B0E),
                        tint = BoneWhite
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = "Referenced from Gallery",
                    tint = BoneWhite,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        if (isCover) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = Color(0xAA090B0E),
                        tint = AccentTeal
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Cover",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = AccentTeal,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        if (item.caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC090B0E)))
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TimelineNoteCard(
    note: JournalNote,
    accent: Color,
    isLast: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Timeline dot + hairline connector
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(2.dp, ObsidianBase, CircleShape)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(74.dp)
                        .background(Color.White.copy(alpha = 0.12f))
                )
            }
        }

        GlassCard(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            fillColor = Color(0x14FFFFFF)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .pressScaleClickable { onDelete() }
                    )
                }
                if (note.content.isNotBlank()) {
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Text(
                    text = formatDateTime(note.createdAt),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun JourneyDetailsSection(
    journey: Journey,
    mediaCount: Int,
    noteCount: Int,
    folderSizeBytes: Long,
    isTaggingLocation: Boolean,
    accent: Color,
    onToggleWishlist: () -> Unit,
    onTagLocation: () -> Unit,
    onOpenMap: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (journey.description.isNotBlank()) {
            GlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "OVERVIEW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            color = accent
                        )
                    )
                    Text(
                        text = journey.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }
            }
        }

        // Location & Map card
        GlassCard(shape = RoundedCornerShape(22.dp)) {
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
                        Icon(Icons.Rounded.LocationOn, null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("Location Pin", style = MaterialTheme.typography.titleMedium)
                    }
                    if (journey.latitude != null && journey.longitude != null) {
                        Text(
                            text = "View on Map →",
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentTeal,
                            modifier = Modifier.pressScaleClickable(onClick = onOpenMap)
                        )
                    }
                }
                if (journey.latitude != null && journey.longitude != null) {
                    Text(
                        text = journey.locationName ?: "Pinned Spot",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = formatCoordinates(
                            journey.latitude,
                            journey.longitude,
                            LocalRoamSettings.current.coordinateFormat
                        ),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = accent
                    )
                } else {
                    Text(
                        text = "Not pinned on the map yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                GlassActionButton(
                    label = if (isTaggingLocation) "Locating..." else "Pin Current GPS Location",
                    icon = Icons.Rounded.MyLocation,
                    isPrimary = false,
                    enabled = !isTaggingLocation,
                    onClick = onTagLocation,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp
                )
            }
        }

        // Folder Isolation & Stats Card
        GlassCard(shape = RoundedCornerShape(22.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = AccentTeal, modifier = Modifier.size(18.dp))
                    Text("Scoped Offline Folder", style = MaterialTheme.typography.titleMedium)
                }
                DetailRow("Created", formatShortDate(journey.createdAt))
                DetailRow("Media items", "$mediaCount files")
                DetailRow("Journal notes", "$noteCount entries")
                DetailRow("Disk usage", formatStorageSize(folderSizeBytes))
                DetailRow("Folder ID", "journeys/${journey.id.take(10)}…")
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassActionButton(
                label = if (journey.isWishlist) "Mark Visited" else "Save to Wishlist",
                icon = if (journey.isWishlist) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkBorder,
                accentColor = if (journey.isWishlist) AccentTeal else AccentAmber,
                isPrimary = journey.isWishlist,
                onClick = onToggleWishlist,
                modifier = Modifier.weight(1f),
                height = 48.dp
            )
            GlassActionButton(
                label = "Edit",
                icon = Icons.Rounded.Edit,
                isPrimary = false,
                onClick = onEdit,
                height = 48.dp
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.Medium),
            color = TextPrimary
        )
    }
}
