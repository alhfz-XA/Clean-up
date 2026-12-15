package com.pixelghost.prank

import android.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class DefectType(val label: String) {
    DEAD_PIXEL("Dead Pixel"),
    STUCK_PIXEL("Stuck Pixel"),
    HOT_PIXEL("Hot Pixel"),
    DEAD_CLUSTER("Dead Cluster"),
    VERTICAL_LINE("Garis Vertikal"),
    HORIZONTAL_LINE("Garis Horizontal")
}

enum class FlickerSpeed(val label: String, val intervalMs: Long) {
    SLOW("Lambat", 420L),
    MEDIUM("Sedang", 160L),
    FAST("Cepat", 65L)
}

enum class FlickerPattern(val label: String) {
    REGULAR("Teratur"),
    RANDOM("Acak")
}

enum class BrushShape(val label: String) {
    SOFT_ROUND("Bulat Blur"),
    SHARP_SQUARE("Kotak Tajam")
}

enum class GhostTemplate(val label: String) {
    STATUS_BAR("Status Bar"),
    KEYBOARD("Keyboard"),
    YOUTUBE_LOGO("Logo YouTube")
}

data class PixelDefect(
    val id: String = UUID.randomUUID().toString(),
    val type: DefectType,
    val xPercent: Float,
    val yPercent: Float,
    val sizeDp: Float = 2f,
    val colorInt: Int = Color.BLACK,
    val opacity: Float = 1.0f,
    val fullLength: Boolean = true,
    val lengthPercent: Float = 1.0f,
    val flickerEnabled: Boolean = false,
    val flickerSpeed: FlickerSpeed = FlickerSpeed.MEDIUM,
    val flickerPattern: FlickerPattern = FlickerPattern.RANDOM,
    val clusterSeed: Int = (1..9999).random()
)

data class StrokePoint(val xPercent: Float, val yPercent: Float)

data class BurnInStroke(
    val points: List<StrokePoint>,
    val sizeDp: Float,
    val opacity: Float,
    val colorInt: Int,
    val shape: BrushShape,
    val isEraser: Boolean = false
)

data class PrankEffectConfig(
    val id: String,
    val name: String,
    val defects: List<PixelDefect> = emptyList(),
    val burnInStrokes: List<BurnInStroke> = emptyList(),
    val ghostTemplates: Set<GhostTemplate> = emptySet(),
    val ghostOpacity: Float = 0.22f,
    val ghostColorInt: Int = Color.parseColor("#0A0A0A"),
    val isCustom: Boolean = false
)

data class PrankSettings(
    val delaySeconds: Int = 0,
    val shakeToTrigger: Boolean = false,
    val autoStopMinutes: Int = 10,
    val calibrationScale: Float = 1.0f
)

object PresetLibrary {
    val defaultPresets: List<PrankEffectConfig> = listOf(
        PrankEffectConfig(
            id = "dead_center",
            name = "1 Dead Pixel Tengah",
            defects = listOf(
                PixelDefect(
                    type = DefectType.DEAD_PIXEL,
                    xPercent = 0.5f,
                    yPercent = 0.48f,
                    sizeDp = 2.5f,
                    colorInt = Color.BLACK
                )
            )
        ),
        PrankEffectConfig(
            id = "green_line",
            name = "Green Line",
            defects = listOf(
                PixelDefect(
                    type = DefectType.VERTICAL_LINE,
                    xPercent = 0.72f,
                    yPercent = 0f,
                    sizeDp = 1.5f,
                    colorInt = Color.parseColor("#00FF00"),
                    fullLength = true
                )
            )
        ),
        PrankEffectConfig(
            id = "vline_right",
            name = "Garis Vertikal Kanan",
            defects = listOf(
                PixelDefect(
                    type = DefectType.VERTICAL_LINE,
                    xPercent = 0.82f,
                    yPercent = 0f,
                    sizeDp = 1.5f,
                    colorInt = Color.parseColor("#00FF00"),
                    fullLength = true
                ),
                PixelDefect(
                    type = DefectType.VERTICAL_LINE,
                    xPercent = 0.835f,
                    yPercent = 0f,
                    sizeDp = 1f,
                    colorInt = Color.BLACK,
                    fullLength = true,
                    flickerEnabled = true,
                    flickerSpeed = FlickerSpeed.FAST
                )
            )
        ),
        PrankEffectConfig(
            id = "cluster_corner",
            name = "Cluster Pixel Pojok",
            defects = listOf(
                PixelDefect(
                    type = DefectType.DEAD_CLUSTER,
                    xPercent = 0.84f,
                    yPercent = 0.14f,
                    sizeDp = 2.5f,
                    colorInt = Color.BLACK,
                    clusterSeed = 777
                ),
                PixelDefect(
                    type = DefectType.STUCK_PIXEL,
                    xPercent = 0.80f,
                    yPercent = 0.16f,
                    sizeDp = 2f,
                    colorInt = Color.RED
                )
            )
        ),
        PrankEffectConfig(
            id = "burnin_statusbar",
            name = "Burn-In Status Bar",
            ghostTemplates = setOf(GhostTemplate.STATUS_BAR),
            ghostOpacity = 0.28f,
            ghostColorInt = Color.parseColor("#080808")
        ),
        PrankEffectConfig(
            id = "burnin_keyboard",
            name = "Burn-In Keyboard",
            ghostTemplates = setOf(GhostTemplate.KEYBOARD),
            ghostOpacity = 0.25f,
            ghostColorInt = Color.parseColor("#0A0A0A")
        ),
        PrankEffectConfig(
            id = "multi_ips",
            name = "Garis + Ghost YouTube",
            defects = listOf(
                PixelDefect(
                    type = DefectType.HORIZONTAL_LINE,
                    xPercent = 0f,
                    yPercent = 0.34f,
                    sizeDp = 1.2f,
                    colorInt = Color.WHITE,
                    opacity = 0.9f,
                    flickerEnabled = true,
                    flickerSpeed = FlickerSpeed.MEDIUM
                ),
                PixelDefect(
                    type = DefectType.HOT_PIXEL,
                    xPercent = 0.28f,
                    yPercent = 0.62f,
                    sizeDp = 2f,
                    colorInt = Color.WHITE
                )
            ),
            ghostTemplates = setOf(GhostTemplate.YOUTUBE_LOGO),
            ghostOpacity = 0.22f,
            ghostColorInt = Color.WHITE
        )
    )
}

object PrankStateRepository {
    private val _isPrankActive = MutableStateFlow(false)
    val isPrankActive: StateFlow<Boolean> = _isPrankActive.asStateFlow()

    private val _isWaitingTrigger = MutableStateFlow(false)
    val isWaitingTrigger: StateFlow<Boolean> = _isWaitingTrigger.asStateFlow()

    private val _customPresets = MutableStateFlow<List<PrankEffectConfig>>(emptyList())
    val customPresets: StateFlow<List<PrankEffectConfig>> = _customPresets.asStateFlow()

    private val _activeEffect = MutableStateFlow(PresetLibrary.defaultPresets[1])
    val activeEffect: StateFlow<PrankEffectConfig> = _activeEffect.asStateFlow()

    private val _settings = MutableStateFlow(PrankSettings())
    val settings: StateFlow<PrankSettings> = _settings.asStateFlow()

    fun setPrankActive(active: Boolean) {
        _isPrankActive.value = active
        if (!active) _isWaitingTrigger.value = false
    }

    fun setWaitingTrigger(waiting: Boolean) {
        _isWaitingTrigger.value = waiting
    }

    fun updateActiveEffect(effect: PrankEffectConfig) {
        _activeEffect.value = effect
        if (effect.isCustom) {
            _customPresets.value = _customPresets.value.map {
                if (it.id == effect.id) effect else it
            }
        }
    }

    fun selectPresetAndAutoSave(preset: PrankEffectConfig) {
        _activeEffect.value = preset.copy(
            defects = preset.defects.map { it.copy(id = UUID.randomUUID().toString()) },
            burnInStrokes = preset.burnInStrokes.toList(),
            ghostTemplates = preset.ghostTemplates.toSet()
        )
    }

    fun saveAsNewPreset(name: String, source: PrankEffectConfig): PrankEffectConfig {
        val cleanName = name.trim().ifEmpty { "Preset Kustom ${_customPresets.value.size + 1}" }
        val newPreset = source.copy(
            id = "custom_${UUID.randomUUID()}",
            name = cleanName,
            defects = source.defects.map { it.copy(id = UUID.randomUUID().toString()) },
            burnInStrokes = source.burnInStrokes.toList(),
            ghostTemplates = source.ghostTemplates.toSet(),
            isCustom = true
        )
        _customPresets.value = listOf(newPreset) + _customPresets.value
        _activeEffect.value = newPreset
        return newPreset
    }

    fun updateSettings(settings: PrankSettings) {
        _settings.value = settings
    }
}
