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
import com.example.model.RingerState

/**
 * Zero-permission hardware telemetry observer for:
 * - Real battery charging status & percentage
 * - Real connected Bluetooth wireless earbuds / headphones
 * - Real ringer mode changes (Silent / Vibrate / Ring — like iPhone's mute switch pill)
 */
class DeviceTelemetryMonitor(
    context: Context,
    private val onBatteryChanged: (percent: Int, isCharging: Boolean, justPluggedIn: Boolean) -> Unit,
    private val onBluetoothAudioChanged: (deviceName: String?, isConnected: Boolean) -> Unit,
    private val onRingerModeChanged: (RingerState) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var lastChargingState: Boolean? = null
    private var lastRingerMode: Int? = null
    private var isStarted = false

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryIntent(intent)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerIntent(intent)
            }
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

        lastRingerMode = audioManager?.ringerMode

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(systemReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            appContext.registerReceiver(systemReceiver, filter)
        }
        sticky?.let {
            if (it.action == Intent.ACTION_BATTERY_CHANGED) handleBatteryIntent(it)
        }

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

    private fun handleRingerIntent(intent: Intent) {
        val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
        if (lastRingerMode == mode) return
        lastRingerMode = mode
        val mapped = when (mode) {
            AudioManager.RINGER_MODE_SILENT -> RingerState.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> RingerState.VIBRATE
            else -> RingerState.RING
        }
        onRingerModeChanged(mapped)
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
