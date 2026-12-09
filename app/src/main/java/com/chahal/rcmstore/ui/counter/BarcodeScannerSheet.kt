package com.chahal.rcmstore.ui.counter

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chahal.rcmstore.core.designsystem.SuryaSheetHeader
import com.chahal.rcmstore.core.designsystem.SuryaSheetOverlay
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@Composable
fun BarcodeScannerSheet(
    visible: Boolean,
    onBarcodeDetected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = SuryaTheme.colors
    val strings = SuryaTheme.strings

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var alreadyHandled by remember(visible) { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPerm = granted }

    LaunchedEffect(visible) {
        if (visible && !hasCameraPerm) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    SuryaSheetOverlay(visible = visible, onDismiss = onDismiss, scrollable = false) {
        SuryaSheetHeader(
            title = strings.scanBarcode,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        if (!hasCameraPerm) {
            SuryaText(
                text = context.getString(com.chahal.rcmstore.R.string.camera_permission_needed),
                style = SuryaTheme.typography.body,
                color = colors.inkMuted,
                modifier = Modifier.padding(vertical = 24.dp),
            )
            return@SuryaSheetOverlay
        }

        val previewView = remember { PreviewView(context) }
        val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
        val scanner = remember { BarcodeScanning.getClient() }

        DisposableEffect(Unit) {
            onDispose {
                scanner.close()
                analyzerExecutor.shutdown()
            }
        }

        DisposableEffect(lifecycleOwner, hasCameraPerm) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener(
                {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null && !alreadyHandled) {
                            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                            scanner.process(input)
                                .addOnSuccessListener { barcodes ->
                                    val code = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                    if (code != null && !alreadyHandled) {
                                        alreadyHandled = true
                                        onBarcodeDetected(code)
                                    }
                                }
                                .addOnCompleteListener { imageProxy.close() }
                        } else {
                            imageProxy.close()
                        }
                    }

                    runCatching {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis,
                        )
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
            onDispose {
                runCatching { providerFuture.get().unbindAll() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
                .clip(RoundedCornerShape(SuryaTheme.radii.card))
                .background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .height(110.dp)
                    .border(2.5.dp, colors.primary, RoundedCornerShape(16.dp)),
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}
