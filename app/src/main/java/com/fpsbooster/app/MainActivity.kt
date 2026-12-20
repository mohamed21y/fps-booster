package com.fpsbooster.app

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView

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
        texto = TextView(this)
        texto.textSize = 22f
        texto.setPadding(48, 96, 48, 48)
        setContentView(texto)
    }

    override fun onResume() {
        super.onResume()
        handler.post(actualizar)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(actualizar)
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