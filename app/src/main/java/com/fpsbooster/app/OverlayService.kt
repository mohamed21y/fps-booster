package com.fpsbooster.app

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.concurrent.thread

class OverlayService : Service() {

    private var ventana: WindowManager? = null
    private var panel: TextView? = null
    private val handler = Handler(Looper.getMainLooper())

    @Volatile private var pingMs: Long = -1L
    @Volatile private var midiendo = false

    private val actualizar = object : Runnable {
        override fun run() {
            panel?.text = leerEstado()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        iniciarNotificacion()
        if (panel == null) crearPanel()
        if (!midiendo) iniciarPing()
        handler.removeCallbacks(actualizar)
        handler.post(actualizar)
        return START_STICKY
    }

    override fun onDestroy() {
        midiendo = false
        handler.removeCallbacks(actualizar)
        panel?.let { ventana?.removeView(it) }
        panel = null
        super.onDestroy()
    }

    private fun iniciarPing() {
        midiendo = true
        thread {
            while (midiendo) {
                val inicio = System.currentTimeMillis()
                pingMs = try {
                    Socket().use { s ->
                        s.connect(InetSocketAddress("1.1.1.1", 443), 1500)
                    }
                    System.currentTimeMillis() - inicio
                } catch (e: Exception) {
                    -1L
                }
                try {
                    Thread.sleep(2000)
                } catch (e: InterruptedException) {
                    return@thread
                }
            }
        }
    }

    private fun iniciarNotificacion() {
        val canalId = "panel_fps"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(canalId, "Panel flotante", NotificationManager.IMPORTANCE_LOW)
        )
        val notificacion = Notification.Builder(this, canalId)
            .setContentTitle("FPS Booster")
            .setContentText("Panel flotante activo")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notificacion, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notificacion)
        }
    }

    private fun crearPanel() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val tv = TextView(this)
        tv.setTextColor(Color.WHITE)
        tv.setBackgroundColor(Color.argb(160, 0, 0, 0))
        tv.textSize = 12f
        tv.setPadding(16, 8, 16, 8)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 16
        params.y = 80

        wm.addView(tv, params)
        ventana = wm
        panel = tv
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

        val p = pingMs
        val ping = if (p < 0) "sin respuesta" else "$p ms"

        return "$temp °C | Bat $porcentaje % | RAM $libreMb MB\nPing: $ping"
    }
}