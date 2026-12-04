package com.luiz.eightpt8

import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import java.io.File
import java.io.FileWriter

class KeyLogger(private val context: Context) {
    private var keyLogFile: File? = null
    private var isLogging = false
    private var currentInputConnection: InputConnection? = null

    fun startLogging() {
        val logDir = File(context.getExternalFilesDir(null), "keylog")
        logDir.mkdirs()
        keyLogFile = File(logDir, "keys_${System.currentTimeMillis()}.txt")
        isLogging = true
    }

    fun stopLogging() {
        isLogging = false
        currentInputConnection = null
    }

    fun logKey(key: String) {
        if (isLogging && keyLogFile != null) {
            val writer = FileWriter(keyLogFile, true)
            writer.write("$key\n")
            writer.close()
        }
    }

    fun getKeys(): File? {
        return keyLogFile
    }

    // Hook into input methods to capture keystrokes
    fun hookInputConnection(inputConnection: InputConnection) {
        currentInputConnection = inputConnection
    }

    // Simulate key logging (for testing)
    fun simulateKeyStroke(key: String) {
        logKey(key)
    }
}
