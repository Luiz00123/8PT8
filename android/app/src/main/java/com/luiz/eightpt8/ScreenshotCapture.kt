package com.luiz.eightpt8

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.view.View
import android.view.ViewTreeObserver
import java.io.File
import java.io.FileOutputStream

class ScreenshotCapture(private val context: Context) {
    private var screenshotDir: File? = null
    private var isCapturing = false
    private var currentView: View? = null

    fun startCapturing() {
        screenshotDir = File(context.getExternalFilesDir(null), "screenshots")
        screenshotDir?.mkdirs()
        isCapturing = true
    }

    fun stopCapturing() {
        isCapturing = false
        currentView = null
    }

    fun captureScreenshot(bitmap: Bitmap) {
        if (isCapturing && screenshotDir != null) {
            val fileName = "screenshot_${System.currentTimeMillis()}.png"
            val file = File(screenshotDir, fileName)
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()
        }
    }

    fun getCaptures(): File? {
        return screenshotDir
    }

    // Hook into a view to capture its screenshot
    fun hookView(view: View) {
        currentView = view
        view.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (isCapturing && currentView != null) {
                    val bitmap = Bitmap.createBitmap(
                        currentView!!.width,
                        currentView!!.height,
                        Bitmap.Config.ARGB_8888
                    )
                    val canvas = android.graphics.Canvas(bitmap)
                    currentView!!.draw(canvas)
                    captureScreenshot(bitmap)
                }
            }
        })
    }
}
