package com.luiz.eightpt8

import android.content.Context
import android.content.ClipboardManager
import android.content.ClipData
import android.os.Handler
import android.os.Looper
import java.util.Timer
import java.util.TimerTask

class ClipboardSniffer(private val context: Context) {
    private var clipboardContent: String? = null
    private var isSniffing = false
    private var timer: Timer? = null
    private var handler: Handler? = null

    fun startSniffing() {
        isSniffing = true
        handler = Handler(Looper.getMainLooper())
        
        // Start clipboard monitoring
        timer = Timer()
        timer?.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                if (isSniffing) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = clipboard.primaryClip
                    if (clip != null && clip.itemCount > 0) {
                        clipboardContent = clip.getItemAt(0).text?.toString()
                    }
                }
            }
        }, 0, 1000) // Check every 1 second
    }

    fun stopSniffing() {
        isSniffing = false
        timer?.cancel()
    }

    fun getClipboardContent(): String? {
        return clipboardContent
    }
}
