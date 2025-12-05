/* While this template provides a good starting point for using Wear Compose, you can always
 * take a look at https://github.com/android/wear-os-samples/tree/main/ComposeStarter to find the
 * most up to date changes to the libraries and their usages.
 */

package com.tii.dcsmartwatchcode.presentation

import android.Manifest
import android.app.KeyguardManager
import android.app.KeyguardManager.KeyguardLock
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.tooling.preview.devices.WearDevices
import com.tii.dcsmartwatchcode.R
import com.tii.dcsmartwatchcode.gpsservice.GPSService
import com.tii.dcsmartwatchcode.gpsservice.GPSUtil.Companion.ACTION_LOCATION_UPDATE
import com.tii.dcsmartwatchcode.gpsservice.GPSUtil.Companion.EXTRA_LATITUDE
import com.tii.dcsmartwatchcode.gpsservice.GPSUtil.Companion.EXTRA_LONGITUDE
import com.tii.dcsmartwatchcode.presentation.theme.DCSmartwatchCodeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class MainUiStates {
	var message = mutableStateOf("Scan for devices")
	var prevDeviceButtonState = mutableStateOf(false)
	var selectedDeviceName = mutableStateOf("")
	var nextDeviceButtonState = mutableStateOf(false)
	var bleScanButtonState = mutableStateOf(true)
	var bleScanState = mutableStateOf(false)
	var bleConnectButtonState = mutableStateOf(false)
	var bleConnectionState = mutableStateOf(false)
	var healthMonitorButtonState = mutableStateOf(false)
	var healthMonitorState = mutableStateOf(false)
}
var globalMainActivity: MainActivity? = null

class MainActivity : ComponentActivity() {
	private lateinit var bleServer: BLEServer
	val mainUiStates = MainUiStates()
	private lateinit var keyguardLock : KeyguardLock

	private val permissionsList: List<String> = arrayOf(
		Manifest.permission.ACCESS_FINE_LOCATION,
		Manifest.permission.ACCESS_COARSE_LOCATION,
		Manifest.permission.ACTIVITY_RECOGNITION,
		Manifest.permission.BODY_SENSORS,
		Manifest.permission.BODY_SENSORS_BACKGROUND,
		Manifest.permission.BLUETOOTH,
		Manifest.permission.BLUETOOTH_ADMIN,
		Manifest.permission.BLUETOOTH_ADVERTISE,
		Manifest.permission.BLUETOOTH_CONNECT,
		Manifest.permission.BLUETOOTH_SCAN,
		Manifest.permission.FOREGROUND_SERVICE,
		Manifest.permission.FOREGROUND_SERVICE_LOCATION,
		Manifest.permission.POST_NOTIFICATIONS
	).toList()
	val permissionLauncher = registerForActivityResult(
		ActivityResultContracts.RequestPermission()
	) { _ ->
		{}
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		installSplashScreen()
		super.onCreate(savedInstanceState)
		setTheme(android.R.style.Theme_DeviceDefault)
		CheckAndRequestPermission(permissionsList)
		setContent {
			WearApp("Android")
		}
		window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
		bleServer = BLEServer(this)
		bleServer.startServer()
		bleServer.startAdvertising()
		bleServer.StartHealthTracking(bleServer)
		startTracking()

		val filter = IntentFilter(ACTION_LOCATION_UPDATE)
		ContextCompat.registerReceiver(
			this@MainActivity,
			locationReceiver,
			filter,
			ContextCompat.RECEIVER_VISIBLE_TO_INSTANT_APPS
		)

	}
	private fun startTracking() {
		val intent = Intent(this, GPSService::class.java)
		ContextCompat.startForegroundService(this, intent)
	}
	override fun onResume() {
		super.onResume()
		if(bleServer != null)
			bleServer.StartHealthTracking(bleServer)
	}

	override fun onPause() {
		super.onPause()
		bleServer.StopHealthTracking()
	}
	override fun onStop() {
		super.onStop()
		bleServer.StopHealthTracking()
		unregisterReceiver(locationReceiver)
	}

	private var longitude: Double = 0.0
	private var latitude: Double = 0.0
	private val locationReceiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) {
			if (intent.action == ACTION_LOCATION_UPDATE) {
				latitude = intent.getDoubleExtra(EXTRA_LATITUDE, 0.0)
				longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, 0.0)
				Log.e("RECEIVER", "Received Lat: $latitude, Lon: $longitude")
				bleServer.healthData["Location"] = "$latitude, $longitude"
			}
		}
	}

	private fun CheckAndRequestPermission(_permission: List<String>): Boolean {
		var requestPermission = ""
		for (i in _permission) {
			if (
				ContextCompat.checkSelfPermission(this, i)
				!= PackageManager.PERMISSION_GRANTED
			) {
				requestPermission = i
				break
			}
		}
		if (requestPermission != "") {
			permissionLauncher.launch(requestPermission)
			return true
		}
		return false
	}
}
@Composable
fun WearApp(greetingName: String) {
	DCSmartwatchCodeTheme {
		Box(
			modifier = Modifier
				.fillMaxSize()
				.background(MaterialTheme.colors.background),
			contentAlignment = Alignment.Center
		) {
			TimeText()
			Greeting(greetingName = greetingName)
		}
	}
}

@Composable
fun Greeting(greetingName: String) {
	Text(
		modifier = Modifier.fillMaxWidth(),
		textAlign = TextAlign.Center,
		color = MaterialTheme.colors.primary,
		text = stringResource(R.string.hello_world, greetingName)
	)
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
fun DefaultPreview() {
	WearApp("Preview Android")
}