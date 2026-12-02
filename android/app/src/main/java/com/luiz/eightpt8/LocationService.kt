package com.luiz.eightpt8

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import com.google.android.gms.location.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class LocationService : Service() {
    private lateinit var fused: FusedLocationProviderClient
    private lateinit var callback: LocationCallback
    private val channelId = "8pt8_location_sharing"
    private var sending = false

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
        createChannel()
        val stopIntent = PendingIntent.getService(
            this, 9, Intent(this, StopService::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("8PT8 location sharing is active")
            .setContentText("Your device is sharing its location with your paired account.")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop sharing", stopIntent).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(8, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else startForeground(8, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            Config.INTERVAL_MS).setMinUpdateIntervalMillis(60_000L).build()
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { sendLocation(it) }
            }
        }
        try {
            fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun sendLocation(location: Location) {
        if (sending) return
        sending = true
        thread {
            try {
                val prefs = getSharedPreferences(Config.PREFS, MODE_PRIVATE)
                val base = prefs.getString("server", Config.API_BASE_URL) ?: Config.API_BASE_URL
                val token = prefs.getString(Config.DEVICE_TOKEN, null) ?: return@thread
                val conn = (URL("$base/api/location").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $token")
                    connectTimeout = 15000; readTimeout = 15000
                }
                val payload = JSONObject().put("latitude", location.latitude)
                    .put("longitude", location.longitude).put("accuracy", location.accuracy)
                    .put("recordedAt", java.time.Instant.ofEpochMilli(location.time).toString())
                conn.outputStream.use { it.write(payload.toString().toByteArray()) }
                conn.inputStream.close()
                conn.disconnect()
            } catch (_: Exception) {
                // Next location update retries; no location data is queued locally.
            } finally { sending = false }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "8PT8 Location Sharing",
                NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (::callback.isInitialized) fused.removeLocationUpdates(callback)
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}

class StopService : android.app.Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopService(Intent(this, LocationService::class.java))
        stopSelf()
        return START_NOT_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
