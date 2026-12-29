package com.example.monitor

import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Purely event-driven camera activity listener backed by
 * [CameraManager.AvailabilityCallback]. Zero polling loops, zero idle CPU drain.
 */
class CameraAvailabilityMonitor(
    context: Context,
    private val onActiveCamerasChanged: (activeCameraIds: Set<String>, lastEvent: String) -> Unit
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeCameraIds = linkedSetOf<String>()
    private var isRegistered = false

    private val callback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            activeCameraIds.add(cameraId)
            onActiveCamerasChanged(
                activeCameraIds.toSet(),
                "Camera $cameraId opened"
            )
        }

        override fun onCameraAvailable(cameraId: String) {
            val wasActive = activeCameraIds.remove(cameraId)
            if (wasActive) {
                onActiveCamerasChanged(
                    activeCameraIds.toSet(),
                    "Camera $cameraId closed"
                )
            } else {
                onActiveCamerasChanged(
                    activeCameraIds.toSet(),
                    "Camera $cameraId idle"
                )
            }
        }
    }

    fun start() {
        if (isRegistered) return
        val manager = cameraManager ?: run {
            onActiveCamerasChanged(emptySet(), "CameraManager unavailable")
            return
        }
        try {
            manager.registerAvailabilityCallback(callback, mainHandler)
            isRegistered = true
            onActiveCamerasChanged(activeCameraIds.toSet(), "Listening for camera events")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to register AvailabilityCallback", t)
            onActiveCamerasChanged(emptySet(), "Callback registration unavailable")
        }
    }

    fun stop() {
        if (!isRegistered) return
        try {
            cameraManager?.unregisterAvailabilityCallback(callback)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to unregister AvailabilityCallback", t)
        } finally {
            isRegistered = false
            activeCameraIds.clear()
        }
    }

    companion object {
        private const val TAG = "RecDotCamMonitor"
    }
}
