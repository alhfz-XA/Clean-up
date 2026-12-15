package com.pixelghost.prank

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val BgMain = Color(0xFF0A0A0A)
val BgCard = Color(0xFF080808)
val NeonGreen = Color(0xFF39FF78)
val PureWhite = Color(0xFFFFFFFF)
val SubtleBorder = Color(0x33FFFFFF)

enum class DefectType(val label: String) {
    DEAD_PIXEL("Dead Pixel"),
    STUCK_PIXEL("Stuck Pixel"),
    VERTICAL_LINE("Garis Vertikal"),
    HORIZONTAL_LINE("Garis Horizontal"),
    PIXEL_CLUSTER("Kluster Pixel")
}

enum class FlickerSpeed(val label: String, val intervalMs: Long) {
    SLOW("Pelan", 900L),
    MEDIUM("Sedang", 350L),
    FAST("Cepat", 120L)
}

enum class FlickerPattern(val label: String) {
    REGULAR("Teratur"),
    RANDOM("Acak")
}

enum class BrushShape(val label: String) {
    SOFT_ROUND("Blur"),
    SHARP_SQUARE("Tajam")
}

enum class GhostTemplate(val label: String) {
    STATUS_BAR("Status Bar"),
    NAV_BAR("Nav Bar"),
    KEYBOARD("Keyboard")
}

data class StrokePoint(
    val xPercent: Float,
    val yPercent: Float
)

data class BurnInStroke(
    val points: List<StrokePoint>,
    val sizeDp: Float,
    val opacity: Float,
    val colorInt: Int,
    val shape: BrushShape = BrushShape.SOFT_ROUND,
    val isEraser: Boolean = false
)

data class PixelDefect(
    val type: DefectType,
    val xPercent: Float,
    val yPercent: Float,
    val sizeDp: Float,
    val colorInt: Int,
    val opacity: Float = 1f,
    val fullLength: Boolean = true,
    val lengthPercent: Float = 1f,
    val flickerEnabled: Boolean = false,
    val flickerSpeed: FlickerSpeed = FlickerSpeed.MEDIUM,
    val flickerPattern: FlickerPattern = FlickerPattern.RANDOM,
    val clusterSeed: Int = 1
)

data class PrankEffectConfig(
    val id: String,
    val name: String,
    val defects: List<PixelDefect> = emptyList(),
    val burnInStrokes: List<BurnInStroke> = emptyList(),
    val ghostTemplates: Set<GhostTemplate> = emptySet(),
    val ghostOpacity: Float = 0.18f,
    val ghostColorInt: Int = AndroidColor.WHITE,
    val isCustom: Boolean = false
)

data class PrankSettings(
    val delaySeconds: Int = 0,
    val shakeToTrigger: Boolean = false,
    val autoStopMinutes: Int = 0,
    val calibrationScale: Float = 1f
)

object PresetLibrary {
    val defaultPresets: List<PrankEffectConfig> = listOf(
        PrankEffectConfig(
            id = "green_line_classic",
            name = "Green Line IPS",
            defects = listOf(
                PixelDefect(
                    type = DefectType.VERTICAL_LINE,
                    xPercent = 0.72f,
                    yPercent = 0.5f,
                    sizeDp = 2f,
                    colorInt = AndroidColor.GREEN,
                    opacity = 0.95f,
                    fullLength = true
                )
            )
        ),
        PrankEffectConfig(
            id = "dead_pixel_cluster",
            name = "Dead Pixel Pojok",
            defects = listOf(
                PixelDefect(
                    type = DefectType.PIXEL_CLUSTER,
                    xPercent = 0.82f,
                    yPercent = 0.18f,
                    sizeDp = 6f,
                    colorInt = AndroidColor.BLACK,
                    opacity = 1f,
                    clusterSeed = 404
                )
            )
        ),
        PrankEffectConfig(
            id = "ghost_navbar",
            name = "Ghosting NavBar",
            ghostTemplates = setOf(GhostTemplate.STATUS_BAR, GhostTemplate.NAV_BAR),
            ghostOpacity = 0.24f,
            ghostColorInt = AndroidColor.WHITE
        ),
        PrankEffectConfig(
            id = "rgb_stuck",
            name = "Stuck Pixel RGB",
            defects = listOf(
                PixelDefect(
                    type = DefectType.STUCK_PIXEL,
                    xPercent = 0.35f,
                    yPercent = 0.42f,
                    sizeDp = 3f,
                    colorInt = AndroidColor.RED,
                    opacity = 1f,
                    flickerEnabled = true,
                    flickerSpeed = FlickerSpeed.MEDIUM
                ),
                PixelDefect(
                    type = DefectType.STUCK_PIXEL,
                    xPercent = 0.61f,
                    yPercent = 0.58f,
                    sizeDp = 3f,
                    colorInt = AndroidColor.BLUE,
                    opacity = 1f
                )
            )
        )
    )
}

object PrankStateRepository {
    private val _activeEffect = MutableStateFlow(PresetLibrary.defaultPresets.first())
    val activeEffect: StateFlow<PrankEffectConfig> = _activeEffect.asStateFlow()

    private val _customPresets = MutableStateFlow<List<PrankEffectConfig>>(emptyList())
    val customPresets: StateFlow<List<PrankEffectConfig>> = _customPresets.asStateFlow()

    private val _settings = MutableStateFlow(PrankSettings())
    val settings: StateFlow<PrankSettings> = _settings.asStateFlow()

    private val _isOverlayActive = MutableStateFlow(false)
    val isOverlayActive: StateFlow<Boolean> = _isOverlayActive.asStateFlow()

    private val _isWaitingTrigger = MutableStateFlow(false)
    val isWaitingTrigger: StateFlow<Boolean> = _isWaitingTrigger.asStateFlow()

    fun updateActiveEffect(effect: PrankEffectConfig) {
        _activeEffect.value = effect
        if (effect.isCustom) {
            val current = _customPresets.value
            val idx = current.indexOfFirst { it.id == effect.id }
            if (idx >= 0) {
                val updated = current.toMutableList()
                updated[idx] = effect
                _customPresets.value = updated
            }
        }
    }

    fun selectPresetAndAutoSave(effect: PrankEffectConfig) {
        updateActiveEffect(effect)
    }

    fun saveAsNewPreset(rawName: String, baseEffect: PrankEffectConfig): PrankEffectConfig {
        val cleanName = rawName.trim().ifEmpty { "Custom #${_customPresets.value.size + 1}" }
        val newPreset = baseEffect.copy(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            isCustom = true
        )
        _customPresets.value = listOf(newPreset) + _customPresets.value
        _activeEffect.value = newPreset
        return newPreset
    }

    fun updateSettings(newSettings: PrankSettings) {
        _settings.value = newSettings
    }

    fun setOverlayActive(active: Boolean) {
        _isOverlayActive.value = active
    }

    fun setWaitingTrigger(waiting: Boolean) {
        _isWaitingTrigger.value = waiting
    }
}
