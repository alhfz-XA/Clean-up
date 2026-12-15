package com.pixelghost.prank

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.max
import kotlin.random.Random

object IpsDefectRenderer {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val defectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val ghostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val reusablePath = Path()
    private val reusableRect = RectF()
    private val dstOutXfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)

    private var cachedBitmap: Bitmap? = null
    private var cachedKey: String = ""

    fun hasAnimatedDefects(effect: PrankEffectConfig): Boolean {
        return effect.defects.any { it.effectiveBlinkIntervalMs() > 0L }
    }

    fun clearCache() {
        cachedBitmap?.recycle()
        cachedBitmap = null
        cachedKey = ""
    }

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        effect: PrankEffectConfig,
        densityDpi: Int,
        calibrationScale: Float = 1f,
        nowMs: Long = System.currentTimeMillis(),
        previewScale: Float = 1f,
        useCache: Boolean = false
    ) {
        if (width <= 0f || height <= 0f) return
        val density = (densityDpi / 160f).coerceAtLeast(1f)
        val scale = density * calibrationScale * previewScale

        if (useCache) {
            val wInt = width.toInt()
            val hInt = height.toInt()
            val key = "${wInt}x${hInt}_${scale}_${effect.hashCode()}"
            var bmp = cachedBitmap
            if (bmp == null || bmp.isRecycled || cachedKey != key) {
                bmp?.recycle()
                bmp = Bitmap.createBitmap(wInt, hInt, Bitmap.Config.ARGB_8888)
                val cacheCanvas = Canvas(bmp)
                renderStaticLayers(cacheCanvas, width, height, effect, scale)
                cachedBitmap = bmp
                cachedKey = key
            }
            canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
            renderDefects(canvas, width, height, effect.defects, scale, nowMs, onlyFlickering = true)
        } else {
            renderStaticLayers(canvas, width, height, effect, scale)
            renderDefects(canvas, width, height, effect.defects, scale, nowMs, onlyFlickering = false)
        }
    }

    private fun renderStaticLayers(
        canvas: Canvas,
        width: Float,
        height: Float,
        effect: PrankEffectConfig,
        scale: Float
    ) {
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

        if (effect.burnInStrokes.isNotEmpty()) {
            val hasEraser = effect.burnInStrokes.any { it.isEraser }
            val layerId = if (hasEraser) canvas.saveLayer(0f, 0f, width, height, null) else -1

            for (stroke in effect.burnInStrokes) {
                if (stroke.points.isEmpty()) continue
                val strokeWidthPx = max(2f, stroke.sizeDp * scale)
                strokePaint.strokeWidth = strokeWidthPx
                strokePaint.strokeCap = if (stroke.shape == BrushShape.SHARP_SQUARE) {
                    Paint.Cap.SQUARE
                } else {
                    Paint.Cap.ROUND
                }

                if (stroke.isEraser) {
                    strokePaint.xfermode = dstOutXfermode
                    strokePaint.color = AndroidColor.BLACK
                    strokePaint.alpha = (stroke.opacity.coerceIn(0.01f, 1f) * 255f).toInt()
                    strokePaint.maskFilter = if (stroke.shape == BrushShape.SOFT_ROUND) {
                        BlurMaskFilter(max(2f, strokeWidthPx * 0.35f), BlurMaskFilter.Blur.NORMAL)
                    } else {
                        null
                    }
                } else {
                    strokePaint.xfermode = null
                    strokePaint.color = stroke.colorInt
                    strokePaint.alpha = (stroke.opacity.coerceIn(0f, 1f) * 255f).toInt()
                    strokePaint.maskFilter = if (stroke.shape == BrushShape.SOFT_ROUND) {
                        BlurMaskFilter(max(2f, strokeWidthPx * 0.35f), BlurMaskFilter.Blur.NORMAL)
                    } else {
                        null
                    }
                }

                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    canvas.drawPoint(p.xPercent * width, p.yPercent * height, strokePaint)
                } else {
                    reusablePath.reset()
                    val first = stroke.points.first()
                    reusablePath.moveTo(first.xPercent * width, first.yPercent * height)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        reusablePath.lineTo(pt.xPercent * width, pt.yPercent * height)
                    }
                    canvas.drawPath(reusablePath, strokePaint)
                }
            }
            strokePaint.xfermode = null
            strokePaint.maskFilter = null
            if (layerId != -1) {
                canvas.restoreToCount(layerId)
            }
        }

        renderDefects(canvas, width, height, effect.defects, scale, 0L, onlyStatic = true)
    }

    private fun renderDefects(
        canvas: Canvas,
        width: Float,
        height: Float,
        defects: List<PixelDefect>,
        scale: Float,
        nowMs: Long,
        onlyStatic: Boolean = false,
        onlyFlickering: Boolean = false
    ) {
        if (defects.isEmpty()) return

        for (defect in defects) {
            val intervalMs = defect.effectiveBlinkIntervalMs()
            val isAnimated = intervalMs > 0L
            if (onlyStatic && isAnimated) continue
            if (onlyFlickering && !isAnimated) continue
            if (isAnimated && !isDefectVisibleNow(defect, intervalMs, nowMs)) continue

            val cx = defect.xPercent * width
            val cy = defect.yPercent * height
            val sizePx = max(2f, defect.sizeDp * scale)
            val alphaInt = (defect.opacity.coerceIn(0f, 1f) * 255f).toInt()
            val useRgb = defect.isRgbSubpixel && defect.supportsRgbMode()

            when (defect.type) {
                DefectType.DEAD_PIXEL, DefectType.STUCK_PIXEL -> {
                    if (useRgb) {
                        drawRgbSubpixelBlock(canvas, cx, cy, sizePx, alphaInt)
                    } else {
                        defectPaint.color = defect.colorInt
                        defectPaint.alpha = alphaInt
                        val half = sizePx / 2f
                        canvas.drawRect(cx - half, cy - half, cx + half, cy + half, defectPaint)
                    }
                }

                DefectType.VERTICAL_LINE -> {
                    defectPaint.color = defect.colorInt
                    defectPaint.alpha = alphaInt
                    val halfW = max(1f, sizePx / 2f)
                    val lineH = if (defect.fullLength) height else height * defect.lengthPercent
                    val top = if (defect.fullLength) 0f else (cy - lineH / 2f).coerceIn(0f, height)
                    val bottom = if (defect.fullLength) height else (cy + lineH / 2f).coerceIn(0f, height)
                    canvas.drawRect(cx - halfW, top, cx + halfW, bottom, defectPaint)
                }

                DefectType.HORIZONTAL_LINE -> {
                    defectPaint.color = defect.colorInt
                    defectPaint.alpha = alphaInt
                    val halfH = max(1f, sizePx / 2f)
                    val lineW = if (defect.fullLength) width else width * defect.lengthPercent
                    val left = if (defect.fullLength) 0f else (cx - lineW / 2f).coerceIn(0f, width)
                    val right = if (defect.fullLength) width else (cx + lineW / 2f).coerceIn(0f, width)
                    canvas.drawRect(left, cy - halfH, right, cy + halfH, defectPaint)
                }

                DefectType.PIXEL_CLUSTER -> {
                    val rng = Random(defect.clusterSeed)
                    val spread = sizePx * 2.5f
                    for (i in 0 until 18) {
                        val dx = (rng.nextFloat() - 0.5f) * 2f * spread
                        val dy = (rng.nextFloat() - 0.5f) * 2f * spread
                        val dotSize = max(2f, sizePx * (0.35f + rng.nextFloat() * 0.65f))
                        if (useRgb) {
                            drawRgbSubpixelBlock(canvas, cx + dx, cy + dy, dotSize, alphaInt)
                        } else {
                            defectPaint.color = defect.colorInt
                            defectPaint.alpha = alphaInt
                            canvas.drawRect(cx + dx, cy + dy, cx + dx + dotSize, cy + dy + dotSize, defectPaint)
                        }
                    }
                }
            }
        }
    }

    private fun drawRgbSubpixelBlock(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        alphaInt: Int
    ) {
        val half = sizePx / 2f
        val left = cx - half
        val top = cy - half
        val bottom = cy + half
        val subW = sizePx / 3f

        defectPaint.color = AndroidColor.RED
        defectPaint.alpha = alphaInt
        canvas.drawRect(left, top, left + subW, bottom, defectPaint)

        defectPaint.color = AndroidColor.GREEN
        defectPaint.alpha = alphaInt
        canvas.drawRect(left + subW, top, left + subW * 2f, bottom, defectPaint)

        defectPaint.color = AndroidColor.BLUE
        defectPaint.alpha = alphaInt
        canvas.drawRect(left + subW * 2f, top, left + sizePx, bottom, defectPaint)
    }

    private fun isDefectVisibleNow(defect: PixelDefect, intervalMs: Long, nowMs: Long): Boolean {
        val bucket = nowMs / intervalMs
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
        ghostPaint.color = colorInt
        ghostPaint.alpha = (opacity.coerceIn(0f, 1f) * 255f).toInt()
        ghostPaint.maskFilter = BlurMaskFilter(max(1.5f, 2f * scale), BlurMaskFilter.Blur.NORMAL)

        if (GhostTemplate.STATUS_BAR in templates) {
            val barH = height * 0.032f
            val iconSize = barH * 0.45f
            val yCenter = barH * 0.55f
            reusableRect.set(width * 0.06f, yCenter - iconSize / 2f, width * 0.18f, yCenter + iconSize / 2f)
            canvas.drawRoundRect(reusableRect, 4f, 4f, ghostPaint)
            reusableRect.set(width * 0.78f, yCenter - iconSize / 2f, width * 0.94f, yCenter + iconSize / 2f)
            canvas.drawRoundRect(reusableRect, 4f, 4f, ghostPaint)
        }

        if (GhostTemplate.NAV_BAR in templates) {
            val navY = height * 0.965f
            val pillW = width * 0.32f
            val pillH = max(4f, 4f * scale)
            reusableRect.set((width - pillW) / 2f, navY - pillH / 2f, (width + pillW) / 2f, navY + pillH / 2f)
            canvas.drawRoundRect(reusableRect, pillH, pillH, ghostPaint)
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
                    reusableRect.set(left, top, left + colW - pad * 2f, top + rowH - pad * 2f)
                    canvas.drawRoundRect(reusableRect, 6f, 6f, ghostPaint)
                }
            }
        }
        ghostPaint.maskFilter = null
    }
}
