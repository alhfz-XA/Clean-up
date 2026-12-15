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
import android.content.pm.ServiceInfo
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
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlin.math.sqrt

class PixelOverlayService : Service(), SensorEventListener {

    companion object {
        const val ACTION_START = "com.pixelghost.prank.ACTION_START"
        const val ACTION_STOP = "com.pixelghost.prank.ACTION_STOP"
        const val ACTION_REFRESH = "com.pixelghost.prank.ACTION_REFRESH"
        private const val CHANNEL_ID = "pixelghost_overlay_channel"
        private const val NOTIF_ID = 9001

        fun startPrank(context: Context) {
            val intent = Intent(context, PixelOverlayService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopPrank(context: Context) {
            val intent = Intent(context, PixelOverlayService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: OverlayCanvasView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var sensorManager: SensorManager? = null

    private var powerPressTimestamps = mutableListOf<Long>()
    private var volumePressTimestamps = mutableListOf<Long>()

    private val autoStopRunnable = Runnable {
        emergencyStop()
    }

    private val delayedStartRunnable = Runnable {
        showOverlayNow()
    }

    // Deteksi tombol Power 3x cepat & Volume Up/Down cepat
    private val hardwareShortcutReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val now = System.currentTimeMillis()
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF, Intent.ACTION_SCREEN_ON -> {
                    powerPressTimestamps.add(now)
                    powerPressTimestamps.removeAll { now - it > 2200L }
                    if (powerPressTimestamps.size >= 3) {
                        powerPressTimestamps.clear()
                        emergencyStop()
                    }
                }
                "android.media.VOLUME_CHANGED_ACTION" -> {
                    volumePressTimestamps.add(now)
                    volumePressTimestamps.removeAll { now - it > 1800L }
                    if (volumePressTimestamps.size >= 4) {
                        volumePressTimestamps.clear()
                        emergencyStop()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        createNotificationChannel()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(this, hardwareShortcutReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                emergencyStop()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> {
                overlayView?.invalidate()
                return START_STICKY
            }
            ACTION_START, null -> {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, "Aktifkan izin Overlay dulu", Toast.LENGTH_SHORT).show()
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundWithNotif()
                scheduleOrShow()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotif() {
        val stopIntent = Intent(this, PixelOverlayService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this, 1, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PixelGhost Prank Aktif")
            .setContentText("Tekan STOP untuk mematikan overlay seketika")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "  STOP PRANK  ", stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun scheduleOrShow() {
        val settings = PrankStateRepository.settings.value
        handler.removeCallbacks(delayedStartRunnable)
        unregisterShake()

        if (settings.shakeToTrigger) {
            PrankStateRepository.setWaitingTrigger(true)
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (accel != null) {
                sensorManager?.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
                Toast.makeText(this, "Goyang HP untuk memunculkan cacat layar", Toast.LENGTH_SHORT).show()
            }
        } else if (settings.delaySeconds > 0) {
            PrankStateRepository.setWaitingTrigger(true)
            Toast.makeText(this, "Cacat muncul dalam ${settings.delaySeconds} detik", Toast.LENGTH_SHORT).show()
            handler.postDelayed(delayedStartRunnable, settings.delaySeconds * 1000L)
        } else {
            showOverlayNow()
        }
    }

    private fun showOverlayNow() {
        if (overlayView != null) return
        PrankStateRepository.setWaitingTrigger(false)
        PrankStateRepository.setPrankActive(true)
        unregisterShake()

        val view = OverlayCanvasView(this)
        // PENTING: Tidak memakai FLAG_NOT_TOUCHABLE agar area cacat bisa memblokir sentuhan
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        overlayView = view
        windowManager.addView(view, params)
        vibrateBrief()

        // Auto-stop timer
        val autoStopMin = PrankStateRepository.settings.value.autoStopMinutes
        handler.removeCallbacks(autoStopRunnable)
        if (autoStopMin > 0) {
            handler.postDelayed(autoStopRunnable, autoStopMin * 60_000L)
        }
    }

    private fun emergencyStop() {
        handler.removeCallbacks(delayedStartRunnable)
        handler.removeCallbacks(autoStopRunnable)
        unregisterShake()

        overlayView?.let {
            it.stopAnimation()
            runCatching { windowManager.removeViewImmediate(it) }
        }
        overlayView = null
        PrankStateRepository.setPrankActive(false)
        Toast.makeText(applicationContext, "Prank Dimatikan", Toast.LENGTH_SHORT).show()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun vibrateBrief() {
        val vib = getSystemService(VIBRATOR_SERVICE) as? Vibrator ?: return
        vib.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun unregisterShake() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || overlayView != null) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (gForce > 2.3f) {
            showOverlayNow()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(hardwareShortcutReceiver) }
        unregisterShake()
        overlayView?.let {
            it.stopAnimation()
            runCatching { windowManager.removeViewImmediate(it) }
        }
        overlayView = null
        PrankStateRepository.setPrankActive(false)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "PixelGhost Overlay Service",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi darurat untuk mematikan PixelGhost Prank"
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private inner class OverlayCanvasView(context: Context) : View(context) {
        private val animHandler = Handler(Looper.getMainLooper())
        private var running = true

        private val ticker = object : Runnable {
            override fun run() {
                if (!running) return
                val hasFlicker = PrankStateRepository.activeEffect.value.defects.any { it.flickerEnabled }
                if (hasFlicker) invalidate()
                animHandler.postDelayed(this, 60L)
            }
        }

        init {
            // Software layer memastikan BlurMaskFilter tampil konsisten di semua GPU HP
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            animHandler.post(ticker)
        }

        fun stopAnimation() {
            running = false
            animHandler.removeCallbacks(ticker)
        }

        override fun onTouchEvent(event: MotionEvent?): Boolean {
            // Mengkonsumsi sentuhan agar layar terasa tidak responsif seperti kerusakan LCD asli
            return true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val dm = resources.displayMetrics
            IpsDefectRenderer.render(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                effect = PrankStateRepository.activeEffect.value,
                densityDpi = dm.densityDpi,
                calibrationScale = PrankStateRepository.settings.value.calibrationScale,
                nowMs = System.currentTimeMillis()
            )
        }
    }
}
