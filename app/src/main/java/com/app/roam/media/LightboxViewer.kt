package com.app.roam.media

import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.app.roam.ui.theme.RoamMotion
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.roam.data.model.MediaItem
import com.app.roam.data.model.MediaType
import com.app.roam.data.model.toMediaModel
import com.app.roam.data.model.toMediaUri
import com.app.roam.ui.theme.LocalRoamSettings
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassCard
import com.app.roam.ui.components.GlassConfirmDialog
import com.app.roam.ui.components.GlassIconButton
import com.app.roam.ui.components.GlassInputField
import com.app.roam.ui.components.glassSurface
import com.app.roam.ui.theme.AccentDanger
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.TextSecondary
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.formatCoordinates
import com.app.roam.ui.util.formatDateTime
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun LightboxViewer(
    mediaItems: List<MediaItem>,
    initialIndex: Int,
    currentCoverPath: String?,
    onSetCover: (MediaItem) -> Unit,
    onUpdateCaption: (MediaItem, String) -> Unit,
    onDelete: (MediaItem) -> Unit,
    onDismiss: () -> Unit,
    onSaveCopyInApp: (MediaItem) -> Unit = {}
) {
    if (mediaItems.isEmpty()) {
        onDismiss()
        return
    }

    val safeInitial = initialIndex.coerceIn(0, mediaItems.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial) { mediaItems.size }
    var showChrome by remember { mutableStateOf(true) }
    var editingCaptionItem by remember { mutableStateOf<MediaItem?>(null) }
    var captionDraft by remember { mutableStateOf("") }
    var pendingDeleteItem by remember { mutableStateOf<MediaItem?>(null) }
    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    var currentScale by remember { mutableFloatStateOf(1f) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dismissProgress = (abs(dragOffsetY.value) / 560f).coerceIn(0f, 1f)
    val backdropAlpha = (1f - dismissProgress * 0.85f).coerceIn(0.15f, 1f)
    val dismissScale = (1f - dismissProgress * 0.20f).coerceIn(0.80f, 1f)
    val currentItem = mediaItems.getOrNull(pagerState.currentPage) ?: mediaItems.first()

    // Reset tracked zoom when swiping between pages so paging never stays locked
    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
    }

    // Intercept system Back so pressing Back steps back ONE level to the Journey folder
    BackHandler {
        when {
            pendingDeleteItem != null -> pendingDeleteItem = null
            editingCaptionItem != null -> editingCaptionItem = null
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha))
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = currentScale <= 1.05f,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dragOffsetY.value
                    scaleX = dismissScale
                    scaleY = dismissScale
                    if (dismissProgress > 0.02f) {
                        shape = RoundedCornerShape((dismissProgress * 28f).dp)
                        clip = true
                    }
                }
                .pointerInput(currentScale) {
                    if (currentScale <= 1.05f) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (abs(dragOffsetY.value) > 190f) {
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            targetValue = 900f,
                                            animationSpec = RoamMotion.FloatSmooth
                                        )
                                        onDismiss()
                                    }
                                } else {
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = RoamMotion.FloatSmooth
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetY.animateTo(0f, RoamMotion.FloatSmooth)
                                }
                            }
                        ) { _, dragAmount ->
                            scope.launch {
                                val next = dragOffsetY.value + dragAmount
                                if (next > -60f) dragOffsetY.snapTo(next)
                            }
                        }
                    }
                }
        ) { page ->
            val item = mediaItems[page]
            if (item.type == MediaType.VIDEO) {
                VideoLightboxPage(
                    mediaUri = item.toMediaUri(),
                    isActive = pagerState.currentPage == page
                )
            } else {
                ZoomablePhotoPage(
                    mediaModel = item.toMediaModel(),
                    onScaleChanged = { scale ->
                        if (pagerState.currentPage == page) currentScale = scale
                    },
                    onTap = { showChrome = !showChrome }
                )
            }
        }

        // Top frosted chrome
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xB8000000), Color.Transparent))
                    )
                    .padding(top = statusTop + 12.dp, bottom = 24.dp, start = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close viewer",
                    fillColor = Color(0x990D1117),
                    onClick = onDismiss
                )

                Column(
                    modifier = Modifier
                        .glassSurface(
                            shape = CircleShape,
                            fillColor = Color(0x990D1117),
                            borderTopAlpha = 0.24f,
                            borderBottomAlpha = 0.05f
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${mediaItems.size}",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = TextPrimary
                    )
                    Text(
                        text = formatDateTime(currentItem.capturedAt),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = TextSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentItem.isReferenced) {
                        GlassIconButton(
                            icon = Icons.Rounded.DownloadForOffline,
                            contentDescription = "Save copy in app",
                            tint = AccentTeal,
                            fillColor = Color(0x990D1117),
                            onClick = { onSaveCopyInApp(currentItem) }
                        )
                    }
                    val isCover = currentCoverPath == currentItem.filePath
                    GlassIconButton(
                        icon = if (isCover) Icons.Rounded.Check else Icons.Rounded.Wallpaper,
                        contentDescription = "Set as cover",
                        tint = if (isCover) AccentTeal else TextPrimary,
                        fillColor = Color(0x990D1117),
                        onClick = { onSetCover(currentItem) }
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete media",
                        tint = AccentDanger,
                        fillColor = Color(0x990D1117),
                        onClick = { pendingDeleteItem = currentItem }
                    )
                }
            }
        }

        // Bottom frosted caption overlay
        AnimatedVisibility(
            visible = showChrome && editingCaptionItem == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))
                    )
                    .padding(bottom = navBottom + 20.dp, top = 28.dp, start = 16.dp, end = 16.dp)
            ) {
                GlassCard(
                    shape = RoundedCornerShape(22.dp),
                    fillColor = Color(0xAA0D1117),
                    onClick = {
                        editingCaptionItem = currentItem
                        captionDraft = currentItem.caption
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = currentItem.caption.ifBlank { "Tap to add a caption..." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (currentItem.caption.isBlank()) TextSecondary else TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit caption",
                                tint = AccentTeal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (currentItem.latitude != null && currentItem.longitude != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = AccentTeal,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatCoordinates(
                                        currentItem.latitude,
                                        currentItem.longitude,
                                        LocalRoamSettings.current.coordinateFormat
                                    ),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = AccentTeal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Caption editor overlay
        editingCaptionItem?.let { item ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = navBottom + 24.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                GlassCard(
                    shape = RoundedCornerShape(24.dp),
                    fillColor = Color(0xEB0E1219),
                    tint = AccentTeal
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassInputField(
                            label = "Photo caption",
                            value = captionDraft,
                            onValueChange = { captionDraft = it },
                            placeholder = "Golden light right after the rain...",
                            singleLine = false,
                            minHeight = 68.dp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassActionButton(
                                label = "Cancel",
                                isPrimary = false,
                                onClick = { editingCaptionItem = null },
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            GlassActionButton(
                                label = "Save",
                                accentColor = AccentTeal,
                                onClick = {
                                    onUpdateCaption(item, captionDraft)
                                    editingCaptionItem = null
                                },
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                    }
                }
            }
        }
        pendingDeleteItem?.let { item ->
            GlassConfirmDialog(
                icon = Icons.Rounded.DeleteOutline,
                title = "Delete this item?",
                message = "Are you sure you want to permanently remove this from your journey folder?",
                confirmLabel = "Yes",
                dismissLabel = "No",
                accentColor = AccentDanger,
                onConfirm = {
                    pendingDeleteItem = null
                    onDelete(item)
                },
                onDismiss = { pendingDeleteItem = null }
            )
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    mediaModel: Any,
    onScaleChanged: (Float) -> Unit,
    onTap: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scale = remember(mediaModel) { Animatable(1f) }
    val offsetX = remember(mediaModel) { Animatable(0f) }
    val offsetY = remember(mediaModel) { Animatable(0f) }

    val imageRequest = remember(mediaModel) {
        ImageRequest.Builder(context)
            .data(mediaModel)
            .crossfade(true)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mediaModel) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        scope.launch {
                            if (scale.value > 1.1f) {
                                onScaleChanged(1f)
                                launch { offsetX.animateTo(0f, RoamMotion.FloatSmooth) }
                                launch { offsetY.animateTo(0f, RoamMotion.FloatSmooth) }
                                scale.animateTo(1f, RoamMotion.FloatSmooth)
                            } else {
                                onScaleChanged(2.5f)
                                scale.animateTo(2.5f, RoamMotion.FloatSmooth)
                            }
                        }
                    }
                )
            }
            .pointerInput(mediaModel) {
                // Custom gesture handler: only consumes events during pinch-zoom (2+ fingers)
                // or when already zoomed in, so single-finger horizontal swipes cleanly pass
                // through to HorizontalPager and vertical drags trigger swipe-to-dismiss.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val isZooming = pointerCount >= 2
                        val isZoomedIn = scale.value > 1.02f

                        if (isZooming || isZoomedIn) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (scale.value * zoomChange).coerceIn(1f, 4.5f)
                            onScaleChanged(nextScale)

                            scope.launch {
                                scale.snapTo(nextScale)
                                if (nextScale > 1.01f) {
                                    val maxX = (size.width * (nextScale - 1f)) / 2f
                                    val maxY = (size.height * (nextScale - 1f)) / 2f
                                    offsetX.snapTo((offsetX.value + panChange.x).coerceIn(-maxX, maxX))
                                    offsetY.snapTo((offsetY.value + panChange.y).coerceIn(-maxY, maxY))
                                } else {
                                    launch { offsetX.animateTo(0f, RoamMotion.FloatSnappy) }
                                    launch { offsetY.animateTo(0f, RoamMotion.FloatSnappy) }
                                }
                            }

                            if (isZooming || abs(panChange.x) > 0f || abs(panChange.y) > 0f) {
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (scale.value <= 1.02f) {
                        onScaleChanged(1f)
                        scope.launch {
                            launch { offsetX.animateTo(0f, RoamMotion.FloatSnappy) }
                            launch { offsetY.animateTo(0f, RoamMotion.FloatSnappy) }
                            if (scale.value != 1f) scale.animateTo(1f, RoamMotion.FloatSnappy)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationX = offsetX.value
                    translationY = offsetY.value
                }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoLightboxPage(
    mediaUri: Uri,
    isActive: Boolean
) {
    val context = LocalContext.current
    val player = remember(mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(mediaUri))
            prepare()
        }
    }

    DisposableEffect(player, isActive) {
        player.playWhenReady = isActive
        onDispose {
            player.playWhenReady = false
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.player = player
                    useController = true
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Spacer(Modifier.height(1.dp))
    }
}
