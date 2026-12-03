package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings
import com.example.util.ImageHelper
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Composable
fun CameraBarcodeScanner(
    strings: AppStrings,
    modifier: Modifier = Modifier,
    captureSnapshot: Boolean = true,
    onBarcodeScanned: (code: String, snapshotBase64: String?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cyber = LocalCyberColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var focus1DOnly by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(2.0f) }
    var minZoom by remember { mutableFloatStateOf(1.0f) }
    var maxZoom by remember { mutableFloatStateOf(5.0f) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    var lastCode by remember { mutableStateOf("") }
    var lastScanMs by remember { mutableLongStateOf(0L) }
    val currentCallback by rememberUpdatedState(onBarcodeScanned)

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    // Apply zoom & torch changes dynamically
    LaunchedEffect(boundCamera, zoomRatio, torchEnabled) {
        val cam = boundCamera ?: return@LaunchedEffect
        val clamped = zoomRatio.coerceIn(minZoom, maxZoom)
        cam.cameraControl.setZoomRatio(clamped)
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(torchEnabled)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!hasCameraPermission) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cyber.glassSurface,
                border = BorderStroke(1.dp, cyber.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cyber.cyanAccent.copy(alpha = 0.14f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = cyber.cyanAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.cameraPermissionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.cameraPermissionBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = cyber.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyber.cyanAccent,
                            contentColor = Color(0xFF042029)
                        ),
                        modifier = Modifier.testTag("grant_camera_permission_btn")
                    ) {
                        Text(strings.grantCameraBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val scannerClient = remember(focus1DOnly) {
                val builder = BarcodeScannerOptions.Builder()
                if (focus1DOnly) {
                    builder.setBarcodeFormats(
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_CODE_39,
                        Barcode.FORMAT_CODE_93,
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_ITF,
                        Barcode.FORMAT_CODABAR
                    )
                } else {
                    builder.setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                }
                BarcodeScanning.getClient(builder.build())
            }

            DisposableEffect(scannerClient) {
                onDispose {
                    scannerClient.close()
                }
            }

            // Camera Preview Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            setOnTouchListener { view, event ->
                                if (event.action == MotionEvent.ACTION_UP) {
                                    val point = meteringPointFactory.createPoint(event.x, event.y)
                                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    boundCamera?.cameraControl?.startFocusAndMetering(action)
                                    view.performClick()
                                }
                                true
                            }
                        }
                    },
                    update = { previewView ->
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        cameraProviderFuture.addListener({
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()

                                analysis.setAnalyzer(analysisExecutor) { imageProxy: ImageProxy ->
                                    @Suppress("UnsafeOptInUsageError")
                                    val mediaImage = imageProxy.image
                                    if (mediaImage == null) {
                                        imageProxy.close()
                                        return@setAnalyzer
                                    }
                                    val inputImage = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )
                                    scannerClient.process(inputImage)
                                        .addOnSuccessListener { barcodes ->
                                            val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                                ?.rawValue?.trim()
                                            if (!raw.isNullOrBlank()) {
                                                val now = System.currentTimeMillis()
                                                if (raw != lastCode || (now - lastScanMs) > 1600L) {
                                                    lastCode = raw
                                                    lastScanMs = now
                                                    val snapshotB64 = if (captureSnapshot) {
                                                        try {
                                                            val bmp = imageProxy.toBitmap()
                                                            ImageHelper.compressBitmapToBase64(bmp)
                                                        } catch (_: Exception) {
                                                            null
                                                        }
                                                    } else null
                                                    ContextCompat.getMainExecutor(context).execute {
                                                        currentCallback(raw, snapshotB64)
                                                    }
                                                }
                                            }
                                        }
                                        .addOnCompleteListener {
                                            imageProxy.close()
                                        }
                                }

                                cameraProvider.unbindAll()
                                val camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                                boundCamera = camera
                                val zState = camera.cameraInfo.zoomState.value
                                if (zState != null) {
                                    minZoom = zState.minZoomRatio.coerceAtLeast(1.0f)
                                    maxZoom = zState.maxZoomRatio.coerceAtMost(5.0f).coerceAtLeast(minZoom)
                                    val targetInit = 2.0f.coerceIn(minZoom, maxZoom)
                                    zoomRatio = targetInit
                                    camera.cameraControl.setZoomRatio(targetInit)
                                }
                            } catch (_: Exception) {
                                // Ignore camera rebind errors when lifecycle changes rapidly
                            }
                        }, ContextCompat.getMainExecutor(context))
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Laser Reticle Overlay
                ScannerReticleOverlay(
                    focus1DOnly = focus1DOnly,
                    accent = if (focus1DOnly) cyber.emeraldAccent else cyber.cyanAccent
                )

                // Top overlay badges (Auto 2.0x + Focus + Torch)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = focus1DOnly,
                        onClick = { focus1DOnly = !focus1DOnly },
                        label = {
                            Text(
                                text = "🎯 ${strings.focusMode}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.CenterFocusStrong,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xAA070B14),
                            labelColor = Color.White,
                            selectedContainerColor = cyber.emeraldAccent,
                            selectedLabelColor = Color(0xFF022C22)
                        ),
                        modifier = Modifier.testTag("scanner_focus_toggle")
                    )

                    Surface(
                        onClick = { torchEnabled = !torchEnabled },
                        shape = RoundedCornerShape(12.dp),
                        color = if (torchEnabled) cyber.amberAccent else Color(0xAA070B14),
                        modifier = Modifier.testTag("scanner_torch_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = strings.torchLabel,
                                tint = if (torchEnabled) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings.torchLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (torchEnabled) Color.Black else Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Zoom Controls Row (1x / 2x / 3x + Slider)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cyber.glassSurface,
                border = BorderStroke(1.dp, cyber.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.ZoomIn,
                        contentDescription = strings.zoomLabel,
                        tint = cyber.cyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    listOf(1.0f, 2.0f, 3.0f).forEach { preset ->
                        val active = kotlin.math.abs(zoomRatio - preset) < 0.2f
                        Surface(
                            onClick = { zoomRatio = preset.coerceIn(minZoom, maxZoom) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) cyber.cyanAccent.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (active) cyber.cyanAccent else cyber.subtleBorder
                            ),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = "${preset.toInt()}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) cyber.cyanAccent else cyber.textSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = zoomRatio.coerceIn(minZoom, maxZoom),
                        onValueChange = { zoomRatio = it },
                        valueRange = minZoom..maxZoom.coerceAtLeast(minZoom + 0.1f),
                        colors = SliderDefaults.colors(
                            thumbColor = cyber.cyanAccent,
                            activeTrackColor = cyber.cyanAccent
                        ),
                        modifier = Modifier.weight(1f).padding(start = 6.dp)
                    )
                    Text(
                        text = String.format("%.1fx", zoomRatio),
                        style = MaterialTheme.typography.labelSmall,
                        color = cyber.cyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerReticleOverlay(
    focus1DOnly: Boolean,
    accent: Color
) {
    val infinite = rememberInfiniteTransition(label = "laser")
    val laserProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val boxWidth = if (focus1DOnly) size.width * 0.84f else size.width * 0.60f
        val boxHeight = if (focus1DOnly) size.height * 0.34f else size.height * 0.62f
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f

        drawRoundRect(
            color = accent,
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 4f)
        )

        val laserY = top + 12f + (boxHeight - 24f) * laserProgress
        drawLine(
            color = accent.copy(alpha = 0.85f),
            start = Offset(left + 12f, laserY),
            end = Offset(left + boxWidth - 12f, laserY),
            strokeWidth = 3f
        )
    }
}
