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
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var positionLabel: TextView
    private lateinit var positionBar: SeekBar
    private var serviceStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 28, 24, 28)
        }

        root.addView(TextView(this).apply {
            text = "Linha Flutuante"
            textSize = 26f
            gravity = Gravity.CENTER
        }, matchWrap())

        root.addView(TextView(this).apply {
            text = "Controle a linha por aqui. Ela não vai bloquear os toques nos aplicativos que estiverem por baixo."
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 20)
        }, matchWrap())

        root.addView(makeButton("Conceder permissão") { openOverlaySettings() }, matchWrap())
        root.addView(makeButton("Ativar linha") { startOverlay() }, matchWrap())
        root.addView(makeButton("Desativar todas as linhas") {
            stopService(Intent(this, OverlayService::class.java))
            serviceStarted = false
            updateStatus("Linhas desativadas.")
        }, matchWrap())
        root.addView(makeButton("+ ADICIONAR LINHA") {
            sendServiceAction(OverlayService.ACTION_ADD_LINE)
            serviceStarted = true
            updateStatus("Linha adicionada.")
        }, matchWrap())
        root.addView(makeButton("REMOVER ÚLTIMA LINHA") {
            sendServiceAction(OverlayService.ACTION_REMOVE_LINE)
            updateStatus("Última linha removida.")
        }, matchWrap())
        root.addView(makeButton("LOCALIZAÇÃO — travar posição") {
            sendServiceAction(OverlayService.ACTION_LOCK)
            updateStatus("Posição travada.")
        }, matchWrap())
        root.addView(makeButton("UNLOCK — liberar posição") {
            sendServiceAction(OverlayService.ACTION_UNLOCK)
            updateStatus("Posição liberada. Ajuste pelo controle abaixo.")
        }, matchWrap())

        positionLabel = TextView(this).apply {
            text = "Posição da última linha adicionada"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 4)
        }
        root.addView(positionLabel, matchWrap())

        positionBar = SeekBar(this).apply {
            max = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) resources.displayMetrics.widthPixels else resources.displayMetrics.heightPixels
            progress = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getInt(KEY_Y, max / 2).coerceIn(0, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        getSharedPreferences(PREFS, MODE_PRIVATE)
                            .edit().putInt(KEY_Y, progress).apply()
                        sendServiceAction(OverlayService.ACTION_SET_Y, progress)
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(positionBar, matchWrap())

        status = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        root.addView(status, matchWrap())
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            setOnClickListener { action() }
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
            updateStatus("Conceda primeiro a permissão de sobreposição.")
            openOverlaySettings()
            return
        }
        val intent = Intent(this, OverlayService::class.java)
            .setAction(OverlayService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        serviceStarted = true
        updateStatus("Linha ativada. Os toques passam através dela.")
    }

    private fun sendServiceAction(action: String, y: Int? = null) {
        val intent = Intent(this, OverlayService::class.java).setAction(action)
        if (y != null) intent.putExtra(OverlayService.EXTRA_Y, y)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (serviceStarted || hasOverlayPermission()) startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun updateStatus(message: String? = null) {
        if (!::status.isInitialized) return
        status.text = message ?: if (hasOverlayPermission())
            "Permissão de sobreposição: concedida."
        else "Permissão de sobreposição: ainda não concedida."
    }

    companion object {
        private const val PREFS = "floating_line_settings"
        private const val KEY_Y = "line_y"
    }
}
