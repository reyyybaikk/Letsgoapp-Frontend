package com.example.letsgoapp.presentation.screens.transaction.photo

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import android.location.Location
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.ZonedDateTime
import java.util.concurrent.Executor

@Composable
fun PhotoCaptureDialog(
    getLocation: suspend () -> Location,
    onCaptured: (ByteArray, ZonedDateTime, Location) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor: Executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setJpegQuality(94)
            .build()
    }
    val coroutineScope = rememberCoroutineScope()
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCameraReady by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, previewView, imageCapture) {
        var boundCameraProvider: ProcessCameraProvider? = null
        var isDisposed = false
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                if (isDisposed) return@addListener
                try {
                    val cameraProvider = providerFuture.get()
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                    )
                    boundCameraProvider = cameraProvider
                    isCameraReady = true
                } catch (error: Exception) {
                    isCameraReady = false
                    cameraError = error.message ?: "Kamera tidak dapat dibuka."
                }
            },
            mainExecutor
        )
        onDispose {
            isDisposed = true
            boundCameraProvider?.unbindAll()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isCapturing) onDismiss() },
        title = { Text("Ambil foto bukti") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                )
                cameraError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isCapturing && isCameraReady && cameraError == null,
                onClick = {
                    isCapturing = true
                    cameraError = null
                    coroutineScope.launch {
                        var outputFile: File? = null
                        try {
                            val location = getLocation()
                            val capturedAt = ZonedDateTime.now()
                            val imageFile = File.createTempFile("letsgo-evidence-", ".jpg", context.cacheDir)
                            outputFile = imageFile
                            val options = ImageCapture.OutputFileOptions.Builder(imageFile).build()
                            imageCapture.takePicture(
                                options,
                                mainExecutor,
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                        coroutineScope.launch {
                                            try {
                                                val bytes = withContext(Dispatchers.IO) { imageFile.readBytes() }
                                                imageFile.delete()
                                                isCapturing = false
                                                onCaptured(bytes, capturedAt, location)
                                            } catch (error: Exception) {
                                                imageFile.delete()
                                                isCapturing = false
                                                cameraError = error.message
                                                    ?: "Foto hasil kamera tidak dapat dibaca."
                                            }
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        imageFile.delete()
                                        isCapturing = false
                                        cameraError = exception.message ?: "Pengambilan foto gagal."
                                    }
                                }
                            )
                        } catch (error: Exception) {
                            outputFile?.delete()
                            isCapturing = false
                            cameraError = error.message ?: "Foto tidak dapat diambil."
                        }
                    }
                }
            ) {
                if (isCapturing || !isCameraReady) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Ambil foto")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isCapturing
            ) {
                Text("Batal")
            }
        },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.padding(4.dp)
    )
}
