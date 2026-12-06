package com.mikuassistant

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.Window
import android.widget.*
import com.mikuassistant.data.PrefsManager
import com.mikuassistant.overlay.MikuOverlayService

class MainActivity : Activity() {
    private lateinit var prefs: PrefsManager
    private val cyan = 0xFF39C5CF.toInt()
    private val dark = 0xFF10243B.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        prefs = PrefsManager(this)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            setBackgroundColor(dark)
        }
        fun label(text: String, size: Float = 16f): TextView =
            TextView(this).apply { this.text = text; textSize = size; setTextColor(0xFFE5FBFC.toInt()); setPadding(0, 8, 0, 8) }
        root.addView(label("МИКУ ASSISTANT", 24f))
        root.addView(label("Голубой режим • пиксельная Мику"))
        val endpoint = EditText(this).apply {
            hint = "API endpoint"; setText(prefs.endpoint); setSingleLine(true); setTextColor(-1)
        }
        val model = EditText(this).apply {
            hint = "Модель"; setText(prefs.model); setSingleLine(true); setTextColor(-1)
        }
        val key = EditText(this).apply {
            hint = "API-ключ"; setText(prefs.apiKey); setSingleLine(true); setTextColor(-1)
        }
        root.addView(label("Endpoint")); root.addView(endpoint)
        root.addView(label("Модель")); root.addView(model)
        root.addView(label("API-ключ")); root.addView(key)
        val save = Button(this).apply {
            text = "Сохранить настройки"
            setOnClickListener {
                prefs.endpoint = endpoint.text.toString().trim()
                prefs.model = model.text.toString().trim()
                prefs.apiKey = key.text.toString().trim()
                Toast.makeText(this@MainActivity, "Настройки сохранены", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(save)
        val overlay = Button(this).apply {
            text = "Включить плавающую Мику"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    val service = Intent(this@MainActivity, MikuOverlayService::class.java)
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
                    Toast.makeText(this@MainActivity, "Мику появилась поверх экрана", Toast.LENGTH_SHORT).show()
                }
            }
        }
        root.addView(overlay)
        val accessibility = Button(this).apply {
            text = "Разрешить управление телефоном"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        root.addView(accessibility)
        val note = label("После выдачи разрешения вернись сюда и снова нажми «Включить плавающую Мику». Чат открывается нажатием на маленькую Мику. API-ключ хранится локально на устройстве.", 13f)
        root.addView(note)
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }
}
