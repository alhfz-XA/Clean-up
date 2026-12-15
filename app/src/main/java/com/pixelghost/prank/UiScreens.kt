package com.pixelghost.prank

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun HomeScreen(
    activeEffect: PrankEffectConfig,
    isOverlayActive: Boolean,
    isWaitingTrigger: Boolean,
    onTogglePrank: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val branding by PrankStateRepository.branding.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = branding.appName.ifBlank { "PixelGhost" },
                    color = PureWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "IPS / LCD Defect Simulator",
                    color = PureWhite.copy(alpha = 0.65f),
                    fontSize = 13.sp
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(44.dp)
                    .background(BgCard, CircleShape)
                    .border(1.dp, SubtleBorder, CircleShape)
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = PureWhite)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MiniPhoneMockup(
                    effect = activeEffect,
                    modifier = Modifier
                        .width(140.dp)
                        .height(250.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = activeEffect.name,
                    color = PureWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${activeEffect.defects.size} Defect • ${activeEffect.burnInStrokes.size} Stroke",
                    color = PureWhite.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onOpenPresets,
                    border = BorderStroke(1.dp, NeonGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ganti / Edit Efek", color = NeonGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        val btnColor = if (isOverlayActive || isWaitingTrigger) Color(0xFFFF3B30) else NeonGreen
        val btnTextColor = if (isOverlayActive || isWaitingTrigger) PureWhite else BgMain
        val btnLabel = when {
            isOverlayActive -> "STOP PRANK"
            isWaitingTrigger -> "BATALKAN TRIGGER"
            else -> "START PRANK"
        }

        Button(
            onClick = onTogglePrank,
            colors = ButtonDefaults.buttonColors(containerColor = btnColor),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
        ) {
            Text(
                text = btnLabel,
                color = btnTextColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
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
    var selectedPreset by remember(currentEffect) { mutableStateOf(currentEffect) }
    var presetToDelete by remember { mutableStateOf<PrankEffectConfig?>(null) }

    val allPresets = remember(customPresets) {
        customPresets + PresetLibrary.defaultPresets
    }

    if (presetToDelete != null) {
        val target = presetToDelete!!
        AlertDialog(
            onDismissRequest = { presetToDelete = null },
            containerColor = BgCard,
            title = { Text("Hapus Preset?", color = PureWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Preset \"${target.name}\" akan dihapus permanen.",
                    color = PureWhite.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        PrankStateRepository.deleteCustomPreset(target.id)
                        if (selectedPreset.id == target.id) {
                            selectedPreset = PresetLibrary.defaultPresets.first()
                        }
                        presetToDelete = null
                    }
                ) {
                    Text("Hapus", color = Color(0xFFFF3B30), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { presetToDelete = null }) {
                    Text("Batal", color = PureWhite)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Header: Tombol Back & Teks Judul Biasa (bukan tombol agar tidak membingungkan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .background(BgCard, CircleShape)
                    .border(1.dp, SubtleBorder, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Text(
                text = "Select Effect",
                color = PureWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.size(44.dp))
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(BgMain, CircleShape)
                        .border(1.dp, NeonGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Effects Studio", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "Custom brush, save preset & full screen",
                        color = PureWhite.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onOpenStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Customize", color = BgMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Presets", color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(allPresets, key = { it.id }) { preset ->
                val isSelected = preset.id == selectedPreset.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPreset = preset },
                    color = BgCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) NeonGreen else SubtleBorder
                    )
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(Modifier.height(6.dp))
                            MiniPhoneMockup(
                                effect = preset,
                                modifier = Modifier
                                    .width(84.dp)
                                    .height(145.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = preset.name,
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (preset.isCustom) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = NeonGreen,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "SAVED",
                                        color = BgMain,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { presetToDelete = preset },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(Color(0x33FF3B30), CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus Preset",
                                        tint = Color(0xFFFF3B30),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(24.dp)
                                    .background(NeonGreen, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = BgMain, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onApplyPreset(selectedPreset) },
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "Use ${selectedPreset.name}",
                color = BgMain,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EffectsStudioScreen(
    initialEffect: PrankEffectConfig,
    onBack: () -> Unit,
    onSaveAndApply: (PrankEffectConfig) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    var draft by remember { mutableStateOf(initialEffect) }
    val undoStack = remember { mutableStateListOf<PrankEffectConfig>() }
    val redoStack = remember { mutableStateListOf<PrankEffectConfig>() }

    // 0 = Kuas Burn-In, 1 = Pixel, 2 = Ghost, 3 = Simpan / Efek
    var activeTab by remember { mutableIntStateOf(0) }
    var isFullScreen by remember { mutableStateOf(false) }

    // Pilihan warna background preview kanvas
    val previewBgColors = listOf(
        Color(0xFF0A0A0A),
        Color(0xFF1C1C1E),
        Color(0xFFFFFFFF),
        Color(0xFFFF3B30),
        Color(0xFF34C759),
        Color(0xFF007AFF)
    )
    var previewBg by remember { mutableStateOf(Color.White) }

    // State Kuas Burn-In & Penghapus
    var isEraserMode by remember { mutableStateOf(false) }
    var brushColor by remember { mutableIntStateOf(AndroidColor.parseColor("#0A0A0A")) }
    var brushSizeDp by remember { mutableFloatStateOf(40f) }
    var brushOpacity by remember { mutableFloatStateOf(0.25f) }
    var eraserOpacity by remember { mutableFloatStateOf(0.65f) }
    var brushShape by remember { mutableStateOf(BrushShape.SOFT_ROUND) }
    var currentStrokePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var pointerPos by remember { mutableStateOf<Offset?>(null) }

    // State Pixel Defect
    var selectedDefectType by remember { mutableStateOf(DefectType.DEAD_PIXEL) }
    var selectedDefectIndex by remember { mutableIntStateOf(0) }
    var activePixelColor by remember { mutableIntStateOf(AndroidColor.GREEN) }
    var activePixelSize by remember { mutableFloatStateOf(3f) }
    var activeBlinkIntensity by remember { mutableFloatStateOf(0f) }
    var activeIsRgb by remember { mutableStateOf(false) }
    var showColorPickerDialog by remember { mutableStateOf(false) }

    // State Save Preset Dialog
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    // Sinkronkan kontrol dengan item defect yang sedang dipilih (Line 1, Line 2, Dead Pixel 1, dst.)
    val selectedDefect = draft.defects.getOrNull(selectedDefectIndex)
    LaunchedEffect(selectedDefectIndex, draft.defects.size) {
        draft.defects.getOrNull(selectedDefectIndex)?.let { item ->
            selectedDefectType = item.type
            activePixelColor = item.colorInt
            activePixelSize = item.sizeDp
            activeBlinkIntensity = if (item.blinkIntensity > 0f) item.blinkIntensity else if (item.flickerEnabled) 0.5f else 0f
            activeIsRgb = item.isRgbSubpixel && item.supportsRgbMode()
        }
    }

    // Auto-hide Status Bar & Navigation Bar saat mode Full Screen (ikon mata) aktif
    DisposableEffect(isFullScreen) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (isFullScreen) {
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Ticker ringan HANYA berjalan jika ada item defect yang berkedip
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasFlicker = remember(draft.defects) { IpsDefectRenderer.hasAnimatedDefects(draft) }
    LaunchedEffect(hasFlicker) {
        while (hasFlicker) {
            delay(80L)
            nowMs = System.currentTimeMillis()
        }
    }

    fun pushDraft(newDraft: PrankEffectConfig) {
        undoStack.add(draft)
        redoStack.clear()
        draft = newDraft
    }

    fun updateSelectedDefect(transform: (PixelDefect) -> PixelDefect) {
        if (selectedDefectIndex !in draft.defects.indices) return
        val list = draft.defects.toMutableList()
        list[selectedDefectIndex] = transform(list[selectedDefectIndex])
        pushDraft(draft.copy(defects = list))
    }

    if (showColorPickerDialog) {
        HsvAdvancedColorPickerDialog(
            initialColor = activePixelColor,
            onDismiss = { showColorPickerDialog = false },
            onConfirm = { picked ->
                activePixelColor = picked
                PrankStateRepository.addRecentColor(picked)
                updateSelectedDefect { it.copy(colorInt = picked, isRgbSubpixel = false) }
                activeIsRgb = false
                showColorPickerDialog = false
            }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = BgCard,
            title = { Text("Simpan Preset Baru", color = PureWhite, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    singleLine = true,
                    placeholder = { Text("Nama preset...", color = PureWhite.copy(alpha = 0.5f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = SubtleBorder
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val saved = PrankStateRepository.saveAsNewPreset(presetNameInput, draft)
                        draft = saved
                        presetNameInput = ""
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
                ) {
                    Text("Simpan", color = BgMain, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Batal", color = PureWhite)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(previewBg)
    ) {
        // Kanvas Interaktif Utama
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    val w = view.width.toFloat().coerceAtLeast(1f)
                    val h = view.height.toFloat().coerceAtLeast(1f)
                    val nx = (event.x / w).coerceIn(0f, 1f)
                    val ny = (event.y / h).coerceIn(0f, 1f)

                    if (activeTab == 0) {
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                pointerPos = Offset(event.x, event.y)
                                currentStrokePoints = listOf(StrokePoint(nx, ny))
                            }
                            MotionEvent.ACTION_MOVE -> {
                                pointerPos = Offset(event.x, event.y)
                                val last = currentStrokePoints.lastOrNull()
                                if (last == null || hypot((nx - last.xPercent) * w, (ny - last.yPercent) * h) >= 4f) {
                                    currentStrokePoints = currentStrokePoints + StrokePoint(nx, ny)
                                }
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                pointerPos = null
                                if (currentStrokePoints.isNotEmpty()) {
                                    val stroke = BurnInStroke(
                                        points = currentStrokePoints,
                                        sizeDp = brushSizeDp,
                                        opacity = if (isEraserMode) eraserOpacity else brushOpacity,
                                        colorInt = brushColor,
                                        shape = brushShape,
                                        isEraser = isEraserMode
                                    )
                                    pushDraft(draft.copy(burnInStrokes = draft.burnInStrokes + stroke))
                                    currentStrokePoints = emptyList()
                                }
                            }
                        }
                        true
                    } else if (activeTab == 1) {
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            if (draft.defects.size < 10) {
                                val canRgb = selectedDefectType == DefectType.DEAD_PIXEL ||
                                    selectedDefectType == DefectType.STUCK_PIXEL ||
                                    selectedDefectType == DefectType.PIXEL_CLUSTER
                                val newDefect = PixelDefect(
                                    type = selectedDefectType,
                                    xPercent = nx,
                                    yPercent = ny,
                                    sizeDp = activePixelSize,
                                    colorInt = activePixelColor,
                                    flickerEnabled = activeBlinkIntensity > 0f,
                                    blinkIntensity = activeBlinkIntensity,
                                    isRgbSubpixel = activeIsRgb && canRgb,
                                    clusterSeed = (System.currentTimeMillis() % 10000L).toInt()
                                )
                                val updatedList = draft.defects + newDefect
                                pushDraft(draft.copy(defects = updatedList))
                                selectedDefectIndex = updatedList.lastIndex
                            }
                        }
                        true
                    } else {
                        false
                    }
                }
        ) {
            val previewStrokes = if (currentStrokePoints.isNotEmpty()) {
                draft.burnInStrokes + BurnInStroke(
                    points = currentStrokePoints,
                    sizeDp = brushSizeDp,
                    opacity = if (isEraserMode) eraserOpacity else brushOpacity,
                    colorInt = brushColor,
                    shape = brushShape,
                    isEraser = isEraserMode
                )
            } else {
                draft.burnInStrokes
            }

            IpsDefectRenderer.render(
                canvas = drawContext.canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                effect = draft.copy(burnInStrokes = previewStrokes),
                densityDpi = context.resources.displayMetrics.densityDpi,
                nowMs = nowMs,
                useCache = false
            )

            // Indikator lingkaran kuas saat jari menyentuh layar
            pointerPos?.let { pos ->
                val radiusPx = (brushSizeDp * density) / 2f
                drawCircle(
                    color = if (isEraserMode) Color(0xFFFF3B30) else NeonGreen,
                    radius = radiusPx.coerceAtLeast(8f),
                    center = pos,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Top Bar Sejajar Rata: Back | Palette Background | Undo | Redo | Mata (Toggle Full Screen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!isFullScreen) Modifier.statusBarsPadding() else Modifier.padding(top = 12.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!isFullScreen) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .background(BgCard, CircleShape)
                        .border(1.dp, SubtleBorder, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }

                // Pilihan warna background rata & sejajar tanpa tombol Full Screen terpisah
                Row(
                    modifier = Modifier
                        .background(BgCard, CircleShape)
                        .border(1.dp, SubtleBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    previewBgColors.forEach { bgCol ->
                        val selected = previewBg == bgCol
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(bgCol)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) NeonGreen else SubtleBorder,
                                    shape = CircleShape
                                )
                                .clickable { previewBg = bgCol }
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFullScreen) {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(draft)
                                draft = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .background(BgCard, CircleShape)
                            .border(1.dp, SubtleBorder, CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = PureWhite)
                    }

                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(draft)
                                draft = redoStack.removeAt(redoStack.lastIndex)
                            }
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .background(BgCard, CircleShape)
                            .border(1.dp, SubtleBorder, CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = PureWhite)
                    }
                }

                // Tombol Mata: Sekaligus mengaktifkan/menonaktifkan Full Screen & menyembunyikan panel
                IconButton(
                    onClick = { isFullScreen = !isFullScreen },
                    modifier = Modifier
                        .size(42.dp)
                        .background(if (isFullScreen) NeonGreen else BgCard, CircleShape)
                        .border(1.dp, if (isFullScreen) NeonGreen else SubtleBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFullScreen) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Full Screen Preview",
                        tint = if (isFullScreen) BgMain else PureWhite
                    )
                }
            }
        }

        // Panel Kontrol Bawah (Sembunyi saat Full Screen aktif)
        if (!isFullScreen) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Tab Selector: Kuas Burn-In | Pixel (x/10) | Ghost | Simpan / Efek
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioTabPill("Kuas Burn-In", activeTab == 0) { activeTab = 0 }
                    StudioTabPill("Pixel (${draft.defects.size}/10)", activeTab == 1) { activeTab = 1 }
                    StudioTabPill("Ghost", activeTab == 2) { activeTab = 2 }
                    StudioTabPill("Simpan / Efek", activeTab == 3) { activeTab = 3 }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = BgCard,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        when (activeTab) {
                            0 -> {
                                // TAB 0: KUAS BURN-IN & PENGHAPUS DENGAN OPACITY
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioChoiceChip(
                                        label = "#0A0A0A",
                                        selected = !isEraserMode && brushColor == AndroidColor.parseColor("#0A0A0A")
                                    ) {
                                        isEraserMode = false
                                        brushColor = AndroidColor.parseColor("#0A0A0A")
                                    }
                                    StudioChoiceChip(
                                        label = "#080808",
                                        selected = !isEraserMode && brushColor == AndroidColor.parseColor("#080808")
                                    ) {
                                        isEraserMode = false
                                        brushColor = AndroidColor.parseColor("#080808")
                                    }
                                    StudioChoiceChip(
                                        label = "Putih Susu",
                                        selected = !isEraserMode && brushColor == AndroidColor.WHITE
                                    ) {
                                        isEraserMode = false
                                        brushColor = AndroidColor.WHITE
                                    }
                                    StudioChoiceChip(
                                        label = "Penghapus",
                                        selected = isEraserMode,
                                        activeColor = Color(0xFFFF3B30)
                                    ) {
                                        isEraserMode = true
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BrushShape.entries.forEach { shape ->
                                        StudioChoiceChip(
                                            label = shape.label,
                                            selected = brushShape == shape
                                        ) {
                                            brushShape = shape
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (isEraserMode) "Ukuran Penghapus: ${brushSizeDp.toInt()}dp" else "Ukuran Kuas: ${brushSizeDp.toInt()}dp",
                                    color = PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Slider(
                                    value = brushSizeDp,
                                    onValueChange = { brushSizeDp = it },
                                    valueRange = 6f..160f,
                                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                                )

                                if (isEraserMode) {
                                    Text(
                                        text = "Opacity Penghapus: ${(eraserOpacity * 100).toInt()}%",
                                        color = PureWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Slider(
                                        value = eraserOpacity,
                                        onValueChange = { eraserOpacity = it },
                                        valueRange = 0.05f..1f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color(0xFFFF3B30),
                                            activeTrackColor = Color(0xFFFF3B30)
                                        )
                                    )
                                } else {
                                    Text(
                                        text = "Opacity Burn-In: ${(brushOpacity * 100).toInt()}%",
                                        color = PureWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Slider(
                                        value = brushOpacity,
                                        onValueChange = { brushOpacity = it },
                                        valueRange = 0.03f..1f,
                                        colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                                    )
                                }
                            }

                            1 -> {
                                // TAB 1: PIXEL DEFECT + ITEM SELECTOR + BLINK INTENSITY + HSV COLOR + RGB KHUSUS TITIK
                                Text("Tambah Jenis Defect (Tap Layar):", color = PureWhite.copy(alpha = 0.7f), fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DefectType.entries.forEach { dType ->
                                        StudioChoiceChip(
                                            label = dType.label,
                                            selected = selectedDefectType == dType
                                        ) {
                                            selectedDefectType = dType
                                            if (dType == DefectType.VERTICAL_LINE || dType == DefectType.HORIZONTAL_LINE) {
                                                activeIsRgb = false
                                            }
                                        }
                                    }
                                }

                                if (draft.defects.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("Pilih Item Untuk Diatur:", color = PureWhite.copy(alpha = 0.7f), fontSize = 11.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        draft.defects.forEachIndexed { idx, _ ->
                                            val itemLabel = draft.defects.displayLabelFor(idx)
                                            StudioChoiceChip(
                                                label = itemLabel,
                                                selected = selectedDefectIndex == idx
                                            ) {
                                                selectedDefectIndex = idx
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                if (selectedDefectIndex in draft.defects.indices) {
                                                    val updated = draft.defects.toMutableList().apply {
                                                        removeAt(selectedDefectIndex)
                                                    }
                                                    pushDraft(draft.copy(defects = updated))
                                                    selectedDefectIndex = (updated.lastIndex).coerceAtLeast(0)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(Color(0x33FF3B30), CircleShape)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Hapus Item",
                                                tint = Color(0xFFFF3B30),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text("Pixel Colour:", color = PureWhite.copy(alpha = 0.7f), fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))

                                val activeTypeForRgb = selectedDefect?.type ?: selectedDefectType
                                val showRgbOption = activeTypeForRgb == DefectType.DEAD_PIXEL ||
                                    activeTypeForRgb == DefectType.STUCK_PIXEL ||
                                    activeTypeForRgb == DefectType.PIXEL_CLUSTER

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StudioChoiceChip(
                                        label = "HSV / Hex",
                                        selected = !activeIsRgb
                                    ) {
                                        showColorPickerDialog = true
                                    }

                                    val quickColors = listOf(
                                        "Hitam" to AndroidColor.BLACK,
                                        "Putih" to AndroidColor.WHITE,
                                        "Merah" to AndroidColor.RED,
                                        "Hijau" to AndroidColor.GREEN,
                                        "Biru" to AndroidColor.BLUE
                                    )
                                    quickColors.forEach { (cLabel, cInt) ->
                                        StudioChoiceChip(
                                            label = cLabel,
                                            selected = !activeIsRgb && activePixelColor == cInt
                                        ) {
                                            activeIsRgb = false
                                            activePixelColor = cInt
                                            PrankStateRepository.addRecentColor(cInt)
                                            updateSelectedDefect { it.copy(colorInt = cInt, isRgbSubpixel = false) }
                                        }
                                    }

                                    if (showRgbOption) {
                                        StudioChoiceChip(
                                            label = "RGB Subpixel",
                                            selected = activeIsRgb
                                        ) {
                                            activeIsRgb = true
                                            updateSelectedDefect { it.copy(isRgbSubpixel = true) }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Ukuran: ${activePixelSize.toInt()}dp",
                                    color = PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Slider(
                                    value = activePixelSize,
                                    onValueChange = {
                                        activePixelSize = it
                                        updateSelectedDefect { d -> d.copy(sizeDp = it) }
                                    },
                                    valueRange = 1f..20f,
                                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                                )

                                val blinkLabel = if (activeBlinkIntensity <= 0f) {
                                    "Blink Intensity: Mati (Statis)"
                                } else {
                                    "Blink Intensity (${draft.defects.displayLabelFor(selectedDefectIndex)}):${(activeBlinkIntensity * 100).toInt()}%"
                                }
                                Text(
                                    text = blinkLabel,
                                    color = PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Slider(
                                    value = activeBlinkIntensity,
                                    onValueChange = {
                                        activeBlinkIntensity = it
                                        updateSelectedDefect { d ->
                                            d.copy(
                                                flickerEnabled = it > 0f,
                                                blinkIntensity = it
                                            )
                                        }
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                                )
                            }
                            2 -> {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GhostTemplate.entries.forEach { tpl ->
                                        val active = tpl in draft.ghostTemplates
                                        StudioChoiceChip(label = tpl.label, selected = active) {
                                            val updated = if (active) draft.ghostTemplates - tpl else draft.ghostTemplates + tpl
                                            pushDraft(draft.copy(ghostTemplates = updated))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Opacity Ghosting: ${(draft.ghostOpacity * 100).toInt()}%",
                                    color = PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Slider(
                                    value = draft.ghostOpacity,
                                    onValueChange = { pushDraft(draft.copy(ghostOpacity = it)) },
                                    valueRange = 0.05f..0.75f,
                                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                                )
                            }

                            3 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { showSaveDialog = true },
                                        border = BorderStroke(1.dp, NeonGreen),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Preset", color = NeonGreen, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            pushDraft(
                                                draft.copy(
                                                    defects = emptyList(),
                                                    burnInStrokes = emptyList(),
                                                    ghostTemplates = emptySet()
                                                )
                                            )
                                        },
                                        border = BorderStroke(1.dp, Color(0xFFFF3B30)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color(0xFFFF3B30), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Clear All", color = Color(0xFFFF3B30), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSaveAndApply(draft) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Done & Use Effect",
                        color = BgMain,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HsvAdvancedColorPickerDialog(
    initialColor: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val recentColors by PrankStateRepository.recentColors.collectAsState()
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor, it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.1f)) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.2f)) }

    val currentColorInt = remember(hue, saturation, brightness) {
        AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))
    }
    var hexText by remember(currentColorInt) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and currentColorInt))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pixel Colour Picker", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(currentColorInt))
                        .border(2.dp, PureWhite, CircleShape)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(
                    modifier = Modifier
                        .size(180.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val radius = cx.coerceAtMost(cy)
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f
                                hue = angle
                                saturation = (dist / radius).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val radius = cx.coerceAtMost(cy)
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f
                                hue = angle
                                saturation = (dist / radius).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    val radius = size.minDimension / 2f
                    val sweepColors = listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    )
                    drawCircle(brush = Brush.sweepGradient(sweepColors), radius = radius)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius
                    )
                    val radAngle = Math.toRadians(hue.toDouble())
                    val selectorX = center.x + (cos(radAngle) * saturation * radius).toFloat()
                    val selectorY = center.y + (sin(radAngle) * saturation * radius).toFloat()
                    drawCircle(
                        color = PureWhite,
                        radius = 8.dp.toPx(),
                        center = Offset(selectorX, selectorY),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Brightness: ${(brightness * 100).toInt()}%",
                    color = PureWhite,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        hexText = input.uppercase()
                        val clean = input.trim().removePrefix("#")
                        if (clean.length == 6) {
                            runCatching { AndroidColor.parseColor("#$clean") }.getOrNull()?.let { parsed ->
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV(parsed, hsv)
                                hue = hsv[0]
                                saturation = hsv[1]
                                brightness = hsv[2]
                            }
                        }
                    },
                    label = { Text("HEX Manual (#RRGGBB)", color = PureWhite.copy(alpha = 0.7f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = SubtleBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (recentColors.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Recent Colours:",
                        color = PureWhite.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentColors.forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(1.5.dp, PureWhite, CircleShape)
                                    .clickable {
                                        val hsv = FloatArray(3)
                                        AndroidColor.colorToHSV(col, hsv)
                                        hue = hsv[0]
                                        saturation = hsv[1]
                                        brightness = hsv[2]
                                    }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentColorInt) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
            ) {
                Text("Pilih Warna", color = BgMain, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = PureWhite)
            }
        }
    )
}
@Composable
fun SettingsScreen(
    settings: PrankSettings,
    onUpdateSettings: (PrankSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val savedBranding by PrankStateRepository.branding.collectAsState()

    var appName by remember(savedBranding) { mutableStateOf(savedBranding.appName) }
    var selectedPresetId by remember(savedBranding) { mutableStateOf(savedBranding.presetId) }
    var selectedShape by remember(savedBranding) { mutableStateOf(savedBranding.iconShape) }
    var customUri by remember(savedBranding) { mutableStateOf(savedBranding.customIconUri) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            customUri = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .background(BgCard, CircleShape)
                    .border(1.dp, SubtleBorder, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Spacer(Modifier.width(12.dp))
            Text("Settings", color = PureWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Customize App Icon & Name", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Ubah nama, bentuk ikon, atau menyamar sebagai aplikasi sistem",
                    color = PureWhite.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("App Name", color = PureWhite.copy(alpha = 0.7f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = SubtleBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text("Launcher Disguise Preset:", color = PureWhite.copy(alpha = 0.75f), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DisguisePreset.entries.forEach { preset ->
                        StudioChoiceChip(
                            label = preset.label,
                            selected = selectedPresetId == preset.id
                        ) {
                            selectedPresetId = preset.id
                            appName = if (preset == DisguisePreset.DEFAULT) "PixelGhost" else preset.label
                            customUri = null
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Icon Shape:", color = PureWhite.copy(alpha = 0.75f), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppIconShape.entries.forEach { shape ->
                        StudioChoiceChip(
                            label = shape.label,
                            selected = selectedShape == shape
                        ) {
                            selectedShape = shape
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (customUri != null) "Ganti Foto" else "Pilih Ikon Galeri",
                            color = PureWhite,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = {
                            val config = AppBrandingConfig(
                                appName = appName,
                                presetId = selectedPresetId,
                                iconShape = selectedShape,
                                customIconUri = customUri
                            )
                            PrankStateRepository.applyLauncherBranding(context, config)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Terapkan Ikon", color = BgMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Trigger & Prank Timing", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))

                Text("Delayed Trigger: ${settings.delaySeconds} detik", color = PureWhite, fontSize = 13.sp)
                Slider(
                    value = settings.delaySeconds.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(delaySeconds = it.toInt())) },
                    valueRange = 0f..60f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shake to Trigger (Goyang HP)", color = PureWhite, fontSize = 14.sp)
                    Switch(
                        checked = settings.shakeToTrigger,
                        onCheckedChange = { onUpdateSettings(settings.copy(shakeToTrigger = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = BgMain, checkedTrackColor = NeonGreen)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Auto-Stop: ${if (settings.autoStopMinutes == 0) "Mati" else "${settings.autoStopMinutes} menit"}",
                    color = PureWhite,
                    fontSize = 13.sp
                )
                Slider(
                    value = settings.autoStopMinutes.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(autoStopMinutes = it.toInt())) },
                    valueRange = 0f..30f,
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )
            }
        }
    }
}

@Composable
private fun StudioTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        color = if (selected) NeonGreen else BgCard,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (selected) NeonGreen else SubtleBorder)
    ) {
        Text(
            text = label,
            color = if (selected) BgMain else PureWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun StudioChoiceChip(
    label: String,
    selected: Boolean,
    activeColor: Color = NeonGreen,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        color = if (selected) activeColor else BgMain,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (selected) activeColor else SubtleBorder)
    ) {
        Text(
            text = label,
            color = if (selected) BgMain else PureWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun MiniPhoneMockup(
    effect: PrankEffectConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF141820))
            .border(2.dp, Color(0xFF2C323D), RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            IpsDefectRenderer.render(
                canvas = drawContext.canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                effect = effect,
                densityDpi = context.resources.displayMetrics.densityDpi,
                previewScale = 0.35f,
                useCache = false
            )
        }
    }
}
