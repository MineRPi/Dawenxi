package com.dawenxi.solarflashlight

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.sqrt

internal class TorchHardware(context: Context) {
    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(CameraManager::class.java)
    private val cameraId: String? = findTorchCameraId()
    private var lastState: Boolean? = null
    private var lastStrength: Int = 1

    val hasFlashlight: Boolean
        get() = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) &&
            cameraId != null

    val maxStrengthLevel: Int = findMaxStrengthLevel()

    /** Returns null on success, or a user-facing error message on failure. */
    fun setEnabled(enabled: Boolean, strengthLevel: Int = maxStrengthLevel): String? {
        val manager = cameraManager ?: return "当前设备不支持闪光灯"
        val id = cameraId ?: return "当前设备不支持闪光灯"
        val targetStrength = strengthLevel.coerceIn(1, maxStrengthLevel.coerceAtLeast(1))
        if (lastState == enabled && (!enabled || lastStrength == targetStrength)) return null

        return try {
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrengthLevel > 1) {
                manager.turnOnTorchWithStrengthLevel(id, targetStrength)
            } else {
                manager.setTorchMode(id, enabled)
            }
            lastState = enabled
            lastStrength = targetStrength
            null
        } catch (e: CameraAccessException) {
            lastState = null
            when (e.reason) {
                CameraAccessException.CAMERA_IN_USE,
                CameraAccessException.MAX_CAMERAS_IN_USE,
                -> "闪光灯正被相机或其他应用占用"
                CameraAccessException.CAMERA_DISABLED -> "系统策略已禁用相机与闪光灯"
                CameraAccessException.CAMERA_DISCONNECTED -> "闪光灯硬件暂时不可用"
                else -> "控制闪光灯失败，请稍后重试"
            }
        } catch (_: IllegalArgumentException) {
            lastState = null
            "无法找到可用的闪光灯设备"
        } catch (_: SecurityException) {
            lastState = null
            "系统拒绝访问闪光灯，请检查隐私权限设置"
        }
    }

    fun forceOff() {
        val manager = cameraManager ?: return
        val id = cameraId ?: return
        if (lastState == false) return
        try {
            manager.setTorchMode(id, false)
            lastState = false
        } catch (_: Exception) {
            lastState = null
        }
    }

    fun registerCallback(
        onModeChanged: (Boolean) -> Unit,
        onUnavailable: () -> Unit,
    ): (() -> Unit)? {
        val manager = cameraManager ?: return null
        val targetId = cameraId ?: return null
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, enabled: Boolean) {
                if (id == targetId) {
                    lastState = enabled
                    onModeChanged(enabled)
                }
            }

            override fun onTorchModeUnavailable(id: String) {
                if (id == targetId) {
                    lastState = null
                    onUnavailable()
                }
            }
        }
        manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        return { manager.unregisterTorchCallback(callback) }
    }

    private fun findTorchCameraId(): String? {
        val manager = cameraManager ?: return null
        return try {
            var fallback: String? = null
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) != true) continue
                if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallback == null) fallback = id
            }
            fallback
        } catch (_: Exception) {
            null
        }
    }

    private fun findMaxStrengthLevel(): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
        val manager = cameraManager ?: return 1
        val id = cameraId ?: return 1
        return try {
            (manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1)
                .coerceAtLeast(1)
        } catch (_: Exception) {
            1
        }
    }
}

/**
 * Samples microphone loudness on IO dispatcher and emits normalized 0f..1f level.
 * Caller must verify RECORD_AUDIO permission before invoking.
 */
@SuppressLint("MissingPermission")
internal suspend fun collectAudioLevel(
    onLevel: (Float) -> Unit,
    onError: (String) -> Unit,
) = withContext(Dispatchers.IO) {
    val sampleRate = 8000
    val minBuffer = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
    )
    if (minBuffer <= 0) {
        withContext(Dispatchers.Main.immediate) { onError("当前设备无法初始化麦克风") }
        return@withContext
    }

    val record = try {
        AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer.coerceAtLeast(1024),
        )
    } catch (_: Exception) {
        withContext(Dispatchers.Main.immediate) { onError("无法打开麦克风，请检查录音权限") }
        return@withContext
    }

    if (record.state != AudioRecord.STATE_INITIALIZED) {
        record.release()
        withContext(Dispatchers.Main.immediate) { onError("麦克风初始化失败，可能正被其他应用占用") }
        return@withContext
    }

    val buffer = ShortArray(512)
    try {
        record.startRecording()
        while (currentCoroutineContext().isActive) {
            val read = record.read(buffer, 0, buffer.size)
            if (read > 0) {
                var sumSq = 0.0
                for (i in 0 until read) {
                    val sample = buffer[i].toDouble()
                    sumSq += sample * sample
                }
                val rms = sqrt(sumSq / read).coerceAtLeast(1.0)
                // Map ~32 dB (quiet room) .. 84 dB (loud shout) into 0f..1f.
                val db = 20.0 * log10(rms)
                val normalized = ((db - 32.0) / 52.0).toFloat().coerceIn(0f, 1f)
                withContext(Dispatchers.Main.immediate) { onLevel(normalized) }
            }
        }
    } catch (_: Exception) {
        withContext(Dispatchers.Main.immediate) { onError("麦克风采集中断") }
    } finally {
        try {
            record.stop()
        } catch (_: Exception) {
            // Ignore stop errors during teardown.
        }
        record.release()
    }
}
