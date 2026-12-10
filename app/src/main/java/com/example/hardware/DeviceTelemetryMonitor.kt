package com.example.hardware

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/**
 * Zero-permission hardware telemetry observer for real battery charging status
 * and connected Bluetooth wireless earbuds / headphones via AudioManager.
 */
class DeviceTelemetryMonitor(
    private val context: Context,
    private val onBatteryChanged: (percent: Int, isCharging: Boolean, justPluggedIn: Boolean) -> Unit,
    private val onBluetoothAudioChanged: (deviceName: String?, isConnected: Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var lastChargingState: Boolean? = null
    private var isStarted = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent != null) handleBatteryIntent(intent)
        }
    }

    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val bt = addedDevices?.firstOrNull { isWirelessHeadset(it) }
            if (bt != null) {
                onBluetoothAudioChanged(bt.productName?.toString()?.ifBlank { "Wireless Earbuds" }, true)
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            if (removedDevices?.any { isWirelessHeadset(it) } == true) {
                val remaining = findConnectedWirelessHeadset()
                onBluetoothAudioChanged(remaining, remaining != null)
            }
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true

        // Read sticky battery intent immediately
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            appContext.registerReceiver(batteryReceiver, filter)
        }
        sticky?.let { handleBatteryIntent(it) }

        // Check currently connected wireless headset and register audio callback
        val connectedName = findConnectedWirelessHeadset()
        if (connectedName != null) {
            onBluetoothAudioChanged(connectedName, true)
        }
        runCatching {
            audioManager?.registerAudioDeviceCallback(audioCallback, Handler(Looper.getMainLooper()))
        }
    }

    private fun handleBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 86
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val justPluggedIn = lastChargingState == false && charging
        lastChargingState = charging
        onBatteryChanged(percent, charging, justPluggedIn)
    }

    private fun findConnectedWirelessHeadset(): String? {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: return null
        val headset = devices.firstOrNull { isWirelessHeadset(it) } ?: return null
        return headset.productName?.toString()?.ifBlank { "Wireless Earbuds" }
    }

    private fun isWirelessHeadset(info: AudioDeviceInfo): Boolean {
        val type = info.type
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        ) {
            return true
        }
        return false
    }
}
