package com.policysafeguard.mobile.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.policysafeguard.mobile.R
import kotlin.math.abs

/**
 * Sleek draggable Obsidian Slate floating pill ("Analyze Policy") rendered
 * above other apps when SYSTEM_ALERT_WINDOW is granted.
 */
class FloatingPillOverlay(
    private val context: Context,
    private val onScanClick: () -> Unit,
    private val onDismissClick: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var pillView: View? = null
    private var labelView: TextView? = null
    private var isShowing = false

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    @SuppressLint("ClickableViewAccessibility")
    fun show(subtitle: String = "Analyze Policy") {
        if (!canDrawOverlays()) return
        if (isShowing) {
            labelView?.text = subtitle
            return
        }

        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(12), dp(8))
            elevation = dp(10).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(99).toFloat()
                setColor(Color.parseColor("#0F172A"))
                setStroke(dp(1), Color.parseColor("#6366F1"))
            }
        }

        // Indigo shield circle
        val badge = ImageView(context).apply {
            setImageResource(R.drawable.ic_shield_badge)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#4F46E5"))
            }
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        container.addView(badge, LinearLayout.LayoutParams(dp(30), dp(30)))

        val label = TextView(context).apply {
            text = subtitle
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(9), 0, dp(8), 0)
        }
        labelView = label
        container.addView(label)

        val closeBtn = TextView(context).apply {
            text = "×"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 17f
            setPadding(dp(6), 0, dp(2), 0)
            setOnClickListener {
                hide()
                onDismissClick()
            }
        }
        container.addView(closeBtn)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(16)
            y = dp(190)
        }

        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x
                    initY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    params.x = initX + dx
                    params.y = (initY + dy).coerceAtLeast(dp(40))
                    runCatching { windowManager.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onScanClick()
                    true
                }
                else -> false
            }
        }

        runCatching {
            windowManager.addView(container, params)
            pillView = container
            isShowing = true
        }
    }

    fun hide() {
        val view = pillView ?: return
        runCatching { windowManager.removeView(view) }
        pillView = null
        labelView = null
        isShowing = false
    }
}
