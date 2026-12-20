package com.fpsbooster.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val texto = TextView(this)
        texto.text = "Hola, FPS Booster funciona"
        texto.textSize = 24f
        texto.setPadding(48, 96, 48, 48)
        setContentView(texto)
    }
}