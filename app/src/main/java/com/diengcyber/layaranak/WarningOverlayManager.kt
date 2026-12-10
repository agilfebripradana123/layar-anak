package com.diengcyber.layaranak

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager

class WarningOverlayManager(private val context: Context) {

    private val windowManager =
        context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    fun show() {
        mainHandler.post {
            if (overlayView != null) return@post
            if (!Settings.canDrawOverlays(context)) return@post

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )

            val view = LayoutInflater.from(context).inflate(R.layout.overlay_warning, null)
            try {
                windowManager.addView(view, params)
                overlayView = view
            } catch (_: Exception) {
                overlayView = null
            }
        }
    }

    fun hide() {
        mainHandler.post {
            val view = overlayView ?: return@post
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // View sudah terlepas
            } finally {
                overlayView = null
            }
        }
    }

    fun release() {
        hide()
    }
}
