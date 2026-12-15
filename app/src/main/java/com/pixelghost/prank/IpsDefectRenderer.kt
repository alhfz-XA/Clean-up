package com.pixelghost.prank

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.max
import kotlin.random.Random

object IpsDefectRenderer {

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        effect: PrankEffectConfig,
        densityDpi: Int,
        calibrationScale: Float = 1f,
        nowMs: Long = System.currentTimeMillis(),
        previewScale: Float = 1f
    ) {
        if (width <= 0f || height <= 0f) return
        val density = (densityDpi / 160f).coerceAtLeast(1f)
        val scale = density * calibrationScale * previewScale

        // 1. Render Ghosting Templates (Status Bar, Nav Bar, Keyboard)
        if (effect.ghostTemplates.isNotEmpty() && effect.ghostOpacity > 0f) {
            drawGhostTemplates(
                canvas = canvas,
                width = width,
                height = height,
                templates = effect.ghostTemplates,
                opacity = effect.ghostOpacity,
                colorInt = effect.ghostColorInt,
                scale = scale
            )
        }

        // 2. Render Burn-In Strokes (dengan layer terpisah agar Eraser bekerja bersih)
        if (effect.burnInStrokes.isNotEmpty()) {
            val layerId = canvas.saveLayer(0f, 0f, width, height, null)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
            }

            for (stroke in effect.burnInStrokes) {
                if (stroke.points.isEmpty()) continue
                val strokeWidthPx = max(2f, stroke.sizeDp * scale)
                paint.strokeWidth = strokeWidthPx
                paint.strokeCap = if (stroke.shape == BrushShape.SHARP_SQUARE) {
                    Paint.Cap.SQUARE
                } else {
                    Paint.Cap.ROUND
                }

                if (stroke.isEraser) {
                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    paint.maskFilter = null
                    paint.alpha = 255
                } else {
                    paint.xfermode = null
                    paint.color = stroke.colorInt
                    paint.alpha = (stroke.opacity.coerceIn(0f, 1f) * 255f).toInt()
                    paint.maskFilter = if (stroke.shape == BrushShape.SOFT_ROUND) {
                        BlurMaskFilter(max(2f, strokeWidthPx * 0.35f), BlurMaskFilter.Blur.NORMAL)
                    } else {
                        null
                    }
                }

                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    canvas.drawPoint(p.xPercent * width, p.yPercent * height, paint)
                } else {
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(first.xPercent * width, first.yPercent * height)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        path.lineTo(pt.xPercent * width, pt.yPercent * height)
                    }
                    canvas.drawPath(path, paint)
                }
            }
            paint.xfermode = null
            paint.maskFilter = null
            canvas.restoreToCount(layerId)
        }

        // 3. Render Pixel Defects (Dead Pixel, Stuck Pixel, Lines, Cluster)
        if (effect.defects.isNotEmpty()) {
            val defectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }

            for (defect in effect.defects) {
                if (!isDefectVisibleNow(defect, nowMs)) continue

                val cx = defect.xPercent * width
                val cy = defect.yPercent * height
                val sizePx = max(1.5f, defect.sizeDp * scale)

                defectPaint.color = defect.colorInt
                defectPaint.alpha = (defect.opacity.coerceIn(0f, 1f) * 255f).toInt()

                when (defect.type) {
                    DefectType.DEAD_PIXEL, DefectType.STUCK_PIXEL -> {
                        val half = sizePx / 2f
                        canvas.drawRect(cx - half, cy - half, cx + half, cy + half, defectPaint)
                    }

                    DefectType.VERTICAL_LINE -> {
                        val halfW = max(1f, sizePx / 2f)
                        val lineH = if (defect.fullLength) height else height * defect.lengthPercent
                        val top = if (defect.fullLength) 0f else (cy - lineH / 2f).coerceIn(0f, height)
                        val bottom = if (defect.fullLength) height else (cy + lineH / 2f).coerceIn(0f, height)
                        canvas.drawRect(cx - halfW, top, cx + halfW, bottom, defectPaint)
                    }

                    DefectType.HORIZONTAL_LINE -> {
                        val halfH = max(1f, sizePx / 2f)
                        val lineW = if (defect.fullLength) width else width * defect.lengthPercent
                        val left = if (defect.fullLength) 0f else (cx - lineW / 2f).coerceIn(0f, width)
                        val right = if (defect.fullLength) width else (cx + lineW / 2f).coerceIn(0f, width)
                        canvas.drawRect(left, cy - halfH, right, cy + halfH, defectPaint)
                    }

                    DefectType.PIXEL_CLUSTER -> {
                        val rng = Random(defect.clusterSeed)
                        val spread = sizePx * 2.5f
                        val count = 18
                        for (i in 0 until count) {
                            val dx = (rng.nextFloat() - 0.5f) * 2f * spread
                            val dy = (rng.nextFloat() - 0.5f) * 2f * spread
                            val dotSize = max(1.5f, sizePx * (0.35f + rng.nextFloat() * 0.65f))
                            canvas.drawRect(
                                cx + dx,
                                cy + dy,
                                cx + dx + dotSize,
                                cy + dy + dotSize,
                                defectPaint
                            )
                        }
                    }
                }
            }
        }
    }

    private fun isDefectVisibleNow(defect: PixelDefect, nowMs: Long): Boolean {
        if (!defect.flickerEnabled) return true
        val bucket = nowMs / defect.flickerSpeed.intervalMs
        return when (defect.flickerPattern) {
            FlickerPattern.REGULAR -> (bucket % 2L) == 0L
            FlickerPattern.RANDOM -> Random(bucket + defect.clusterSeed).nextFloat() > 0.35f
        }
    }

    private fun drawGhostTemplates(
        canvas: Canvas,
        width: Float,
        height: Float,
        templates: Set<GhostTemplate>,
        opacity: Float,
        colorInt: Int,
        scale: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            alpha = (opacity.coerceIn(0f, 1f) * 255f).toInt()
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(max(1.5f, 2f * scale), BlurMaskFilter.Blur.NORMAL)
        }

        if (GhostTemplate.STATUS_BAR in templates) {
            val barH = height * 0.032f
            val iconSize = barH * 0.45f
            val yCenter = barH * 0.55f
            // Simulasi ikon jam di kiri & sinyal/baterai di kanan
            canvas.drawRoundRect(
                RectF(width * 0.06f, yCenter - iconSize / 2f, width * 0.18f, yCenter + iconSize / 2f),
                4f, 4f, paint
            )
            canvas.drawRoundRect(
                RectF(width * 0.78f, yCenter - iconSize / 2f, width * 0.94f, yCenter + iconSize / 2f),
                4f, 4f, paint
            )
        }

        if (GhostTemplate.NAV_BAR in templates) {
            val navY = height * 0.965f
            val pillW = width * 0.32f
            val pillH = max(4f, 4f * scale)
            canvas.drawRoundRect(
                RectF((width - pillW) / 2f, navY - pillH / 2f, (width + pillW) / 2f, navY + pillH / 2f),
                pillH, pillH, paint
            )
        }

        if (GhostTemplate.KEYBOARD in templates) {
            val kbTop = height * 0.68f
            val kbBottom = height * 0.93f
            val rows = 4
            val cols = 9
            val rowH = (kbBottom - kbTop) / rows
            val colW = (width * 0.92f) / cols
            val startX = width * 0.04f
            val pad = max(2f, 3f * scale)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val left = startX + c * colW + pad
                    val top = kbTop + r * rowH + pad
                    val right = left + colW - pad * 2f
                    val bottom = top + rowH - pad * 2f
                    canvas.drawRoundRect(RectF(left, top, right, bottom), 6f, 6f, paint)
                }
            }
        }
    }
}
