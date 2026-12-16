package com.example.floating

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

/**
 * Always-on-top Floating Teleprompter Service powered by Android WindowManager.
 * Supports dragging anywhere on screen, live corner resizing, transparent background toggle,
 * adjustable opacity, scrolling speed, and Play/Pause/Stop controls.
 */
class FloatingTeleprompterService : Service() {

    companion object {
        const val ACTION_START = "com.example.floating.ACTION_START"
        const val ACTION_STOP = "com.example.floating.ACTION_STOP"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_CONTENT = "extra_content"
        const val EXTRA_FONT_SIZE = "extra_font_size"
        const val EXTRA_SPEED = "extra_speed"
        const val EXTRA_OPACITY = "extra_opacity"
        const val EXTRA_TRANSPARENT = "extra_transparent"
        const val EXTRA_WIDTH_DP = "extra_width_dp"
        const val EXTRA_HEIGHT_DP = "extra_height_dp"
        const val EXTRA_TEXT_COLOR = "extra_text_color"
        const val EXTRA_BG_COLOR = "extra_bg_color"

        private const val CHANNEL_ID = "teleprompt_floating_channel"
        private const val NOTIFICATION_ID = 4091

        fun startFloating(
            context: Context,
            title: String,
            content: String,
            fontSizeSp: Float,
            scrollSpeed: Float,
            opacity: Float,
            transparentBg: Boolean,
            widthDp: Int,
            heightDp: Int,
            textColorArgb: Long,
            bgColorArgb: Long
        ) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingTeleprompterService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_CONTENT, content)
                putExtra(EXTRA_FONT_SIZE, fontSizeSp)
                putExtra(EXTRA_SPEED, scrollSpeed)
                putExtra(EXTRA_OPACITY, opacity)
                putExtra(EXTRA_TRANSPARENT, transparentBg)
                putExtra(EXTRA_WIDTH_DP, widthDp)
                putExtra(EXTRA_HEIGHT_DP, heightDp)
                putExtra(EXTRA_TEXT_COLOR, textColorArgb)
                putExtra(EXTRA_BG_COLOR, bgColorArgb)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopFloating(context: Context) {
            val intent = Intent(context, FloatingTeleprompterService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var scrollView: ScrollView? = null
    private var playPauseButton: Button? = null

    private val handler = Handler(Looper.getMainLooper())
    private var isScrolling = false
    private var scrollSpeed = 2.8f
    private var currentOpacity = 0.88f
    private var isTransparentBg = false
    private var bgBaseColor = 0xFF0B0F17.toInt()
    private var fractionalPx = 0f

    private val scrollRunnable = object : Runnable {
        override fun run() {
            if (isScrolling) {
                val sv = scrollView
                if (sv != null) {
                    val pxPerSec = 18f + (scrollSpeed - 0.5f) * 30f
                    fractionalPx += pxPerSec * 0.016f
                    val step = fractionalPx.toInt()
                    if (step >= 1) {
                        fractionalPx -= step
                        sv.smoothScrollBy(0, step)
                    }
                }
                handler.postDelayed(this, 16L)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "TelePrompt"
        val content = intent?.getStringExtra(EXTRA_CONTENT) ?: ""
        val fontSizeSp = intent?.getFloatExtra(EXTRA_FONT_SIZE, 20f) ?: 20f
        scrollSpeed = intent?.getFloatExtra(EXTRA_SPEED, 2.8f) ?: 2.8f
        currentOpacity = intent?.getFloatExtra(EXTRA_OPACITY, 0.88f) ?: 0.88f
        isTransparentBg = intent?.getBooleanExtra(EXTRA_TRANSPARENT, false) ?: false
        val widthDp = intent?.getIntExtra(EXTRA_WIDTH_DP, 320) ?: 320
        val heightDp = intent?.getIntExtra(EXTRA_HEIGHT_DP, 220) ?: 220
        val textColor = (intent?.getLongExtra(EXTRA_TEXT_COLOR, 0xFFF8FAFC) ?: 0xFFF8FAFC).toInt()
        bgBaseColor = (intent?.getLongExtra(EXTRA_BG_COLOR, 0xFF0B0F17) ?: 0xFF0B0F17).toInt()

        showOverlayWindow(title, content, fontSizeSp, widthDp, heightDp, textColor)
        return START_NOT_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlayWindow(
        title: String,
        content: String,
        fontSizeSp: Float,
        widthDp: Int,
        heightDp: Int,
        textColor: Int
    ) {
        removeOverlayWindow()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            dpToPx(widthDp),
            dpToPx(heightDp),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dpToPx(20)
            y = dpToPx(90)
        }
        layoutParams = params

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(10), dpToPx(8), dpToPx(10), dpToPx(8))
        }
        rootView = container
        applyContainerBackground(container)

        // Draggable Header Row
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(4), dpToPx(2), dpToPx(4), dpToPx(6))
        }

        val titleView = TextView(this).apply {
            text = "⋮⋮ $title"
            setTextColor(Color.rgb(245, 158, 11))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val transparentBtn = createSmallControlButton(if (isTransparentBg) "Solid" else "Clear") {
            isTransparentBg = !isTransparentBg
            (it as Button).text = if (isTransparentBg) "Solid" else "Clear"
            applyContainerBackground(container)
        }

        val closeBtn = createSmallControlButton("Stop") {
            stopSelf()
        }

        header.addView(titleView)
        header.addView(transparentBtn)
        header.addView(closeBtn)

        // Dragging support on header
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        // Scrollable Script Text Area
        val sv = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            isVerticalScrollBarEnabled = false
        }
        val scriptTextView = TextView(this).apply {
            text = "\n$content\n\n\n"
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
            setLineSpacing(6f, 1.3f)
            setPadding(dpToPx(6), dpToPx(6), dpToPx(6), dpToPx(12))
        }
        sv.addView(scriptTextView)
        scrollView = sv

        // Opacity Mini Bar
        val opacityBar = SeekBar(this).apply {
            max = 75
            progress = ((currentOpacity - 0.25f) * 100f).toInt().coerceIn(0, 75)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    currentOpacity = 0.25f + (progress / 100f)
                    applyContainerBackground(container)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }

        // Bottom Controls Row (Play/Pause, Restart, Speed -/+, Resize handle)
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dpToPx(4), 0, 0)
        }

        val playBtn = createSmallControlButton("Play") {
            isScrolling = !isScrolling
            (it as Button).text = if (isScrolling) "Pause" else "Play"
            handler.removeCallbacks(scrollRunnable)
            if (isScrolling) handler.post(scrollRunnable)
        }
        playPauseButton = playBtn

        val restartBtn = createSmallControlButton("Top") {
            isScrolling = false
            playPauseButton?.text = "Play"
            handler.removeCallbacks(scrollRunnable)
            scrollView?.scrollTo(0, 0)
        }

        val slowerBtn = createSmallControlButton("-") {
            scrollSpeed = (scrollSpeed - 0.6f).coerceAtLeast(0.5f)
        }

        val fasterBtn = createSmallControlButton("+") {
            scrollSpeed = (scrollSpeed + 0.6f).coerceAtMost(10f)
        }

        val resizeHandle = TextView(this).apply {
            text = "⤢"
            setTextColor(Color.rgb(245, 158, 11))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setPadding(dpToPx(10), dpToPx(2), dpToPx(4), dpToPx(2))
        }

        var startWidth = 0
        var startHeight = 0
        var startResizeX = 0f
        var startResizeY = 0f
        resizeHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startWidth = params.width
                    startHeight = params.height
                    startResizeX = event.rawX
                    startResizeY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.width = (startWidth + (event.rawX - startResizeX).toInt())
                        .coerceIn(dpToPx(210), dpToPx(560))
                    params.height = (startHeight + (event.rawY - startResizeY).toInt())
                        .coerceIn(dpToPx(150), dpToPx(560))
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        controls.addView(playBtn)
        controls.addView(restartBtn)
        controls.addView(slowerBtn)
        controls.addView(fasterBtn)
        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        controls.addView(spacer)
        controls.addView(resizeHandle)

        container.addView(header)
        container.addView(sv)
        container.addView(opacityBar)
        container.addView(controls)

        runCatching {
            windowManager?.addView(container, params)
        }
    }

    private fun applyContainerBackground(view: View) {
        val alphaInt = if (isTransparentBg) {
            (currentOpacity * 0.28f * 255f).toInt().coerceIn(18, 90)
        } else {
            (currentOpacity * 255f).toInt().coerceIn(64, 255)
        }
        val colorWithAlpha = Color.argb(
            alphaInt,
            Color.red(bgBaseColor),
            Color.green(bgBaseColor),
            Color.blue(bgBaseColor)
        )
        view.background = GradientDrawable().apply {
            setColor(colorWithAlpha)
            cornerRadius = dpToPx(16).toFloat()
            setStroke(dpToPx(1), Color.argb(140, 245, 158, 11))
        }
    }

    private fun createSmallControlButton(label: String, onClick: (View) -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(dpToPx(8), dpToPx(4), dpToPx(8), dpToPx(4))
            background = GradientDrawable().apply {
                setColor(Color.argb(180, 30, 41, 59))
                cornerRadius = dpToPx(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dpToPx(5)
            }
            setOnClickListener(onClick)
        }
    }

    private fun removeOverlayWindow() {
        isScrolling = false
        handler.removeCallbacks(scrollRunnable)
        rootView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        rootView = null
    }

    override fun onDestroy() {
        removeOverlayWindow()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.floating_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.floating_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingTeleprompterService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_prompt)
            .setContentTitle(getString(R.string.floating_notification_title))
            .setContentText(getString(R.string.floating_notification_body))
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun dpToPx(dp: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
}
