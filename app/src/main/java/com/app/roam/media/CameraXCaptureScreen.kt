package com.app.roam.media

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.roam.ui.components.GlassIconButton
import com.app.roam.ui.components.glassBorderBrush
import com.app.roam.ui.components.glassSurface
import com.app.roam.ui.components.pressScaleClickable
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.ObsidianBase
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.tabular
import java.io.File

@Composable
fun CameraXCaptureScreen(
    journeyTitle: String,
    outputFileProvider: () -> File,
    hasLocationPermission: Boolean,
    onPhotoCaptured: (File) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var isCapturing by remember { mutableStateOf(false) }
    var flashOverlayAlpha by remember { mutableFloatStateOf(0f) }
    var capturedCount by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }

    val animatedFlash by animateFloatAsState(
        targetValue = flashOverlayAlpha,
        animationSpec = tween(durationMillis = 120),
        finishedListener = { flashOverlayAlpha = 0f },
        label = "shutter_flash"
    )

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BackHandler(onBack = onClose)

    fun bindCamera(view: PreviewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = view.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setFlashMode(flashMode)
                    .build()

                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
                zoomRatio = 1f
                errorMessage = null
            } catch (e: Exception) {
                errorMessage = "Camera unavailable: ${e.localizedMessage ?: "unknown error"}"
            }
        }, mainExecutor)
    }

    LaunchedEffect(lensFacing, previewViewRef) {
        previewViewRef?.let { bindCamera(it) }
    }

    LaunchedEffect(flashMode) {
        imageCapture?.flashMode = flashMode
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    previewViewRef = this
                    bindCamera(this)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera) {
                    detectTransformGestures { _, _, zoom, _ ->
                        val cam = camera ?: return@detectTransformGestures
                        val zoomState = cam.cameraInfo.zoomState.value ?: return@detectTransformGestures
                        val next = (zoomRatio * zoom).coerceIn(
                            zoomState.minZoomRatio,
                            zoomState.maxZoomRatio
                        )
                        zoomRatio = next
                        cam.cameraControl.setZoomRatio(next)
                    }
                }
        )

        // Subtle dark gradient top & bottom for frosted UI contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x99000000), Color.Transparent)
                    )
                )
                .padding(top = statusTop + 14.dp, bottom = 36.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close camera",
                    fillColor = Color(0x880B0E13),
                    onClick = onClose
                )

                Row(
                    modifier = Modifier
                        .glassSurface(
                            shape = CircleShape,
                            fillColor = Color(0x880B0E13),
                            borderTopAlpha = 0.28f,
                            borderBottomAlpha = 0.06f
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = if (hasLocationPermission) AccentTeal else AccentAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (hasLocationPermission) "GPS ready" else journeyTitle.take(18),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }

                val flashIcon = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                    ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto
                    else -> Icons.Rounded.FlashOff
                }
                GlassIconButton(
                    icon = flashIcon,
                    contentDescription = "Toggle flash",
                    tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) TextPrimary else AccentAmber,
                    fillColor = Color(0x880B0E13),
                    onClick = {
                        flashMode = when (flashMode) {
                            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                            else -> ImageCapture.FLASH_MODE_OFF
                        }
                    }
                )
            }
        }

        // Shutter white flash animation
        if (animatedFlash > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(animatedFlash)
                    .background(Color.White)
            )
        }

        errorMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .glassSurface(fillColor = Color(0xCC0D1117))
                    .padding(18.dp)
            ) {
                Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = AccentAmber)
            }
        }

        // Bottom frosted shutter dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xB8000000))
                    )
                )
                .padding(bottom = navBottom + 24.dp, top = 28.dp, start = 24.dp, end = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = Color(0x880B0E13),
                        borderTopAlpha = 0.28f,
                        borderBottomAlpha = 0.08f
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Captured count badge / done trigger
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pressScaleClickable(enabled = capturedCount > 0, haptic = true) {
                            onClose()
                        }
                        .glassSurface(
                            shape = CircleShape,
                            fillColor = if (capturedCount > 0) AccentTeal.copy(alpha = 0.25f) else Color(0x33FFFFFF),
                            tint = if (capturedCount > 0) AccentTeal else Color.White
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (capturedCount > 0) "$capturedCount" else "0",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = if (capturedCount > 0) AccentTeal else TextPrimary
                    )
                }

                // Glowing Shutter Button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .pressScaleClickable(
                            enabled = !isCapturing && imageCapture != null,
                            pressedScale = 0.88f,
                            haptic = true
                        ) {
                            val capture = imageCapture ?: return@pressScaleClickable
                            val outFile = outputFileProvider()
                            isCapturing = true
                            flashOverlayAlpha = 0.85f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
                            capture.takePicture(
                                outputOptions,
                                mainExecutor,
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                                        isCapturing = false
                                        capturedCount += 1
                                        onPhotoCaptured(outFile)
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isCapturing = false
                                        if (outFile.exists()) outFile.delete()
                                        errorMessage = "Capture failed: ${exception.message}"
                                    }
                                }
                            )
                        }
                        .clip(CircleShape)
                        .border(
                            width = 3.dp,
                            brush = glassBorderBrush(topAlpha = 0.85f, bottomAlpha = 0.35f),
                            shape = CircleShape
                        )
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (isCapturing) AccentTeal else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = ObsidianBase,
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                // Switch Camera Lens
                GlassIconButton(
                    icon = Icons.Rounded.Cameraswitch,
                    contentDescription = "Switch camera",
                    size = 48.dp,
                    fillColor = Color(0x33FFFFFF),
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    }
                )
            }
        }

        // Minimal zoom indicator when pinched
        if (zoomRatio > 1.05f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 132.dp)
                    .glassSurface(shape = CircleShape, fillColor = Color(0x990B0E13))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = String.format("%.1fx", zoomRatio),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = TextPrimary
                )
            }
        }
        Spacer(Modifier.width(1.dp))
    }
}
