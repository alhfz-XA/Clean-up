package com.pixelghost.prank

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat

private enum class AppScreen {
    HOME,
    PRESETS,
    STUDIO,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Opsional: notifikasi membantu layanan overlay tetap stabil */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        setContent {
            val colorScheme = darkColorScheme(
                primary = NeonGreen,
                background = BgMain,
                surface = BgCard,
                onPrimary = BgMain,
                onBackground = PureWhite,
                onSurface = PureWhite
            )

            MaterialTheme(colorScheme = colorScheme) {
                var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
                val activeEffect by PrankStateRepository.activeEffect.collectAsState()
                val settings by PrankStateRepository.settings.collectAsState()
                val isOverlayActive by PrankStateRepository.isOverlayActive.collectAsState()
                val isWaitingTrigger by PrankStateRepository.isWaitingTrigger.collectAsState()

                BackHandler(enabled = currentScreen != AppScreen.HOME) {
                    currentScreen = when (currentScreen) {
                        AppScreen.STUDIO -> AppScreen.PRESETS
                        AppScreen.PRESETS, AppScreen.SETTINGS -> AppScreen.HOME
                        AppScreen.HOME -> AppScreen.HOME
                    }
                }

                when (currentScreen) {
                    AppScreen.HOME -> {
                        HomeScreen(
                            activeEffect = activeEffect,
                            isOverlayActive = isOverlayActive,
                            isWaitingTrigger = isWaitingTrigger,
                            onTogglePrank = { toggleOverlayService() },
                            onOpenPresets = { currentScreen = AppScreen.PRESETS },
                            onOpenSettings = { currentScreen = AppScreen.SETTINGS }
                        )
                    }

                    AppScreen.PRESETS -> {
                        PresetsScreen(
                            currentEffect = activeEffect,
                            onBack = { currentScreen = AppScreen.HOME },
                            onOpenStudio = { currentScreen = AppScreen.STUDIO },
                            onApplyPreset = { chosen ->
                                PrankStateRepository.selectPresetAndAutoSave(chosen)
                                currentScreen = AppScreen.HOME
                            }
                        )
                    }

                    AppScreen.STUDIO -> {
                        EffectsStudioScreen(
                            initialEffect = activeEffect,
                            onBack = { currentScreen = AppScreen.PRESETS },
                            onSaveAndApply = { edited ->
                                PrankStateRepository.updateActiveEffect(edited)
                                currentScreen = AppScreen.HOME
                            }
                        )
                    }

                    AppScreen.SETTINGS -> {
                        SettingsScreen(
                            settings = settings,
                            onUpdateSettings = { PrankStateRepository.updateSettings(it) },
                            onBack = { currentScreen = AppScreen.HOME }
                        )
                    }
                }
            }
        }
    }

    private fun toggleOverlayService() {
        val isRunning = PrankStateRepository.isOverlayActive.value || PrankStateRepository.isWaitingTrigger.value
        if (isRunning) {
            stopService(Intent(this, PixelOverlayService::class.java))
            PrankStateRepository.setOverlayActive(false)
            PrankStateRepository.setWaitingTrigger(false)
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izinkan 'Tampilkan di atas aplikasi lain' dulu", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        val serviceIntent = Intent(this, PixelOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
