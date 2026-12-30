package com.example.linhaflutuante

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
        }
        root.addView(TextView(this).apply {
            text = "Linha Flutuante"
            textSize = 25f
            gravity = Gravity.CENTER
        }, matchWrap())
        root.addView(TextView(this).apply {
            text = "Conceda a permissão de sobreposição para mostrar a linha por cima de outros aplicativos."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }, matchWrap())
        root.addView(Button(this).apply {
            text = "Conceder permissão"
            setOnClickListener { openOverlaySettings() }
        }, matchWrap())
        root.addView(Button(this).apply {
            text = "Iniciar linha flutuante"
            setOnClickListener { startOverlay() }
        }, matchWrap())
        root.addView(Button(this).apply {
            text = "Parar linha flutuante"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
                updateStatus("Linha parada.")
            }
        }, matchWrap())
        status = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        root.addView(status, matchWrap())
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun hasOverlayPermission() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun openOverlaySettings() {
        if (hasOverlayPermission()) {
            updateStatus("Permissão já concedida.")
            return
        }
        startActivity(Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        ))
    }

    private fun startOverlay() {
        if (!hasOverlayPermission()) {
            updateStatus("Primeiro conceda a permissão de sobreposição.")
            openOverlaySettings()
            return
        }
        val intent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        updateStatus("Linha iniciada. Você pode abrir outros aplicativos.")
    }

    private fun updateStatus(message: String? = null) {
        if (!::status.isInitialized) return
        status.text = message ?: if (hasOverlayPermission())
            "Permissão de sobreposição: concedida."
        else "Permissão de sobreposição: ainda não concedida."
    }
}
