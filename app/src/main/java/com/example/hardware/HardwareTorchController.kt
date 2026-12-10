package com.example.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.model.IslandActivity
import kotlin.math.roundToInt

/**
 * Controls the physical Android LED flashlight via CameraManager without requiring
 * dangerous CAMERA runtime permission. Supports true multi-level brightness via
 * Android 13+ (API 33) turnOnTorchWithStrengthLevel when hardware supports it.
 */
class HardwareTorchController(
    context: Context,
    private val onExternalTorchStateChanged: (isOn: Boolean, level: Int) -> Unit
) {
    private val cameraManager = context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private var torchCameraId: String? = null
    private var maxStrengthLevel: Int = 1
    private var supportsVariableStrength: Boolean = false
    private var isHardwareAvailable: Boolean = false
    private var isCallbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                val level = if (enabled) readCurrentStrengthLevel() else 0
                onExternalTorchStateChanged(enabled, level)
            }
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId == torchCameraId) {
                onExternalTorchStateChanged(newStrengthLevel > 0, newStrengthLevel)
            }
        }
    }

    init {
        discoverTorchCamera()
        registerCallback()
    }

    fun initialSnapshot(): IslandActivity.Torch = IslandActivity.Torch(
        isOn = false,
        brightnessFraction = 0.75f,
        hardwareStrengthLevel = maxStrengthLevel.coerceAtLeast(1),
        maxHardwareLevel = maxStrengthLevel,
        supportsVariableStrength = supportsVariableStrength,
        isHardwareAvailable = isHardwareAvailable
    )

    fun applyTorch(isOn: Boolean, brightnessFraction: Float): IslandActivity.Torch {
        val clampedFraction = brightnessFraction.coerceIn(0.1f, 1.0f)
        val targetLevel = if (supportsVariableStrength) {
            (clampedFraction * maxStrengthLevel).roundToInt().coerceIn(1, maxStrengthLevel)
        } else {
            1
        }

        val camId = torchCameraId
        val manager = cameraManager
        if (camId != null && manager != null) {
            runCatching {
                if (!isOn) {
                    manager.setTorchMode(camId, false)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && supportsVariableStrength) {
                    manager.turnOnTorchWithStrengthLevel(camId, targetLevel)
                } else {
                    manager.setTorchMode(camId, true)
                }
            }
        }

        return IslandActivity.Torch(
            isOn = isOn,
            brightnessFraction = clampedFraction,
            hardwareStrengthLevel = if (isOn) targetLevel else 0,
            maxHardwareLevel = maxStrengthLevel,
            supportsVariableStrength = supportsVariableStrength,
            isHardwareAvailable = isHardwareAvailable
        )
    }

    private fun discoverTorchCamera() {
        val manager = cameraManager ?: return
        runCatching {
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && (facing == CameraCharacteristics.LENS_FACING_BACK || torchCameraId == null)) {
                    torchCameraId = id
                    isHardwareAvailable = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val max = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                        maxStrengthLevel = max.coerceAtLeast(1)
                        supportsVariableStrength = maxStrengthLevel > 1
                    } else {
                        maxStrengthLevel = 1
                        supportsVariableStrength = false
                    }
                    if (facing == CameraCharacteristics.LENS_FACING_BACK) break
                }
            }
        }
    }

    private fun readCurrentStrengthLevel(): Int {
        val manager = cameraManager ?: return 1
        val camId = torchCameraId ?: return 1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && supportsVariableStrength) {
            runCatching { manager.getTorchStrengthLevel(camId) }.getOrDefault(1)
        } else {
            1
        }
    }

    private fun registerCallback() {
        val manager = cameraManager ?: return
        if (isCallbackRegistered) return
        runCatching {
            manager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            isCallbackRegistered = true
        }
    }
}
