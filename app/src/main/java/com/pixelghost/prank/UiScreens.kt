package com.pixelghost.prank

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

// Palet Strict Tanpa Abu-Abu
val BgMain = Color(0xFF0A0A0A)
val BgCard = Color(0xFF080808)
val NeonGreen = Color(0xFF4DFF7A)
val PureWhite = Color(0xFFFFFFFF)
val AlertRed = Color(0xFFFF3B3B)
val SubtleBorder = Color(0x26FFFFFF)

// ==========================================
// 1. HALAMAN UTAMA (HOME)
// ==========================================
@Composable
fun HomeScreen(
    isActive: Boolean,
    isWaiting: Boolean,
    activeEffect: PrankEffectConfig,
    onTogglePower: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header Atas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = PureWhite)) { append("PixelGhost ") }
                    withStyle(SpanStyle(color = NeonGreen)) { append("Prank") }
                },
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(BgCard)
                    .border(1.dp, SubtleBorder, CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = PureWhite)
            }
        }

        // Card 1: Status & Tombol Power Besar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = BgCard,
            border = BorderStroke(1.dp, if (isActive) NeonGreen else SubtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isActive || isWaiting) NeonGreen else PureWhite)
                    )
                    Text(
                        text = when {
                            isActive -> "ACTIVE"
                            isWaiting -> "WAITING TRIGGER"
                            else -> "IDLE"
                        },
                        color = if (isActive || isWaiting) NeonGreen else PureWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )
                }

                // Ring Luar + Tombol Power Bulat
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (isActive) NeonGreen else SubtleBorder, CircleShape)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(if (isActive) NeonGreen else BgMain)
                        .border(1.5.dp, if (isActive) NeonGreen else SubtleBorder, CircleShape)
                        .clickable(onClick = onTogglePower),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Power",
                        tint = if (isActive) BgMain else PureWhite,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Text(
                    text = if (isActive) "Tap untuk STOP PRANK" else "Tap untuk START PRANK",
                    color = PureWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Card 2: SCREEN EFFECT Preview Card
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
                // Tombol Pill "Change ->"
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

        // Ruang kosong hitam lega di bagian bawah sesuai prinsip UI
        Spacer(modifier = Modifier.weight(1f))
    }
}

// ==========================================
// 2. HALAMAN SELECT EFFECT / PRESETS
// ==========================================
@Composable
fun PresetsScreen(
    currentEffect: PrankEffectConfig,
    onBack: () -> Unit,
    onOpenStudio: () -> Unit,
    onApplyPreset: (PrankEffectConfig) -> Unit
) {
    var selected by remember { mutableStateOf(currentEffect) }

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
            // Header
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

            // Card Effects Studio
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
                            Text("Create your own screen effect", color = PureWhite, fontSize = 12.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonGreen)
                            .clickable(onClick = onOpenStudio)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text("Customize", color = BgMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }

            Text("Presets", color = PureWhite, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)

            // Grid 2 Kolom Preset
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 90.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(PresetLibrary.defaultPresets) { preset ->
                    val isSelected = selected.id == preset.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = preset },
                        shape = RoundedCornerShape(26.dp),
                        color = BgCard,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NeonGreen else SubtleBorder)
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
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

        // Floating Pill Button Bawah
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

// ==========================================
// 3. EFFECTS STUDIO (EDITING PIXEL + BURN-IN)
// ==========================================
@Composable
fun EffectsStudioScreen(
    initialEffect: PrankEffectConfig,
    onBack: () -> Unit,
    onSaveAndApply: (PrankEffectConfig) -> Unit
) {
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Burn-In Kuas, 1 = Pixel Defect, 2 = Ghost Image
    var previewBgColor by remember { mutableStateOf(Color(0xFF0A0A0A)) } // Default #0A0A0A (No Gray!)

    // State Burn-In + Undo/Redo
    var strokes by remember { mutableStateOf(initialEffect.burnInStrokes) }
    var redoStack by remember { mutableStateOf(listOf<BurnInStroke>()) }
    var currentStroke by remember { mutableStateOf<BurnInStroke?>(null) }

    var isEraser by remember { mutableStateOf(false) }
    var brushSizeDp by remember { mutableFloatStateOf(40f) }      // 5 - 200
    var brushOpacity by remember { mutableFloatStateOf(0.22f) }   // 0.05 - 0.60
    var brushShape by remember { mutableStateOf(BrushShape.SOFT_ROUND) }
    var burnColorInt by remember { mutableIntStateOf(AndroidColor.parseColor("#0A0A0A")) }

    // State Ghost Image
    var ghostTemplates by remember { mutableStateOf(initialEffect.ghostTemplates) }
    var ghostOpacity by remember { mutableFloatStateOf(initialEffect.ghostOpacity) }
    var ghostColorInt by remember { mutableIntStateOf(initialEffect.ghostColorInt) }

    // State Pixel Defect (Max 10)
    var defects by remember { mutableStateOf(initialEffect.defects) }
    var selectedDefectType by remember { mutableStateOf(DefectType.DEAD_PIXEL) }
    var pixelSizeDp by remember { mutableFloatStateOf(2f) }
    var pixelColorInt by remember { mutableIntStateOf(AndroidColor.BLACK) }
    var randomColor by remember { mutableStateOf(false) }
    var pixelOpacity by remember { mutableFloatStateOf(1f) }
    var lineFullLength by remember { mutableStateOf(true) }
    var flickerOn by remember { mutableStateOf(false) }
    var flickerSpeed by remember { mutableStateOf(FlickerSpeed.MEDIUM) }
    var flickerPattern by remember { mutableStateOf(FlickerPattern.RANDOM) }

    val liveEffect = PrankEffectConfig(
        id = "custom_studio",
        name = "Custom Studio",
        defects = defects,
        burnInStrokes = if (currentStroke != null) strokes + currentStroke!! else strokes,
        ghostTemplates = ghostTemplates,
        ghostOpacity = ghostOpacity,
        ghostColorInt = ghostColorInt
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Studio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BgCard)
                    .border(1.dp, SubtleBorder, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }

            Text("Effects Studio", color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

            // Undo / Redo / Clear
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioIconBtn(Icons.AutoMirrored.Rounded.Undo) {
                    if (activeTab == 0 && strokes.isNotEmpty()) {
                        redoStack = redoStack + strokes.last()
                        strokes = strokes.dropLast(1)
                    } else if (activeTab == 1 && defects.isNotEmpty()) {
                        defects = defects.dropLast(1)
                    }
                }
                StudioIconBtn(Icons.AutoMirrored.Rounded.Redo) {
                    if (activeTab == 0 && redoStack.isNotEmpty()) {
                        strokes = strokes + redoStack.last()
                        redoStack = redoStack.dropLast(1)
                    }
                }
                StudioIconBtn(Icons.Rounded.Delete) {
                    strokes = emptyList()
                    redoStack = emptyList()
                    defects = emptyList()
                    ghostTemplates = emptySet()
                }
            }
        }

        // Preview Canvas Interaktif
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(previewBgColor)
                .border(2.dp, SubtleBorder, RoundedCornerShape(26.dp))
                .pointerInput(activeTab, isEraser, brushSizeDp, brushOpacity, brushShape, burnColorInt,
                    selectedDefectType, pixelSizeDp, pixelColorInt, randomColor, pixelOpacity, lineFullLength, flickerOn, flickerSpeed, flickerPattern) {
                    if (activeTab == 0) {
                        detectDragGestures(
                            onDragStart = { offset ->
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
                                currentStroke?.let {
                                    strokes = strokes + it
                                    redoStack = emptyList()
                                }
                                currentStroke = null
                            }
                        )
                    } else if (activeTab == 1) {
                        detectTapGestures { offset ->
                            if (defects.size >= 10) return@detectTapGestures
                            val chosenColor = if (randomColor) {
                                listOf(AndroidColor.BLACK, AndroidColor.WHITE, AndroidColor.RED, AndroidColor.GREEN, AndroidColor.BLUE).random()
                            } else pixelColorInt
                            defects = defects + PixelDefect(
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
            }

            // Pemilih Warna Background Preview (Strict: #0A0A0A, #080808, #FFFFFF, #FF0000, #00FF00, #0000FF)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(10.dp)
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
                            .clickable { previewBgColor = bg }
                    )
                }
            }
        }

        // Mode Selector Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Burn-In Kuas", "Pixel (${defects.size}/10)", "Ghost Image").forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (activeTab == idx) NeonGreen else BgCard)
                        .border(1.dp, if (activeTab == idx) NeonGreen else SubtleBorder, CircleShape)
                        .clickable { activeTab = idx }
                        .padding(vertical = 10.dp),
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
        // Panel Toolbar Playful
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp),
            shape = RoundedCornerShape(24.dp),
            color = BgCard,
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    0 -> { // Burn-In Kuas
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TogglePill("Kuas", !isEraser) { isEraser = false }
                            TogglePill("Eraser", isEraser) { isEraser = true }
                            TogglePill("Blur", brushShape == BrushShape.SOFT_ROUND) { brushShape = BrushShape.SOFT_ROUND }
                            TogglePill("Tajam", brushShape == BrushShape.SHARP_SQUARE) { brushShape = BrushShape.SHARP_SQUARE }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Warna:", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            listOf(
                                "#0A0A0A" to AndroidColor.parseColor("#0A0A0A"),
                                "#080808" to AndroidColor.parseColor("#080808"),
                                "Putih Susu" to AndroidColor.WHITE
                            ).forEach { (label, col) ->
                                TogglePill(label, burnColorInt == col) { burnColorInt = col }
                            }
                        }

                        PlayfulSlider("Ukuran Kuas: ${brushSizeDp.toInt()}px", brushSizeDp, 5f..200f) {
                            brushSizeDp = it
                        }
                        PlayfulSlider("Opacity Burn-In: ${(brushOpacity * 100).toInt()}%", brushOpacity, 0.05f..0.60f) {
                            brushOpacity = it
                        }
                    }

                    1 -> { // Pixel Defect
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DefectType.entries.forEach { type ->
                                TogglePill(type.label, selectedDefectType == type) { selectedDefectType = type }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val colors = listOf(
                                "Hitam" to AndroidColor.BLACK,
                                "Putih" to AndroidColor.WHITE,
                                "Merah" to AndroidColor.RED,
                                "Hijau" to AndroidColor.GREEN,
                                "Biru" to AndroidColor.BLUE
                            )
                            colors.forEach { (lbl, col) ->
                                TogglePill(lbl, !randomColor && pixelColorInt == col) {
                                    randomColor = false
                                    pixelColorInt = col
                                }
                            }
                            TogglePill("Acak", randomColor) { randomColor = true }
                        }

                        val isLine = selectedDefectType == DefectType.VERTICAL_LINE || selectedDefectType == DefectType.HORIZONTAL_LINE
                        val maxSize = if (isLine) 5f else 10f
                        if (pixelSizeDp > maxSize) pixelSizeDp = maxSize

                        PlayfulSlider("Ukuran: ${pixelSizeDp.toInt()}px", pixelSizeDp, 1f..maxSize) { pixelSizeDp = it }
                        PlayfulSlider("Opacity: ${(pixelOpacity * 100).toInt()}%", pixelOpacity, 0.1f..1.0f) { pixelOpacity = it }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isLine) {
                                TogglePill(if (lineFullLength) "Full Layar" else "Setengah", true) {
                                    lineFullLength = !lineFullLength
                                }
                            }
                            TogglePill("Flicker: ${if (flickerOn) "ON" else "OFF"}", flickerOn) {
                                flickerOn = !flickerOn
                            }
                            if (flickerOn) {
                                TogglePill(flickerSpeed.label, true) {
                                    val next = (flickerSpeed.ordinal + 1) % FlickerSpeed.entries.size
                                    flickerSpeed = FlickerSpeed.entries[next]
                                }
                                TogglePill(flickerPattern.label, true) {
                                    flickerPattern = if (flickerPattern == FlickerPattern.RANDOM) FlickerPattern.REGULAR else FlickerPattern.RANDOM
                                }
                            }
                        }
                    }

                    2 -> { // Ghost Image
                        Text("Pilih Bayangan Ghost IPS:", color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GhostTemplate.entries.forEach { tpl ->
                                val active = ghostTemplates.contains(tpl)
                                TogglePill(tpl.label, active) {
                                    ghostTemplates = if (active) ghostTemplates - tpl else ghostTemplates + tpl
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TogglePill("Gelap #0A0A0A", ghostColorInt != AndroidColor.WHITE) {
                                ghostColorInt = AndroidColor.parseColor("#0A0A0A")
                            }
                            TogglePill("Putih Susu", ghostColorInt == AndroidColor.WHITE) {
                                ghostColorInt = AndroidColor.WHITE
                            }
                        }
                        PlayfulSlider("Opacity Ghost: ${(ghostOpacity * 100).toInt()}%", ghostOpacity, 0.05f..0.60f) {
                            ghostOpacity = it
                        }
                    }
                }
            }
        }

        // Tombol Save & Apply
        Button(
            onClick = { onSaveAndApply(liveEffect) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgMain)
        ) {
            Text("Save & Apply Effect", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ==========================================
// 4. HALAMAN SETTINGS & DON'T KILL MY APP
// ==========================================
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

        // Timer / Delayed Trigger
        SettingsCard("Delayed Trigger") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Langsung", 10 to "10 dtk", 30 to "30 dtk", 60 to "1 mnt").forEach { (sec, lbl) ->
                    TogglePill(lbl, settings.delaySeconds == sec) {
                        onUpdateSettings(settings.copy(delaySeconds = sec))
                    }
                }
            }
        }

        // Shake to Trigger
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

        // Auto-Stop Darurat
        SettingsCard("Auto-Stop Otomatis") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m", 0 to "Off").forEach { (min, lbl) ->
                    TogglePill(lbl, settings.autoStopMinutes == min) {
                        onUpdateSettings(settings.copy(autoStopMinutes = min))
                    }
                }
            }
        }

        // Kalibrasi DPI Manual
        SettingsCard("Kalibrasi DPI Manual (${String.format("%.1fx", settings.calibrationScale)})") {
            PlayfulSlider("Skala Pixel & Kuas", settings.calibrationScale, 0.5f..2.0f) {
                onUpdateSettings(settings.copy(calibrationScale = it))
            }
        }

        // Don't Kill My App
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

        // Info Shortcut Darurat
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

// ==========================================
// KOMPONEN PENDUKUNG
// ==========================================
@Composable
fun MiniPhoneMockup(effect: PrankEffectConfig, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121826)) // Wallpaper layar mockup
            .border(2.dp, SubtleBorder, RoundedCornerShape(18.dp))
    ) {
        // Ikon-ikon mini simulasi homescreen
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

        // Live Render Efek Asli di atas mockup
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
