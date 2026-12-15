package com.pixelghost.prank

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

val BgMain = Color(0xFF0A0A0A)
val BgCard = Color(0xFF080808)
val NeonGreen = Color(0xFF39FF78)
val PureWhite = Color(0xFFFFFFFF)
val SubtleBorder = Color(0x33FFFFFF)

enum class DefectType(val label: String, val shortLabel: String) {
    DEAD_PIXEL("Dead Pixel", "Dead Pixel"),
    STUCK_PIXEL("Stuck Pixel", "Stuck Pixel"),
    VERTICAL_LINE("Garis Vertikal", "Line V"),
    HORIZONTAL_LINE("Garis Horizontal", "Line H"),
    PIXEL_CLUSTER("Kluster Pixel", "Cluster")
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

enum class AppIconShape(val label: String) {
    CIRCLE("Lingkaran"),
    ROUNDED_SQUARE("Kotak Tumpul"),
    SQUIRCLE("Squircle")
}

enum class DisguisePreset(
    val id: String,
    val label: String,
    val aliasClassName: String
) {
    DEFAULT("default", "PixelGhost (Asli)", "com.pixelghost.prank.MainActivity"),
    CALCULATOR("calculator", "Kalkulator", "com.pixelghost.prank.AliasCalculator"),
    NOTES("notes", "Catatan", "com.pixelghost.prank.AliasNotes"),
    UPDATER("updater", "Update Sistem", "com.pixelghost.prank.AliasUpdater")
}

data class AppBrandingConfig(
    val appName: String = "PixelGhost",
    val presetId: String = DisguisePreset.DEFAULT.id,
    val iconShape: AppIconShape = AppIconShape.SQUIRCLE,
    val customIconUri: String? = null
)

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
    val id: String = UUID.randomUUID().toString(),
    val type: DefectType,
    val xPercent: Float,
    val yPercent: Float,
    val sizeDp: Float,
    val colorInt: Int,
    val opacity: Float = 1f,
    val fullLength: Boolean = true,
    val lengthPercent: Float = 1f,
    val flickerEnabled: Boolean = false,
    val blinkIntensity: Float = 0f,
    val flickerSpeed: FlickerSpeed = FlickerSpeed.MEDIUM,
    val flickerPattern: FlickerPattern = FlickerPattern.REGULAR,
    val isRgbSubpixel: Boolean = false,
    val clusterSeed: Int = 1
)

fun PixelDefect.supportsRgbMode(): Boolean {
    return type == DefectType.DEAD_PIXEL ||
        type == DefectType.STUCK_PIXEL ||
        type == DefectType.PIXEL_CLUSTER
}

fun PixelDefect.effectiveBlinkIntervalMs(): Long {
    val intensity = if (blinkIntensity > 0f) blinkIntensity else if (flickerEnabled) 0.5f else 0f
    if (intensity <= 0f) return 0L
    // 0.01 -> ~1400ms (pelan), 1.0 -> ~60ms (sangat cepat)
    return ((1.04f - intensity.coerceIn(0.01f, 1f)) * 1350L).toLong().coerceIn(60L, 1400L)
}

fun List<PixelDefect>.displayLabelFor(index: Int): String {
    if (index !in indices) return "Item ${index + 1}"
    val target = this[index]
    var countSameType = 0
    for (i in 0..index) {
        if (this[i].type == target.type) countSameType++
    }
    return "${target.type.shortLabel} $countSameType"
}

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
                    sizeDp = 4f,
                    colorInt = AndroidColor.RED,
                    opacity = 1f,
                    flickerEnabled = true,
                    blinkIntensity = 0.55f,
                    isRgbSubpixel = true
                ),
                PixelDefect(
                    type = DefectType.STUCK_PIXEL,
                    xPercent = 0.61f,
                    yPercent = 0.58f,
                    sizeDp = 4f,
                    colorInt = AndroidColor.BLUE,
                    opacity = 1f,
                    isRgbSubpixel = true
                )
            )
        )
    )
}

object PrankStateRepository {
    private var prefs: SharedPreferences? = null

    private val _activeEffect = MutableStateFlow(PresetLibrary.defaultPresets.first())
    val activeEffect: StateFlow<PrankEffectConfig> = _activeEffect.asStateFlow()

    private val _customPresets = MutableStateFlow<List<PrankEffectConfig>>(emptyList())
    val customPresets: StateFlow<List<PrankEffectConfig>> = _customPresets.asStateFlow()

    private val _recentColors = MutableStateFlow(
        listOf(
            AndroidColor.BLACK,
            AndroidColor.WHITE,
            AndroidColor.RED,
            AndroidColor.GREEN,
            AndroidColor.BLUE,
            AndroidColor.MAGENTA
        )
    )
    val recentColors: StateFlow<List<Int>> = _recentColors.asStateFlow()

    private val _branding = MutableStateFlow(AppBrandingConfig())
    val branding: StateFlow<AppBrandingConfig> = _branding.asStateFlow()

    private val _settings = MutableStateFlow(PrankSettings())
    val settings: StateFlow<PrankSettings> = _settings.asStateFlow()

    private val _isOverlayActive = MutableStateFlow(false)
    val isOverlayActive: StateFlow<Boolean> = _isOverlayActive.asStateFlow()

    private val _isWaitingTrigger = MutableStateFlow(false)
    val isWaitingTrigger: StateFlow<Boolean> = _isWaitingTrigger.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences("pixelghost_prefs", Context.MODE_PRIVATE)
        prefs = sp
        loadPersistedState(sp)
    }

    fun updateActiveEffect(effect: PrankEffectConfig) {
        _activeEffect.value = effect
        if (effect.isCustom) {
            val current = _customPresets.value
            val idx = current.indexOfFirst { it.id == effect.id }
            if (idx >= 0) {
                val updated = current.toMutableList()
                updated[idx] = effect
                _customPresets.value = updated
                saveCustomPresetsToPrefs()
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
        saveCustomPresetsToPrefs()
        return newPreset
    }

    fun deleteCustomPreset(presetId: String) {
        val updated = _customPresets.value.filterNot { it.id == presetId }
        _customPresets.value = updated
        if (_activeEffect.value.id == presetId) {
            _activeEffect.value = PresetLibrary.defaultPresets.first()
        }
        saveCustomPresetsToPrefs()
    }

    fun addRecentColor(colorInt: Int) {
        val current = _recentColors.value.toMutableList()
        current.remove(colorInt)
        current.add(0, colorInt)
        val trimmed = current.take(8)
        _recentColors.value = trimmed
        prefs?.edit()?.putString("recent_colors", trimmed.joinToString(","))?.apply()
    }

    fun updateBranding(newBranding: AppBrandingConfig) {
        _branding.value = newBranding
        prefs?.edit()
            ?.putString("brand_name", newBranding.appName)
            ?.putString("brand_preset", newBranding.presetId)
            ?.putString("brand_shape", newBranding.iconShape.name)
            ?.putString("brand_uri", newBranding.customIconUri)
            ?.apply()
    }

    fun applyLauncherBranding(context: Context, config: AppBrandingConfig) {
        updateBranding(config)
        val pm = context.packageManager
        val pkg = context.packageName
        val chosenPreset = DisguisePreset.entries.find { it.id == config.presetId } ?: DisguisePreset.DEFAULT

        // 1. Ganti ikon & nama launcher lewat activity-alias
        for (preset in DisguisePreset.entries) {
            val state = if (preset == chosenPreset) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, preset.aliasClassName),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
            }
        }

        // 2. Jika pakai foto kustom / bentuk / nama kustom, buat shortcut di Home Screen
        if (!config.customIconUri.isNullOrBlank() || config.appName.trim() != chosenPreset.label) {
            createShapedHomeShortcut(context, config, chosenPreset)
        } else {
            Toast.makeText(context, "Ikon & nama launcher diubah ke ${chosenPreset.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createShapedHomeShortcut(
        context: Context,
        config: AppBrandingConfig,
        fallbackPreset: DisguisePreset
    ) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(context, "Launcher HP tidak mendukung shortcut kustom", Toast.LENGTH_SHORT).show()
            return
        }
        val size = 192
        val rawBmp: Bitmap = try {
            if (!config.customIconUri.isNullOrBlank()) {
                context.contentResolver.openInputStream(Uri.parse(config.customIconUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: createFallbackIconBitmap(size)
            } else {
                createFallbackIconBitmap(size)
            }
        } catch (_: Exception) {
            createFallbackIconBitmap(size)
        }

        val scaled = Bitmap.createScaledBitmap(rawBmp, size, size, true)
        val shapedBmp = applyIconShapeMask(scaled, config.iconShape)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
        }
        val label = config.appName.trim().ifEmpty { fallbackPreset.label }
        val shortcut = ShortcutInfoCompat.Builder(context, "custom_brand_${System.currentTimeMillis()}")
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(IconCompat.createWithBitmap(shapedBmp))
            .setIntent(launchIntent)
            .build()

        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        Toast.makeText(context, "Konfirmasi penambahan ikon '$label' di layar utama", Toast.LENGTH_LONG).show()
    }

    private fun createFallbackIconBitmap(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(AndroidColor.parseColor("#0A0A0A"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#39FF78")
            strokeWidth = size * 0.06f
        }
        c.drawLine(size * 0.65f, 0f, size * 0.65f, size.toFloat(), p)
        return bmp
    }

    private fun applyIconShapeMask(src: Bitmap, shape: AppIconShape): Bitmap {
        val w = src.width
        val h = src.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())

        when (shape) {
            AppIconShape.CIRCLE -> canvas.drawOval(rect, paint)
            AppIconShape.ROUNDED_SQUARE -> canvas.drawRoundRect(rect, w * 0.22f, h * 0.22f, paint)
            AppIconShape.SQUIRCLE -> {
                val path = Path()
                val r = w * 0.36f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
                canvas.drawPath(path, paint)
            }
        }
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return output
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

    private fun saveCustomPresetsToPrefs() {
        val arr = JSONArray()
        for (preset in _customPresets.value) {
            val obj = JSONObject()
            obj.put("id", preset.id)
            obj.put("name", preset.name)
            obj.put("ghostOpacity", preset.ghostOpacity.toDouble())
            obj.put("ghostColorInt", preset.ghostColorInt)

            val ghosts = JSONArray()
            preset.ghostTemplates.forEach { ghosts.put(it.name) }
            obj.put("ghosts", ghosts)

            val defectsArr = JSONArray()
            for (d in preset.defects) {
                val dObj = JSONObject()
                dObj.put("id", d.id)
                dObj.put("type", d.type.name)
                dObj.put("x", d.xPercent.toDouble())
                dObj.put("y", d.yPercent.toDouble())
                dObj.put("size", d.sizeDp.toDouble())
                dObj.put("color", d.colorInt)
                dObj.put("opacity", d.opacity.toDouble())
                dObj.put("fullLength", d.fullLength)
                dObj.put("lengthPercent", d.lengthPercent.toDouble())
                dObj.put("flickerEnabled", d.flickerEnabled)
                dObj.put("blinkIntensity", d.blinkIntensity.toDouble())
                dObj.put("pattern", d.flickerPattern.name)
                dObj.put("rgb", d.isRgbSubpixel)
                dObj.put("seed", d.clusterSeed)
                defectsArr.put(dObj)
            }
            obj.put("defects", defectsArr)

            val strokesArr = JSONArray()
            for (s in preset.burnInStrokes) {
                val sObj = JSONObject()
                sObj.put("size", s.sizeDp.toDouble())
                sObj.put("opacity", s.opacity.toDouble())
                sObj.put("color", s.colorInt)
                sObj.put("shape", s.shape.name)
                sObj.put("eraser", s.isEraser)
                val pts = JSONArray()
                for (pt in s.points) {
                    val pObj = JSONObject()
                    pObj.put("x", pt.xPercent.toDouble())
                    pObj.put("y", pt.yPercent.toDouble())
                    pts.put(pObj)
                }
                sObj.put("points", pts)
                strokesArr.put(sObj)
            }
            obj.put("strokes", strokesArr)
            arr.put(obj)
        }
        prefs?.edit()?.putString("custom_presets_json", arr.toString())?.apply()
    }

    private fun loadPersistedState(sp: SharedPreferences) {
        val brandName = sp.getString("brand_name", "PixelGhost") ?: "PixelGhost"
        val brandPreset = sp.getString("brand_preset", DisguisePreset.DEFAULT.id) ?: DisguisePreset.DEFAULT.id
        val brandShape = runCatching {
            AppIconShape.valueOf(sp.getString("brand_shape", AppIconShape.SQUIRCLE.name) ?: AppIconShape.SQUIRCLE.name)
        }.getOrDefault(AppIconShape.SQUIRCLE)
        val brandUri = sp.getString("brand_uri", null)
        _branding.value = AppBrandingConfig(brandName, brandPreset, brandShape, brandUri)

        val recentStr = sp.getString("recent_colors", null)
        if (!recentStr.isNullOrBlank()) {
            val parsed = recentStr.split(",").mapNotNull { it.toIntOrNull() }
            if (parsed.isNotEmpty()) _recentColors.value = parsed
        }

        val jsonStr = sp.getString("custom_presets_json", null) ?: return
        try {
            val arr = JSONArray(jsonStr)
            val loaded = mutableListOf<PrankEffectConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val ghostsSet = mutableSetOf<GhostTemplate>()
                val ghostsArr = obj.optJSONArray("ghosts")
                if (ghostsArr != null) {
                    for (g in 0 until ghostsArr.length()) {
                        runCatching { GhostTemplate.valueOf(ghostsArr.getString(g)) }.getOrNull()?.let { ghostsSet.add(it) }
                    }
                }
                val defectsList = mutableListOf<PixelDefect>()
                val defectsArr = obj.optJSONArray("defects")
                if (defectsArr != null) {
                    for (d in 0 until defectsArr.length()) {
                        val dObj = defectsArr.getJSONObject(d)
                        val type = runCatching { DefectType.valueOf(dObj.getString("type")) }.getOrDefault(DefectType.DEAD_PIXEL)
                        val pattern = runCatching {
                            FlickerPattern.valueOf(dObj.optString("pattern", "REGULAR"))
                        }.getOrDefault(FlickerPattern.REGULAR)
                        defectsList.add(
                            PixelDefect(
                                id = dObj.optString("id", UUID.randomUUID().toString()),
                                type = type,
                                xPercent = dObj.getDouble("x").toFloat(),
                                yPercent = dObj.getDouble("y").toFloat(),
                                sizeDp = dObj.getDouble("size").toFloat(),
                                colorInt = dObj.getInt("color"),
                                opacity = dObj.optDouble("opacity", 1.0).toFloat(),
                                fullLength = dObj.optBoolean("fullLength", true),
                                lengthPercent = dObj.optDouble("lengthPercent", 1.0).toFloat(),
                                flickerEnabled = dObj.optBoolean("flickerEnabled", false),
                                blinkIntensity = dObj.optDouble("blinkIntensity", 0.0).toFloat(),
                                flickerPattern = pattern,
                                isRgbSubpixel = dObj.optBoolean("rgb", false),
                                clusterSeed = dObj.optInt("seed", 1)
                            )
                        )
                    }
                }
                val strokesList = mutableListOf<BurnInStroke>()
                val strokesArr = obj.optJSONArray("strokes")
                if (strokesArr != null) {
                    for (s in 0 until strokesArr.length()) {
                        val sObj = strokesArr.getJSONObject(s)
                        val shape = runCatching {
                            BrushShape.valueOf(sObj.optString("shape", "SOFT_ROUND"))
                        }.getOrDefault(BrushShape.SOFT_ROUND)
                        val ptsArr = sObj.getJSONArray("points")
                        val pts = mutableListOf<StrokePoint>()
                        for (p in 0 until ptsArr.length()) {
                            val pObj = ptsArr.getJSONObject(p)
                            pts.add(
                                StrokePoint(
                                    xPercent = pObj.getDouble("x").toFloat(),
                                    yPercent = pObj.getDouble("y").toFloat()
                                )
                            )
                        }
                        strokesList.add(
                            BurnInStroke(
                                points = pts,
                                sizeDp = sObj.getDouble("size").toFloat(),
                                opacity = sObj.getDouble("opacity").toFloat(),
                                colorInt = sObj.getInt("color"),
                                shape = shape,
                                isEraser = sObj.optBoolean("eraser", false)
                            )
                        )
                    }
                }
                loaded.add(
                    PrankEffectConfig(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        defects = defectsList,
                        burnInStrokes = strokesList,
                        ghostTemplates = ghostsSet,
                        ghostOpacity = obj.optDouble("ghostOpacity", 0.18).toFloat(),
                        ghostColorInt = obj.optInt("ghostColorInt", AndroidColor.WHITE),
                        isCustom = true
                    )
                )
            }
            _customPresets.value = loaded
        } catch (_: Exception) {
        }
    }
}
