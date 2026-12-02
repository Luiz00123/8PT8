package com.luiz.eightpt8

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var server: EditText
    private lateinit var pairing: EditText
    private lateinit var status: TextView
    private val requestCode = 71

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 40, 32, 24)
        }
        layout.addView(TextView(this).apply { text = "8PT8 — Device Companion"; textSize = 22f })
        layout.addView(TextView(this).apply {
            text = "Location sharing is owner-controlled. A persistent notification appears while sharing."
        })
        server = EditText(this).apply {
            hint = "HTTPS server URL"
            setText(Config.API_BASE_URL)
        }
        pairing = EditText(this).apply { hint = "One-time pairing code" }
        status = TextView(this).apply { text = "Not paired" }
        val pairButton = Button(this).apply {
            text = "Pair device"
            setOnClickListener { pairDevice() }
        }
        val start = Button(this).apply {
            text = "Start sharing"
            setOnClickListener { requestPermissionsAndStart() }
        }
        val stop = Button(this).apply {
            text = "Stop sharing"
            setOnClickListener {
                stopService(Intent(this@MainActivity, LocationService::class.java))
                status.text = "Sharing stopped"
            }
        }
        layout.addView(server); layout.addView(pairing); layout.addView(pairButton)
        layout.addView(start); layout.addView(stop); layout.addView(status)
        setContentView(ScrollView(this).apply { addView(layout) })
        val prefs = getSharedPreferences(Config.PREFS, MODE_PRIVATE)
        if (prefs.getString(Config.DEVICE_TOKEN, null) != null) status.text = "Device paired"
    }

    private fun pairDevice() {
        val base = server.text.toString().trim().trimEnd('/')
        val code = pairing.text.toString()
        if (!base.startsWith("https://") || base.contains("YOUR-8PT8")) {
            status.text = "Set your deployed HTTPS server URL in Config.kt and rebuild."
            return
        }
        status.text = "Pairing…"
        thread {
            try {
                val conn = (URL("$base/api/pair").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 15000; readTimeout = 15000
                }
                conn.outputStream.use {
                    it.write(JSONObject().put("pairingCode", code)
                        .put("deviceName", Build.MODEL).toString().toByteArray())
                }
                val body = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
                    .bufferedReader().use { it.readText() }
                if (conn.responseCode !in 200..299) throw Exception("Pairing rejected: $body")
                val json = JSONObject(body)
                getSharedPreferences(Config.PREFS, MODE_PRIVATE).edit()
                    .putString(Config.DEVICE_TOKEN, json.getString("token"))
                    .putString(Config.DEVICE_ID, json.getString("deviceId"))
                    .putString("server", base).apply()
                runOnUiThread { status.text = "Paired successfully. Pairing code can now be cleared." }
            } catch (e: Exception) { runOnUiThread { status.text = "Pairing failed: ${e.message}" } }
        }
    }

    private fun requestPermissionsAndStart() {
        val required = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) required.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), requestCode)
            return
        }
        if (getSharedPreferences(Config.PREFS, MODE_PRIVATE)
                .getString(Config.DEVICE_TOKEN, null) == null) {
            status.text = "Pair this device before starting."
            return
        }
        ContextCompat.startForegroundService(this, Intent(this, LocationService::class.java))
        status.text = "Sharing started. Check the persistent notification."
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                requestPermissionsAndStart()
            } else status.text = "Required permission not granted. Sharing was not started."
        }
    }
}
