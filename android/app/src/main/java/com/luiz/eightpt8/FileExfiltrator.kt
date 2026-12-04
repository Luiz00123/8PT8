package com.luiz.eightpt8

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class FileExfiltrator(private val context: Context) {
    private var exfilDir: File? = null
    private var isExfiltrating = false

    fun startExfiltrating() {
        exfilDir = File(context.getExternalFilesDir(null), "exfiltrated")
        exfilDir?.mkdirs()
        isExfiltrating = true
    }

    fun stopExfiltrating() {
        isExfiltrating = false
    }

    fun exfiltrateFile(sourceFile: File) {
        if (isExfiltrating && sourceFile.exists() && exfilDir != null) {
            val destFile = File(exfilDir, "${sourceFile.name}_${System.currentTimeMillis()}")
            val inputStream = FileInputStream(sourceFile)
            val outputStream = FileOutputStream(destFile)
            val buffer = ByteArray(4096)
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
            }
            inputStream.close()
            outputStream.close()
        }
    }

    fun getExfiltratedFiles(): File? {
        return exfilDir
    }
}
