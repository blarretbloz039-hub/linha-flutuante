package com.example.linhaflutuante

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var lineView: View? = null
    private var controlsView: LinearLayout? = null
    private lateinit var lineParams: WindowManager.LayoutParams
    private var locked = false
    private var lastRawY = 0f

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    private fun showOverlay() {
        if (lineView != null) return
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val savedY = prefs.getInt(KEY_Y, -1)
        val initialY = if (savedY >= 0) savedY else resources.displayMetrics.heightPixels / 2

        lineParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            dp(42),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            y = initialY
        }

        val line = object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                strokeWidth = dp(3).toFloat()
                strokeCap = Paint.Cap.ROUND
            }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val centerY = height / 2f
                canvas.drawLine(dp(12).toFloat(), centerY, width - dp(12).toFloat(), centerY, paint)
            }
        }
        line.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!locked) {
                        val delta = (event.rawY - lastRawY).toInt()
                        lineParams.y = (lineParams.y + delta).coerceAtLeast(0)
                        windowManager.updateViewLayout(line, lineParams)
                        prefs.edit().putInt(KEY_Y, lineParams.y).apply()
                    }
                    lastRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
        lineView = line
        windowManager.addView(line, lineParams)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(0xDD202020.toInt())
        }
        val lockButton = Button(this).apply {
            text = "Localização"
            textSize = 12f
            setOnClickListener {
                locked = true
                Toast.makeText(this@OverlayService, "Linha bloqueada", Toast.LENGTH_SHORT).show()
            }
        }
        val unlockButton = Button(this).apply {
            text = "Unlock"
            textSize = 12f
            setOnClickListener {
                locked = false
                Toast.makeText(this@OverlayService, "Linha desbloqueada", Toast.LENGTH_SHORT).show()
            }
        }
        controls.addView(lockButton, LinearLayout.LayoutParams(dp(128), dp(48)))
        controls.addView(unlockButton, LinearLayout.LayoutParams(dp(92), dp(48)))

        val controlParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(72)
        }
        controlsView = controls
        windowManager.addView(controls, controlParams)
    }

    override fun onDestroy() {
        lineView?.let { if (it.isAttachedToWindow) windowManager.removeView(it) }
        controlsView?.let { if (it.isAttachedToWindow) windowManager.removeView(it) }
        lineView = null
        controlsView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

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
            .setContentText("A linha está disponível sobre outros aplicativos.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "floating_line_channel"
        private const val NOTIFICATION_ID = 2101
        private const val PREFS = "floating_line_settings"
        private const val KEY_Y = "line_y"
    }
}
