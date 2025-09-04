package com.tii.dcsmartwatchcode.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.health.services.client.ExerciseClient
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.endExercise
import androidx.health.services.client.startExercise
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.application
import com.tii.dcsmartwatchcode.presentation.BLEServer
import com.tii.dcsmartwatchcode.presentation.HealthMonitor
import com.tii.dcsmartwatchcode.presentation.HealthMonitorUpdateCallback
import com.tii.dcsmartwatchcode.presentation.globalMainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

class HealthDataViewModel(application: Application): AndroidViewModel(application)  {
	private val _text = mutableStateOf("Loading...")
	val _tempText = mutableStateOf("")
	val text: State<String> = _text
	val temptext: State<String> = _tempText
	private lateinit var exerciseClient: ExerciseClient
	private val healthMonitorUpdateCallback = HealthMonitorUpdateCallback()
	var count = 0
	private val SERVICE_UUID: UUID = UUID.fromString("00006969-0000-1000-8000-00805f9b34fb")
	private var bluetoothManager: BluetoothManager? = null
	private var bluetoothGattServer: BluetoothGattServer? = null
	private var bluetoothAdapter: BluetoothAdapter? = null
	val dataTypes = setOf(
		DataType.CALORIES_TOTAL
		, DataType.DISTANCE_TOTAL
		// , DataType.LOCATION // discreet communicator already sends the location info to FMO
		, DataType.STEPS_TOTAL
		, DataType.HEART_RATE_BPM
		, DataType.FLOORS_TOTAL
		, DataType.ELEVATION_GAIN_TOTAL
		, DataType.ABSOLUTE_ELEVATION
		, DataType.PACE
		, DataType.SPEED
		, DataType.STEPS_PER_MINUTE
	)
	val charStates = mutableMapOf(
		"00006970-0000-1000-8000-00805f9b34fb" to false
		, "00006971-0000-1000-8000-00805f9b34fb" to false
		, "00006972-0000-1000-8000-00805f9b34fb" to false
		, "00006973-0000-1000-8000-00805f9b34fb" to false
		, "00006974-0000-1000-8000-00805f9b34fb" to false
		, "00006975-0000-1000-8000-00805f9b34fb" to false
		, "00006976-0000-1000-8000-00805f9b34fb" to false
		, "00006977-0000-1000-8000-00805f9b34fb" to false
		, "00006978-0000-1000-8000-00805f9b34fb" to false
		, "00006979-0000-1000-8000-00805f9b34fb" to false
	)
	val healthData = mutableMapOf(
		"Steps" to "Unknown"
		, "Absolute Elevation" to "Unknown"
		, "Speed" to "Unknown"
		, "HeartRate" to "Unknown"
		, "Step per minute" to "Unknown"
		, "Pace" to "Unknown"
		, "Distance" to "Unknown"
		, "Floors" to "Unknown"
		, "Calories" to "Unknown"
		, "Elevation Gain" to "Unknown"
	)
	val dataToChar = mapOf(
		"00006970-0000-1000-8000-00805f9b34fb" to "Steps"
		,"00006971-0000-1000-8000-00805f9b34fb" to  "Absolute Elevation"
		, "00006972-0000-1000-8000-00805f9b34fb" to "Speed"
		, "00006973-0000-1000-8000-00805f9b34fb" to "HeartRate"
		, "00006974-0000-1000-8000-00805f9b34fb" to "Step per minute"
		, "00006975-0000-1000-8000-00805f9b34fb" to "Pace"
		, "00006976-0000-1000-8000-00805f9b34fb" to "Distance"
		, "00006977-0000-1000-8000-00805f9b34fb" to "Floors"
		, "00006978-0000-1000-8000-00805f9b34fb" to "Calories"
		,"00006979-0000-1000-8000-00805f9b34fb" to  "Elevation Gain"
	)
	private val charMap = mutableMapOf<String, BluetoothGattCharacteristic?>()



	init {
		startServer(application)
		startAdvertising()
		startHealthTracking(context = application)
	}


	@SuppressLint("MissingPermission")
	fun startServer(context: Context) {

		 val stepscharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006970-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		// "Absolute Elevation" to "00006971-0000-1000-8000-00805f9b34fb"
		 val elevationcharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006971-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Speed" to "00006972-0000-1000-8000-00805f9b34fb"
		 val speedcharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006972-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)

		//		, "HeartRate" to "00006973-0000-1000-8000-00805f9b34fb"
		 val heartcharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006973-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Step per minute" to "00006974-0000-1000-8000-00805f9b34fb"
		 val stepspermincharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006974-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Pace" to "00006975-0000-1000-8000-00805f9b34fb"
		 val pacecharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006975-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Distance" to "00006976-0000-1000-8000-00805f9b34fb"
		 val distancecharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006976-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Floors" to "00006977-0000-1000-8000-00805f9b34fb"
		 val floorcharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006977-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Calories" to "00006978-0000-1000-8000-00805f9b34fb"
		 val caloriecharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006978-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)
		//		, "Elevation Gain" to "00006979-0000-1000-8000-00805f9b34fb"
		 val elevationGaincharacteristic = BluetoothGattCharacteristic(
			UUID.fromString("00006979-0000-1000-8000-00805f9b34fb"),
			BluetoothGattCharacteristic.PROPERTY_READ or
					BluetoothGattCharacteristic.PROPERTY_NOTIFY or
					BluetoothGattCharacteristic.PROPERTY_WRITE or
					BluetoothGattCharacteristic.PROPERTY_INDICATE, // Ensure Indicate is set
			BluetoothGattCharacteristic.PERMISSION_READ
		)

		bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
		bluetoothAdapter = bluetoothManager?.adapter

		val gattServerCallback = object : BluetoothGattServerCallback() {
			override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
				if (newState == BluetoothProfile.STATE_CONNECTED) {
					LogInfo("BLE Device connected: ${device.address}")
					val value = "567";
					var byteArray  =  value.toByteArray(Charsets.UTF_8)
					//sendData(device ,byteArray)
				} else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
					LogInfo("BLE Device disconnected: ${device.address}")
				}
			}

			override fun onCharacteristicReadRequest(
				device: BluetoothDevice?, requestId: Int, offset: Int, characteristic: BluetoothGattCharacteristic?
			) {
				readAndSendData(characteristic ,device, requestId)
			}
		}

		bluetoothGattServer = bluetoothManager?.openGattServer(context, gattServerCallback)
		val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)

		service.addCharacteristic(heartcharacteristic)
		charMap.set(heartcharacteristic.uuid.toString(),heartcharacteristic)
		service.addCharacteristic(elevationcharacteristic)
		charMap.set(elevationcharacteristic.uuid.toString(),elevationcharacteristic)
		service.addCharacteristic(elevationGaincharacteristic)
		charMap.set(elevationGaincharacteristic.uuid.toString(),elevationGaincharacteristic)
		service.addCharacteristic(stepscharacteristic)
		charMap.set(stepscharacteristic.uuid.toString(),stepscharacteristic)
		service.addCharacteristic(stepspermincharacteristic)
		charMap.set(stepspermincharacteristic.uuid.toString(),stepspermincharacteristic)
		service.addCharacteristic(pacecharacteristic)
		charMap.set(pacecharacteristic.uuid.toString(),pacecharacteristic)
		service.addCharacteristic(caloriecharacteristic)
		charMap.set(caloriecharacteristic.uuid.toString(),caloriecharacteristic)
		service.addCharacteristic(floorcharacteristic)
		charMap.set(floorcharacteristic.uuid.toString(),floorcharacteristic)
		service.addCharacteristic(distancecharacteristic)
		charMap.set(distancecharacteristic.uuid.toString(),distancecharacteristic)
		service.addCharacteristic(speedcharacteristic)
		charMap.set(speedcharacteristic.uuid.toString(),speedcharacteristic)

		bluetoothGattServer?.addService(service)
		LogInfo("BLE GATT server started")
	}
// Change this to your preferred name

	@SuppressLint("MissingPermission")
	fun startAdvertising() {
		val DEVICE_NAME = "SmartWatch BLE"
		bluetoothAdapter?.setName(DEVICE_NAME) // Set local BLE name
		val advertiser = bluetoothAdapter?.bluetoothLeAdvertiser
		val settings = AdvertiseSettings.Builder()
			.setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
			.setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
			.setConnectable(true)
			.build()

		val data = AdvertiseData.Builder()
			.setIncludeDeviceName(true)
			.addServiceUuid(ParcelUuid(SERVICE_UUID))
			.build()


		advertiser?.startAdvertising(settings, data, object : AdvertiseCallback() {
			override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
				LogInfo("BLE Advertising started successfully")
			}

			override fun onStartFailure(errorCode: Int) {
				LogError("BLE  Advertising failed: $errorCode")
				//StopHealthTracking()
			}
		})
	}


	private fun startHealthTracking(context: Context) {
		CoroutineScope(Dispatchers.Main).launch {
			withContext(Dispatchers.Default) {
				exerciseClient = HealthServices.getClient(application).exerciseClient
				val config = ExerciseConfig(
					ExerciseType.RUNNING
					, dataTypes
					, false
					, true
				)
				try {
					exerciseClient.startExercise(config)
					exerciseClient.setUpdateCallback(myCallback)

				} catch(_e: Exception) {
					LogError("Failed to start health monitor: ${_e.message}")
				}
			}
		}
	}

	fun stopHealthTracking(context: Context) {
		CoroutineScope(Dispatchers.Main).launch {
			exerciseClient.endExercise()
			_text.value = "Stopped collecting health data"
			ResetHealthData()

		}
		CoroutineScope(Dispatchers.IO).launch {
			ResetCharStates()
		}
	}


	@SuppressLint("MissingPermission")
	private fun readAndSendData(characteristic : BluetoothGattCharacteristic?, device: BluetoothDevice?, requestId: Int) {
		if (characteristic != null) {
			CoroutineScope(Dispatchers.Main).launch {
				withContext(Dispatchers.IO) {
					try {
						var datatype = dataToChar[characteristic.uuid.toString()]
						var data = healthData[datatype]?.toByteArray()
						LogInfo("BLE "+characteristic.uuid.toString() +"--"+datatype +"--"+ healthData[datatype])

						bluetoothGattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, data)
					} catch (_e: Exception) {
						LogError("BLE SendData: ${_e.toString()}")
					}
				}

			}

		}
	}

	private fun ResetCharStates() {
		for(key in charStates.keys) {
			charStates[key] = false
		}
	}

	private fun ResetHealthData() {
		for(key in healthData.keys) {
			healthData[key] = "Unknown"
		}
	}

	private fun LogInfo(_message: String) {
		Log.i("BLE", _message)
	}

	private fun LogError(_message: String) {
		Log.e("BLE" ,_message)
	}

	private val myCallback = object : ExerciseUpdateCallback {
		override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {
			//TODO("Not yet implemented")
		}

		override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
			var data = ""
			for(i in update.latestMetrics.cumulativeDataPoints) {
				try {
					data = when(i.dataType.name) {
						"Steps" -> {
							i.total.toString()
						}
						else -> {
							String.format("%.2f", i.total as Double)
						}
					}
					//SendData(i.dataType.name, data)
					_text.value = "${i.dataType.name}: $data"
					healthData?.set(i.dataType.name, data)
					LogInfo(i.dataType.name + "1 -- " +data)
				} catch(_e: Exception) {
					LogError("onExerciseUpdateReceived: ${i.dataType.name} ${_e.message}")
				}
			}
			for(i in update.latestMetrics.sampleDataPoints) {
				try {
					data = when(i.dataType.name) {
						"Step per minute" -> {
							i.value.toString()
						}
						"Absolute Elevation" -> {
							String.format("%.2f", abs(i.value as Double))
						}
						else -> {
							String.format("%.2f", i.value as Double)
						}
					}
					LogInfo(i.dataType.name + "2 -- " +data)
					//SendData(i.dataType.name, data)
					healthData?.set(i.dataType.name, data)
				} catch(_e: Exception) {
					LogError("onExerciseUpdateReceived: ${i.dataType.name} ${_e.message}")
				}
			}
			for(i in update.latestMetrics.statisticalDataPoints) {
				try {
					//SendData(i.dataType.name, String.format("%.2f", i.average))
					healthData?.set(i.dataType.name, String.format("%.2f", i.average))
					LogInfo(i.dataType.name + "3 -- " + String.format("%.2f", i.average))
				} catch(_e: Exception) {
					LogError("onExerciseUpdateReceived: ${i.dataType.name} ${_e.message}")
				}
			}
			var todisplay =""
			for (datahealth in healthData) {
				todisplay += "$datahealth ,"
			}
			_text.value = todisplay
		}

		override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}
		override fun onRegistered() {}
		override fun onRegistrationFailed(throwable: Throwable) {}
	}


}