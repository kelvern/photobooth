package com.photoboooth.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.photoboooth.camera.capture
import com.photoboooth.processing.PhotoFilter
import com.photoboooth.processing.composeStrip
import com.photoboooth.storage.saveToGallery
import com.photoboooth.storage.shareImage
import kotlinx.coroutines.*

private enum class Screen { HOME, CAMERA, RESULT }

@Composable
fun PhotoBooothApp() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var shots by remember { mutableStateOf(emptyList<Bitmap>()) }
    val colors = lightColorScheme(
        primary = Color(0xFF7B5EA7), secondaryContainer = Color(0xFFFFD6E4),
        background = Color(0xFFFFF9F2), onBackground = Color(0xFF231C28))
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            Box(Modifier.safeDrawingPadding().padding(16.dp)) {
                BackHandler(screen != Screen.HOME) { screen = Screen.HOME }
                when (screen) {
                    Screen.HOME -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                        Text("PhotoBoooth", fontSize = 44.sp, fontFamily = FontFamily.Serif)
                        Spacer(Modifier.height(32.dp))
                        Button({ screen = Screen.CAMERA }) { Text("Mulai Photo Booth") }
                    }
                    Screen.CAMERA -> CameraScreen { shots = it; screen = Screen.RESULT }
                    Screen.RESULT -> ResultScreen(shots) { screen = Screen.CAMERA }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Choices(options: List<T>, selected: T, enabled: Boolean, label: (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { FilterChip(it == selected, { onPick(it) }, { Text(label(it)) }, enabled = enabled) }
    }
}

@Composable
private fun CameraScreen(onDone: (List<Bitmap>) -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }
    if (!granted) {
        Column {
            Text("Izin kamera diperlukan untuk mengambil foto. Foto hanya disimpan di perangkat ini. Jika tombol tidak memunculkan dialog, aktifkan izin di Pengaturan Android.")
            Button({ ask.launch(Manifest.permission.CAMERA) }) { Text("Izinkan kamera") }
        }
        return
    }
    val owner = LocalLifecycleOwner.current
    val camera = remember {
        LifecycleCameraController(context).apply { setEnabledUseCases(CameraController.IMAGE_CAPTURE) }
    }
    DisposableEffect(owner) {
        camera.bindToLifecycle(owner)
        onDispose { camera.unbind() }
    }
    var front by remember { mutableStateOf(true) }
    var timer by remember { mutableIntStateOf(3) }
    var total by remember { mutableIntStateOf(4) }
    var count by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(front) {
        camera.cameraSelector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f, fill = false).aspectRatio(3f / 4f), Alignment.Center) {
            AndroidView({ PreviewView(it).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                controller = camera
            } }, Modifier.fillMaxSize())
            if (count > 0) Text("$count", fontSize = 120.sp, color = Color.White)
        }
        if (status.isNotEmpty()) Text(status)
        Choices(listOf(3, 5, 10), timer, !busy, { "$it detik" }) { timer = it }
        Choices(listOf(1, 2, 3, 4), total, !busy, { "$it foto" }) { total = it }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ front = !front }, enabled = !busy) { Text("Ganti kamera") }
            Button({
                busy = true
                scope.launch {
                    try {
                        val taken = mutableListOf<Bitmap>()
                        repeat(total) { i ->
                            status = "Foto ${i + 1} dari $total"
                            for (s in timer downTo 1) { count = s; delay(1000) }
                            count = 0
                            taken += camera.capture(mirror = front)
                        }
                        onDone(taken)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        status = "Gagal mengambil foto: ${e.message}. Coba lagi."
                    } finally {
                        busy = false
                        count = 0
                    }
                }
            }, enabled = !busy) { Text("Mulai foto") }
        }
    }
}

@Composable
private fun ResultScreen(shots: List<Bitmap>, onRetake: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf(PhotoFilter.ORIGINAL) }
    var strip by remember { mutableStateOf<Bitmap?>(null) }
    var saved by remember { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(filter) {
        strip = null
        saved = null
        strip = withContext(Dispatchers.Default) { composeStrip(shots, filter) }
    }
    fun save(thenShare: Boolean) {
        val image = strip ?: return
        saving = true
        scope.launch {
            try {
                val uri = saved ?: withContext(Dispatchers.IO) { saveToGallery(context, image) }
                saved = uri
                if (thenShare) shareImage(context, uri)
                else Toast.makeText(context, "Tersimpan di Pictures/PhotoBoooth", Toast.LENGTH_SHORT).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                saving = false
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            strip?.let { Image(it.asImageBitmap(), "Hasil photo strip") } ?: CircularProgressIndicator()
        }
        Choices(PhotoFilter.entries, filter, !saving, { it.label }) { filter = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onRetake, enabled = !saving) { Text("Ulangi") }
            Button({ save(false) }, enabled = strip != null && !saving) { Text("Simpan") }
            Button({ save(true) }, enabled = strip != null && !saving) { Text("Bagikan") }
        }
    }
}
