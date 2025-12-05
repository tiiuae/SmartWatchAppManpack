package com.tii.dcsmartwatchcode.gpsservice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.google.android.gms.location.FusedLocationProviderClient
import com.tii.dcsmartwatchcode.gpsservice.GPSUtil.Companion.ACTION_LOCATION_UPDATE
import com.tii.dcsmartwatchcode.gpsservice.GPSUtil.Companion.EXTRA_LATITUDE
import com.tii.dcsmartwatchcode.gpsservice.GPSUtil.Companion.EXTRA_LONGITUDE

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
					val intent = Intent(ACTION_LOCATION_UPDATE).apply {
						putExtra(EXTRA_LATITUDE, location.latitude)
						putExtra(EXTRA_LONGITUDE, location.longitude)
					}
					sendBroadcast(intent)
					Log.e("GPS ", "Lat: ${location.latitude}, Lon: ${location.longitude}")
				}
			}
		}
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		startForegroundServices()
		startLocationUpdates()
		return START_STICKY
	}


	private fun startForegroundServices() {
		val channelId = "location_channel"
		val channel = NotificationChannel(channelId, "GPS Tracking", NotificationManager.IMPORTANCE_LOW)
		getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

		val notification: Notification = NotificationCompat.Builder(this, channelId)
			.setContentTitle("Tracking Location")
			.setContentText("GPS is active")
			.setSmallIcon(android.R.drawable.ic_menu_mylocation)
			.setOngoing(true)
			// Add a button to stop the service easily
			//.addAction(android.R.drawable.ic_delete, "Stop", stopIntent())
			.build()

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			// REQUIRED for Android 14+ (Wear OS 4/5)
			startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
		} else {
			startForeground(1, notification)
		}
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
			Log.e("GPS ", "Handle permission missing error")
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		fusedLocationClient.removeLocationUpdates(locationCallback)
	}

	override fun onBind(intent: Intent?): IBinder? = null
}