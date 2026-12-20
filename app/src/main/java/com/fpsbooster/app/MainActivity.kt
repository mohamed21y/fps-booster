package com.fpsbooster.app

import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var texto: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val actualizar = object : Runnable {
        override fun run() {
            texto.text = leerEstado()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val capa = LinearLayout(this)
        capa.orientation = LinearLayout.VERTICAL
        capa.setPadding(48, 96, 48, 48)

        texto = TextView(this)
        texto.textSize = 20f
        capa.addView(texto)

        capa.addView(boton("Activar panel flotante") { activarPanel() })
        capa.addView(boton("Optimizar ahora") { optimizar() })
        capa.addView(boton("Optimizar y abrir Brawl Stars") {
            optimizar()
            abrirJuego()
        })
        capa.addView(boton("Quitar panel y modo juego") { quitarTodo() })

        setContentView(capa)
    }

    override fun onResume() {
        super.onResume()
        handler.post(actualizar)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(actualizar)
    }

    private fun boton(titulo: String, accion: () -> Unit): Button {
        val b = Button(this)
        b.text = titulo
        b.setOnClickListener { accion() }
        return b
    }

    private fun activarPanel() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Activa 'Mostrar sobre otras apps' para FPS Booster", Toast.LENGTH_LONG).show()
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
    }

    private fun optimizar() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
        var cerradas = 0
        for (app in apps) {
            val paquete = app.activityInfo.packageName
            if (paquete != packageName) {
                am.killBackgroundProcesses(paquete)
                cerradas++
            }
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        } else {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }

        Toast.makeText(this, "Optimizado: $cerradas apps revisadas", Toast.LENGTH_SHORT).show()
    }

    private fun abrirJuego() {
        val intent = packageManager.getLaunchIntentForPackage("com.supercell.brawlstars")
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "Brawl Stars no está instalado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun quitarTodo() {
        stopService(Intent(this, OverlayService::class.java))
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }

    private fun leerEstado(): String {
        val bateria = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (bateria?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val nivel = bateria?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val escala = bateria?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val porcentaje = nivel * 100 / escala

        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val libreMb = info.availMem / (1024 * 1024)
        val totalMb = info.totalMem / (1024 * 1024)

        return "Temperatura batería: $temp °C\n" +
            "Batería: $porcentaje %\n" +
            "RAM libre: $libreMb MB de $totalMb MB"
    }
}