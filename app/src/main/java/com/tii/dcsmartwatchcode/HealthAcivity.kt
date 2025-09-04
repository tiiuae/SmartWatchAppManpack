package com.tii.dcsmartwatchcode

import android.content.Context
import android.os.Bundle
import android.os.PowerManager
import android.os.PowerManager.WakeLock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class HealthAcivity  : ComponentActivity() {
	lateinit var wakeLock :WakeLock
	override fun onCreate(savedInstanceState: Bundle?) {
		enableEdgeToEdge()
		val windowInsetsController =
			WindowCompat.getInsetsController(window, window.decorView)

		// Hide the system bars.
		windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
		super.onCreate(savedInstanceState)
		val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
		val wakeLock = powerManager.newWakeLock(
			PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
			"YourApp::WorkoutWakeLock"
		)
		wakeLock.acquire(10 * 60 * 1000L /*10 minutes*/)
		setContent {
			DashBoardApp()
		}
	}

	override fun onStop() {
		super.onStop()
		if (wakeLock.isHeld) wakeLock.release()

	}
}