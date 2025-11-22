package org.menagerie.shophopbarhop.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import org.menagerie.shophopbarhop.ui.viewmodel.MainViewModel
import java.util.concurrent.Executors

/**
 * A composable that displays a camera preview for scanning barcodes.
 *
 * This screen handles camera permission requests and displays the camera feed. It uses the provided
 * [viewModel] to process the camera frames for barcode detection. When a barcode is successfully
 * scanned, it automatically navigates back. It also features a manual scan button to capture and
 * process a still image.
 *
 * @param navController The [NavController] used for navigation, specifically to pop the back stack
 * after a barcode is scanned.
 * @param viewModel The [MainViewModel] that contains the logic for processing camera frames and
 * handling barcode data.
 */
@Composable
fun CameraScreen(
    navController: NavController,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraController = remember { LifecycleCameraController(context) }
    val isBarcodeFound by viewModel.isBarcodeFound.collectAsState()

    var hasCamPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCamPermission = granted
        }
    )

    // When the composable is disposed, reset the scanning state in the view model.
    DisposableEffect(Unit) {
        onDispose {
            viewModel.onScanFinished()
        }
    }

    // Request camera permission if it has not been granted yet.
    LaunchedEffect(key1 = true) {
        if (!hasCamPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    fun onResult() {
        navController.popBackStack()
    }

    // Start or stop the image analyzer based on whether a barcode has been found.
    LaunchedEffect(cameraController, isBarcodeFound) {
        if (!isBarcodeFound) {
            cameraController.setImageAnalysisAnalyzer(
                Executors.newSingleThreadExecutor()
            ) { imageProxy ->
                viewModel.processCameraFrame(imageProxy)
            }
        } else {
            cameraController.clearImageAnalysisAnalyzer()
            onResult()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCamPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        controller = cameraController
                        cameraController.bindToLifecycle(lifecycleOwner)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            Button(
                onClick = {
                    cameraController.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
                            override fun onCaptureSuccess(imageProxy: ImageProxy) {
                                imageProxy.image?.toBitmap()?.let {
                                    viewModel.onBitmapSelected(it)
                                }
                                imageProxy.close()
                            }

                            override fun onError(exception: ImageCaptureException) {
                                super.onError(exception)
                            }
                        }
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Text(text = "Scan")
            }
        } else {
            Text(text = "Camera permission is required to use this feature.", modifier = Modifier.align(Alignment.Center))
        }
    }
}

/**
 * Converts an [android.media.Image] to a [Bitmap].
 *
 * This extension function reads the byte buffer of the first plane of an `android.media.Image`
 * and decodes it into a `Bitmap`. This is useful for converting images from APIs like CameraX
 * into a displayable format.
 *
 * @return The converted [Bitmap].
 */
private fun android.media.Image.toBitmap(): Bitmap {
    val buffer = planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
