package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ScriptEntity
import com.example.data.local.VideoTakeEntity
import com.example.data.preferences.ScriptFontOption
import com.example.data.preferences.ScriptTextAlignment
import com.example.data.preferences.TeleprompterPreferences
import com.example.data.preferences.TextColorSwatches
import com.example.ui.components.RecordedTakesSheet
import com.example.ui.components.formatDurationMs
import com.example.ui.components.openRecordedVideo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

private enum class RecordingQualityOption(val label: String, val quality: Quality) {
    HD("720p", Quality.HD),
    FHD("1080p", Quality.FHD),
    SD("480p", Quality.SD)
}

private enum class OverlayHeightMode(val label: String, val fraction: Float) {
    COMPACT("Compact", 0.32f),
    BALANCED("Balanced", 0.46f),
    TALL("Tall", 0.62f)
}

/**
 * Integrated Script Reading + CameraX Video Recording Studio.
 * Zero advertisements are ever displayed on this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraTeleprompterScreen(
    script: ScriptEntity?,
    preferences: TeleprompterPreferences,
    videoTakes: List<VideoTakeEntity>,
    onBack: () -> Unit,
    onTakeSaved: (scriptId: Long, scriptTitle: String, videoUri: String, durationMs: Long, qualityLabel: String) -> Unit,
    onDeleteTake: (Long) -> Unit,
    onUpdateScrollSpeed: (Float) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateMirrorMode: (Boolean) -> Unit,
    onUpdateCountdown: (Int) -> Unit
) {
    if (script == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0F17)),
            contentAlignment = Alignment.Center
        ) {
            Text("Preparing camera studio…", color = Color(0xFFF8FAFC))
        }
        return
    }

    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    fun checkAllPermissions(): Boolean = requiredPermissions.all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    var hasPermissions by remember { mutableStateOf(checkAllPermissions()) }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermissions = results.values.all { it } || checkAllPermissions()
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions && !permissionRequestedOnce) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    // Camera & Recording state
    var useFrontCamera by remember { mutableStateOf(true) }
    var qualityOption by remember { mutableStateOf(RecordingQualityOption.HD) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordedDurationMs by remember { mutableLongStateOf(0L) }
    var audioLevel by remember { mutableFloatStateOf(0f) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lastSavedTakeUri by remember { mutableStateOf<String?>(null) }
    var showTakesSheet by remember { mutableStateOf(false) }

    // Script Overlay & Playback state
    var isScrolling by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var autoScrollOnRecord by remember { mutableStateOf(true) }
    var isLandscapeLocked by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var overlayOpacity by remember { mutableFloatStateOf(0.56f) }
    var overlayHeightMode by remember { mutableStateOf(OverlayHeightMode.BALANCED) }

    var scrollSpeed by remember(preferences.defaultScrollSpeed) { mutableFloatStateOf(preferences.defaultScrollSpeed) }
    var fontSizeSp by remember(preferences.defaultFontSizeSp) { mutableFloatStateOf(preferences.defaultFontSizeSp.coerceAtMost(46f)) }
    var mirrorMode by remember(preferences.defaultMirrorMode) { mutableStateOf(preferences.defaultMirrorMode) }
    var countdownSec by remember(preferences.defaultCountdownSeconds) { mutableIntStateOf(preferences.defaultCountdownSeconds) }
    var textColorArgb by remember(preferences.defaultTextColorArgb) {
        mutableStateOf(
            // Ensure high contrast over camera preview if user had dark ink selected
            if (preferences.defaultTextColorArgb == 0xFF111827 || preferences.defaultTextColorArgb == 0xFF0F172A) {
                0xFFFFFFFF
            } else {
                preferences.defaultTextColorArgb
            }
        )
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Keep screen always on + orientation lock
    DisposableEffect(isLandscapeLocked) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (activity != null) {
            activity.requestedOrientation = if (isLandscapeLocked) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            activeRecording = null
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Bind CameraX Preview + VideoCapture
    LaunchedEffect(hasPermissions, useFrontCamera, qualityOption) {
        if (!hasPermissions) return@LaunchedEffect
        cameraError = null
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                val preferredSelector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val resolvedSelector = when {
                    cameraProvider.hasCamera(preferredSelector) -> preferredSelector
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> error("No camera found on this device")
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val qualitySelector = QualitySelector.fromOrderedList(
                    listOf(qualityOption.quality, Quality.HD, Quality.SD),
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                )
                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()
                val capture = VideoCapture.withOutput(recorder)

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    resolvedSelector,
                    preview,
                    capture
                )
                videoCapture = capture
            }.onFailure { err ->
                cameraError = err.message ?: "Unable to start camera preview"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @SuppressLint("MissingPermission")
    fun beginRecordingNow() {
        val capture = videoCapture
        if (capture == null) {
            cameraError = "Camera is still initializing…"
            return
        }

        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeTitle = script.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "Script" }
            val fileName = "TelePrompt_${safeTitle}_$timestamp.mp4"

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/TelePrompt")
                }
            }

            val outputOptions = MediaStoreOutputOptions.Builder(
                context.contentResolver,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            )
                .setContentValues(contentValues)
                .build()

            lastSavedTakeUri = null
            recordedDurationMs = 0L

            val pending = capture.output.prepareRecording(context, outputOptions).apply {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    withAudioEnabled()
                }
            }

            activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        isRecording = true
                        isRecordingPaused = false
                        if (autoScrollOnRecord) {
                            isScrolling = true
                        }
                    }
                    is VideoRecordEvent.Pause -> {
                        isRecordingPaused = true
                        isScrolling = false
                    }
                    is VideoRecordEvent.Resume -> {
                        isRecordingPaused = false
                        if (autoScrollOnRecord) {
                            isScrolling = true
                        }
                    }
                    is VideoRecordEvent.Status -> {
                        recordedDurationMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                        val audioStats = event.recordingStats.audioStats
                        audioLevel = if (audioStats.hasAudio()) {
                            audioStats.audioAmplitude
                                .takeIf { it.isFinite() }
                                ?.toFloat()
                                ?.coerceIn(0f, 1f) ?: 0f
                        } else 0f
                    }
                    is VideoRecordEvent.Finalize -> {
                        isRecording = false
                        isRecordingPaused = false
                        isScrolling = false
                        audioLevel = 0f
                        activeRecording = null
                        if (!event.hasError()) {
                            val savedUri = event.outputResults.outputUri.toString()
                            lastSavedTakeUri = savedUri
                            val finalDuration = (event.recordingStats.recordedDurationNanos / 1_000_000L)
                                .coerceAtLeast(recordedDurationMs)
                            onTakeSaved(
                                script.id,
                                script.title,
                                savedUri,
                                finalDuration,
                                qualityOption.label
                            )
                        } else {
                            cameraError = "Recording ended with error (${event.error})"
                        }
                    }
                }
            }
        }.onFailure { err ->
            isRecording = false
            isRecordingPaused = false
            activeRecording = null
            cameraError = err.message ?: "Unable to start video recording"
        }
    }

    // Countdown ticker before synchronized recording & script start
    LaunchedEffect(countdownRemaining) {
        if (countdownRemaining > 0) {
            delay(1000L)
            if (countdownRemaining == 1) {
                countdownRemaining = 0
                beginRecordingNow()
            } else {
                countdownRemaining -= 1
            }
        }
    }

    // Smooth 60fps auto-scroll loop for script overlay
    val pxPerSecond = remember(scrollSpeed) {
        18f + (scrollSpeed - 0.5f) * 34f
    }

    LaunchedEffect(isScrolling, pxPerSecond) {
        if (!isScrolling) return@LaunchedEffect
        var lastNanos = 0L
        var accum = 0f
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    if (scrollState.maxValue > 0 && scrollState.value < scrollState.maxValue) {
                        accum += pxPerSecond * dt
                        if (accum >= 1f) {
                            val d = accum
                            accum = 0f
                            scope.launch { scrollState.scrollBy(d) }
                        }
                    } else if (scrollState.maxValue > 0) {
                        isScrolling = false
                    }
                }
                lastNanos = nanos
            }
        }
    }

    val progressFraction = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val remainingSeconds = remember(scrollState.value, scrollState.maxValue, pxPerSecond) {
        val remPx = (scrollState.maxValue - scrollState.value).coerceAtLeast(0)
        if (remPx == 0 || pxPerSecond <= 0f) 0 else ceil(remPx / pxPerSecond).toInt()
    }
    val remainingLabel = String.format(Locale.US, "%d:%02d", remainingSeconds / 60, remainingSeconds % 60)

    if (!hasPermissions) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Camera & Microphone Access",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Grant Camera and Microphone permissions to record video while reading your scrolling script on screen. Videos are saved directly to your device gallery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { permissionLauncher.launch(requiredPermissions) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("camera_grant_permissions_btn")
                    ) {
                        Text("Allow Camera & Mic")
                    }
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Back")
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("camera_teleprompter_root")
    ) {
        // Live CameraX Preview Layer
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Top Bar + Translucent Eye-Line Script Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            // Compact Top Studio Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xAA0B0F17))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) activeRecording?.stop()
                        onBack()
                    },
                    modifier = Modifier.testTag("camera_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isRecording) {
                            Surface(
                                color = if (isRecordingPaused) Color(0xFFF59E0B) else Color(0xFFEF4444),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (isRecordingPaused) "PAUSED ${formatDurationMs(recordedDurationMs)}" else "REC ${formatDurationMs(recordedDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("camera_rec_timer")
                                )
                            }
                        } else {
                            Text(
                                text = script.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "${qualityOption.label} • $remainingLabel script left",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFCD34D)
                    )
                }

                // Quality Cycle Chip (disabled while actively recording)
                Surface(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable(enabled = !isRecording) {
                            val options = RecordingQualityOption.entries
                            qualityOption = options[(options.indexOf(qualityOption) + 1) % options.size]
                        }
                        .testTag("camera_quality_btn"),
                    color = Color(0x55FFFFFF)
                ) {
                    Text(
                        text = qualityOption.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                // Switch Front / Back Camera
                IconButton(
                    onClick = { if (!isRecording) useFrontCamera = !useFrontCamera },
                    enabled = !isRecording,
                    modifier = Modifier.testTag("camera_switch_lens_btn")
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch front or back camera", tint = Color.White)
                }

                // Orientation Toggle
                IconButton(
                    onClick = { isLandscapeLocked = !isLandscapeLocked },
                    modifier = Modifier.testTag("camera_rotate_btn")
                ) {
                    Icon(
                        Icons.Filled.ScreenRotation,
                        contentDescription = "Toggle landscape orientation",
                        tint = if (isLandscapeLocked) Color(0xFFF59E0B) else Color.White
                    )
                }

                // Recorded Takes Sheet
                IconButton(
                    onClick = { showTakesSheet = true },
                    modifier = Modifier.testTag("camera_takes_btn")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = "View recorded takes", tint = Color.White)
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = Color(0xFFF59E0B),
                trackColor = Color.White.copy(alpha = 0.2f)
            )

            // Translucent Teleprompter Script Overlay Positioned Near Camera Eye-Line
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(overlayHeightMode.fraction)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("camera_script_overlay"),
                shape = MaterialTheme.shapes.medium,
                color = Color(0xFF0B0F17).copy(alpha = overlayOpacity),
                border = BorderStroke(1.dp, Color(0x66F59E0B))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { isScrolling = !isScrolling }
                                )
                            }
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .graphicsLayer {
                                scaleX = if (mirrorMode) -1f else 1f
                            }
                    ) {
                        Spacer(Modifier.height(28.dp))
                        Text(
                            text = script.content.ifBlank { "Add script text in the editor to read while recording." },
                            fontFamily = ScriptFontOption.fromKey(preferences.defaultFontKey).toFontFamily(),
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * preferences.defaultLineSpacing).sp,
                            textAlign = preferences.defaultTextAlignment.toComposeTextAlign(),
                            color = Color(textColorArgb),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(140.dp))
                    }

                    // Subtle eye-line reading cue bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 42.dp, start = 4.dp)
                            .size(width = 4.dp, height = 20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B))
                    )
                }
            }

            // Camera Error or Saved Video Quick Banner
            cameraError?.let { msg ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.small,
                    color = Color(0xDD991B1B)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            lastSavedTakeUri?.let { uri ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("camera_saved_banner"),
                    shape = MaterialTheme.shapes.small,
                    color = Color(0xDD065F46)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Take saved to Movies/TelePrompt",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        TextButton(onClick = { openRecordedVideo(context, uri) }) {
                            Text("Watch", color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Countdown Overlay
        AnimatedVisibility(
            visible = countdownRemaining > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                modifier = Modifier.size(136.dp),
                shape = CircleShape,
                color = Color(0xE60F172A),
                border = BorderStroke(3.dp, Color(0xFFEF4444))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$countdownRemaining",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                        color = Color(0xFFF59E0B)
                    )
                    Text("RECORDING IN", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Bottom Camera & Script Control Deck
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = MaterialTheme.shapes.large,
            color = Color(0xCC0B0F17),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live Audio Meter when recording + Speed Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SPEED", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    Slider(
                        value = scrollSpeed,
                        onValueChange = {
                            scrollSpeed = it
                            onUpdateScrollSpeed(it)
                        },
                        valueRange = 0.5f..10f,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", scrollSpeed),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF59E0B)
                    )
                }

                if (isRecording) {
                    LinearProgressIndicator(
                        progress = { audioLevel.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape),
                        color = Color(0xFF34D399),
                        trackColor = Color.White.copy(alpha = 0.15f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Restart Script to Top
                    IconButton(
                        onClick = {
                            isScrolling = false
                            scope.launch { scrollState.animateScrollTo(0) }
                        },
                        modifier = Modifier.testTag("camera_restart_script_btn")
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = "Restart script", tint = Color.White)
                    }

                    // Independent Script Scroll Play / Pause
                    IconButton(
                        onClick = { isScrolling = !isScrolling },
                        modifier = Modifier.testTag("camera_scroll_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isScrolling) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isScrolling) "Pause script scroll" else "Scroll script",
                            tint = Color(0xFFF59E0B)
                        )
                    }

                    // Primary Record / Stop Button
                    FilledIconButton(
                        onClick = {
                            if (countdownRemaining > 0) {
                                countdownRemaining = 0
                            } else if (isRecording) {
                                activeRecording?.stop()
                            } else {
                                if (scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue) {
                                    scope.launch { scrollState.scrollTo(0) }
                                }
                                if (countdownSec > 0) {
                                    countdownRemaining = countdownSec
                                } else {
                                    beginRecordingNow()
                                }
                            }
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("camera_record_stop_btn"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isRecording) Color(0xFFEF4444) else Color(0xFFDC2626),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Pause / Resume Active Video Recording (or Mirror Toggle when idle)
                    if (isRecording) {
                        IconButton(
                            onClick = {
                                if (isRecordingPaused) activeRecording?.resume() else activeRecording?.pause()
                            },
                            modifier = Modifier.testTag("camera_pause_rec_btn")
                        ) {
                            Icon(
                                imageVector = if (isRecordingPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isRecordingPaused) "Resume video recording" else "Pause video recording",
                                tint = Color(0xFF38BDF8)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                mirrorMode = !mirrorMode
                                onUpdateMirrorMode(mirrorMode)
                            },
                            modifier = Modifier.testTag("camera_mirror_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flip,
                                contentDescription = "Toggle mirror text",
                                tint = if (mirrorMode) Color(0xFFF59E0B) else Color.White
                            )
                        }
                    }

                    // Overlay & Recording Customization Sheet
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("camera_settings_btn")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "Overlay and recording settings", tint = Color.White)
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Camera & Script Overlay", style = MaterialTheme.typography.titleLarge)

                LabeledSliderRow(
                    label = "Script Box Opacity",
                    valueText = "${(overlayOpacity * 100).toInt()}%",
                    value = overlayOpacity,
                    valueRange = 0.0f..0.92f,
                    onValueChange = { overlayOpacity = it }
                )

                LabeledSliderRow(
                    label = "Script Font Size",
                    valueText = "${fontSizeSp.toInt()} sp",
                    value = fontSizeSp,
                    valueRange = 16f..54f,
                    onValueChange = {
                        fontSizeSp = it
                        onUpdateFontSize(it)
                    }
                )

                Text("Script Overlay Size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayHeightMode.entries.forEach { mode ->
                        FilterChip(
                            selected = overlayHeightMode == mode,
                            onClick = { overlayHeightMode = mode },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Recording Countdown", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 3, 5).forEach { sec ->
                        FilterChip(
                            selected = countdownSec == sec,
                            onClick = { countdownSec = sec; onUpdateCountdown(sec) },
                            label = { Text(if (sec == 0) "Off" else "${sec}s") }
                        )
                    }
                }

                Text("Script Text Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(TextColorSwatches.filter { it.argb != 0xFF111827 && it.argb != 0xFF0F172A }) { swatch ->
                        ColorSwatchDot(
                            argb = swatch.argb,
                            selected = textColorArgb == swatch.argb,
                            locked = false,
                            onClick = { textColorArgb = swatch.argb }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Scroll on Record", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Automatically starts scrolling when video recording begins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoScrollOnRecord,
                        onCheckedChange = { autoScrollOnRecord = it }
                    )
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showTakesSheet) {
        RecordedTakesSheet(
            takes = videoTakes,
            onDismiss = { showTakesSheet = false },
            onDeleteTake = onDeleteTake
        )
    }
}
