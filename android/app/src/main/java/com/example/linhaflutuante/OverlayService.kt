package com.example.linhaflutuante

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentCallbacks
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var lineView: View? = null
    private lateinit var lineParams: WindowManager.LayoutParams
    private var locked = false
    private var componentCallbacks: ComponentCallbacks? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        componentCallbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                if (lineView != null) rebuildOverlay()
            }
            override fun onLowMemory() {}
        }
        registerComponentCallbacks(componentCallbacks)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START, null -> showOverlay()
            ACTION_LOCK -> setLocked(true)
            ACTION_UNLOCK -> setLocked(false)
            ACTION_SET_Y -> {
                val position = intent.getIntExtra(EXTRA_Y, -1)
                if (!locked && position >= 0 && lineView != null) {
                    if (isLandscape()) lineParams.x = position else lineParams.y = position
                    windowManager.updateViewLayout(lineView, lineParams)
                    savePosition(position)
                }
            }
        }
        return START_STICKY
    }

    private fun isLandscape() =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun showOverlay() {
        if (lineView != null) return
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        locked = prefs.getBoolean(KEY_LOCKED, false)
        rebuildOverlay()
    }

    private fun rebuildOverlay() {
        val oldPosition = if (::lineParams.isInitialized) {
            if (isLandscape()) lineParams.x else lineParams.y
        } else -1
        lineView?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
        val landscape = isLandscape()
        val dimension = if (landscape) resources.displayMetrics.widthPixels
            else resources.displayMetrics.heightPixels
        val savedPosition = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getInt(KEY_Y, -1)
        val position = when {
            oldPosition >= 0 -> oldPosition.coerceIn(0, dimension)
            savedPosition >= 0 -> savedPosition.coerceIn(0, dimension)
            else -> dimension / 2
        }

        lineParams = WindowManager.LayoutParams(
            if (landscape) dp(42) else WindowManager.LayoutParams.MATCH_PARENT,
            if (landscape) WindowManager.LayoutParams.MATCH_PARENT else dp(42),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (landscape) x = position else y = position
        }

        val line = object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = 255
                strokeWidth = dp(6).toFloat()
                strokeCap = Paint.Cap.ROUND
            }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                if (landscape) {
                    val cx = width / 2f
                    canvas.drawLine(cx, dp(12).toFloat(), cx, height - dp(12).toFloat(), paint)
                } else {
                    val cy = height / 2f
                    canvas.drawLine(dp(12).toFloat(), cy, width - dp(12).toFloat(), cy, paint)
                }
            }
        }
        lineView = line
        windowManager.addView(line, lineParams)
    }

    private fun setLocked(value: Boolean) {
        locked = value
        getSharedPreferences(PREFS, MODE_PRIVATE)
            .edit().putBoolean(KEY_LOCKED, value).apply()
    }

    private fun savePosition(position: Int) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(KEY_Y, position).apply()
    }

    override fun onDestroy() {
        componentCallbacks?.let { unregisterComponentCallbacks(it) }
        lineView?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
        lineView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int) =
        (value * resources.displayMetrics.density).toInt()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Linha Flutuante", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, CHANNEL_ID)
        else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder.setContentTitle("Linha Flutuante ativa")
            .setContentText("Os toques passam através da linha.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.linhaflutuante.START"
        const val ACTION_LOCK = "com.example.linhaflutuante.LOCK"
        const val ACTION_UNLOCK = "com.example.linhaflutuante.UNLOCK"
        const val ACTION_SET_Y = "com.example.linhaflutuante.SET_Y"
        const val EXTRA_Y = "line_y_value"

        private const val CHANNEL_ID = "floating_line_channel"
        private const val NOTIFICATION_ID = 2101
        private const val PREFS = "floating_line_settings"
        private const val KEY_Y = "line_y"
        private const val KEY_LOCKED = "line_locked"
    }
}
