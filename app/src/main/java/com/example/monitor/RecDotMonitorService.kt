package com.example.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BlinkWaveEngine
import com.example.data.RecDotSettings
import com.example.data.SettingsRepository
import com.example.glyph.GlyphController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight foreground monitor service using [CameraAvailabilityMonitor].
 * Zero polling when idle: the blink coroutine ONLY exists while a camera is open.
 */
class RecDotMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var glyphController: GlyphController
    private lateinit var cameraMonitor: CameraAvailabilityMonitor

    private var blinkJob: Job? = null
    private var latestSettings: RecDotSettings = RecDotSettings()
    private var observerJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        glyphController = GlyphController(applicationContext).apply {
            onStatusChanged = { status, _, _ ->
                RecDotRuntimeState.updateGlyphStatus(status)
            }
            connect()
        }

        cameraMonitor = CameraAvailabilityMonitor(applicationContext) { activeIds, eventText ->
            RecDotRuntimeState.updateCameraState(activeIds, eventText)
        }

        createNotificationChannel()
        startForegroundCompat(isRecording = false)
        RecDotRuntimeState.setServiceRunning(true)
        cameraMonitor.start()

        observerJob = serviceScope.launch {
            combine(
                settingsRepository.settingsFlow,
                RecDotRuntimeState.activeCameraIds,
                RecDotRuntimeState.simulatedCameraActive
            ) { settings, realCameraIds, simulatedOpen ->
                Triple(settings, realCameraIds.isNotEmpty() || simulatedOpen, settings.isArmed)
            }.collect { (settings, isCameraActive, isArmed) ->
                latestSettings = settings
                if (!isArmed) {
                    stopBlinkingAndTurnOff()
                    return@collect
                }

                updateNotification(isRecording = isCameraActive)
                if (isCameraActive) {
                    startBlinkingLoop()
                } else {
                    stopBlinkingAndTurnOff()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_MONITOR) {
            serviceScope.launch {
                settingsRepository.setArmed(false)
                RecDotRuntimeState.setSimulatedCameraActive(false)
                stopBlinkingAndTurnOff()
                stopSelf()
            }
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startBlinkingLoop() {
        if (blinkJob?.isActive == true) return
        blinkJob = serviceScope.launch {
            val startedAt = System.currentTimeMillis()
            while (true) {
                val settings = latestSettings
                val elapsed = System.currentTimeMillis() - startedAt
                val intensity = BlinkWaveEngine.computeIntensity(
                    elapsedMs = elapsed,
                    style = settings.blinkStyle,
                    cycleMs = settings.cycleDurationMs,
                    brightness = settings.brightnessNormalized
                )
                val levels = BlinkWaveEngine.computeSegmentLevels(settings, intensity)
                RecDotRuntimeState.updateSegmentLevels(levels)
                glyphController.applyZoneBFrame(settings, intensity)

                val stepDelayMs = when (settings.blinkStyle) {
                    com.example.data.BlinkStyle.SOLID_ON -> 120L
                    com.example.data.BlinkStyle.SHARP_BLINK -> 32L
                    com.example.data.BlinkStyle.SMOOTH_PULSE -> 32L
                }
                delay(stepDelayMs)
            }
        }
    }

    private fun stopBlinkingAndTurnOff() {
        blinkJob?.cancel()
        blinkJob = null
        glyphController.turnOff()
        RecDotRuntimeState.updateSegmentLevels(List(5) { 0f })
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(isRecording: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val disarmIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, RecDotMonitorService::class.java).apply {
                action = ACTION_STOP_MONITOR
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = getString(if (isRecording) R.string.notif_title_recording else R.string.notif_title_armed)
        val body = getString(if (isRecording) R.string.notif_body_recording else R.string.notif_body_armed)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.notif_action_disarm), disarmIntent)
            .build()
    }

    private fun startForegroundCompat(isRecording: Boolean) {
        val notification = buildNotification(isRecording)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(isRecording: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(isRecording))
    }

    override fun onDestroy() {
        observerJob?.cancel()
        stopBlinkingAndTurnOff()
        cameraMonitor.stop()
        glyphController.release()
        RecDotRuntimeState.setServiceRunning(false)
        RecDotRuntimeState.updateCameraState(emptySet(), "Monitor stopped")
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "recdot_monitor_channel"
        const val NOTIFICATION_ID = 301
        const val ACTION_STOP_MONITOR = "com.example.action.STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, RecDotMonitorService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, RecDotMonitorService::class.java)
            context.stopService(intent)
        }

        suspend fun syncWithSettings(context: Context, repo: SettingsRepository) {
            val settings = repo.settingsFlow.first()
            if (settings.isArmed) {
                start(context)
            } else {
                stop(context)
            }
        }
    }
}
