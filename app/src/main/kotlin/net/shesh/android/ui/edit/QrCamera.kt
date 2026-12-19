package net.shesh.android.ui.edit

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

typealias QrFrameHandler = suspend (image: ByteArray, fileName: String) -> Boolean

@Composable
fun QrCameraPreview(onFrame: QrFrameHandler, onUnavailable: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val handler = rememberUpdatedState(onFrame)
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { FrameAnalyzer { image, name -> handler.value(image, name) } }
    var obtained by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val provider = try {
            ProcessCameraProvider.awaitInstance(context)
        } catch (_: InitializationException) {
            onUnavailable()
            return@LaunchedEffect
        }
        obtained = provider
        val resolution = ResolutionSelector.Builder()
            .setResolutionStrategy(ResolutionStrategy(ANALYSIS_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
            .build()
        val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolution)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { it.setAnalyzer(executor, analyzer) }
        val selector = listOf(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA).firstOrNull { available(provider, it) }
        if (selector == null) {
            onUnavailable()
            return@LaunchedEffect
        }
        provider.unbindAll()
        try {
            provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
        } catch (_: IllegalArgumentException) {
            onUnavailable()
        } catch (_: IllegalStateException) {
            onUnavailable()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analyzer.stop()
            obtained?.unbindAll()
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun available(provider: ProcessCameraProvider, selector: CameraSelector): Boolean = try {
    provider.hasCamera(selector)
} catch (_: CameraInfoUnavailableException) {
    false
}

private class FrameAnalyzer(private val onFrame: suspend (ByteArray, String) -> Boolean) : ImageAnalysis.Analyzer {
    @Volatile private var stopped = false
    private var lastFrameAt = 0L

    fun stop() {
        stopped = true
    }

    override fun analyze(image: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (stopped || now - lastFrameAt < FRAME_INTERVAL_MILLIS) return
            lastFrameAt = now
            val encoded = encode(image.toBitmap())
            if (runBlocking { onFrame(encoded, FRAME_NAME) }) stopped = true
        } finally {
            image.close()
        }
    }

    private fun encode(bitmap: Bitmap): ByteArray = ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        bitmap.recycle()
        out.toByteArray()
    }
}

private val ANALYSIS_SIZE = Size(1280, 720)
private const val FRAME_INTERVAL_MILLIS = 300L
private const val JPEG_QUALITY = 90
private const val FRAME_NAME = "frame.jpg"
