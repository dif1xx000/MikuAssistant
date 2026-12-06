package com.mikuassistant.character

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

enum class MikuMood { NORMAL, HAPPY, SAD, ANGRY, SLEEPY }

class MikuPixelView(context: Context, private val mood: MikuMood = MikuMood.NORMAL) : View(context) {
    private val p = Paint().apply { isAntiAlias = false }
    private val pixels = arrayOf(
        ".....TTTTTT.....",
        "...TTTTTTTTTT...",
        "..TTKKTTTTKKTT..",
        ".TTKKKTTTTKKKTT.",
        ".TTKKKTTTTKKKTT.",
        "..TTKKKKKKKKTT..",
        "...TTWWWWWWTT...",
        "...TTWPPPPWTT...",
        "....TWWWWWWT....",
        ".....BBBBBB.....",
        "...BBBBBBBBBB...",
        "..BB..BBBB..BB..",
        ".BB...BBBB...BB.",
        "......BBBB......"
    )
    private val colors = mapOf(
        'T' to 0xFF39C5CF.toInt(), 'K' to 0xFF176B83.toInt(),
        'W' to 0xFFFFE6E8.toInt(), 'P' to 0xFFEF86B5.toInt(),
        'B' to 0xFF263B59.toInt()
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cell = (width.coerceAtMost(height) / 18f).coerceAtLeast(1f)
        val startX = (width - cell * 16) / 2f
        val startY = (height - cell * 14) / 2f
        for (y in pixels.indices) for (x in pixels[y].indices) {
            val ch = pixels[y][x]
            val color = colors[ch] ?: continue
            p.color = color
            canvas.drawRect(startX + x * cell, startY + y * cell,
                startX + (x + 1) * cell, startY + (y + 1) * cell, p)
        }
        p.color = when (mood) {
            MikuMood.HAPPY -> 0xFFFF8FCB.toInt()
            MikuMood.SAD -> 0xFF6DADEB.toInt()
            MikuMood.ANGRY -> 0xFFFF6B8A.toInt()
            MikuMood.SLEEPY -> 0xFFB4A7E8.toInt()
            else -> 0xFF39C5CF.toInt()
        }
        canvas.drawRect(startX + 6 * cell, startY + 6 * cell, startX + 7 * cell, startY + 7 * cell, p)
        canvas.drawRect(startX + 9 * cell, startY + 6 * cell, startX + 10 * cell, startY + 7 * cell, p)
    }
}
