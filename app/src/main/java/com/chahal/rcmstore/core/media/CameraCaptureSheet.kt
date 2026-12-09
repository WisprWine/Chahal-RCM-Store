package com.chahal.rcmstore.core.media

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaSheetHeader
import com.chahal.rcmstore.core.designsystem.SuryaSheetOverlay
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.SuryaTonalPill
import java.io.File
import java.util.UUID

@Composable
fun CameraCaptureSheet(
    visible: Boolean,
    cacheDir: File,
    onPhotoCapturedFile: (File) -> Unit,
    onPickFromGallery: () -> Unit,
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
    var isCapturing by remember { mutableStateOf(false) }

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
            title = strings.takePhoto,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        if (!hasCameraPerm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SuryaText(
                    text = context.getString(com.chahal.rcmstore.R.string.camera_permission_needed),
                    style = SuryaTheme.typography.body,
                    color = colors.inkMuted,
                )
                SuryaPrimaryButton(
                    text = strings.pickGallery,
                    onClick = onPickFromGallery,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            return@SuryaSheetOverlay
        }

        val imageCapture = remember {
            ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
        }
        val previewView = remember { PreviewView(context) }

        DisposableEffect(lifecycleOwner, hasCameraPerm) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val executor = ContextCompat.getMainExecutor(context)
            providerFuture.addListener(
                {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    runCatching {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageCapture,
                        )
                    }
                },
                executor,
            )
            onDispose {
                runCatching { providerFuture.get().unbindAll() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(SuryaTheme.radii.card))
                .background(colors.surfaceSubtle),
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SuryaTonalPill(
                text = strings.pickGallery,
                onClick = onPickFromGallery,
                containerColor = colors.surfaceSubtle,
                contentColor = colors.ink,
            )

            SuryaPressScaleBox(
                enabled = !isCapturing,
                onClick = {
                    isCapturing = true
                    val outFile = File(cacheDir, "cap_${UUID.randomUUID()}.jpg")
                    val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                    imageCapture.takePicture(
                        opts,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                onPhotoCapturedFile(outFile)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                            }
                        },
                    )
                },
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(4.dp, colors.primary, CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            ) {
                com.chahal.rcmstore.core.designsystem.SuryaIcon(
                    imageVector = SuryaIcons.Camera,
                    tint = colors.primaryInk,
                    size = 26.dp,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(Modifier.size(72.dp))
        }
    }
}
