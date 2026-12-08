package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.util.Locale

data class SystemTelemetrySnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float,
    val batteryHealthLabel: String = "Good",
    val batteryVoltageMv: Int = 0,
    val chargingSourceLabel: String = "Battery",
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val networkLabel: String,
    val isNetworkConnected: Boolean,
    val isWifiConnected: Boolean = false,
    val wifiDetailLabel: String = "Disconnected",
    val uptimeMillis: Long = 0L,
    val mediaVolumePercent: Float,
    val brightnessPercent: Float = 0.7f,
    val isAirplaneModeOn: Boolean = false,
    val isAutoRotateOn: Boolean = false,
    val isDndOn: Boolean = false,
    val isBatterySaverOn: Boolean = false,
    val canWriteSystemSettings: Boolean = false,
    val canToggleDnd: Boolean = false,
    val torchAvailable: Boolean,
    val torchEnabled: Boolean,
    val isBluetoothOn: Boolean = false,
    val bluetoothDetailLabel: String = "Settings",
    val hasBluetoothPermission: Boolean = false,
    val isLocationOn: Boolean = false,
    val isDarkModeOn: Boolean = true,
    val isAutoBrightnessOn: Boolean = false,
    val audioOutputLabel: String = "Phone Speaker",
    val mobileOperatorLabel: String = "Mobile Data",
    val isDefaultLauncher: Boolean = false,
    val currentDefaultLauncherName: String = "System"
)

class SystemTelemetryRepository(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var torchState = false
    private var torchCallbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == findFlashCameraId()) {
                torchState = enabled
            }
        }
    }

    init {
        runCatching {
            cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            torchCallbackRegistered = true
        }
    }

    fun unregisterCallbacks() {
        if (torchCallbackRegistered) {
            runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
            torchCallbackRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    fun readSnapshot(): SystemTelemetrySnapshot {
        // Battery
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val batteryHealthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Replace"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Volt"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingSourceLabel = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "AC Fast"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "USB"
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "Wireless"
            isCharging -> "Charging"
            else -> "Discharging"
        }

        // Storage
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.totalBytes.toDouble()
        val availBytes = stat.availableBytes.toDouble()
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0.0)
        val gbDivisor = 1_073_741_824.0
        val totalGb = (totalBytes / gbDivisor).toFloat()
        val usedGb = (usedBytes / gbDivisor).toFloat()

        // RAM
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val ramTotalGb = (memInfo.totalMem / gbDivisor).toFloat()
        val ramUsedGb = ((memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / gbDivisor).toFloat()

        // Network & Wi-Fi capabilities
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val (netConnected, netLabel) = when {
            caps == null -> false to "Offline"
            isWifi -> true to "Wi-Fi"
            isCellular -> true to "5G / Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "Ethernet"
            else -> true to "Connected"
        }
        val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
        val wifiDetailLabel = when {
            isWifi && downKbps > 0 -> "Connected · ${downKbps / 1000} Mbps"
            isWifi -> "Connected"
            netConnected -> netLabel
            else -> "Disconnected"
        }

        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val operatorName = runCatching {
            telephony?.networkOperatorName?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: if (isCellular) "5G Active" else "Mobile Data"

        // Bluetooth
        val hasBtPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }
        val btAdapter = runCatching {
            (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        }.getOrNull()
        val btEnabled = if (btAdapter != null) {
            runCatching { btAdapter.isEnabled }.getOrDefault(false)
        } else false
        val btDetail = when {
            !hasBtPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (btEnabled) "On" else "Grant Access"
            btEnabled -> {
                val pairedCount = runCatching { btAdapter?.bondedDevices?.size ?: 0 }.getOrDefault(0)
                if (pairedCount > 0) "On · $pairedCount paired" else "On"
            }
            else -> "Off"
        }

        // Volume & Brightness
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
        val curBrightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
        }.getOrDefault(180)
        val brightnessMode = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
        }.getOrDefault(Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        val isAutoBrightness = brightnessMode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        val brightnessFraction = (curBrightness / 255f).coerceIn(0.05f, 1f)

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)
        val autoRotateOn = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)
        val nm = context.getSystemService(NotificationManager::class.java)
        val canDnd = nm?.isNotificationPolicyAccessGranted == true
        val isDndOn = (nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL) !=
            NotificationManager.INTERRUPTION_FILTER_ALL
        val pm = context.getSystemService(PowerManager::class.java)
        val isBatterySaver = pm?.isPowerSaveMode == true
        val canWrite = Settings.System.canWrite(context)

        // Location & Dark Mode
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val isLocationOn = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled == true
            } else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE, 0) != 0
            }
        }.getOrDefault(false)

        val uiNightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDarkMode = uiNightMask == Configuration.UI_MODE_NIGHT_YES

        val outputLabel = runCatching {
            val outs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val btOut = outs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
            btOut?.productName?.toString()?.takeIf { it.isNotBlank() }
                ?: if (btOut != null) "Bluetooth"
                else if (outs.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES }) "Wired"
                else "Phone Speaker"
        }.getOrDefault("Phone Speaker")

        val torchCameraId = findFlashCameraId()

        return SystemTelemetrySnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            batteryHealthLabel = batteryHealthLabel,
            batteryVoltageMv = voltageMv,
            chargingSourceLabel = chargingSourceLabel,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            networkLabel = netLabel,
            isNetworkConnected = netConnected,
            isWifiConnected = isWifi,
            wifiDetailLabel = wifiDetailLabel,
            uptimeMillis = SystemClock.elapsedRealtime(),
            mediaVolumePercent = volFraction,
            brightnessPercent = brightnessFraction,
            isAirplaneModeOn = airplaneOn,
            isAutoRotateOn = autoRotateOn,
            isDndOn = isDndOn,
            isBatterySaverOn = isBatterySaver,
            canWriteSystemSettings = canWrite,
            canToggleDnd = canDnd,
            torchAvailable = torchCameraId != null,
            torchEnabled = torchState,
            isBluetoothOn = btEnabled,
            bluetoothDetailLabel = btDetail,
            hasBluetoothPermission = hasBtPerm,
            isLocationOn = isLocationOn,
            isDarkModeOn = isDarkMode,
            isAutoBrightnessOn = isAutoBrightness,
            audioOutputLabel = outputLabel,
            mobileOperatorLabel = operatorName,
            isDefaultLauncher = isDefaultLauncher(),
            currentDefaultLauncherName = getCurrentDefaultLauncherLabel()
        )
    }

    fun isDefaultLauncher(): Boolean {
        val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val rm = context.getSystemService(RoleManager::class.java)
                rm?.isRoleHeld(RoleManager.ROLE_HOME) == true
            }.getOrDefault(false)
        } else false
        if (roleHeld) return true

        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun getCurrentDefaultLauncherLabel(): String {
        return runCatching {
            val pm = context.packageManager
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            val pkg = resolved?.activityInfo?.packageName
            when {
                pkg == context.packageName -> "Obsidian Liquid"
                pkg == null || pkg == "android" -> "System Chooser"
                else -> resolved.loadLabel(pm).toString().takeIf { it.isNotBlank() } ?: pkg
            }
        }.getOrDefault("System")
    }

    fun createSetDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun setMediaVolume(fraction: Float): Float {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * maxVol).toInt().coerceIn(0, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return target.toFloat() / maxVol.toFloat()
    }

    fun showSystemVolumeOverlay() {
        runCatching {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI
            )
        }.onFailure {
            openSystemPanel("volume")
        }
    }

    fun setSystemBrightness(fraction: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val val255 = (fraction.coerceIn(0.05f, 1f) * 255f).toInt().coerceIn(10, 255)
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, val255)
            true
        }.getOrDefault(false)
    }

    fun toggleAutoRotate(): Boolean {
        if (!Settings.System.canWrite(context)) {
            openSystemPanel("write_settings")
            return false
        }
        return runCatching {
            val cur = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
            val next = if (cur == 1) 0 else 1
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
            true
        }.getOrDefault(false)
    }

    fun toggleDnd(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!nm.isNotificationPolicyAccessGranted) {
            openSystemPanel("dnd_access")
            return false
        }
        return runCatching {
            val isOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            nm.setInterruptionFilter(
                if (isOn) NotificationManager.INTERRUPTION_FILTER_ALL
                else NotificationManager.INTERRUPTION_FILTER_PRIORITY
            )
            true
        }.getOrDefault(false)
    }

    fun toggleTorch(): Boolean {
        val cameraId = findFlashCameraId() ?: return false
        return runCatching {
            val next = !torchState
            cameraManager.setTorchMode(cameraId, next)
            torchState = next
            true
        }.getOrDefault(false)
    }

    private fun findFlashCameraId(): String? {
        return runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun openCamera(): Boolean {
        return runCatching {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openSystemPanel(panelType: String) {
        runCatching {
            val intent = when (panelType) {
                "wifi" -> Intent(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS)
                "wifi_settings" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                "internet", "mobile_data" -> Intent(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIRELESS_SETTINGS)
                "mobile_settings" -> Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
                "volume" -> Intent(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_VOLUME else Settings.ACTION_SOUND_SETTINGS)
                "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                "airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                "location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                "battery", "battery_saver" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                "hotspot" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
                "cast", "screen_record" -> Intent(Settings.ACTION_CAST_SETTINGS)
                "dnd_access" -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                "write_settings" -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                "home_default" -> Intent(Settings.ACTION_HOME_SETTINGS)
                "alarms" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
                else -> Intent(Settings.ACTION_SETTINGS)
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun formatGb(value: Float): String = String.format(Locale.US, "%.1f GB", value)
}
