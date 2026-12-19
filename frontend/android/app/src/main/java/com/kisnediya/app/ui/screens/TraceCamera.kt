package com.kisnediya.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.kisnediya.app.data.QrMarks
import com.kisnediya.app.ui.components.*
import com.kisnediya.app.ui.theme.Muted
import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Trace by camera. On-device ML Kit looks for KisneDiya QR marks ("KD:" + code).
 * A code must be seen in 2 frames before we use it, so one bad frame can't decide.
 *
 * Light on the phone: about 4 frames a second at 1280x720, only the newest frame is
 * kept, and the camera and scanner are released as soon as a code is found or the
 * user leaves this screen.
 */
@Composable
fun TraceCameraScreen(onBack: () -> Unit, onFound: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    var slow by remember { mutableStateOf(false) }

    val scanner = remember {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val seen = remember { ConcurrentHashMap<String, Int>() }
    val done = remember { AtomicBoolean(false) }
    val lastFrame = remember { AtomicLong(0L) }

    DisposableEffect(Unit) {
        onDispose {
            done.set(true)
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }
    LaunchedEffect(hasCamera) { if (hasCamera) { delay(8_000); slow = true } }

    Screen(title = "Scan a found copy", onBack = onBack, footer = { SecondaryButton("Type the code instead", onBack) }) {
        if (!hasCamera) {
            InfoCard("Camera needed", "KisneDiya uses the camera only to read the marks. Nothing is saved.")
            SecondaryButton("Allow camera") { askCamera.launch(Manifest.permission.CAMERA) }
            return@Screen
        }
        AndroidView(
            factory = { c ->
                PreviewView(c).also { view ->
                    val future = ProcessCameraProvider.getInstance(c)
                    future.addListener({
                        val provider = future.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setResolutionSelector(
                                ResolutionSelector.Builder().setResolutionStrategy(
                                    ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                                ).build(),
                            )
                            .build()
                        analysis.setAnalyzer(executor) { frame ->
                            val now = SystemClock.elapsedRealtime()
                            if (done.get() || now - lastFrame.get() < 250) { frame.close(); return@setAnalyzer }
                            lastFrame.set(now)
                            val bitmap = frame.toBitmap()
                            val rotation = frame.imageInfo.rotationDegrees
                            frame.close()
                            scanner.process(InputImage.fromBitmap(bitmap, rotation))
                                .addOnSuccessListener { codes ->
                                    codes.mapNotNull { QrMarks.parse(it.rawValue) }.distinct()
                                        .forEach { code -> seen.merge(code, 1) { a, b -> a + b } }
                                    val best = seen.maxByOrNull { it.value }
                                    if (best != null && best.value >= 2 && done.compareAndSet(false, true)) {
                                        runCatching { provider.unbindAll() }
                                        onFound(best.key)
                                    }
                                }
                                .addOnCompleteListener { bitmap.recycle() }
                        }
                        provider.unbindAll()
                        provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                    }, ContextCompat.getMainExecutor(c))
                }
            },
            modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(16.dp)),
        )
        Text("Hold one QR mark of the found copy inside the frame. Reading happens on this phone.", color = Muted, fontSize = 13.sp)
        if (slow) WarningCard("No KisneDiya mark found yet. Move closer to one QR mark, add light, or type the printed code instead.")
    }
}
