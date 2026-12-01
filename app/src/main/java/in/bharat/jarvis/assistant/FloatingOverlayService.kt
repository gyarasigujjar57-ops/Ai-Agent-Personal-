package com.bharat.jarvis.assistant

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Small, user-started floating shortcut. It does not inspect other apps or perform actions.
 * The user can drag it, expand it, open BHARAT JARVIS, or close it.
 */
class FloatingOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var bubble: LinearLayout? = null
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }
        createBubble()
    }

    private fun createBubble() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 10, 14, 10)
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 255, 255))
                cornerRadius = 28f
                setStroke(2, Color.rgb(30, 90, 180))
            }
            elevation = 12f
        }
        val title = TextView(this).apply {
            text = "J"
            textSize = 20f
            setTextColor(Color.rgb(20, 60, 130))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            minWidth = 44
            minHeight = 44
        }
        root.addView(title)
        title.setOnClickListener { toggleExpanded() }
        title.setOnLongClickListener {
            openAssistant()
            true
        }
        root.setOnTouchListener(DragTouchListener())
        bubble = root
        windowManager?.addView(root, params)
    }

    private fun toggleExpanded() {
        val root = bubble ?: return
        if (!expanded) {
            val label = TextView(this).apply {
                text = "BHARAT JARVIS\nटैप: चैट खोलें"
                textSize = 13f
                setTextColor(Color.DKGRAY)
                setPadding(8, 8, 8, 8)
                setOnClickListener { openAssistant() }
            }
            root.addView(label)
            val close = TextView(this).apply {
                text = "फ्लोटिंग आइकन बंद करें"
                textSize = 12f
                setTextColor(Color.rgb(150, 40, 40))
                setPadding(8, 6, 8, 6)
                setOnClickListener { stopSelf() }
            }
            root.addView(close)
            expanded = true
        } else {
            while (root.childCount > 1) root.removeViewAt(1)
            expanded = false
        }
    }

    private fun openAssistant() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    override fun onDestroy() {
        bubble?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) { }
        }
        bubble = null
        windowManager = null
        super.onDestroy()
    }

    private inner class DragTouchListener : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f
        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    try { windowManager?.updateViewLayout(view, params) } catch (_: Exception) { }
                    return true
                }
                MotionEvent.ACTION_UP -> return true
            }
            return false
        }
    }
}
