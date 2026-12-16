package com.example.myapplicationto

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.media.*
import android.net.Uri
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import kotlinx.coroutines.*
import java.io.*

private const val LIMIT = 153600

private fun scaled(bytes: ByteArray): Bitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    require(options.outWidth > 0 && options.outHeight > 0)
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize.coerceAtLeast(1) > 1280)
        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
    options.inJustDecodeBounds = false
    return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
}

internal fun readFile(context: Context, uri: Uri, image: Boolean): ByteArray {
    val max = if (image) 12 * 1024 * 1024 else LIMIT
    val out = ByteArrayOutputStream()
    requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(out.size() + n <= max)
            out.write(buffer, 0, n)
        }
    }
    require(out.size() > 0)
    if (!image) return out.toByteArray()
    val bitmap = scaled(out.toByteArray())
    for (quality in listOf(82, 60, 40, 22)) {
        out.reset()
        if (bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out) && out.size() <= LIMIT) return out.toByteArray()
    }
    error("Image too large")
}

@Composable
internal fun Photo(data: String, modifier: Modifier, crop: Boolean = false) {
    val bitmap by produceState<Bitmap?>(null, data) {
        value = withContext(Dispatchers.Default) { runCatching { scaled(Base64.decode(data, Base64.DEFAULT)) }.getOrNull() }
    }
    bitmap?.let { Image(it.asImageBitmap(), "Photo", modifier, contentScale = if (crop) ContentScale.Crop else ContentScale.Fit) }
}

@Composable
internal fun MediaMenu(store: ChatStore, id: String, prefs: ChatPreferences, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var action by remember { mutableStateOf("") }
    var record by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val mode = action
            try {
                val encoded = withContext(Dispatchers.IO) {
                    Base64.encodeToString(readFile(context, uri, mode != "document"), Base64.NO_WRAP)
                }
                if (mode == "wall") prefs["wall:" + id] = encoded
                else {
                    label = if (mode == "photo") "Photo" else withContext(Dispatchers.IO) {
                        context.contentResolver.query(uri, arrayOf("_display_name"), null, null, null)?.use {
                            if (it.moveToFirst()) it.getString(0) else null
                        }?.substringAfterLast('/')?.take(96) ?: "Document"
                    }
                    pending = encoded
                }
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { context.notice("Can't read file. Documents up to 150 KB, images up to 12 MB before compression.") }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) record = true else context.notice("Allow microphone access in app settings to record voice notes.")
    }
    var explain by remember { mutableStateOf(false) }
    if (explain) AlertDialog(onDismissRequest = { explain = false }, title = { Text("Record a voice note?") },
        text = { Text("Microphone access is used only while recording. Review the waveform before sending.") },
        confirmButton = { TextButton(onClick = { explain = false; permission.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Allow") } })
    if (record) Recorder({ record = false }) { bytes ->
        record = false
        store.send(id, "Voice note", "voice", Base64.encodeToString(bytes, Base64.NO_WRAP)) {}
    }
    if (pending.isNotEmpty()) AlertDialog(onDismissRequest = { pending = "" },
        title = { Text("Send $label?") },
        text = { if (action == "photo") Photo(pending, Modifier.height(180.dp)) else Text("This file will be shared in this conversation.") },
        confirmButton = { TextButton(onClick = {
            store.send(id, label, action, pending) {}
            pending = ""
        }) { Text("Send") } }, dismissButton = { TextButton(onClick = { pending = "" }) { Text("Cancel") } })
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        DropdownMenu(expanded, { expanded = false }) {
            listOf("photo" to "Send photo", "document" to "Document · 150 KB", "wall" to "Set chat wallpaper").forEach { (kind, title) ->
                DropdownMenuItem(text = { Text(title) }, onClick = {
                    action = kind
                    expanded = false
                    try { picker.launch(if (kind == "document") "*/*" else "image/*") }
                    catch (_: ActivityNotFoundException) { context.notice("File picker unavailable") }
                })
            }
            DropdownMenuItem(text = { Text("Voice note · 30s") }, onClick = {
                expanded = false
                if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) record = true
                else if ((context as? ComponentActivity)?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) == true) explain = true
                else explain = true
            })
            if (prefs["wall:" + id].isNotBlank()) DropdownMenuItem(text = { Text("Reset wallpaper") },
                onClick = { expanded = false; prefs["wall:" + id] = "" })
            DropdownMenuItem(text = { Text("Schedule draft") }, onClick = { expanded = false; close() })
        }
    }
}

@Composable
private fun Recorder(cancel: () -> Unit, send: (ByteArray) -> Unit) {
    val context = LocalContext.current
    val file = remember { File.createTempFile("note", ".m4a", context.cacheDir) }
    val recorder = remember { MediaRecorder() }
    var recording by remember { mutableStateOf(true) }
    var samples by remember { mutableStateOf(listOf<Int>()) }
    fun stop() {
        if (!recording) return
        recording = false
        if (runCatching { recorder.stop() }.isFailure || file.length() !in 1L..LIMIT.toLong()) {
            context.notice("Recording unavailable or too short")
            cancel()
        }
    }
    DisposableEffect(Unit) {
        val activity = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) cancel() }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
            recorder.release()
            file.delete()
        }
    }
    LaunchedEffect(Unit) {
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(24000)
            recorder.setAudioSamplingRate(16000)
            recorder.setOutputFile(file.path)
            recorder.prepare()
            recorder.start()
            while (recording && samples.size < 300) {
                delay(100)
                if (recording) samples = samples + recorder.maxAmplitude
            }
            stop()
        } catch (e: CancellationException) { throw e }
          catch (_: Exception) { context.notice("Cannot start microphone"); cancel() }
    }
    AlertDialog(onDismissRequest = cancel, title = { Text("Voice note · ${samples.size / 10}s") },
        text = {
            Canvas(Modifier.fillMaxWidth().height(72.dp)) {
                samples.takeLast(48).forEachIndexed { i, n ->
                    val x = (i + 0.5f) * size.width / 48
                    val h = (n / 65536f * size.height).coerceAtLeast(2f)
                    drawLine(Color(0xFF1768BE), androidx.compose.ui.geometry.Offset(x, center.y - h),
                        androidx.compose.ui.geometry.Offset(x, center.y + h), 3.dp.toPx())
                }
            }
        }, confirmButton = { TextButton(enabled = samples.size >= 5, onClick = {
            if (recording) stop() else send(file.readBytes())
        }) { Text(if (recording) "Stop" else "Send") } },
        dismissButton = { TextButton(onClick = cancel) { Text("Discard") } })
}

@Composable
internal fun Attachment(message: MessagePreview) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    when (message.kind) {
        "photo" -> Photo(message.media, Modifier.fillMaxWidth().height(180.dp))
        "document" -> {
            val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
                if (uri != null) scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            requireNotNull(context.contentResolver.openOutputStream(uri)).use {
                                it.write(Base64.decode(message.media, Base64.DEFAULT))
                            }
                        }.isSuccess
                    }
                    context.notice(if (ok) "Document saved" else "Save failed")
                }
            }
            FilledTonalButton(onClick = { save.launch(message.text.take(96)) }) { Text("Save · " + message.text) }
        }
        "voice" -> {
            var player by remember { mutableStateOf<MediaPlayer?>(null) }
            DisposableEffect(Unit) { onDispose { player?.release() } }
            FilledTonalButton(onClick = {
                if (player != null) { player?.release(); player = null }
                else {
                    val audio = MediaPlayer()
                    player = audio
                    fun finish() { audio.release(); player = null }
                    try {
                        val temp = File.createTempFile("play", ".m4a", context.cacheDir)
                        try {
                            temp.writeBytes(Base64.decode(message.media, Base64.DEFAULT))
                            audio.setDataSource(temp.path)
                        } finally { temp.delete() }
                        audio.setOnPreparedListener { it.start() }
                        audio.setOnCompletionListener { finish() }
                        audio.setOnErrorListener { _, _, _ -> finish(); true }
                        audio.prepareAsync()
                    } catch (_: Exception) { finish(); context.notice("Cannot play audio") }
                }
            }) { Text(if (player == null) "▶ Voice note" else "■ Stop") }
        }
    }
}
