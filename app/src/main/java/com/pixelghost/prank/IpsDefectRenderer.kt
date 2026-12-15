package com.pixelghost.prank

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.max
import kotlin.random.Random

object IpsDefectRenderer {

    private val sharpPaint = Paint().apply {
        isAntiAlias = false
        isDither = false
        style = Paint.Style.FILL
    }

    private val burnPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val ghostPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    fun dpToPx(dp: Float, densityDpi: Int, calibrationScale: Float, previewScale: Float = 1f): Float {
        return dp * (densityDpi / 160f) * calibrationScale * previewScale
    }

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        effect: PrankEffectConfig,
        densityDpi: Int,
        calibrationScale: Float,
        nowMs: Long,
        previewScale: Float = 1f
    ) {
        // 1. Layer Burn-In & Ghost Image (pakai saveLayer agar Eraser bekerja bersih)
        val layerId = canvas.saveLayer(0f, 0f, width, height, null)

        // Gambar Ghost Templates (Status Bar, Keyboard, YouTube Logo)
        effect.ghostTemplates.forEach { template ->
            drawGhostTemplate(
                canvas = canvas,
                width = width,
                height = height,
                template = template,
                colorInt = effect.ghostColorInt,
                opacity = effect.ghostOpacity,
                densityDpi = densityDpi,
                calibrationScale = calibrationScale,
                previewScale = previewScale
            )
        }

        // Gambar Burn-In Brush Strokes + Eraser
        effect.burnInStrokes.forEach { stroke ->
            drawBurnInStroke(
                canvas = canvas,
                width = width,
                height = height,
                stroke = stroke,
                densityDpi = densityDpi,
                calibrationScale = calibrationScale,
                previewScale = previewScale
            )
        }

        canvas.restoreToCount(layerId)

        // 2. Layer Pixel & Line Defects (Tajam 100%, tanpa blur/glow)
        effect.defects.forEach { defect ->
            if (!shouldShowThisFrame(defect, nowMs)) return@forEach

            sharpPaint.color = defect.colorInt
            sharpPaint.alpha = (defect.opacity.coerceIn(0.1f, 1f) * 255).toInt()

            val pxSize = max(1f, dpToPx(defect.sizeDp, densityDpi, calibrationScale, previewScale))
            val cx = defect.xPercent * width
            val cy = defect.yPercent * height

            when (defect.type) {
                DefectType.DEAD_PIXEL -> {
                    sharpPaint.color = Color.BLACK
                    canvas.drawRect(cx, cy, cx + pxSize, cy + pxSize, sharpPaint)
                }

                DefectType.STUCK_PIXEL -> {
                    canvas.drawRect(cx, cy, cx + pxSize, cy + pxSize, sharpPaint)
                }

                DefectType.HOT_PIXEL -> {
                    sharpPaint.color = Color.WHITE
                    canvas.drawRect(cx, cy, cx + pxSize, cy + pxSize, sharpPaint)
                }

                DefectType.DEAD_CLUSTER -> {
                    sharpPaint.color = defect.colorInt
                    val rng = Random(defect.clusterSeed)
                    val count = 18 + rng.nextInt(25) // 18 - 42 dead pixel acak
                    val spread = pxSize * 6.5f
                    repeat(count) {
                        val ox = (rng.nextFloat() - 0.5f) * spread * (0.4f + rng.nextFloat())
                        val oy = (rng.nextFloat() - 0.5f) * spread * (0.4f + rng.nextFloat())
                        val dotSize = max(1f, pxSize * (0.6f + rng.nextFloat() * 0.6f))
                        canvas.drawRect(cx + ox, cy + oy, cx + ox + dotSize, cy + oy + dotSize, sharpPaint)
                    }
                }

                DefectType.VERTICAL_LINE -> {
                    val startY = if (defect.fullLength) 0f else cy
                    val endY = if (defect.fullLength) height else (cy + height * defect.lengthPercent).coerceAtMost(height)
                    canvas.drawRect(cx, startY, cx + pxSize, endY, sharpPaint)
                }

                DefectType.HORIZONTAL_LINE -> {
                    val startX = if (defect.fullLength) 0f else cx
                    val endX = if (defect.fullLength) width else (cx + width * defect.lengthPercent).coerceAtMost(width)
                    canvas.drawRect(startX, cy, endX, cy + pxSize, sharpPaint)
                }
            }
        }
    }

    private fun shouldShowThisFrame(defect: PixelDefect, nowMs: Long): Boolean {
        if (!defect.flickerEnabled) return true
        val bucket = nowMs / defect.flickerSpeed.intervalMs
        return when (defect.flickerPattern) {
            FlickerPattern.REGULAR -> bucket % 2L == 0L
            FlickerPattern.RANDOM -> {
                val hash = (bucket * 1103515245L + defect.clusterSeed) and 0x7FFFFFFFL
                (hash % 10L) > 2L
            }
        }
    }

    private fun drawBurnInStroke(
        canvas: Canvas,
        width: Float,
        height: Float,
        stroke: BurnInStroke,
        densityDpi: Int,
        calibrationScale: Float,
        previewScale: Float
    ) {
        if (stroke.points.isEmpty()) return

        val strokePx = max(2f, dpToPx(stroke.sizeDp * 0.5f, densityDpi, calibrationScale, previewScale))
        burnPaint.reset()
        burnPaint.isAntiAlias = true
        burnPaint.style = Paint.Style.STROKE
        burnPaint.strokeWidth = strokePx

        if (stroke.isEraser) {
            burnPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            burnPaint.strokeCap = Paint.Cap.ROUND
            burnPaint.strokeJoin = Paint.Join.ROUND
        } else {
            burnPaint.xfermode = null
            burnPaint.color = stroke.colorInt
            burnPaint.alpha = (stroke.opacity.coerceIn(0.05f, 0.60f) * 255).toInt()
            if (stroke.shape == BrushShape.SOFT_ROUND) {
                burnPaint.strokeCap = Paint.Cap.ROUND
                burnPaint.strokeJoin = Paint.Join.ROUND
                burnPaint.maskFilter = BlurMaskFilter(max(2f, strokePx * 0.45f), BlurMaskFilter.Blur.NORMAL)
            } else {
                burnPaint.strokeCap = Paint.Cap.SQUARE
                burnPaint.strokeJoin = Paint.Join.MITER
                burnPaint.maskFilter = null
            }
        }

        val path = Path()
        val first = stroke.points.first()
        path.moveTo(first.xPercent * width, first.yPercent * height)
        if (stroke.points.size == 1) {
            path.lineTo(first.xPercent * width + 0.5f, first.yPercent * height + 0.5f)
        } else {
            for (i in 1 until stroke.points.size) {
                val p = stroke.points[i]
                path.lineTo(p.xPercent * width, p.yPercent * height)
            }
        }
        canvas.drawPath(path, burnPaint)
        burnPaint.maskFilter = null
        burnPaint.xfermode = null
    }

    private fun drawGhostTemplate(
        canvas: Canvas,
        width: Float,
        height: Float,
        template: GhostTemplate,
        colorInt: Int,
        opacity: Float,
        densityDpi: Int,
        calibrationScale: Float,
        previewScale: Float
    ) {
        ghostPaint.reset()
        ghostPaint.isAntiAlias = true
        ghostPaint.color = colorInt
        ghostPaint.alpha = (opacity.coerceIn(0.05f, 0.60f) * 255).toInt()
        val blurRadius = max(1.5f, dpToPx(3.5f, densityDpi, calibrationScale, previewScale))
        ghostPaint.maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)

        when (template) {
            GhostTemplate.STATUS_BAR -> {
                val barH = height * 0.042f
                // Jam kiri
                ghostPaint.textSize = barH * 0.58f
                ghostPaint.isFakeBoldText = true
                canvas.drawText("12:30", width * 0.06f, barH * 0.72f, ghostPaint)
                // Ikon sinyal & baterai kanan
                val batW = width * 0.065f
                val batH = barH * 0.38f
                val batX = width * 0.87f
                val batY = barH * 0.32f
                canvas.drawRoundRect(RectF(batX, batY, batX + batW, batY + batH), 4f, 4f, ghostPaint)
                for (i in 0..3) {
                    val bx = width * 0.76f + i * (width * 0.018f)
                    val bh = barH * (0.14f + i * 0.07f)
                    canvas.drawRect(bx, batY + batH - bh, bx + width * 0.01f, batY + batH, ghostPaint)
                }
            }

            GhostTemplate.KEYBOARD -> {
                val kbTop = height * 0.66f
                val kbHeight = height * 0.31f
                val rows = listOf(10, 9, 7)
                val rowH = kbHeight / 4.4f
                val padX = width * 0.025f

                rows.forEachIndexed { rowIdx, count ->
                    val y = kbTop + rowIdx * (rowH * 1.05f)
                    val totalW = width - padX * 2
                    val keyW = (totalW / count) * 0.86f
                    val gap = (totalW - keyW * count) / max(1, count - 1)
                    val rowOffset = if (rowIdx == 1) keyW * 0.35f else if (rowIdx == 2) keyW * 0.9f else 0f
                    for (k in 0 until count) {
                        val x = padX + rowOffset + k * (keyW + gap * 0.85f)
                        if (x + keyW <= width - padX) {
                            canvas.drawRoundRect(
                                RectF(x, y, x + keyW, y + rowH * 0.82f),
                                8f, 8f, ghostPaint
                            )
                        }
                    }
                }
                // Spacebar
                val spaceY = kbTop + 3 * (rowH * 1.05f)
                canvas.drawRoundRect(
                    RectF(width * 0.25f, spaceY, width * 0.75f, spaceY + rowH * 0.8f),
                    10f, 10f, ghostPaint
                )
            }

            GhostTemplate.YOUTUBE_LOGO -> {
                val boxW = width * 0.32f
                val boxH = boxW * 0.7f
                val cx = width * 0.5f
                val cy = height * 0.35f
                val rect = RectF(cx - boxW / 2, cy - boxH / 2, cx + boxW / 2, cy + boxH / 2)
                canvas.drawRoundRect(rect, boxH * 0.25f, boxH * 0.25f, ghostPaint)

                // Segitiga play di tengah (transparan/kontras)
                val playPaint = Paint(ghostPaint).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                val tri = Path().apply {
                    moveTo(cx - boxW * 0.12f, cy - boxH * 0.22f)
                    lineTo(cx + boxW * 0.18f, cy)
                    lineTo(cx - boxW * 0.12f, cy + boxH * 0.22f)
                    close()
                }
                canvas.drawPath(tri, playPaint)
            }
        }
        ghostPaint.maskFilter = null
    }
}
