package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ScriptEntity
import com.example.data.preferences.ScriptFontOption
import com.example.data.preferences.TeleprompterPreferences
import com.example.floating.FloatingTeleprompterService
import com.example.ui.screens.LabeledSliderRow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingTeleprompterSheet(
    script: ScriptEntity,
    preferences: TeleprompterPreferences,
    onDismiss: () -> Unit,
    onLaunchInAppFloating: () -> Unit,
    onUpdateFloatingSettings: (
        opacity: Float?,
        transparentBg: Boolean?,
        widthDp: Int?,
        heightDp: Int?,
        fontSizeSp: Float?,
        scrollSpeed: Float?
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    var opacity by remember(preferences.floatingOpacity) { mutableFloatStateOf(preferences.floatingOpacity) }
    var transparentBg by remember(preferences.floatingTransparentBg) { mutableStateOf(preferences.floatingTransparentBg) }
    var widthDp by remember(preferences.floatingWidthDp) { mutableIntStateOf(preferences.floatingWidthDp) }
    var heightDp by remember(preferences.floatingHeightDp) { mutableIntStateOf(preferences.floatingHeightDp) }
    var fontSizeSp by remember(preferences.floatingFontSizeSp) { mutableFloatStateOf(preferences.floatingFontSizeSp) }
    var scrollSpeed by remember(preferences.floatingScrollSpeed) { mutableFloatStateOf(preferences.floatingScrollSpeed) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Floating Teleprompter",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Configure your floating script window for \"${script.title}\". Move, resize, and control playback anywhere on screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Transparent Background", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "See-through glass window over other apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = transparentBg,
                    onCheckedChange = {
                        transparentBg = it
                        onUpdateFloatingSettings(null, it, null, null, null, null)
                    },
                    modifier = Modifier.testTag("floating_transparent_switch")
                )
            }

            LabeledSliderRow(
                label = "Window Opacity",
                valueText = "${(opacity * 100).toInt()}%",
                value = opacity,
                valueRange = 0.25f..1.0f,
                onValueChange = {
                    opacity = it
                    onUpdateFloatingSettings(it, null, null, null, null, null)
                }
            )

            LabeledSliderRow(
                label = "Window Width",
                valueText = "$widthDp dp",
                value = widthDp.toFloat(),
                valueRange = 220f..440f,
                onValueChange = {
                    widthDp = it.roundToInt()
                    onUpdateFloatingSettings(null, null, widthDp, null, null, null)
                }
            )

            LabeledSliderRow(
                label = "Window Height",
                valueText = "$heightDp dp",
                value = heightDp.toFloat(),
                valueRange = 140f..400f,
                onValueChange = {
                    heightDp = it.roundToInt()
                    onUpdateFloatingSettings(null, null, null, heightDp, null, null)
                }
            )

            LabeledSliderRow(
                label = "Floating Font Size",
                valueText = "${fontSizeSp.toInt()} sp",
                value = fontSizeSp,
                valueRange = 14f..36f,
                onValueChange = {
                    fontSizeSp = it
                    onUpdateFloatingSettings(null, null, null, null, it, null)
                }
            )

            LabeledSliderRow(
                label = "Floating Scroll Speed",
                valueText = String.format(Locale.US, "%.1fx", scrollSpeed),
                value = scrollSpeed,
                valueRange = 0.5f..10f,
                onValueChange = {
                    scrollSpeed = it
                    onUpdateFloatingSettings(null, null, null, null, null, it)
                }
            )

            // Launch buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        canDrawOverlays = Settings.canDrawOverlays(context)
                        if (canDrawOverlays) {
                            FloatingTeleprompterService.startFloating(
                                context = context,
                                title = script.title,
                                content = script.content,
                                fontSizeSp = fontSizeSp,
                                scrollSpeed = scrollSpeed,
                                opacity = opacity,
                                transparentBg = transparentBg,
                                widthDp = widthDp,
                                heightDp = heightDp,
                                textColorArgb = preferences.defaultTextColorArgb,
                                bgColorArgb = preferences.defaultBackgroundColorArgb
                            )
                            onDismiss()
                        } else {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("floating_launch_system_btn")
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (canDrawOverlays) "Launch Always-On-Top Floating Window"
                        else "Grant Overlay Permission & Launch"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onLaunchInAppFloating()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("floating_in_app_btn")
                    ) {
                        Text("Open In-App Floating")
                    }

                    OutlinedButton(
                        onClick = {
                            FloatingTeleprompterService.stopFloating(context)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("floating_stop_service_btn")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop Overlay")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

/**
 * In-app draggable, resizable Floating Teleprompter overlay so users can also use
 * floating script reading anywhere inside TelePrompt with zero extra permissions.
 */
@Composable
fun InAppFloatingTeleprompterOverlay(
    script: ScriptEntity,
    preferences: TeleprompterPreferences,
    onClose: () -> Unit
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(160f) }
    var windowWidthDp by remember(preferences.floatingWidthDp) { mutableFloatStateOf(preferences.floatingWidthDp.toFloat()) }
    var windowHeightDp by remember(preferences.floatingHeightDp) { mutableFloatStateOf(preferences.floatingHeightDp.toFloat()) }
    var transparentBg by remember(preferences.floatingTransparentBg) { mutableStateOf(preferences.floatingTransparentBg) }

    val pxPerSec = 18f + (preferences.floatingScrollSpeed - 0.5f) * 30f
    LaunchedEffect(isPlaying, pxPerSec) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        var accum = 0f
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    if (scrollState.maxValue > 0 && scrollState.value < scrollState.maxValue) {
                        accum += pxPerSec * dt
                        if (accum >= 1f) {
                            val d = accum
                            accum = 0f
                            scope.launch { scrollState.scrollBy(d) }
                        }
                    } else if (scrollState.maxValue > 0) {
                        isPlaying = false
                    }
                }
                lastNanos = nanos
            }
        }
    }

    val bgAlpha = if (transparentBg) (preferences.floatingOpacity * 0.35f).coerceIn(0.15f, 0.45f)
    else preferences.floatingOpacity.coerceIn(0.3f, 1.0f)

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(windowWidthDp.dp)
                .height(windowHeightDp.dp)
                .testTag("in_app_floating_window"),
            shape = MaterialTheme.shapes.medium,
            color = Color(preferences.defaultBackgroundColorArgb).copy(alpha = bgAlpha),
            border = BorderStroke(1.5.dp, Color(0xFFF59E0B).copy(alpha = 0.85f)),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Drag Handle Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xAA0F172A))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX += dragAmount.x
                                offsetY += dragAmount.y
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.DragIndicator,
                        contentDescription = "Drag floating window",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = script.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("in_app_floating_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close floating window", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                // Script Scroll Viewport
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = script.content.ifBlank { "Empty script" },
                        fontFamily = ScriptFontOption.fromKey(preferences.defaultFontKey).toFontFamily(),
                        fontSize = preferences.floatingFontSizeSp.sp,
                        lineHeight = (preferences.floatingFontSizeSp * 1.38f).sp,
                        color = Color(preferences.defaultTextColorArgb)
                    )
                    Spacer(Modifier.height(100.dp))
                }

                // Bottom Controls + Resize Corner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xAA0F172A))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("in_app_floating_play_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Start",
                                tint = Color(0xFFF59E0B)
                            )
                        }
                        IconButton(
                            onClick = {
                                isPlaying = false
                                scope.launch { scrollState.scrollTo(0) }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop and reset", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        androidx.compose.material3.TextButton(
                            onClick = { transparentBg = !transparentBg }
                        ) {
                            Text(
                                text = if (transparentBg) "Solid" else "Glass",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF38BDF8)
                            )
                        }
                    }

                    // Corner resize drag handle
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    windowWidthDp = (windowWidthDp + dragAmount.x / 2.2f).coerceIn(220f, 440f)
                                    windowHeightDp = (windowHeightDp + dragAmount.y / 2.2f).coerceIn(150f, 420f)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⤢", color = Color(0xFFF59E0B), fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
