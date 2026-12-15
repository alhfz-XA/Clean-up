package com.pixelghost.prank

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlin.math.sqrt

class PixelOverlayService : Service(), SensorEventListener {

    companion object {
        const val ACTION_STOP = "com.pixelghost.prank.ACTION_STOP"
        private const val CHANNEL_ID = "pixelghost_overlay_channel"
        private const val NOTIF_ID = 1001
    }

    private var windowManager: WindowManager? = null
    private var overlayView: DefectOverlayView? = null
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null

    private val handler = Handler(Looper.getMainLooper())
    private var delayRunnable: Runnable? = null
    private var autoStopRunnable: Runnable? = null

    private var isOverlayShown = false
    private var isListeningShake = false

    // Penghitung tombol fisik darurat (Power 3x cepat / Volume 4x cepat)
    private val powerTimestamps = ArrayDeque<Long>()
    private val volumeTimestamps = ArrayDeque<Long>()

    private val emergencyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val now = System.currentTimeMillis()
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF, Intent.ACTION_SCREEN_ON -> {
                    powerTimestamps.addLast(now)
                    while (powerTimestamps.isNotEmpty() && now - powerTimestamps.first() > 2500L) {
                        powerTimestamps.removeFirst()
                    }
                    if (powerTimestamps.size >= 3) {
                        stopSelf()
                    }
                }
                "android.media.VOLUME_CHANGED_ACTION" -> {
                    volumeTimestamps.addLast(now)
                    while (volumeTimestamps.isNotEmpty() && now - volumeTimestamps.first() > 2000L) {
                        volumeTimestamps.removeFirst()
                    }
                    if (volumeTimestamps.size >= 4) {
                        stopSelf()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        createNotificationChannel()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(emergencyReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(emergencyReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIF_ID, buildNotification())
        setupTriggerOrShow()
        return START_STICKY
    }

    private fun setupTriggerOrShow() {
        cancelTimers()
        unregisterShake()

        val settings = PrankStateRepository.settings.value

        if (settings.shakeToTrigger) {
            PrankStateRepository.setOverlayActive(false)
            PrankStateRepository.setWaitingTrigger(true)
            registerShake()
        } else if (settings.delaySeconds > 0) {
            PrankStateRepository.setOverlayActive(false)
            PrankStateRepository.setWaitingTrigger(true)
            val runnable = Runnable {
                showOverlayNow()
            }
            delayRunnable = runnable
            handler.postDelayed(runnable, settings.delaySeconds * 1000L)
        } else {
            showOverlayNow()
        }
    }

    private fun showOverlayNow() {
        if (isOverlayShown) return
        unregisterShake()
        PrankStateRepository.setWaitingTrigger(false)
        PrankStateRepository.setOverlayActive(true)

        val view = DefectOverlayView(this)
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            windowManager?.addView(view, params)
            overlayView = view
            isOverlayShown = true
        } catch (_: Exception) {
            stopSelf()
            return
        }

        val autoStopMin = PrankStateRepository.settings.value.autoStopMinutes
        if (autoStopMin > 0) {
            val stopRun = Runnable { stopSelf() }
            autoStopRunnable = stopRun
            handler.postDelayed(stopRun, autoStopMin * 60_000L)
        }
    }

    private fun registerShake() {
        val sensor = accelerometer ?: return
        if (!isListeningShake) {
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
            isListeningShake = true
        }
    }

    private fun unregisterShake() {
        if (isListeningShake) {
            sensorManager?.unregisterListener(this)
            isListeningShake = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
        if (gForce > 2.3) {
            val delaySec = PrankStateRepository.settings.value.delaySeconds
            unregisterShake()
            if (delaySec > 0) {
                val runnable = Runnable { showOverlayNow() }
                delayRunnable = runnable
                handler.postDelayed(runnable, delaySec * 1000L)
            } else {
                showOverlayNow()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun cancelTimers() {
        delayRunnable?.let { handler.removeCallbacks(it) }
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        delayRunnable = null
        autoStopRunnable = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PixelGhost Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga simulasi cacat layar tetap aktif"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, PixelOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this,
            1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("PixelGhost Prank Aktif")
            .setContentText("Tekan STOP PRANK untuk mengembalikan layar")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "STOP PRANK", stopPending)
            .build()
    }

        override fun onDestroy() {
        cancelTimers()
        unregisterShake()
        try {
            unregisterReceiver(emergencyReceiver)
        } catch (_: Exception) {
        }
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
        }
        overlayView = null
        isOverlayShown = false
        IpsDefectRenderer.clearCache()
        PrankStateRepository.setOverlayActive(false)
        PrankStateRepository.setWaitingTrigger(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private inner class DefectOverlayView(context: Context) : View(context) {
        private val densityDpi = context.resources.displayMetrics.densityDpi

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val effect = PrankStateRepository.activeEffect.value
            val scale = PrankStateRepository.settings.value.calibrationScale
            IpsDefectRenderer.render(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                effect = effect,
                densityDpi = densityDpi,
                calibrationScale = scale,
                nowMs = System.currentTimeMillis(),
                useCache = true
            )
            // Hanya jadwalkan redraw jika ada efek yang berkedip
            if (IpsDefectRenderer.hasAnimatedDefects(effect)) {
                val minInterval = effect.defects
                    .filter { it.flickerEnabled }
                    .minOfOrNull { it.flickerSpeed.intervalMs } ?: 250L
                postInvalidateDelayed(minInterval.coerceAtLeast(100L))
            }
        }
    }
