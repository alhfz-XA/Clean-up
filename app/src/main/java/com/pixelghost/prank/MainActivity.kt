package com.pixelghost.prank

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val sensitivityHandler = Handler(Looper.getMainLooper())
    private var lastDispatchedMoveMs = 0L

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val isActive by PrankStateRepository.isPrankActive.collectAsState()
            val isWaiting by PrankStateRepository.isWaitingTrigger.collectAsState()
            val activeEffect by PrankStateRepository.activeEffect.collectAsState()
            val settings by PrankStateRepository.settings.collectAsState()

            var currentScreen by remember { mutableStateOf("home") }

            when (currentScreen) {
                "home" -> HomeScreen(
                    isActive = isActive,
                    isWaiting = isWaiting,
                    activeEffect = activeEffect,
                    onTogglePower = {
                        if (isActive || isWaiting) {
                            PixelOverlayService.stopPrank(this)
                        } else {
                            if (!Settings.canDrawOverlays(this)) {
                                Toast.makeText(this, "Izinkan 'Tampil di atas aplikasi lain' dulu", Toast.LENGTH_LONG).show()
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                startActivity(intent)
                            } else {
                                PixelOverlayService.startPrank(this)
                            }
                        }
                    },
                    onOpenPresets = { currentScreen = "presets" },
                    onOpenSettings = { currentScreen = "settings" }
                )

                "presets" -> PresetsScreen(
                    currentEffect = activeEffect,
                    onBack = { currentScreen = "home" },
                    onOpenStudio = { currentScreen = "studio" },
                    onApplyPreset = { chosen ->
                        PrankStateRepository.updateActiveEffect(chosen)
                        currentScreen = "home"
                    }
                )

                "studio" -> EffectsStudioScreen(
                    initialEffect = activeEffect,
                    onBack = { currentScreen = "presets" },
                    onSaveAndApply = { custom ->
                        PrankStateRepository.updateActiveEffect(custom)
                        currentScreen = "home"
                    }
                )

                "settings" -> SettingsScreen(
                    settings = settings,
                    onUpdateSettings = { PrankStateRepository.updateSettings(it) },
                    onBack = { currentScreen = "home" }
                )
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // Saat prank aktif, kurangi sensitivitas gerakan geser (throttle 24ms) tanpa memblokir klik/sentuhan
        if (PrankStateRepository.isPrankActive.value && ev.actionMasked == MotionEvent.ACTION_MOVE) {
            val now = System.currentTimeMillis()
            if (now - lastDispatchedMoveMs < 24L) {
                return true
            }
            lastDispatchedMoveMs = now
            sensitivityHandler.postDelayed({ super.dispatchTouchEvent(ev) }, 12L)
            return true
        }
        return super.dispatchTouchEvent(ev)
    }
}
