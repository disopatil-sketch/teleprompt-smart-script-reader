package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ReadingPresetEntity
import com.example.data.local.ScriptEntity
import com.example.data.preferences.BackgroundColorSwatches
import com.example.data.preferences.ScriptFontOption
import com.example.data.preferences.ScriptTextAlignment
import com.example.data.preferences.TeleprompterPreferences
import com.example.data.preferences.TextColorSwatches
import com.example.voice.VoiceCommandAction
import com.example.voice.VoiceControlManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil

/**
 * Full-screen dedicated Teleprompter Reader.
 * Zero advertisements are ever displayed on this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeleprompterScreen(
    script: ScriptEntity?,
    preferences: TeleprompterPreferences,
    presets: List<ReadingPresetEntity>,
    onBack: () -> Unit,
    onOpenCameraTeleprompter: (Long) -> Unit,
    onOpenFloating: (ScriptEntity) -> Unit,
    onUpdateScrollSpeed: (Float) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateLineSpacing: (Float) -> Unit,
    onUpdateHorizontalMargin: (Float) -> Unit,
    onUpdateTextAlignment: (ScriptTextAlignment) -> Unit,
    onUpdateFontKey: (String) -> Unit,
    onUpdateColors: (Long, Long) -> Unit,
    onUpdateMirrorMode: (Boolean) -> Unit,
    onUpdateCountdown: (Int) -> Unit,
    onUpdateKeepScreenOn: (Boolean) -> Unit,
    onApplyPreset: (ReadingPresetEntity) -> Unit,
    onOpenPremium: () -> Unit
) {
    if (script == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0F17)),
            contentAlignment = Alignment.Center
        ) {
            Text("Preparing script…", color = Color(0xFFF8FAFC))
        }
        return
    }

    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Playback state
    var isPlaying by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var isFullScreenImmersive by remember { mutableStateOf(false) }
    var isLandscapeLocked by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var tapFeedbackLabel by remember { mutableStateOf<String?>(null) }

    // Local live parameters synced with persisted preferences
    var scrollSpeed by remember(preferences.defaultScrollSpeed) { mutableFloatStateOf(preferences.defaultScrollSpeed) }
    var fontSizeSp by remember(preferences.defaultFontSizeSp) { mutableFloatStateOf(preferences.defaultFontSizeSp) }
    var lineSpacing by remember(preferences.defaultLineSpacing) { mutableFloatStateOf(preferences.defaultLineSpacing) }
    var marginDp by remember(preferences.defaultHorizontalMarginDp) { mutableFloatStateOf(preferences.defaultHorizontalMarginDp) }
    var alignment by remember(preferences.defaultTextAlignment) { mutableStateOf(preferences.defaultTextAlignment) }
    var fontKey by remember(preferences.defaultFontKey) { mutableStateOf(preferences.defaultFontKey) }
    var textColorArgb by remember(preferences.defaultTextColorArgb) { mutableStateOf(preferences.defaultTextColorArgb) }
    var bgColorArgb by remember(preferences.defaultBackgroundColorArgb) { mutableStateOf(preferences.defaultBackgroundColorArgb) }
    var mirrorMode by remember(preferences.defaultMirrorMode) { mutableStateOf(preferences.defaultMirrorMode) }
    var countdownSec by remember(preferences.defaultCountdownSeconds) { mutableIntStateOf(preferences.defaultCountdownSeconds) }
    var keepScreenOn by remember(preferences.keepScreenOn) { mutableStateOf(preferences.keepScreenOn) }
    var voiceModeActive by remember { mutableStateOf(preferences.voiceControlEnabled) }
    var voicePacedMode by remember(preferences.voicePacedScrolling) { mutableStateOf(preferences.voicePacedScrolling) }

    fun triggerPlayWithOptionalCountdown(skipCountdown: Boolean = false) {
        if (countdownRemaining > 0) {
            countdownRemaining = 0
            isPlaying = false
            return
        }
        if (scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue) {
            scope.launch { scrollState.scrollTo(0) }
        }
        if (!skipCountdown && countdownSec > 0 && scrollState.value < 24) {
            countdownRemaining = countdownSec
        } else {
            isPlaying = true
        }
    }

    // Voice Control Manager
    val voiceManager = remember {
        VoiceControlManager(context) { action ->
            when (action) {
                VoiceCommandAction.START -> {
                    tapFeedbackLabel = "Voice: Start"
                    triggerPlayWithOptionalCountdown(skipCountdown = true)
                }
                VoiceCommandAction.PAUSE -> {
                    tapFeedbackLabel = "Voice: Pause"
                    countdownRemaining = 0
                    isPlaying = false
                }
                VoiceCommandAction.RESUME -> {
                    tapFeedbackLabel = "Voice: Resume"
                    isPlaying = true
                }
                VoiceCommandAction.RESTART -> {
                    tapFeedbackLabel = "Voice: Restart"
                    isPlaying = false
                    countdownRemaining = 0
                    scope.launch { scrollState.animateScrollTo(0) }
                }
                VoiceCommandAction.FASTER -> {
                    scrollSpeed = (scrollSpeed + 0.8f).coerceAtMost(10f)
                    onUpdateScrollSpeed(scrollSpeed)
                    tapFeedbackLabel = "Voice: Faster (${String.format(Locale.US, "%.1fx", scrollSpeed)})"
                }
                VoiceCommandAction.SLOWER -> {
                    scrollSpeed = (scrollSpeed - 0.8f).coerceAtLeast(0.5f)
                    onUpdateScrollSpeed(scrollSpeed)
                    tapFeedbackLabel = "Voice: Slower (${String.format(Locale.US, "%.1fx", scrollSpeed)})"
                }
            }
        }
    }

    val voiceState by voiceManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.voiceStartKeyword, preferences.voicePauseKeyword, preferences.voiceResumeKeyword) {
        voiceManager.updateKeywords(
            preferences.voiceStartKeyword,
            preferences.voicePauseKeyword,
            preferences.voiceResumeKeyword
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceModeActive = true
            voiceManager.startListening()
        } else {
            voiceModeActive = false
            tapFeedbackLabel = "Microphone permission denied"
        }
    }

    // Start/Stop voice listener based on voiceModeActive
    LaunchedEffect(voiceModeActive) {
        if (voiceModeActive) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                voiceManager.startListening()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            voiceManager.stopListening()
        }
    }

    // Keep screen always on + immersive system bars + clean orientation reset on exit
    DisposableEffect(keepScreenOn, isFullScreenImmersive, isLandscapeLocked) {
        val window = activity?.window
        if (window != null) {
            if (keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullScreenImmersive) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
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
            voiceManager.release()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.window?.let { win ->
                WindowCompat.getInsetsController(win, view).show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Countdown ticker
    LaunchedEffect(countdownRemaining) {
        if (countdownRemaining > 0) {
            delay(1000L)
            if (countdownRemaining == 1) {
                countdownRemaining = 0
                isPlaying = true
            } else {
                countdownRemaining -= 1
            }
        }
    }

    // Auto-clear transient tap/voice HUD badge
    LaunchedEffect(tapFeedbackLabel) {
        if (tapFeedbackLabel != null) {
            delay(1100L)
            tapFeedbackLabel = null
        }
    }

    // Silky 60fps auto-scroll loop (manual touch scroll always works seamlessly!)
    val pxPerSecond = remember(scrollSpeed) {
        // Maps 0.5x..10.0x smoothly to 18..360 pixels/sec
        18f + (scrollSpeed - 0.5f) * 36f
    }

    LaunchedEffect(isPlaying, pxPerSecond, voiceModeActive, voicePacedMode) {
        if (!isPlaying && !(voiceModeActive && voicePacedMode)) return@LaunchedEffect
        var lastFrameTimeNanos = 0L
        var fractionalAccumulator = 0f

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameTimeNanos != 0L) {
                    val dtSeconds = ((frameNanos - lastFrameTimeNanos) / 1_000_000_000f)
                        .coerceIn(0f, 0.08f)

                    val shouldAdvance = when {
                        isPlaying -> true
                        voiceModeActive && voicePacedMode && voiceState.isSpeechDetected -> true
                        else -> false
                    }

                    if (shouldAdvance && scrollState.maxValue > 0) {
                        if (scrollState.value >= scrollState.maxValue) {
                            isPlaying = false
                        } else {
                            fractionalAccumulator += pxPerSecond * dtSeconds
                            if (fractionalAccumulator >= 1f) {
                                val delta = fractionalAccumulator
                                fractionalAccumulator = 0f
                                scope.launch {
                                    scrollState.scrollBy(delta)
                                }
                            }
                        }
                    }
                }
                lastFrameTimeNanos = frameNanos
            }
        }
    }

    val progressFraction = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val remainingSeconds = remember(scrollState.value, scrollState.maxValue, pxPerSecond) {
        val remainingPx = (scrollState.maxValue - scrollState.value).coerceAtLeast(0)
        if (remainingPx == 0 || pxPerSecond <= 0f) 0
        else ceil(remainingPx / pxPerSecond).toInt()
    }
    val remainingTimeText = String.format(Locale.US, "%d:%02d", remainingSeconds / 60, remainingSeconds % 60)

    val bgColor = Color(bgColorArgb)
    val textColor = Color(textColorArgb)
    val isDarkBg = remember(bgColorArgb) {
        val r = ((bgColorArgb shr 16) and 0xFF) / 255f
        val g = ((bgColorArgb shr 8) and 0xFF) / 255f
        val b = (bgColorArgb and 0xFF) / 255f
        (0.299f * r + 0.587f * g + 0.114f * b) < 0.5f
    }
    val chromeBg = if (isDarkBg) Color(0xCC0F172A) else Color(0xE6FFFFFF)
    val chromeContent = if (isDarkBg) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val selectedFont = remember(fontKey) { ScriptFontOption.fromKey(fontKey) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("teleprompter_screen_root")
    ) {
        // Scrollable Script Canvas — tap anywhere to pause/resume; drag anytime for manual scroll
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (countdownRemaining > 0) {
                                countdownRemaining = 0
                                isPlaying = false
                                tapFeedbackLabel = "Countdown cancelled"
                            } else if (isPlaying) {
                                isPlaying = false
                                tapFeedbackLabel = "Paused"
                            } else {
                                triggerPlayWithOptionalCountdown()
                                if (countdownRemaining == 0) {
                                    tapFeedbackLabel = "Playing"
                                }
                            }
                        }
                    )
                }
                .verticalScroll(scrollState)
                .padding(horizontal = marginDp.dp)
                .graphicsLayer {
                    scaleX = if (mirrorMode) -1f else 1f
                }
        ) {
            Spacer(Modifier.height(180.dp))

            Text(
                text = script.content.ifBlank { "This script is empty. Return to the editor to add your speaking notes." },
                fontFamily = selectedFont.toFontFamily(),
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineSpacing).sp,
                textAlign = alignment.toComposeTextAlign(),
                color = textColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teleprompter_script_text")
            )

            Spacer(Modifier.height(360.dp))
        }

        // Subtle Broadcast Eye-Line Reading Guide Indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 186.dp)
                .align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFF59E0B).copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 4.dp)
                    .size(width = 6.dp, height = 22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF59E0B).copy(alpha = 0.85f))
            )
        }

        // Top Progress Bar & Floating Top Chrome
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .then(if (!isFullScreenImmersive) Modifier.statusBarsPadding() else Modifier)
        ) {
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .testTag("teleprompter_progress_bar"),
                color = Color(0xFFF59E0B),
                trackColor = textColor.copy(alpha = 0.14f)
            )

            AnimatedVisibility(
                visible = !isFullScreenImmersive || !isPlaying,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = chromeBg,
                    border = BorderStroke(1.dp, chromeContent.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("teleprompter_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit teleprompter", tint = chromeContent)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = script.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = chromeContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${(progressFraction * 100).toInt()}% • $remainingTimeText left",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF59E0B),
                                modifier = Modifier.testTag("teleprompter_remaining_time")
                            )
                        }

                        // Dark / Light Quick Toggle
                        IconButton(
                            onClick = {
                                if (isDarkBg) {
                                    textColorArgb = 0xFF111827
                                    bgColorArgb = 0xFFFAF7F0
                                } else {
                                    textColorArgb = 0xFFF8FAFC
                                    bgColorArgb = 0xFF0B0F17
                                }
                                onUpdateColors(textColorArgb, bgColorArgb)
                            },
                            modifier = Modifier.testTag("teleprompter_dark_toggle")
                        ) {
                            Icon(
                                imageVector = if (isDarkBg) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Toggle dark or light script background",
                                tint = chromeContent
                            )
                        }

                        // Orientation Toggle (Portrait / Landscape)
                        IconButton(
                            onClick = { isLandscapeLocked = !isLandscapeLocked },
                            modifier = Modifier.testTag("teleprompter_rotate_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ScreenRotation,
                                contentDescription = "Switch portrait and landscape",
                                tint = if (isLandscapeLocked) Color(0xFFF59E0B) else chromeContent
                            )
                        }

                        // Switch to Camera Video Recording Mode
                        IconButton(
                            onClick = {
                                isPlaying = false
                                onOpenCameraTeleprompter(script.id)
                            },
                            modifier = Modifier.testTag("teleprompter_record_video_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = "Record video while reading",
                                tint = Color(0xFFFB7185)
                            )
                        }

                        // Launch Floating Window
                        IconButton(
                            onClick = {
                                isPlaying = false
                                onOpenFloating(script)
                            },
                            modifier = Modifier.testTag("teleprompter_floating_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = "Open floating teleprompter",
                                tint = chromeContent
                            )
                        }

                        // Immersive Full-Screen Toggle
                        IconButton(
                            onClick = { isFullScreenImmersive = !isFullScreenImmersive },
                            modifier = Modifier.testTag("teleprompter_fullscreen_btn")
                        ) {
                            Icon(
                                imageVector = if (isFullScreenImmersive) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "Toggle full-screen reading mode",
                                tint = if (isFullScreenImmersive) Color(0xFFF59E0B) else chromeContent
                            )
                        }
                    }
                }
            }

            // Live Voice Control Status Pill
            AnimatedVisibility(visible = voiceModeActive) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("teleprompter_voice_pill"),
                    shape = CircleShape,
                    color = if (voiceState.isSpeechDetected) Color(0xDD0284C7) else Color(0xCC1E293B)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = voiceState.lastHeardText.takeIf { it.isNotBlank() }?.takeLast(36)
                                ?: voiceState.statusNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                modifier = Modifier
                    .size(144.dp)
                    .testTag("teleprompter_countdown_badge"),
                shape = CircleShape,
                color = Color(0xE60F172A),
                border = BorderStroke(3.dp, Color(0xFFF59E0B))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$countdownRemaining",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                        color = Color(0xFFF59E0B)
                    )
                    Text(
                        text = "GET READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF8FAFC)
                    )
                }
            }
        }

        // Transient Tap / Voice Feedback Pill
        AnimatedVisibility(
            visible = tapFeedbackLabel != null && countdownRemaining == 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xD90F172A),
                border = BorderStroke(1.dp, Color(0x66F59E0B))
            ) {
                Text(
                    text = tapFeedbackLabel.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom Playback & Speed Deck
        AnimatedVisibility(
            visible = !isFullScreenImmersive || !isPlaying,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .then(if (!isFullScreenImmersive) Modifier.navigationBarsPadding() else Modifier)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = MaterialTheme.shapes.large,
                color = chromeBg,
                border = BorderStroke(1.dp, chromeContent.copy(alpha = 0.14f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Speed Slider Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SPEED",
                            style = MaterialTheme.typography.labelSmall,
                            color = chromeContent.copy(alpha = 0.75f)
                        )
                        Slider(
                            value = scrollSpeed,
                            onValueChange = {
                                scrollSpeed = it
                                onUpdateScrollSpeed(it)
                            },
                            valueRange = 0.5f..10f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teleprompter_speed_slider")
                        )
                        Text(
                            text = String.format(Locale.US, "%.1fx", scrollSpeed),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Restart
                        IconButton(
                            onClick = {
                                isPlaying = false
                                countdownRemaining = 0
                                scope.launch { scrollState.animateScrollTo(0) }
                                tapFeedbackLabel = "Restarted"
                            },
                            modifier = Modifier.testTag("teleprompter_restart_btn")
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = "Restart script", tint = chromeContent)
                        }

                        // Mirror Quick Toggle
                        IconButton(
                            onClick = {
                                mirrorMode = !mirrorMode
                                onUpdateMirrorMode(mirrorMode)
                                tapFeedbackLabel = if (mirrorMode) "Mirror On" else "Mirror Off"
                            },
                            modifier = Modifier.testTag("teleprompter_mirror_btn")
                        ) {
                            Icon(
                                Icons.Filled.Flip,
                                contentDescription = "Toggle mirror mode",
                                tint = if (mirrorMode) Color(0xFFF59E0B) else chromeContent
                            )
                        }

                        // Primary Play / Pause Button
                        FilledIconButton(
                            onClick = {
                                if (isPlaying || countdownRemaining > 0) {
                                    isPlaying = false
                                    countdownRemaining = 0
                                } else {
                                    triggerPlayWithOptionalCountdown()
                                }
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("teleprompter_play_pause_btn"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color(0xFF1A1202)
                            )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause scrolling" else "Play scrolling",
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        // Voice Control Toggle
                        IconButton(
                            onClick = {
                                voiceModeActive = !voiceModeActive
                                tapFeedbackLabel = if (voiceModeActive) "Voice Control On" else "Voice Control Off"
                            },
                            modifier = Modifier.testTag("teleprompter_voice_btn")
                        ) {
                            Icon(
                                imageVector = if (voiceModeActive) Icons.Filled.Mic else Icons.Filled.MicOff,
                                contentDescription = "Toggle voice-controlled scrolling",
                                tint = if (voiceModeActive) Color(0xFF38BDF8) else chromeContent
                            )
                        }

                        // Appearance & Settings Sheet
                        IconButton(
                            onClick = { showAppearanceSheet = true },
                            modifier = Modifier.testTag("teleprompter_customize_btn")
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = "Teleprompter appearance settings", tint = chromeContent)
                        }
                    }
                }
            }
        }
    }

    if (showAppearanceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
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
                Text("Teleprompter Display Settings", style = MaterialTheme.typography.titleLarge)

                // Presets Quick Strip
                if (presets.isNotEmpty()) {
                    Text("Quick Presets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { preset ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    scrollSpeed = preset.scrollSpeed
                                    fontSizeSp = preset.fontSizeSp
                                    lineSpacing = preset.lineSpacingMultiplier
                                    marginDp = preset.horizontalMarginDp
                                    alignment = ScriptTextAlignment.fromCode(preset.textAlignment)
                                    fontKey = preset.fontKey
                                    textColorArgb = preset.textColorArgb
                                    bgColorArgb = preset.backgroundColorArgb
                                    mirrorMode = preset.mirrorMode
                                    countdownSec = preset.countdownSeconds
                                    onApplyPreset(preset)
                                },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }

                LabeledSliderRow(
                    label = "Font Size",
                    valueText = "${fontSizeSp.toInt()} sp",
                    value = fontSizeSp,
                    valueRange = 18f..72f,
                    onValueChange = { fontSizeSp = it; onUpdateFontSize(it) }
                )

                LabeledSliderRow(
                    label = "Line Spacing",
                    valueText = String.format(Locale.US, "%.2fx", lineSpacing),
                    value = lineSpacing,
                    valueRange = 1.1f..2.2f,
                    onValueChange = { lineSpacing = it; onUpdateLineSpacing(it) }
                )

                LabeledSliderRow(
                    label = "Side Margins",
                    valueText = "${marginDp.toInt()} dp",
                    value = marginDp,
                    valueRange = 8f..72f,
                    onValueChange = { marginDp = it; onUpdateHorizontalMargin(it) }
                )

                // Alignment
                Text("Text Alignment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScriptTextAlignment.entries.forEach { align ->
                        FilterChip(
                            selected = alignment == align,
                            onClick = { alignment = align; onUpdateTextAlignment(align) },
                            label = { Text(align.label) },
                            leadingIcon = {
                                val icon = when (align) {
                                    ScriptTextAlignment.START -> Icons.AutoMirrored.Filled.FormatAlignLeft
                                    ScriptTextAlignment.CENTER -> Icons.Filled.FormatAlignCenter
                                    ScriptTextAlignment.END -> Icons.AutoMirrored.Filled.FormatAlignRight
                                }
                                Icon(icon, null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Fonts
                Text("Font Family", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScriptFontOption.entries) { option ->
                        val locked = option.isPremiumOnly && !preferences.isPremium
                        FilterChip(
                            selected = fontKey == option.key,
                            onClick = {
                                if (locked) {
                                    showAppearanceSheet = false
                                    onOpenPremium()
                                } else {
                                    fontKey = option.key
                                    onUpdateFontKey(option.key)
                                }
                            },
                            label = { Text(if (locked) "${option.displayName} (Pro)" else option.displayName) }
                        )
                    }
                }

                // Colors
                Text("Text Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(TextColorSwatches) { swatch ->
                        val locked = swatch.isPremium && !preferences.isPremium
                        ColorSwatchDot(
                            argb = swatch.argb,
                            selected = textColorArgb == swatch.argb,
                            locked = locked,
                            onClick = {
                                if (locked) {
                                    showAppearanceSheet = false
                                    onOpenPremium()
                                } else {
                                    textColorArgb = swatch.argb
                                    onUpdateColors(textColorArgb, bgColorArgb)
                                }
                            }
                        )
                    }
                }

                Text("Background Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BackgroundColorSwatches) { swatch ->
                        val locked = swatch.isPremium && !preferences.isPremium
                        ColorSwatchDot(
                            argb = swatch.argb,
                            selected = bgColorArgb == swatch.argb,
                            locked = locked,
                            onClick = {
                                if (locked) {
                                    showAppearanceSheet = false
                                    onOpenPremium()
                                } else {
                                    bgColorArgb = swatch.argb
                                    onUpdateColors(textColorArgb, bgColorArgb)
                                }
                            }
                        )
                    }
                }

                // Countdown
                Text("Countdown Before Scroll", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 3, 5, 10).forEach { sec ->
                        FilterChip(
                            selected = countdownSec == sec,
                            onClick = { countdownSec = sec; onUpdateCountdown(sec) },
                            label = { Text(if (sec == 0) "Off" else "${sec}s") }
                        )
                    }
                }

                // Switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Keep Screen Always On", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = keepScreenOn,
                        onCheckedChange = { keepScreenOn = it; onUpdateKeepScreenOn(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Voice-Paced Auto Scroll", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Scrolls while you speak when microphone is active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voicePacedMode,
                        onCheckedChange = { voicePacedMode = it }
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
