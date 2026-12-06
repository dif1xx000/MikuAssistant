package com.mikuassistant.overlay

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*
import androidx.core.app.NotificationCompat
import com.mikuassistant.character.MikuMood
import com.mikuassistant.character.MikuPixelView
import com.mikuassistant.data.PrefsManager
import com.mikuassistant.net.ApiClient

class MikuOverlayService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null
    private lateinit var prefs: PrefsManager

    private val cyan = Color.rgb(57, 197, 207)
    private val dark = Color.rgb(17, 31, 52)
    private val pale = Color.rgb(220, 250, 252)

    override fun onCreate() {
        super.onCreate()

        prefs = PrefsManager(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        startForeground(21, notification())

        if (Settings.canDrawOverlays(this)) {
            showBubble()
        }
    }

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "miku_overlay",
                "Miku Assistant",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, "miku_overlay")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Мику активна")
            .setContentText("Плавающий чат готов")
            .setOngoing(true)
            .build()
    }

    @Suppress("DEPRECATION")
    private fun params(): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 16
            y = 180
        }
    }

    private fun rounded(
        color: Int,
        radius: Float,
        stroke: Int = cyan
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            setStroke(
                (1.5f * resources.displayMetrics.density).toInt(),
                stroke
            )
        }
    }

    private fun showBubble() {
        if (bubble != null) return

        val b = MikuPixelView(this, MikuMood.NORMAL).apply {
            background = rounded(dark, 100f)
            setPadding(8, 8, 8, 8)
        }

        val lp = params().apply {
            width = (64 * resources.displayMetrics.density).toInt()
            height = (64 * resources.displayMetrics.density).toInt()
        }

        bubble = b

        try {
            wm.addView(b, lp)
        } catch (_: Exception) {
            bubble = null
            return
        }

        b.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0f
            var sy = 0f
            var moved = false

            override fun onTouch(
                v: View,
                e: MotionEvent
            ): Boolean {
                val p = v.layoutParams as WindowManager.LayoutParams

                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        sx = e.rawX
                        sy = e.rawY
                        moved = false
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = (sx - e.rawX).toInt()
                        val dy = (e.rawY - sy).toInt()

                        if (kotlin.math.abs(dx) +
                            kotlin.math.abs(dy) > 8
                        ) {
                            moved = true
                        }

                        p.x = (p.x + dx).coerceAtLeast(0)
                        p.y = (p.y + dy).coerceAtLeast(0)

                        sx = e.rawX
                        sy = e.rawY

                        wm.updateViewLayout(v, p)
                        return true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!moved) showPanel()
                        return true
                    }
                }

                return false
            }
        })
    }

    private fun showPanel() {
        if (panel != null) return

        bubble?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
        }

        bubble = null

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(dark, 24f, cyan)
            setPadding(14, 12, 14, 12)
        }

        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(
            MikuPixelView(this, MikuMood.HAPPY),
            LinearLayout.LayoutParams(52, 52)
        )

        val heading = TextView(this).apply {
            text = "  Мику  ♥\n  ● Онлайн"
            setTextColor(pale)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
        }

        header.addView(
            heading,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val close = TextView(this).apply {
            text = "×"
            textSize = 30f
            setTextColor(pale)
            setPadding(12, 0, 8, 0)
            setOnClickListener { closePanel() }
        }

        header.addView(close)
        root.addView(header)

        val scroll = ScrollView(this)

        val messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2, 10, 2, 10)
        }

        fun addMessage(who: String, message: String) {
            val tv = TextView(this).apply {
                text = "$who: $message"
                textSize = 15f
                setTextColor(pale)
                setPadding(12, 10, 12, 10)
                background = rounded(
                    Color.rgb(35, 57, 83),
                    16f
                )
            }

            val lp = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = 8
            }

            messages.addView(tv, lp)
            scroll.post {
                scroll.fullScroll(View.FOCUS_DOWN)
            }
        }

        addMessage(
            "Мику",
            "Привет! Нажми на меня, чтобы поговорить ♡"
        )

        scroll.addView(messages)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val quick = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        val draw = Button(this).apply {
            text = "Открыть ibis Paint X"

            setOnClickListener {
                val intent = packageManager
                    .getLaunchIntentForPackage(
                        "jp.ne.ibis.ibispaintx.app"
                    )

                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                } else {
                    addMessage(
                        "Мику",
                        "Не нашла ibis Paint X. Проверь, установлено ли приложение."
                    )
                }
            }
        }

        quick.addView(
            draw,
            LinearLayout.LayoutParams(-1, -2)
        )

        root.addView(quick)

        val inputRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val input = EditText(this).apply {
            hint = "Напиши сообщение…"
            setHintTextColor(0xFF9BB4C8.toInt())
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            background = rounded(
                Color.rgb(28, 45, 70),
                18f
            )
        }

        inputRow.addView(
            input,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val send = Button(this).apply {
            text = "➤"
            setTextColor(Color.WHITE)
            setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(cyan)
            )
        }

        inputRow.addView(send)
        root.addView(inputRow)

        send.setOnClickListener {
            val prompt = input.text.toString().trim()

            if (prompt.isEmpty()) return@setOnClickListener

            addMessage("Ты", prompt)
            input.setText("")
            addMessage("Мику", "Думаю…")

            ApiClient(prefs).send(
                prompt,
                object : ApiClient.ResultCallback {

                    override fun done(reply: String) {
                        mainThread {
                            addMessage("Мику", reply)
                        }
                    }

                    override fun failed(error: String) {
                        mainThread {
                            addMessage("Мику", error)
                        }
                    }
                }
            )
        }

        val lp = params().apply {
            width = (
                minOf(
                    340,
                    (
                        resources.displayMetrics.widthPixels /
                            resources.displayMetrics.density - 28
                    ).toInt()
                ) * resources.displayMetrics.density
            ).toInt()

            height = (resources.displayMetrics.heightPixels * 0.62f).toInt()

            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }

        panel = root

        try {
            wm.addView(root, lp)
        } catch (_: Exception) {
            panel = null
            showBubble()
        }
    }

    private fun mainThread(block: () -> Unit) {
        android.os.Handler(mainLooper).post(block)
    }

    private fun closePanel() {
        panel?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
        }

        panel = null
        showBubble()
    }

    override fun onDestroy() {
        bubble?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
        }

        panel?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
        }

        bubble = null
        panel = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}