package com.example.linhaflutuante

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentCallbacks
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {
    private data class Line(val view: View, val params: WindowManager.LayoutParams, var position: Int)
    private lateinit var windowManager: WindowManager
    private val lines = mutableListOf<Line>()
    private var locked = false
    private var callbacks: ComponentCallbacks? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val callback = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                if (lines.isNotEmpty()) rebuildAll()
            }
            override fun onLowMemory() {}
        }
        callbacks = callback
        registerComponentCallbacks(callback)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START, null -> if (lines.isEmpty()) addLine()
            ACTION_ADD_LINE -> addLine()
            ACTION_REMOVE_LINE -> removeLastLine()
            ACTION_LOCK -> setLocked(true)
            ACTION_UNLOCK -> setLocked(false)
            ACTION_SET_Y -> {
                val position = intent.getIntExtra(EXTRA_Y, -1)
                if (!locked && position >= 0 && lines.isNotEmpty()) {
                    val line = lines.last()
                    val dimension = if (isLandscape()) resources.displayMetrics.widthPixels
                        else resources.displayMetrics.heightPixels
                    line.position = position.coerceIn(0, dimension)
                    applyPosition(line)
                    savePositions()
                }
            }
        }
        return START_STICKY
    }

    private fun isLandscape() =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun addLine() {
        val dimension = if (isLandscape()) resources.displayMetrics.widthPixels
            else resources.displayMetrics.heightPixels
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (lines.isEmpty()) {
            val saved = prefs.getString(KEY_POSITIONS, "").orEmpty()
                .split(",").mapNotNull { it.toIntOrNull() }
            if (saved.isNotEmpty()) {
                saved.forEach { createLine(it.coerceIn(0, dimension)) }
                return
            }
        }
        val initial = if (lines.isEmpty()) prefs.getInt(KEY_Y, dimension / 2)
            else (lines.last().position + dp(55)).coerceAtMost(dimension - dp(10))
        createLine(initial.coerceIn(0, dimension))
        savePositions()
    }

    private fun createLine(position: Int) {
        val landscape = isLandscape()
        val lineWindowSize = dp(42)
        val params = WindowManager.LayoutParams(
            if (landscape) lineWindowSize else WindowManager.LayoutParams.MATCH_PARENT,
            if (landscape) WindowManager.LayoutParams.MATCH_PARENT else lineWindowSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            alpha = 1.0f
            if (landscape) x = position else y = position
        }
        val view = object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                alpha = 255
                strokeWidth = dp(3).toFloat()
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                if (landscape) {
                    val centerX = width / 2f
                    canvas.drawLine(centerX, dp(12).toFloat(), centerX,
                        height - dp(12).toFloat(), paint)
                } else {
                    val centerY = height / 2f
                    canvas.drawLine(dp(12).toFloat(), centerY,
                        width - dp(12).toFloat(), centerY, paint)
                }
            }
        }.apply {
            alpha = 1.0f
        }
        val line = Line(view, params, position)
        windowManager.addView(view, params)
        lines.add(line)
    }

    private fun applyPosition(line: Line) {
        if (isLandscape()) line.params.x = line.position else line.params.y = line.position
        if (line.view.isAttachedToWindow) windowManager.updateViewLayout(line.view, line.params)
    }

    private fun removeLastLine() {
        if (lines.isEmpty()) return
        val line = lines.removeAt(lines.lastIndex)
        if (line.view.isAttachedToWindow) windowManager.removeView(line.view)
        savePositions()
        if (lines.isEmpty()) stopSelf()
    }

    private fun rebuildAll() {
        val positions = lines.map { it.position }
        lines.forEach { if (it.view.isAttachedToWindow) windowManager.removeView(it.view) }
        lines.clear()
        val dimension = if (isLandscape()) resources.displayMetrics.widthPixels
            else resources.displayMetrics.heightPixels
        positions.forEach { createLine(it.coerceIn(0, dimension)) }
    }

    private fun setLocked(value: Boolean) {
        locked = value
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_LOCKED, value).apply()
    }

    private fun savePositions() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_POSITIONS, lines.joinToString(",") { it.position.toString() })
            .putInt(KEY_Y, lines.lastOrNull()?.position ?: -1)
            .apply()
    }

    override fun onDestroy() {
        callbacks?.let { unregisterComponentCallbacks(it) }
        lines.toList().forEach {
            if (it.view.isAttachedToWindow) windowManager.removeView(it.view)
        }
        lines.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Linha Flutuante", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, CHANNEL_ID)
        else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder.setContentTitle("Linha Flutuante ativa")
            .setContentText("Toques liberados; várias linhas podem ficar ativas.")
            .setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true).build()
    }

    companion object {
        const val ACTION_START = "com.example.linhaflutuante.START"
        const val ACTION_LOCK = "com.example.linhaflutuante.LOCK"
        const val ACTION_UNLOCK = "com.example.linhaflutuante.UNLOCK"
        const val ACTION_SET_Y = "com.example.linhaflutuante.SET_Y"
        const val ACTION_ADD_LINE = "com.example.linhaflutuante.ADD_LINE"
        const val ACTION_REMOVE_LINE = "com.example.linhaflutuante.REMOVE_LINE"
        const val EXTRA_Y = "line_y_value"
        private const val CHANNEL_ID = "floating_line_channel"
        private const val NOTIFICATION_ID = 2101
        private const val PREFS = "floating_line_settings"
        private const val KEY_Y = "line_y"
        private const val KEY_POSITIONS = "line_positions"
        private const val KEY_LOCKED = "line_locked"
    }
}