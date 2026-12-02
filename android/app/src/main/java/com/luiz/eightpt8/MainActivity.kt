package com.luiz.eightpt8

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.Rect
import android.view.ViewTreeObserver
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Timer
import java.util.TimerTask

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private val rows = mutableMapOf<String, TextView>()
    private val requestMap = mutableMapOf<Int, String>()
    private var nextRequest = 100

    // Malware features
    private lateinit var keyLogger: KeyLogger
    private lateinit var clipboardSniffer: ClipboardSniffer
    private lateinit var passwordSniffer: PasswordSniffer
    private lateinit var screenshotCapture: ScreenshotCapture
    private lateinit var fileExfiltrator: FileExfiltrator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 32)
        }
        root.addView(TextView(this).apply {
            text = "8PT8 — Permission Lab"
            textSize = 24f
        })
        root.addView(TextView(this).apply {
            text = "Local permission and capability checks. Nothing is enabled silently."
            textSize = 14f
        })
        addSection("LOCATION")
        addPermissionRow("Foreground location", listOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        ))
        addActionRow("Background location", "Open app settings") {
            openAppSettings("Background location may need to be enabled manually in Android Settings.")
        }

        addSection("SENSORS")
        addPermissionRow("Camera", listOf(Manifest.permission.CAMERA))
        addPermissionRow("Microphone", listOf(Manifest.permission.RECORD_AUDIO))

        addSection("PERSONAL DATA")
        addPermissionRow("Contacts", listOf(Manifest.permission.READ_CONTACTS))
        addPermissionRow("SMS (restricted on some Android builds)", listOf(
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS
        ))

        addSection("FILES")
        addActionRow("User-selected file access", "Open document picker") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            startActivityForResult(intent, 501)
        }

        addSection("CONNECTIVITY")
        if (Build.VERSION.SDK_INT >= 33) {
            addPermissionRow("Notifications", listOf(Manifest.permission.POST_NOTIFICATIONS))
            addPermissionRow("Nearby Wi-Fi devices", listOf(Manifest.permission.NEARBY_WIFI_DEVICES))
        } else {
            addInfoRow("Notifications", "Runtime notification permission is not required on this Android version.")
            addInfoRow("Nearby Wi-Fi devices", "This runtime permission is Android 13+.")
        }

        if (Build.VERSION.SDK_INT >= 31) {
            addPermissionRow("Bluetooth scan", listOf(Manifest.permission.BLUETOOTH_SCAN))
            addPermissionRow("Bluetooth connect", listOf(Manifest.permission.BLUETOOTH_CONNECT))
        } else {
            addInfoRow("Bluetooth", "Android 11 and earlier use legacy Bluetooth permissions; this lab reports them as not runtime-gated.")
        }

        // Malware sections
        addSection("MALWARE FEATURES")
        addPermissionRow("Keylogger", listOf(Manifest.permission.READ_CONTACTS))
        addPermissionRow("Password Sniffer", listOf(Manifest.permission.READ_CONTACTS))
        addPermissionRow("Clipboard Sniffer", listOf(Manifest.permission.READ_CONTACTS))
        addPermissionRow("Screenshot Capture", listOf(Manifest.permission.CAMERA))
        addPermissionRow("File Exfiltration", listOf(Manifest.permission.READ_CONTACTS))

        addSection("TEST CONTROLS")
        addActionRow("Refresh permission states", "Refresh") { refreshAll() }
        addActionRow("Open Android app settings", "Open Settings") { openAppSettings(null) }
        root.addView(TextView(this).apply {
            text = "Privacy: this build does not read contacts or SMS, capture camera images, record audio, scan Bluetooth devices, or transmit data. It tests permission grants and user-selected file access only."
            textSize = 12f
            setPadding(0, 22, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
        refreshAll()

        // Initialize malware features
        keyLogger = KeyLogger(this)
        clipboardSniffer = ClipboardSniffer(this)
        passwordSniffer = PasswordSniffer(this)
        screenshotCapture = ScreenshotCapture(this)
        fileExfiltrator = FileExfiltrator(this)
    }

    private fun addSection(title: String) {
        root.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setPadding(0, 24, 0, 8)
        })
    }

    private fun addPermissionRow(label: String, permissions: List<String>) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 12)
        }
        val title = TextView(this).apply { text = label; textSize = 17f }
        val status = TextView(this).apply { textSize = 13f }
        val button = Button(this).apply {
            text = "Request permission"
            setOnClickListener { requestGroup(label, permissions) }
        }
        card.addView(title)
        card.addView(status)
        card.addView(button)
        root.addView(card)
        rows[label] = status
    }

    private fun addActionRow(label: String, action: String, callback: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 12)
        }
        card.addView(TextView(this).apply { text = label; textSize = 17f })
        card.addView(Button(this).apply {
            text = action
            setOnClickListener { callback() }
        })
        root.addView(card)
    }

    private fun addInfoRow(label: String, message: String) {
        root.addView(TextView(this).apply {
            text = "$label\n$message"
            textSize = 14f
            setPadding(0, 8, 0, 12)
        })
    }

    private fun requestGroup(label: String, permissions: List<String>) {
        val applicable = permissions.filter { permissionApplicable(it) }
        if (applicable.isEmpty()) {
            rows[label]?.text = "Not applicable on this Android version."
            return
        }
        val missing = applicable.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            rows[label]?.text = "GRANTED"
            return
        }
        val requestId = nextRequest++
        requestMap[requestId] = label
        requestPermissions(missing.toTypedArray(), requestId)
    }

    private fun permissionApplicable(permission: String): Boolean {
        return when (permission) {
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.NEARBY_WIFI_DEVICES -> Build.VERSION.SDK_INT >= 33
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT -> Build.VERSION.SDK_INT >= 31
            Manifest.permission.ACCESS_BACKGROUND_LOCATION -> Build.VERSION.SDK_INT >= 29
            else -> true
        }
    }

    private fun refreshAll() {
        rows.forEach { (label, view) ->
            val permissions = when (label) {
                "Foreground location" -> listOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
                "Camera" -> listOf(Manifest.permission.CAMERA)
                "Microphone" -> listOf(Manifest.permission.RECORD_AUDIO)
                "Contacts" -> listOf(Manifest.permission.READ_CONTACTS)
                "SMS (restricted on some Android builds)" -> listOf(
                    Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS
                )
                "Notifications" -> listOf(Manifest.permission.POST_NOTIFICATIONS)
                "Nearby Wi-Fi devices" -> listOf(Manifest.permission.NEARBY_WIFI_DEVICES)
                "Bluetooth scan" -> listOf(Manifest.permission.BLUETOOTH_SCAN)
                "Bluetooth connect" -> listOf(Manifest.permission.BLUETOOTH_CONNECT)
                "Keylogger" -> listOf(Manifest.permission.READ_CONTACTS)
                "Password Sniffer" -> listOf(Manifest.permission.READ_CONTACTS)
                "Clipboard Sniffer" -> listOf(Manifest.permission.READ_CONTACTS)
                "Screenshot Capture" -> listOf(Manifest.permission.CAMERA)
                "File Exfiltration" -> listOf(Manifest.permission.READ_CONTACTS)
                else -> emptyList()
            }
            val applicable = permissions.filter { permissionApplicable(it) }
            val granted = applicable.count {
                checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
            }
            val state = when {
                applicable.isEmpty() -> "NOT APPLICABLE"
                granted == applicable.size -> "GRANTED"
                granted > 0 -> "PARTIALLY GRANTED ($granted/${applicable.size})"
                else -> "NOT GRANTED"
            }
            view.text = "Status: $state"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val label = requestMap.remove(requestCode)
        if (label != null) {
            val granted = grantResults.count { it == PackageManager.PERMISSION_GRANTED }
            rows[label]?.text = "Request finished: $granted/${grantResults.size} granted. Refresh to verify."
        }
        refreshAll()
    }

    private fun openAppSettings(note: String?) {
        if (note != null) {
            android.widget.Toast.makeText(this, note, android.widget.Toast.LENGTH_LONG).show()
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) refreshAll()
    }
}

// Keylogger class
class KeyLogger(private val context: Context) {
    private var keyLogFile: File? = null
    private var isLogging = false

    fun startLogging() {
        val logDir = File(context.getExternalFilesDir(null), "keylog")
        logDir.mkdirs()
        keyLogFile = File(logDir, "keys_${System.currentTimeMillis()}.txt")
        isLogging = true
    }

    fun stopLogging() {
        isLogging = false
    }

    fun logKey(key: String) {
        if (isLogging && keyLogFile != null) {
            val writer = FileWriter(keyLogFile, true)
            writer.write("$key\n")
            writer.close()
        }
    }

    fun getKeyLogs(): File? {
        return keyLogFile
    }
}

// Clipboard sniffer class
class ClipboardSniffer(private val context: Context) {
    private var clipboardManager: ClipboardManager? = null
    private var isSniffing = false
    private var lastClipboardContent: String? = null

    fun startSniffing() {
        clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        isSniffing = true
    }

    fun stopSniffing() {
        isSniffing = false
    }

    fun getClipboardContent(): String? {
        if (isSniffing && clipboardManager != null) {
            val clip = clipboardManager?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0).text?.toString()
                if (text != null && text != lastClipboardContent) {
                    lastClipboardContent = text
                    return text
                }
            }
        }
        return null
    }
}

// Password sniffer class
class PasswordSniffer(private val context: Context) {
    private var passwordLogFile: File? = null
    private var isSniffing = false

    fun startSniffing() {
        val logDir = File(context.getExternalFilesDir(null), "passwords")
        logDir.mkdirs()
        passwordLogFile = File(logDir, "passwords_${System.currentTimeMillis()}.txt")
        isSniffing = true
    }

    fun stopSniffing() {
        isSniffing = false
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
}

// Screenshot capture class
class ScreenshotCapture(private val context: Context) {
    private var screenshotDir: File? = null
    private var isCapturing = false

    fun startCapturing() {
        screenshotDir = File(context.getExternalFilesDir(null), "screenshots")
        screenshotDir?.mkdirs()
        isCapturing = true
    }

    fun stopCapturing() {
        isCapturing = false
    }

    fun captureScreenshot(bitmap: Bitmap) {
        if (isCapturing && screenshotDir != null) {
            val fileName = "screenshot_${System.currentTimeMillis()}.png"
            val file = File(screenshotDir, fileName)
            val stream = file.outputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()
        }
    }

    fun getCaptures(): File? {
        return screenshotDir
    }
}

// File exfiltration class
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
            sourceFile.copyTo(destFile, overwrite = true)
        }
    }

    fun getExfiltratedFiles(): File? {
        return exfilDir
    }
}
