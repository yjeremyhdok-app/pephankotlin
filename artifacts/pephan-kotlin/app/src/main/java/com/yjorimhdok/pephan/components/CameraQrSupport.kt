package com.yjorimhdok.pephan.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private val qrDecodeHints: Map<DecodeHintType, Any> = mapOf(
    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    DecodeHintType.TRY_HARDER to true,
    DecodeHintType.CHARACTER_SET to "UTF-8",
)

fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap? {
    if (content.isEmpty() || sizePx <= 0) return null
    return try {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
            EncodeHintType.MARGIN to 2,
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        val fg = 0xFF15171C.toInt()
        val bg = 0xFFFFFFFF.toInt()
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) fg else bg
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    } catch (_: Throwable) {
        null
    }
}

fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    return try {
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1280)
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val reader = MultiFormatReader().apply { setHints(qrDecodeHints) }
        try {
            reader.decode(BinaryBitmap(HybridBinarizer(source))).text
        } catch (_: NotFoundException) {
            reader.reset()
            reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source))).text
        }
    } catch (_: Throwable) {
        null
    }
}

private fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0) return null
    return try {
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val data = ByteArray(width * height)
        if (pixelStride == 1 && rowStride == width) {
            buffer.rewind()
            buffer.get(data, 0, minOf(data.size, buffer.remaining()))
        } else {
            val limit = buffer.limit()
            for (y in 0 until height) {
                val rowStart = y * rowStride
                val dstStart = y * width
                for (x in 0 until width) {
                    val idx = rowStart + x * pixelStride
                    if (idx < limit) {
                        data[dstStart + x] = buffer.get(idx)
                    }
                }
            }
        }
        val source = PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false)
        val reader = MultiFormatReader().apply { setHints(qrDecodeHints) }
        try {
            reader.decode(BinaryBitmap(HybridBinarizer(source))).text
        } catch (_: NotFoundException) {
            reader.reset()
            reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source))).text
        }
    } catch (_: Throwable) {
        null
    }
}

private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val largest = maxOf(bitmap.width, bitmap.height)
    if (largest <= maxDim || largest <= 0) return bitmap
    val ratio = maxDim.toFloat() / largest.toFloat()
    val w = maxOf(1, (bitmap.width * ratio).toInt())
    val h = maxOf(1, (bitmap.height * ratio).toInt())
    return Bitmap.createScaledBitmap(bitmap, w, h, true)
}

private fun rotateBitmapIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
    if (degrees == 0) return bitmap
    return try {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: Throwable) {
        bitmap
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } catch (_: Throwable) {
        null
    }
}

private fun resolveCameraSelector(provider: ProcessCameraProvider): CameraSelector? {
    return when {
        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
        else -> null
    }
}

@Composable
fun rememberQrImagePicker(): (onDecoded: (String?) -> Unit) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCallback by remember { mutableStateOf<((String?) -> Unit)?>(null) }

    fun handleUri(uri: Uri?) {
        val callback = pendingCallback
        pendingCallback = null
        if (callback == null || uri == null) return
        scope.launch {
            val (bmpLoaded, decoded) = withContext(Dispatchers.IO) {
                val bmp = decodeBitmapFromUri(context, uri, maxDim = 1600)
                if (bmp == null) {
                    false to null
                } else {
                    true to decodeQrFromBitmap(bmp)
                }
            }
            if (!bmpLoaded) {
                Toast.makeText(context, "Không đọc được ảnh đã chọn", Toast.LENGTH_LONG).show()
            }
            callback(decoded)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? -> handleUri(uri) }

    val legacyGetContentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? -> handleUri(uri) }

    return remember(photoPickerLauncher, legacyGetContentLauncher) {
        { onDecoded ->
            pendingCallback = onDecoded
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            } catch (_: Throwable) {
                try {
                    legacyGetContentLauncher.launch("image/*")
                } catch (_: Throwable) {
                    pendingCallback = null
                    Toast.makeText(context, "Không mở được thư viện ảnh", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

@Composable
fun rememberDocImagePicker(): (onBitmapReady: (Bitmap?) -> Unit) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCallback by remember { mutableStateOf<((Bitmap?) -> Unit)?>(null) }

    fun handleUri(uri: Uri?) {
        val callback = pendingCallback
        pendingCallback = null
        if (callback == null || uri == null) return
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodeBitmapFromUri(context, uri, maxDim = 2048)
            }
            if (bitmap == null) {
                Toast.makeText(context, "Không đọc được ảnh đã chọn", Toast.LENGTH_LONG).show()
            }
            callback(bitmap)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? -> handleUri(uri) }

    val legacyGetContentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? -> handleUri(uri) }

    return remember(photoPickerLauncher, legacyGetContentLauncher) {
        { onBitmapReady ->
            pendingCallback = onBitmapReady
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            } catch (_: Throwable) {
                try {
                    legacyGetContentLauncher.launch("image/*")
                } catch (_: Throwable) {
                    pendingCallback = null
                    Toast.makeText(context, "Không mở được thư viện ảnh", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

class CameraDocCaptureController {
    internal var imageCapture: ImageCapture? = null

    fun capture(context: Context, onBitmapReady: (Bitmap?) -> Unit) {
        val captureUseCase = imageCapture
        if (captureUseCase == null) {
            onBitmapReady(null)
            return
        }
        captureUseCase.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = try {
                        val buffer = image.planes.firstOrNull()?.buffer
                        if (buffer != null) {
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            raw?.let {
                                val rotated = rotateBitmapIfNeeded(it, image.imageInfo.rotationDegrees)
                                scaleBitmapIfNeeded(rotated, maxDim = 2048)
                            }
                        } else {
                            null
                        }
                    } catch (_: Throwable) {
                        null
                    } finally {
                        image.close()
                    }
                    onBitmapReady(bitmap)
                }

                override fun onError(exception: ImageCaptureException) {
                    onBitmapReady(null)
                }
            },
        )
    }
}

@Composable
private fun CameraStatusOverlay(
    message: String,
    hint: String? = null,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF15171C))
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = Icons.Rounded.VideocamOff,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = message,
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CN.fontRounded,
            textAlign = TextAlign.Center,
        )
        if (!hint.isNullOrEmpty()) {
            Text(
                text = hint,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontFamily = CN.fontBody,
                textAlign = TextAlign.Center,
            )
        }
        if (retryLabel != null && onRetry != null) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(CircleShape)
                    .background(CN.accent)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = retryLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                )
            }
        }
    }
}

@Composable
fun CameraQrScannerPreview(
    onDecoded: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val t = useT()
    val currentOnDecoded by rememberUpdatedState(onDecoded)

    val hasCameraFeature = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var cameraUnavailable by remember { mutableStateOf(!hasCameraFeature) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }

    LaunchedEffect(hasCameraFeature) {
        if (hasCameraFeature && !hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (cameraUnavailable) {
        CameraStatusOverlay(
            message = t("reconcile_qr_camera_unavailable"),
            hint = t("sync_qr_cam_fallback_hint"),
            modifier = modifier,
        )
        return
    }

    if (!hasPermission) {
        CameraStatusOverlay(
            message = if (permissionDenied) t("reconcile_qr_camera_denied") else t("reconcile_qr_opening_cam"),
            hint = if (permissionDenied) t("sync_qr_cam_fallback_hint") else null,
            retryLabel = if (permissionDenied) t("sync_qr_retry") else null,
            onRetry = if (permissionDenied) {
                { permissionLauncher.launch(Manifest.permission.CAMERA) }
            } else {
                null
            },
            modifier = modifier,
        )
        return
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    DisposableEffect(context) {
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!disposed) {
                try {
                    cameraProvider = future.get()
                } catch (_: Throwable) {
                    cameraUnavailable = true
                }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { disposed = true }
    }

    DisposableEffect(cameraProvider, lifecycleOwner, previewView) {
        val provider = cameraProvider ?: return@DisposableEffect onDispose {}
        val selector = resolveCameraSelector(provider)
        if (selector == null) {
            cameraUnavailable = true
            return@DisposableEffect onDispose {}
        }

        val lastText = arrayOf("")
        val lastTime = longArrayOf(0L)
        val delivered = AtomicBoolean(false)

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
            try {
                val text = decodeQrFromImageProxy(imageProxy)
                if (!text.isNullOrBlank()) {
                    val now = SystemClock.elapsedRealtime()
                    val isDuplicate = text == lastText[0] && (now - lastTime[0]) < 2000L
                    if (!isDuplicate && delivered.compareAndSet(false, true)) {
                        lastText[0] = text
                        lastTime[0] = now
                        ContextCompat.getMainExecutor(context).execute {
                            currentOnDecoded(text)
                            delivered.set(false)
                        }
                    }
                }
            } finally {
                imageProxy.close()
            }
        }

        try {
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
        } catch (_: Throwable) {
            cameraUnavailable = true
        }

        onDispose {
            try {
                provider.unbind(preview, analysis)
            } catch (_: Throwable) {
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun CameraDocCapturePreview(
    controller: CameraDocCaptureController,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val t = useT()

    val hasCameraFeature = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var cameraUnavailable by remember { mutableStateOf(!hasCameraFeature) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }

    LaunchedEffect(hasCameraFeature) {
        if (hasCameraFeature && !hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (cameraUnavailable) {
        CameraStatusOverlay(
            message = t("reconcile_qr_camera_unavailable"),
            hint = t("sync_qr_doc_upload_hint"),
            modifier = modifier,
        )
        return
    }

    if (!hasPermission) {
        CameraStatusOverlay(
            message = if (permissionDenied) t("reconcile_qr_camera_denied") else t("reconcile_qr_opening_cam"),
            hint = if (permissionDenied) t("sync_qr_doc_upload_hint") else null,
            retryLabel = if (permissionDenied) t("sync_qr_retry") else null,
            onRetry = if (permissionDenied) {
                { permissionLauncher.launch(Manifest.permission.CAMERA) }
            } else {
                null
            },
            modifier = modifier,
        )
        return
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    DisposableEffect(context) {
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!disposed) {
                try {
                    cameraProvider = future.get()
                } catch (_: Throwable) {
                    cameraUnavailable = true
                }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { disposed = true }
    }

    DisposableEffect(cameraProvider, lifecycleOwner, previewView, controller) {
        val provider = cameraProvider ?: return@DisposableEffect onDispose {}
        val selector = resolveCameraSelector(provider)
        if (selector == null) {
            cameraUnavailable = true
            return@DisposableEffect onDispose {}
        }

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        controller.imageCapture = imageCapture

        try {
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        } catch (_: Throwable) {
            cameraUnavailable = true
        }

        onDispose {
            controller.imageCapture = null
            try {
                provider.unbind(preview, imageCapture)
            } catch (_: Throwable) {
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
