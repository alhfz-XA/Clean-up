package com.pixelghost.prank

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.random.Random

        enum class CustomIconShape(val label: String) {
            CIRCLE("Lingkaran"),
            SQUIRCLE("Tumpul"),
            SQUARE("Kotak"),
            HEXAGON("Hexagon")
        }

private fun shapeForCustomIcon(shape: CustomIconShape): androidx.compose.ui.graphics.Shape {
    return when (shape) {
        CustomIconShape.CIRCLE -> CircleShape
        CustomIconShape.SQUIRCLE -> RoundedCornerShape(18.dp)
        CustomIconShape.SQUARE -> RoundedCornerShape(4.dp)
        CustomIconShape.HEXAGON -> androidx.compose.foundation.shape.GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.5f, 0f)
            lineTo(w, h * 0.25f)
            lineTo(w, h * 0.75f)
            lineTo(w * 0.5f, h)
            lineTo(0f, h * 0.75f)
            lineTo(0f, h * 0.25f)
            close()
        }
    }
}

@Composable
fun EditIconOrNameCard(
    appName: String,
    iconShape: CustomIconShape,
    selectedPictureUri: Uri?,
    onNameChange: (String) -> Unit,
    onShapeChange: (CustomIconShape) -> Unit,
    onPictureSelected: (Uri?) -> Unit
) {
    val pictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        onPictureSelected(uri)
    }

    val activeShape = shapeForCustomIcon(iconShape)

    SettingsCard("Edit icon or name") {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(activeShape)
                    .background(BgMain)
                    .border(1.5.dp, NeonGreen, activeShape)
                    .clickable { pictureLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selectedPictureUri != null) Icons.Rounded.Image else Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = NeonGreen,
                    modifier = Modifier.size(32.dp)
                )
            }

            OutlinedTextField(
                value = appName,
                onValueChange = onNameChange,
                singleLine = true,
                label = { Text("Nama tampilan", color = PureWhite, fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    focusedBorderColor = NeonGreen,
                    unfocusedBorderColor = SubtleBorder
                )
            )
        }

        Text("IconShape", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NeonGreen)
                    .clickable { pictureLauncher.launch("image/*") }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Picture", color = BgMain, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }

            CustomIconShape.entries.forEach { shapeOption ->
                TogglePill(
                    label = shapeOption.label,
                    selected = iconShape == shapeOption
                ) {
                    onShapeChange(shapeOption)
                }
            }
        }

        if (selectedPictureUri != null) {
            Text(
                text = "Picture: ${selectedPictureUri.lastPathSegment ?: selectedPictureUri}",
                color = NeonGreen,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
                Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = BgCard,
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(NeonGreen)
                        .clickable(onClick = onOpenPresets)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Change", color = BgMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = BgMain,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(Modifier.height(10.dp))
                    MiniPhoneMockup(
                        effect = activeEffect,
                        modifier = Modifier
                            .width(96.dp)
                            .height(172.dp)
                    )
                    Text(
                        text = "SCREEN EFFECT",
                        color = NeonGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = activeEffect.name,
                        color = PureWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun PresetsScreen(
    currentEffect: PrankEffectConfig,
    onBack: () -> Unit,
    onOpenStudio: () -> Unit,
    onApplyPreset: (PrankEffectConfig) -> Unit
) {
    val customPresets by PrankStateRepository.customPresets.collectAsState()
    val allPresets = remember(customPresets) { customPresets + PresetLibrary.defaultPresets }
    var selected by remember(currentEffect.id) { mutableStateOf(currentEffect) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(BgCard)
                        .border(1.dp, SubtleBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BgCard)
                        .border(1.dp, SubtleBorder, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("Select Effect", color = PureWhite, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = BgCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(BgMain)
                                .border(1.dp, NeonGreen, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, tint = NeonGreen)
                        }
                        Column {
                            Text("Effects Studio", color = PureWhite, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            Text("Custom brush, save preset & full screen", color = PureWhite, fontSize = 12.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonGreen)
                            .clickable {
                                PrankStateRepository.selectPresetAndAutoSave(selected)
                                onOpenStudio()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text("Customize", color = BgMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }

            Text("Presets", color = PureWhite, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)


@Composable
fun PresetsScreen(
    currentEffect: PrankEffectConfig,
    onBack: () -> Unit,
    onOpenStudio: () -> Unit,
    onApplyPreset: (PrankEffectConfig) -> Unit
) {
    val customPresets by PrankStateRepository.customPresets.collectAsState()
    val allPresets = remember(customPresets) { customPresets + PresetLibrary.defaultPresets }
    var selected by remember(currentEffect.id) { mutableStateOf(currentEffect) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(BgCard)
                        .border(1.dp, SubtleBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BgCard)
                        .border(1.dp, SubtleBorder, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("Select Effect", color = PureWhite, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = BgCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(BgMain)
                                .border(1.dp, NeonGreen, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, tint = NeonGreen)
                        }
                        Column {
                            Text("Effects Studio", color = PureWhite, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            Text("Custom brush, save preset & full screen", color = PureWhite, fontSize = 12.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonGreen)
                            .clickable {
                                PrankStateRepository.selectPresetAndAutoSave(selected)
                                onOpenStudio()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text("Customize", color = BgMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }

            Text("Presets", color = PureWhite, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 90.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(allPresets, key = { it.id }) { preset ->
                    val isSelected = selected.id == preset.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = preset
                                PrankStateRepository.selectPresetAndAutoSave(preset)
                            },
                        shape = RoundedCornerShape(26.dp),
                        color = BgCard,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NeonGreen else SubtleBorder)
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            if (preset.isCustom) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(CircleShape)
                                        .background(NeonGreen)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text("SAVED", color = BgMain, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(NeonGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = BgMain,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniPhoneMockup(
                                    effect = preset,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(132.dp)
                                )
                                Text(
                                    text = preset.name,
                                    color = PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onApplyPreset(selected) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .height(58.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgMain)
        ) {
            Text(
                text = "Use ${selected.name}",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun EffectsStudioScreen(
    initialEffect: PrankEffectConfig,
    onBack: () -> Unit,
    onSaveAndApply: (PrankEffectConfig) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = context.resources.displayMetrics.density
    val densityDpi = context.resources.displayMetrics.densityDpi
    val customPresets by PrankStateRepository.customPresets.collectAsState()
    val allPresets = remember(customPresets) { customPresets + PresetLibrary.defaultPresets }

    var isFullScreenMode by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var barTriggerTick by remember { mutableIntStateOf(0) }
    var isAdjustingBrushSize by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) }
    var previewBgColor by remember { mutableStateOf(Color(0xFF0A0A0A)) }

    var effectName by remember(initialEffect.id) { mutableStateOf(initialEffect.name) }
    var effectId by remember(initialEffect.id) { mutableStateOf(initialEffect.id) }
    var effectIsCustom by remember(initialEffect.id) { mutableStateOf(initialEffect.isCustom) }
    var newPresetNameInput by remember { mutableStateOf("") }
    var savedFeedbackText by remember { mutableStateOf<String?>(null) }

    var strokes by remember(initialEffect.id) { mutableStateOf(initialEffect.burnInStrokes) }
    var redoStack by remember(initialEffect.id) { mutableStateOf(listOf<BurnInStroke>()) }
    var currentStroke by remember { mutableStateOf<BurnInStroke?>(null) }

    var isEraser by remember { mutableStateOf(false) }
    var brushSizeDp by remember { mutableFloatStateOf(40f) }
    var brushOpacity by remember { mutableFloatStateOf(0.22f) }
    var brushShape by remember { mutableStateOf(BrushShape.SOFT_ROUND) }
    var burnColorInt by remember { mutableIntStateOf(AndroidColor.parseColor("#0A0A0A")) }

    var ghostTemplates by remember(initialEffect.id) { mutableStateOf(initialEffect.ghostTemplates) }
    var ghostOpacity by remember(initialEffect.id) { mutabableFloatStateOf(initialEffect.ghostOpacity) }
    var ghostColorInt by remember(initialEffect.id) { mutableIntStateOf(initialEffect.ghostColorInt) }

    var defects by remember(initialEffect.id) { mutableStateOf(initialEffect.defects) }
    var selectedDefectType by remember { mutableStateOf(DefectType.DEAD_PIXEL) }
    var pixelSizeDp by remember { mutableFloatStateOf(2f) }
    var pixelColorInt by remember { mutableIntStateOf(AndroidColor.BLACK) }
    var randomColor by remember { mutableStateOf(false) }
    var pixelOpacity by remember { mutableFloatStateOf(1f) }
    var lineFullLength by remember { mutableStateOf(true) }
    var flickerOn by remember { mutableStateOf(false) }
    var flickerSpeed by remember { mutableStateOf(FlickerSpeed.MEDIUM) }
    var flickerPattern by remember { mutableStateOf(FlickerPattern.RANDOM) }

    fun setSystemBarsHidden(hidden: Boolean) {
        val window = (context as? Activity)?.window ?: return
        val controller = WindowCompat.getInsetsController(window, view)
        if (hidden) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(isFullScreenMode) {
        setSystemBarsHidden(isFullScreenMode)
        onDispose {
            setSystemBarsHidden(false)
        }
    }

    // Auto-hide bar setelah interval waktu tertentu (3.5 detik) saat mode full screen aktif dan bar muncul
    LaunchedEffect(isFullScreenMode, showControls, barTriggerTick) {
        if (isFullScreenMode && showControls) {
            delay(3500L)
            showControls = false
            setSystemBarsHidden(true)
        }
    }

    // Auto-hide indikator lingkaran ukuran kuas setelah selesai digeser
    LaunchedEffect(isAdjustingBrushSize, brushSizeDp) {
        if (isAdjustingBrushSize) {
            delay(900L)
            isAdjustingBrushSize = false
        }
    }

    fun buildCurrentConfig(): PrankEffectConfig {
        return PrankEffectConfig(
            id = effectId,
            name = effectName,
            defects = defects,
            burnInStrokes = if (currentStroke != null) strokes + currentStroke!! else strokes,
            ghostTemplates = ghostTemplates,
            ghostOpacity = ghostOpacity,
            ghostColorInt = ghostColorInt,
            isCustom = effectIsCustom
        )
    }

    // Auto-save setiap kali strokes, defects, atau ghost berubah
    LaunchedEffect(strokes, defects, ghostTemplates, ghostOpacity, ghostColorInt, effectId, effectName, effectIsCustom) {
        PrankStateRepository.updateActiveEffect(
            PrankEffectConfig(
                id = effectId,
                name = effectName,
                defects = defects,
                burnInStrokes = strokes,
                ghostTemplates = ghostTemplates,
                ghostOpacity = ghostOpacity,
                ghostColorInt = ghostColorInt,
                isCustom = effectIsCustom
            )
        )
    }

    val liveEffect = buildCurrentConfig()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(previewBgColor)
            .pointerInput(
                activeTab, isEraser, brushSizeDp, brushOpacity, brushShape, burnColorInt,
                selectedDefectType, pixelSizeDp, pixelColorInt, randomColor, pixelOpacity,
                lineFullLength, flickerOn, flickerSpeed, flickerPattern, strokes, defects,
                isFullScreenMode, showControls
            ) {
                if (activeTab == 0) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            barTriggerTick++
                            val pt = StrokePoint(
                                (offset.x / size.width).coerceIn(0f, 1f),
                                (offset.y / size.height).coerceIn(0f, 1f)
                            )
                            currentStroke = BurnInStroke(
                                points = listOf(pt),
                                sizeDp = brushSizeDp,
                                opacity = brushOpacity,
                                colorInt = burnColorInt,
                                shape = brushShape,
                                isEraser = isEraser
                            )
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pt = StrokePoint(
                                (change.position.x / size.width).coerceIn(0f, 1f),
                                (change.position.y / size.height).coerceIn(0f, 1f)
                            )
                            currentStroke = currentStroke?.copy(points = currentStroke!!.points + pt)
                        },
                        onDragEnd = {
                            currentStroke?.let { finished ->
                                val updated = strokes + finished
                                strokes = updated
                                redoStack = emptyList()
                                PrankStateRepository.updateActiveEffect(liveEffect.copy(burnInStrokes = updated))
                            }
                            currentStroke = null
                        }
                    )
                } else if (activeTab == 1) {
                    detectTapGestures { offset ->
                        barTriggerTick++
                        if (defects.size >= 10) return@detectTapGestures
                        val chosenColor = if (randomColor) {
                            listOf(AndroidColor.BLACK, AndroidColor.WHITE, AndroidColor.RED, AndroidColor.GREEN, AndroidColor.BLUE).random()
                        } else pixelColorInt
                        val updated = defects + PixelDefect(
                            type = selectedDefectType,
                            xPercent = (offset.x / size.width).coerceIn(0f, 1f),
                            yPercent = (offset.y / size.height).coerceIn(0f, 1f),
                            sizeDp = pixelSizeDp,
                            colorInt = chosenColor,
                            opacity = pixelOpacity,
                            fullLength = lineFullLength,
                            lengthPercent = if (lineFullLength) 1f else 0.5f,
                            flickerEnabled = flickerOn,
                            flickerSpeed = flickerSpeed,
                            flickerPattern = flickerPattern,
                            clusterSeed = Random.nextInt(1, 99999)
                        )
                        defects = updated
                        PrankStateRepository.updateActiveEffect(liveEffect.copy(defects = updated))
                    }
                } else {
                    detectTapGestures {
                        if (isFullScreenMode) {
                            showControls = !showControls
                            if (showControls) {
                                setSystemBarsHidden(false)
                                barTriggerTick++
                            } else {
                                setSystemBarsHidden(true)
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            IpsDefectRenderer.render(
                canvas = drawContext.canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                effect = liveEffect,
                densityDpi = densityDpi,
                calibrationScale = PrankStateRepository.settings.value.calibrationScale,
                nowMs = System.currentTimeMillis()
            )

            // Lingkaran ukuran kuas saat ukuran diatur (mirip image editor)
            if (isAdjustingBrushSize) {
                val radiusPx = (brushSizeDp * density * PrankStateRepository.settings.value.calibrationScale).coerceAtLeast(6f)
                val center = Offset(size.width / 2f, size.height / 2f)
                if (brushShape == BrushShape.SHARP_SQUARE) {
                    drawRect(
                        color = NeonGreen,
                        topLeft = Offset(center.x - radiusPx, center.y - radiusPx),
                        size = Size(radiusPx * 2f, radiusPx * 2f),
                        style = Stroke(width = 3f)
                    )
                } else {
                    drawCircle(
                        color = NeonGreen,
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 3f)
                    )
                }
            }
        }

        // Tombol pemicu bar saat bar sedang tersembunyi di mode full screen
        if (!showControls) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(BgCard)
                    .border(1.5.dp, NeonGreen, CircleShape)
                    .clickable {
                        showControls = true
                        barTriggerTick++
                        if (isFullScreenMode) {
                            setSystemBarsHidden(false)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                    Text("Panel", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Top Floating Bar
        if (showControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(if (!isFullScreenMode) Modifier.statusBarsPadding() else Modifier)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(BgCard)
                            .border(1.dp, SubtleBorder, CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }

                    // Tombol pemicu Full Screen + hide/show status & nav bar
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isFullScreenMode) NeonGreen else BgCard)
                            .border(1.dp, if (isFullScreenMode) NeonGreen else SubtleBorder, CircleShape)
                            .clickable {
                                val nextFull = !isFullScreenMode
                                isFullScreenMode = nextFull
                                setSystemBarsHidden(nextFull)
                                barTriggerTick++
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (isFullScreenMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = null,
                                tint = if (isFullScreenMode) BgMain else PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isFullScreenMode) "Full: ON" else "Full Screen",
                                color = if (isFullScreenMode) BgMain else PureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioIconBtn(Icons.AutoMirrored.Rounded.Undo) {
                            barTriggerTick++
                            if (activeTab == 0 && strokes.isNotEmpty()) {
                                redoStack = redoStack + strokes.last()
                                strokes = strokes.dropLast(1)
                            } else if (activeTab == 1 && defects.isNotEmpty()) {
                                defects = defects.dropLast(1)
                            }
                        }
                        StudioIconBtn(Icons.AutoMirrored.Rounded.Redo) {
                            barTriggerTick++
                            if (activeTab == 0 && redoStack.isNotEmpty()) {
                                strokes = strokes + redoStack.last()
                                redoStack = redoStack.dropLast(1)
                            }
                        }
                        StudioIconBtn(Icons.Rounded.VisibilityOff) {
                            showControls = false
                            if (isFullScreenMode) {
                                setSystemBarsHidden(true)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(BgCard)
                        .border(1.dp, SubtleBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val bgOptions = listOf(
                        Color(0xFF0A0A0A), Color(0xFF080808), Color(0xFFFFFFFF),
                        Color(0xFFFF0000), Color(0xFF00FF00), Color(0xFF0000FF)
                    )
                    bgOptions.forEach { bg ->
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(
                                    width = if (previewBgColor == bg) 2.5.dp else 1.dp,
                                    color = if (previewBgColor == bg) NeonGreen else SubtleBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    barTriggerTick++
                                    previewBgColor = bg
                                }
                        )
                    }
                }
            }
        }

        // Bottom Floating Toolbar
        if (showControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(if (!isFullScreenMode) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Kuas Burn-In", "Pixel (${defects.size}/10)", "Ghost", "Simpan / Efek").forEachIndexed { idx, label ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (activeTab == idx) NeonGreen else BgCard)
                                .border(1.dp, if (activeTab == idx) NeonGreen else SubtleBorder, CircleShape)
                                .clickable {
                                    barTriggerTick++
                                    activeTab = idx
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (activeTab == idx) BgMain else PureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = BgCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (activeTab) {
                            0 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TogglePill("Kuas", !isEraser) { barTriggerTick++; isEraser = false }
                                    TogglePill("Eraser", isEraser) { barTriggerTick++; isEraser = true }
                                    TogglePill("Blur", brushShape == BrushShape.SOFT_ROUND) { barTriggerTick++; brushShape = BrushShape.SOFT_ROUND }
                                    TogglePill("Tajam", brushShape == BrushShape.SHARP_SQUARE) { barTriggerTick++; brushShape = BrushShape.SHARP_SQUARE }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "#0A0A0A" to AndroidColor.parseColor("#0A0A0A"),
                                        "#080808" to AndroidColor.parseColor("#080808"),
                                        "Putih Susu" to AndroidColor.WHITE
                                    ).forEach { (label, col) ->
                                        TogglePill(label, burnColorInt == col) { barTriggerTick++; burnColorInt = col }
                                    }
                                }
                                PlayfulSlider("Ukuran Kuas: ${brushSizeDp.toInt()}dp", brushSizeDp, 5f..160f) {
                                    barTriggerTick++
                                    isAdjustingBrushSize = true
                                    brushSizeDp = it
                                }
                                PlayfulSlider("Opacity Burn-In: ${(brushOpacity * 100).toInt()}%", brushOpacity, 0.05f..0.60f) {
                                    barTriggerTick++
                                    brushOpacity = it
                                }
                            }

                            1 -> {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DefectType.entries.forEach { type ->
                                        TogglePill(type.label, selectedDefectType == type) { barTriggerTick++; selectedDefectType = type }
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "Hitam" to AndroidColor.BLACK,
                                        "Putih" to AndroidColor.WHITE,
                                        "Merah" to AndroidColor.RED,
                                        "Hijau" to AndroidColor.GREEN,
                                        "Biru" to AndroidColor.BLUE
                                    ).forEach { (lbl, col) ->
                                        TogglePill(lbl, !randomColor && pixelColorInt == col) {
                                            barTriggerTick++
                                            randomColor = false
                                            pixelColorInt = col
                                        }
                                    }
                                    TogglePill("Acak", randomColor) { barTriggerTick++; randomColor = true }
                                }
                                val isLine = selectedDefectType == DefectType.VERTICAL_LINE || selectedDefectType == DefectType.HORIZONTAL_LINE
                                val maxSize = if (isLine) 5f else 10f
                                if (pixelSizeDp > maxSize) pixelSizeDp = maxSize
                                PlayfulSlider("Ukuran: ${pixelSizeDp.toInt()}dp", pixelSizeDp, 1f..maxSize) {
                                    barTriggerTick++
                                    pixelSizeDp = it
                                }
                                PlayfulSlider("Opacity: ${(pixelOpacity * 100).toInt()}%", pixelOpacity, 0.1f..1.0f) {
                                    barTriggerTick++
                                    pixelOpacity = it
                                }
                            }

                            2 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GhostTemplate.entries.forEach { tpl ->
                                        val active = ghostTemplates.contains(tpl)
                                        TogglePill(tpl.label, active) {
                                            barTriggerTick++
                                            ghostTemplates = if (active) ghostTemplates - tpl else ghostTemplates + tpl
                                        }
                                    }
                                }
                                PlayfulSlider("Opacity Ghost: ${(ghostOpacity * 100).toInt()}%", ghostOpacity, 0.05f..0.60f) {
                                    barTriggerTick++
                                    ghostOpacity = it
                                }
                            }

                            3 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newPresetNameInput,
                                        onValueChange = {
                                            barTriggerTick++
                                            newPresetNameInput = it
                                        },
                                        placeholder = { Text("Nama preset (mis. Burn-In Pojok)", color = PureWhite, fontSize = 12.sp) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = PureWhite,
                                            unfocusedTextColor = PureWhite,
                                            focusedBorderColor = NeonGreen,
                                            unfocusedBorderColor = SubtleBorder
                                        )
                                    )
                                    Button(
                                        onClick = {
                                            barTriggerTick++
                                            val saved = PrankStateRepository.saveAsNewPreset(newPresetNameInput, liveEffect)
                                            effectId = saved.id
                                            effectName = saved.name
                                            effectIsCustom = true
                                            newPresetNameInput = ""
                                            savedFeedbackText = "Tersimpan sebagai '${saved.name}'"
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgMain)
                                    ) {
                                        Text("Simpan", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                }

                                savedFeedbackText?.let { msg ->
                                    Text(msg, color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Text("Ganti & edit langsung (auto-save):", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    allPresets.forEach { p ->
                                        TogglePill(
                                            label = if (p.isCustom) "★ ${p.name}" else p.name,
                                            selected = effectId == p.id
                                        ) {
                                            barTriggerTick++
                                            PrankStateRepository.selectPresetAndAutoSave(p)
                                            effectId = p.id
                                            effectName = p.name
                                            effectIsCustom = p.isCustom
                                            defects = p.defects
                                            strokes = p.burnInStrokes
                                            redoStack = emptyList()
                                            ghostTemplates = p.ghostTemplates
                                            ghostOpacity = p.ghostOpacity
                                            ghostColorInt = p.ghostColorInt
                                            savedFeedbackText = null
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSaveAndApply(liveEffect) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgMain)
                ) {
                    Text("Done & Use Effect", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: PrankSettings,
    onUpdateSettings: (PrankSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showGuideBrand by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(BgCard)
                    .border(1.dp, SubtleBorder, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Text("Settings & Trigger", color = PureWhite, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }

        SettingsCard("Delayed Trigger") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Langsung", 10 to "10 dtk", 30 to "30 dtk", 60 to "1 mnt").forEach { (sec, lbl) ->
                    TogglePill(lbl, settings.delaySeconds == sec) {
                        onUpdateSettings(settings.copy(delaySeconds = sec))
                    }
                }
            }
        }

        SettingsCard("Shake to Trigger") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Goyang HP untuk memunculkan cacat", color = PureWhite, fontSize = 13.sp)
                Switch(
                    checked = settings.shakeToTrigger,
                    onCheckedChange = { onUpdateSettings(settings.copy(shakeToTrigger = it)) },
                    colors = SwitchDefaults.colors(checkedThumbColor = BgMain, checkedTrackColor = NeonGreen)
                )
            }
        }

        SettingsCard("Auto-Stop Otomatis") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m", 0 to "Off").forEach { (min, lbl) ->
                    TogglePill(lbl, settings.autoStopMinutes == min) {
                        onUpdateSettings(settings.copy(autoStopMinutes = min))
                    }
                }
            }
        }

        SettingsCard("Kalibrasi DPI Manual (${String.format("%.1fx", settings.calibrationScale)})") {
            PlayfulSlider("Skala Pixel & Kuas", settings.calibrationScale, 0.5f..2.0f) {
                onUpdateSettings(settings.copy(calibrationScale = it))
            }
        }

        SettingsCard("Don't Kill My App (Background)") {
            Button(
                onClick = { requestIgnoreBatteryOpt(context) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgMain),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Izinkan Abaikan Optimasi Baterai", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(6.dp))
            Text("Panduan Lock di Recent Apps:", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Xiaomi", "Samsung", "Oppo", "Vivo", "Realme").forEach { brand ->
                    TogglePill(brand, showGuideBrand == brand) { showGuideBrand = brand }
                }
            }
            showGuideBrand?.let { brand ->
                val guideText = when (brand) {
                    "Xiaomi" -> "Buka Recent Apps -> Tekan & tahan PixelGhost -> Tap ikon Gembok -> Aktifkan Autostart di Info Aplikasi."
                    "Samsung" -> "Buka Recent Apps -> Tap ikon aplikasi di atas kartu -> Pilih 'Keep open'."
                    "Oppo" -> "Buka Recent Apps -> Tap titik 3 di pojok kartu -> Pilih 'Lock'."
                    "Vivo" -> "Buka Recent Apps -> Tarik kartu aplikasi ke bawah / tap panah bawah -> Pilih 'Lockdown'."
                    else -> "Buka Recent Apps -> Tap ikon titik 3 -> Pilih 'Lock' agar tidak ditutup sistem."
                }
                Text(guideText, color = NeonGreen, fontSize = 12.sp)
            }
        }

        SettingsCard("Shortcut Darurat Penyelamat") {
            Text(
                text = "1. Quick Settings Tile: Tambahkan 'Stop Pixel Defect' di panel atas.\n" +
                    "2. Notifikasi Permanen: Swipe down lalu tekan STOP PRANK.\n" +
                    "3. Tombol Fisik: Tekan Power 3x cepat atau Volume cepat untuk mematikan paksa.",
                color = PureWhite,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun MiniPhoneMockup(effect: PrankEffectConfig, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121826))
            .border(2.dp, SubtleBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(22.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(BgMain)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x55FFFFFF))
                    )
                }
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            IpsDefectRenderer.render(
                canvas = drawContext.canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                effect = effect,
                densityDpi = densityDpi,
                calibrationScale = 1f,
                nowMs = System.currentTimeMillis(),
                previewScale = 0.35f
            )
        }
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = BgCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            content()
        }
    }
}

@Composable
fun TogglePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) NeonGreen else BgMain)
            .border(1.dp, if (selected) NeonGreen else SubtleBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) BgMain else PureWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PlayfulSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column {
        Text(label, color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = NeonGreen,
                activeTrackColor = NeonGreen,
                inactiveTrackColor = SubtleBorder
            )
        )
    }
}

@Composable
fun StudioIconBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(BgCard)
            .border(1.dp, SubtleBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
    }
}

private fun requestIgnoreBatteryOpt(context: Context) {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }
}
