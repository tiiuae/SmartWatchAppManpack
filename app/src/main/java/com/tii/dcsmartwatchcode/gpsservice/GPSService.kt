package com.tii.dcsmartwatchcode.gpsservice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.google.android.gms.location.FusedLocationProviderClient

class GPSService : Service() {

	private lateinit var fusedLocationClient: FusedLocationProviderClient
	private lateinit var locationCallback: LocationCallback

	override fun onCreate() {
		super.onCreate()
		fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

		// define the callback
		locationCallback = object : LocationCallback() {
			override fun onLocationResult(locationResult: LocationResult) {
				for (location in locationResult.locations) {
					// TODO: Broadcast this data to your UI or save it
					println("Lat: ${location.latitude}, Lon: ${location.longitude}")
				}
			}
		}
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		startForegroundService()
		startLocationUpdates()
		return START_STICKY
	}

	private fun startForegroundService() {
		val channelId = "location_channel"
		val channel = NotificationChannel(channelId, "GPS Tracking", NotificationManager.IMPORTANCE_LOW)
		getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

		val notification: Notification = NotificationCompat.Builder(this, channelId)
			.setContentTitle("Tracking Location")
			.setContentText("GPS is active")
			.setSmallIcon(android.R.drawable.ic_menu_mylocation)
			.setOngoing(true)
			.build()

		// ID must be > 0
		startForeground(1, notification)
	}

	private fun startLocationUpdates() {
		// Wear OS Battery Optimization:
		// Use PRIORITY_BALANCED_POWER_ACCURACY when possible.
		// If you need high precision (e.g., running app), use PRIORITY_HIGH_ACCURACY.
		val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000) // 5 seconds
			.setMinUpdateIntervalMillis(2000)
			.build()

		try {
			fusedLocationClient.requestLocationUpdates(
				locationRequest,
				locationCallback,
				Looper.getMainLooper()
			)
		} catch (e: SecurityException) {
			// Handle permission missing error
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		fusedLocationClient.removeLocationUpdates(locationCallback)
	}

	override fun onBind(intent: Intent?): IBinder? = null
}