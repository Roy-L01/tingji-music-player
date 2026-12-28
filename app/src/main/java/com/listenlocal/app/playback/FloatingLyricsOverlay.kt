package com.listenlocal.app.playback

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.roundToInt

/** Draggable, non-focusable lyric line shown above other apps while music plays. */
@SuppressLint("ClickableViewAccessibility")
class FloatingLyricsOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val metrics = context.resources.displayMetrics
    private val density = metrics.density
    private val width = (metrics.widthPixels - dp(32)).coerceAtMost(dp(420)).coerceAtLeast(dp(180))
    private var added = false
    private var lastText: String? = null

    private val params = WindowManager.LayoutParams(
        width,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = ((metrics.widthPixels - width) / 2).coerceAtLeast(0)
        y = dp(96)
    }

    private val view = TextView(context).apply {
        textSize = 17f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(4f, 0f, 1f, 0x99000000.toInt())
        setPadding(dp(18), dp(11), dp(18), dp(11))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 22f * density
            setColor(0xD91A1A22.toInt())
            setStroke(dp(1).coerceAtLeast(1), 0x33FFFFFF)
        }
        setOnTouchListener(object : View.OnTouchListener {
            private var downRawX = 0f
            private var downRawY = 0f
            private var startX = 0
            private var startY = 0
            private var dragging = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        startX = params.x
                        startY = params.y
                        dragging = true
                    }
                    MotionEvent.ACTION_MOVE -> if (dragging) {
                        params.x = (startX + event.rawX - downRawX).roundToInt()
                            .coerceIn(0, (metrics.widthPixels - width).coerceAtLeast(0))
                        params.y = (startY + event.rawY - downRawY).roundToInt()
                            .coerceIn(0, (metrics.heightPixels - dp(72)).coerceAtLeast(0))
                        windowManager.updateViewLayout(v, params)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
                }
                return true
            }
        })
    }

    val isShowing: Boolean get() = added

    fun show(): Boolean {
        if (added) return true
        return runCatching {
            windowManager.addView(view, params)
            added = true
            true
        }.getOrElse { false }
    }

    fun hide() {
        if (!added) return
        runCatching { windowManager.removeView(view) }
        added = false
    }

    fun update(text: String) {
        if (lastText == text) return
        lastText = text
        view.text = text
        if (added) runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
}
