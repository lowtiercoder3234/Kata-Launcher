package id.minimal.kata.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import id.minimal.kata.util.UiUtils

/**
 * Minimalist right-edge A-Z fast scroller for the text-only app list.
 */
class AlphabetScrollerView(context: Context) : View(context) {

    var onLetterSelected: ((String) -> Unit)? = null
    private var letters: List<String> = emptyList()
    private var activeIndex: Int = -1

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = UiUtils.dpF(context, 10.5f)
    }

    private var normalColor: Int = 0x99FFFFFF.toInt()
    private var activeColor: Int = 0xFFD4A373.toInt()

    fun setStyle(normalColor: Int, activeColor: Int, typeface: Typeface) {
        this.normalColor = normalColor
        this.activeColor = activeColor
        textPaint.typeface = typeface
        invalidate()
    }

    fun setLetters(newLetters: List<String>) {
        letters = newLetters
        visibility = if (letters.size >= 3) VISIBLE else GONE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (letters.isEmpty()) return

        val availableH = (height - paddingTop - paddingBottom).toFloat()
        if (availableH <= 0f) return
        val step = availableH / letters.size
        val centerX = width / 2f
        val fontOffset = (textPaint.descent() + textPaint.ascent()) / 2f

        textPaint.textSize = step.coerceAtMost(UiUtils.dpF(context, 12f)).coerceAtLeast(UiUtils.dpF(context, 8f))

        letters.forEachIndexed { index, letter ->
            textPaint.color = if (index == activeIndex) activeColor else normalColor
            val y = paddingTop + step * index + step / 2f - fontOffset
            canvas.drawText(letter, centerX, y, textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (letters.isEmpty()) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val availableH = (height - paddingTop - paddingBottom).coerceAtLeast(1)
                val rel = (event.y - paddingTop).coerceIn(0f, availableH - 1f)
                val idx = ((rel / availableH) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                if (idx != activeIndex) {
                    activeIndex = idx
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onLetterSelected?.invoke(letters[idx])
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeIndex = -1
                invalidate()
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
