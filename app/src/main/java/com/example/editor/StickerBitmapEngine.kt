package com.example.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.data.model.CropShape
import com.example.data.model.DrawStroke
import com.example.data.model.EditorLayer
import com.example.data.model.EditorSnapshot
import com.example.data.model.StickerFont
import com.example.data.model.StickerValidationResult
import com.example.data.model.TextGradientPresets
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object StickerBitmapEngine {

    const val STICKER_SIZE = 512
    const val TRAY_ICON_SIZE = 96
    const val MAX_STICKER_BYTES = 100 * 1024 // 100 KB WhatsApp limit
    const val MAX_TRAY_BYTES = 50 * 1024 // 50 KB WhatsApp limit

    /**
     * Decodes a Bitmap safely from a Photo Picker or SAF Uri, capped at [maxDim] px
     * to prevent OOM while keeping crisp quality for 512x512 editing.
     */
    fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sample = 1
            while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                sample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            ensureArgb8888(scaleToMax(decoded, maxDim))
        } catch (_: Exception) {
            null
        }
    }

    fun ensureArgb8888(src: Bitmap): Bitmap {
        return if (src.config == Bitmap.Config.ARGB_8888 && src.isMutable) {
            src
        } else {
            src.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    fun scaleToMax(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val largest = max(w, h)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        val nw = max(1, (w * ratio).toInt())
        val nh = max(1, (h * ratio).toInt())
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }

    /**
     * Real on-device edge-seeded background removal using multi-seed color distance BFS
     * flood-fill from image borders + gentle alpha edge feathering.
     * Operates on a downscaled copy for snappy interactive slider response.
     */
    fun removeBackground(source: Bitmap, tolerance: Float): Bitmap {
        val work = ensureArgb8888(scaleToMax(source, 512))
        val w = work.width
        val h = work.height
        val pixels = IntArray(w * h)
        work.getPixels(pixels, 0, w, 0, 0, w, h)

        // Check if image already has significant transparency around borders
        var transparentBorder = 0
        val borderTotal = (w * 2) + (h * 2)
        for (x in 0 until w) {
            if (Color.alpha(pixels[x]) < 20) transparentBorder++
            if (Color.alpha(pixels[(h - 1) * w + x]) < 20) transparentBorder++
        }
        for (y in 0 until h) {
            if (Color.alpha(pixels[y * w]) < 20) transparentBorder++
            if (Color.alpha(pixels[y * w + (w - 1)]) < 20) transparentBorder++
        }
        if (transparentBorder > borderTotal * 0.7f) {
            return work
        }

        // Sample average background RGB from the 4 corners & mid-edges
        val sampleCoords = listOf(
            0 to 0, (w - 1) to 0, 0 to (h - 1), (w - 1) to (h - 1),
            (w / 2) to 0, (w / 2) to (h - 1), 0 to (h / 2), (w - 1) to (h / 2)
        )
        val seedColors = sampleCoords.map { (sx, sy) -> pixels[sy * w + sx] }
        val maxDist = (tolerance.coerceIn(0.05f, 0.75f) * 441.67f) // sqrt(255^2 * 3)
        val featherZone = maxDist * 0.22f

        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()

        // Enqueue all border pixels close to any corner/edge seed color
        fun tryEnqueue(x: Int, y: Int, refR: Int, refG: Int, refB: Int) {
            val idx = y * w + x
            if (visited[idx]) return
            val c = pixels[idx]
            val a = Color.alpha(c)
            if (a == 0) {
                visited[idx] = true
                queue.add(idx)
                return
            }
            val dist = colorDist(c, refR, refG, refB)
            if (dist <= maxDist) {
                visited[idx] = true
                queue.add(idx)
            }
        }

        for (x in 0 until w) {
            val topC = pixels[x]
            if (seedColors.any { colorDist(topC, Color.red(it), Color.green(it), Color.blue(it)) <= maxDist }) {
                visited[x] = true
                queue.add(x)
            }
            val botIdx = (h - 1) * w + x
            val botC = pixels[botIdx]
            if (seedColors.any { colorDist(botC, Color.red(it), Color.green(it), Color.blue(it)) <= maxDist }) {
                visited[botIdx] = true
                queue.add(botIdx)
            }
        }
        for (y in 0 until h) {
            val lIdx = y * w
            val lC = pixels[lIdx]
            if (!visited[lIdx] && seedColors.any { colorDist(lC, Color.red(it), Color.green(it), Color.blue(it)) <= maxDist }) {
                visited[lIdx] = true
                queue.add(lIdx)
            }
            val rIdx = y * w + (w - 1)
            val rC = pixels[rIdx]
            if (!visited[rIdx] && seedColors.any { colorDist(rC, Color.red(it), Color.green(it), Color.blue(it)) <= maxDist }) {
                visited[rIdx] = true
                queue.add(rIdx)
            }
        }

        val dirs = intArrayOf(1, 0, -1, 0, 0, 1, 0, -1)
        val softEdge = FloatArray(w * h) { -1f }

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val x = idx % w
            val y = idx / w
            val c = pixels[idx]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            // Fully remove flood-filled pixel
            pixels[idx] = Color.argb(0, r, g, b)

            var d = 0
            while (d < 8) {
                val nx = x + dirs[d]
                val ny = y + dirs[d + 1]
                d += 2
                if (nx in 0 until w && ny in 0 until h) {
                    val nIdx = ny * w + nx
                    if (!visited[nIdx]) {
                        val nc = pixels[nIdx]
                        val distToNeighbor = colorDist(nc, r, g, b)
                        val distToSeed = seedColors.minOf {
                            colorDist(nc, Color.red(it), Color.green(it), Color.blue(it))
                        }
                        if (distToSeed <= maxDist && distToNeighbor <= maxDist * 0.65f) {
                            visited[nIdx] = true
                            queue.add(nIdx)
                        } else if (distToSeed <= maxDist + featherZone && softEdge[nIdx] < 0f) {
                            val ratio = ((distToSeed - maxDist) / featherZone).coerceIn(0f, 1f)
                            softEdge[nIdx] = ratio
                        }
                    }
                }
            }
        }

        // Apply soft alpha feathering on the boundary pixels
        for (i in pixels.indices) {
            val ratio = softEdge[i]
            if (ratio >= 0f) {
                val c = pixels[i]
                val newAlpha = (Color.alpha(c) * ratio).toInt().coerceIn(0, 255)
                pixels[i] = Color.argb(newAlpha, Color.red(c), Color.green(c), Color.blue(c))
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun colorDist(c: Int, r: Int, g: Int, b: Int): Float {
        val dr = (Color.red(c) - r).toFloat()
        val dg = (Color.green(c) - g).toFloat()
        val db = (Color.blue(c) - b).toFloat()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    /**
     * Composes the full 512x512 transparent sticker from base image + snapshot.
     */
    fun composeSticker(
        context: Context,
        baseBitmap: Bitmap?,
        processedBase: Bitmap?,
        snapshot: EditorSnapshot,
        outputSize: Int = STICKER_SIZE
    ): Bitmap {
        val result = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val subjectLayer = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val subjectCanvas = Canvas(subjectLayer)

        val activeBase = if (snapshot.removeBgEnabled && processedBase != null) processedBase else baseBitmap

        // 1. Draw transformed & crop-masked base image
        if (activeBase != null) {
            val masked = applyCropMask(activeBase, snapshot.cropShape)
            val marginFactor = if (snapshot.whiteBorderWidth > 0f) 0.86f else 0.94f
            val fitScale = min(
                (outputSize * marginFactor) / masked.width.toFloat(),
                (outputSize * marginFactor) / masked.height.toFloat()
            )
            val finalScale = fitScale * snapshot.baseScale

            val matrix = Matrix().apply {
                postTranslate(-masked.width / 2f, -masked.height / 2f)
                postScale(
                    if (snapshot.flipHorizontal) -finalScale else finalScale,
                    if (snapshot.flipVertical) -finalScale else finalScale
                )
                postRotate(snapshot.baseRotationDeg)
                postTranslate(
                    outputSize / 2f + snapshot.baseOffsetX * outputSize,
                    outputSize / 2f + snapshot.baseOffsetY * outputSize
                )
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            subjectCanvas.drawBitmap(masked, matrix, paint)
        }

        // 2. Apply freehand draw & eraser strokes to subject layer so eraser works cleanly on transparent bg
        if (snapshot.strokes.isNotEmpty()) {
            drawStrokes(subjectCanvas, snapshot.strokes, outputSize.toFloat())
        }

        // 3. Draw white die-cut sticker border around alpha silhouette (before text/emoji or around all)
        val canvas = Canvas(result)
        val scaleFactor = outputSize / STICKER_SIZE.toFloat()
        val borderPx = snapshot.whiteBorderWidth * scaleFactor
        if (borderPx > 0.5f && activeBase != null) {
            val alphaSilhouette = extractWhiteOutline(subjectLayer, borderPx)
            canvas.drawBitmap(alphaSilhouette, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
            alphaSilhouette.recycle()
        }
        canvas.drawBitmap(subjectLayer, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        subjectLayer.recycle()

        // 4. Draw Emoji & Text layers on top
        snapshot.layers.filter { it.isVisible }.forEach { layer ->
            when (layer) {
                is EditorLayer.EmojiLayer -> drawEmojiLayer(canvas, layer, outputSize.toFloat(), scaleFactor)
                is EditorLayer.TextLayer -> drawTextLayer(context, canvas, layer, outputSize.toFloat(), scaleFactor)
            }
        }

        return result
    }

    private fun applyCropMask(src: Bitmap, shape: CropShape): Bitmap {
        if (shape == CropShape.ORIGINAL) return src
        val w = src.width
        val h = src.height
        val targetW: Int
        val targetH: Int
        val offsetX: Int
        val offsetY: Int
        if (shape == CropShape.ORIGINAL) {
            return src
        } else {
            val side = min(w, h)
            targetW = side
            targetH = side
            offsetX = (w - side) / 2
            offsetY = (h - side) / 2
        }

        val square = Bitmap.createBitmap(src, offsetX, offsetY, targetW, targetH)
        if (shape == CropShape.SQUARE) return square

        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val path = Path()
        val s = targetW.toFloat()
        when (shape) {
            CropShape.CIRCLE -> path.addOval(RectF(0f, 0f, s, s), Path.Direction.CW)
            CropShape.ROUNDED -> {
                val r = s * 0.18f
                path.addRoundRect(RectF(0f, 0f, s, s), r, r, Path.Direction.CW)
            }
            CropShape.HEART -> {
                path.moveTo(s * 0.5f, s * 0.90f)
                path.cubicTo(s * 0.10f, s * 0.62f, s * 0.02f, s * 0.25f, s * 0.28f, s * 0.14f)
                path.cubicTo(s * 0.42f, s * 0.09f, s * 0.50f, s * 0.22f, s * 0.50f, s * 0.28f)
                path.cubicTo(s * 0.50f, s * 0.22f, s * 0.58f, s * 0.09f, s * 0.72f, s * 0.14f)
                path.cubicTo(s * 0.98f, s * 0.25f, s * 0.90f, s * 0.62f, s * 0.50f, s * 0.90f)
                path.close()
            }
            CropShape.STAR -> {
                val cx = s / 2f
                val cy = s / 2f
                val outerR = s * 0.48f
                val innerR = s * 0.22f
                for (i in 0 until 10) {
                    val angle = Math.toRadians((-90.0 + i * 36.0))
                    val rad = if (i % 2 == 0) outerR else innerR
                    val px = cx + (cos(angle) * rad).toFloat()
                    val py = cy + (sin(angle) * rad).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            else -> path.addRect(RectF(0f, 0f, s, s), Path.Direction.CW)
        }

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawPath(path, maskPaint)
        maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(square, 0f, 0f, maskPaint)
        if (square !== src) square.recycle()
        return out
    }

    /**
     * Generates a crisp white die-cut outline around any non-transparent pixel silhouette
     * using circular radial stamping (fast on 512px and completely crisp with zero halo).
     */
    private fun extractWhiteOutline(src: Bitmap, radiusPx: Float): Bitmap {
        val alphaOnly = src.extractAlpha()
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            isFilterBitmap = true
        }
        val steps = 16
        for (i in 0 until steps) {
            val angle = (2.0 * Math.PI * i) / steps
            val dx = (cos(angle) * radiusPx).toFloat()
            val dy = (sin(angle) * radiusPx).toFloat()
            c.drawBitmap(alphaOnly, dx, dy, whitePaint)
        }
        // Fill inner ring for thick borders
        if (radiusPx > 7f) {
            val innerR = radiusPx * 0.55f
            for (i in 0 until 10) {
                val angle = (2.0 * Math.PI * i) / 10
                c.drawBitmap(
                    alphaOnly,
                    (cos(angle) * innerR).toFloat(),
                    (sin(angle) * innerR).toFloat(),
                    whitePaint
                )
            }
        }
        alphaOnly.recycle()
        return out
    }

    private fun drawStrokes(canvas: Canvas, strokes: List<DrawStroke>, size: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val path = Path()
            val p0 = stroke.points.first()
            path.moveTo(p0.x * size, p0.y * size)
            for (i in 1 until stroke.points.size) {
                val pt = stroke.points[i]
                path.lineTo(pt.x * size, pt.y * size)
            }
            paint.strokeWidth = stroke.strokeWidthPx * (size / STICKER_SIZE.toFloat())
            if (stroke.isEraser) {
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                paint.color = Color.TRANSPARENT
            } else {
                paint.xfermode = null
                paint.color = stroke.colorArgb.toInt()
            }
            if (stroke.points.size == 1) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(p0.x * size, p0.y * size, paint.strokeWidth / 2f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                canvas.drawPath(path, paint)
            }
        }
        paint.xfermode = null
    }

    private fun drawEmojiLayer(
        canvas: Canvas,
        layer: EditorLayer.EmojiLayer,
        canvasSize: Float,
        scaleFactor: Float
    ) {
        canvas.save()
        val cx = canvasSize / 2f + layer.offsetX * canvasSize
        val cy = canvasSize / 2f + layer.offsetY * canvasSize
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)
        canvas.scale(layer.scale, layer.scale)

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 112f * scaleFactor
            textAlign = Paint.Align.CENTER
        }
        val fm = paint.fontMetrics
        val baseline = -(fm.ascent + fm.descent) / 2f
        canvas.drawText(layer.emoji, 0f, baseline, paint)
        canvas.restore()
    }

    private fun drawTextLayer(
        context: Context,
        canvas: Canvas,
        layer: EditorLayer.TextLayer,
        canvasSize: Float,
        scaleFactor: Float
    ) {
        if (layer.text.isBlank()) return
        canvas.save()
        val cx = canvasSize / 2f + layer.offsetX * canvasSize
        val cy = canvasSize / 2f + layer.offsetY * canvasSize
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)
        canvas.scale(layer.scale, layer.scale)

        val typeface = loadTypeface(context, layer.font)
        val textSizePx = layer.textSizeSp * scaleFactor
        val lines = layer.text.split("\n")
        val lineHeight = textSizePx * 1.15f
        val startY = -((lines.size - 1) * lineHeight) / 2f

        val basePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
            textAlign = Paint.Align.CENTER
        }
        val fm = basePaint.fontMetrics
        val yAdjust = -(fm.ascent + fm.descent) / 2f

        // Shadow pass
        if (layer.hasShadow) {
            val shadowPaint = TextPaint(basePaint).apply {
                color = Color.argb(150, 0, 0, 0)
                style = Paint.Style.FILL
                maskFilter = BlurMaskFilter(8f * scaleFactor, BlurMaskFilter.Blur.NORMAL)
            }
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, 0f, startY + idx * lineHeight + yAdjust + 5f * scaleFactor, shadowPaint)
            }
        }

        // Outline stroke pass
        if (layer.outlineWidth > 0.2f) {
            val strokePaint = TextPaint(basePaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.outlineWidth * scaleFactor
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                color = layer.outlineColorArgb.toInt()
            }
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, 0f, startY + idx * lineHeight + yAdjust, strokePaint)
            }
        }

        // Fill pass (solid or gradient)
        val fillPaint = TextPaint(basePaint).apply {
            style = Paint.Style.FILL
        }
        val preset = TextGradientPresets.firstOrNull { it.id == layer.gradientId }
        if (preset != null && preset.startColor != null && preset.endColor != null) {
            val maxW = lines.maxOfOrNull { basePaint.measureText(it) } ?: 100f
            fillPaint.shader = LinearGradient(
                -maxW / 2f, -textSizePx / 2f, maxW / 2f, textSizePx / 2f,
                preset.startColor.toInt(),
                preset.endColor.toInt(),
                Shader.TileMode.CLAMP
            )
        } else {
            fillPaint.color = layer.colorArgb.toInt()
        }
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, 0f, startY + idx * lineHeight + yAdjust, fillPaint)
        }

        canvas.restore()
    }

    private fun loadTypeface(context: Context, font: StickerFont): Typeface {
        return try {
            ResourcesCompat.getFont(context, font.fontResId) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }

    /**
     * Compresses a 512x512 Bitmap as transparent WebP strictly <= 100 KB.
     * Iteratively steps quality down until within WhatsApp's 100 KB static sticker budget.
     */
    @Suppress("DEPRECATION")
    fun encodeWebpUnderLimit(bitmap: Bitmap, maxBytes: Int = MAX_STICKER_BYTES): ByteArray {
        val exact512 = if (bitmap.width == STICKER_SIZE && bitmap.height == STICKER_SIZE) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, STICKER_SIZE, STICKER_SIZE, true)
        }

        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

        var quality = 90
        var bestBytes = ByteArray(0)
        while (quality >= 10) {
            val stream = ByteArrayOutputStream()
            exact512.compress(format, quality, stream)
            val bytes = stream.toByteArray()
            bestBytes = bytes
            if (bytes.size <= maxBytes) break
            quality -= 10
        }

        if (exact512 !== bitmap) exact512.recycle()
        return bestBytes
    }

    fun savePngFile(bitmap: Bitmap, dest: File): Long {
        val exact = if (bitmap.width == STICKER_SIZE && bitmap.height == STICKER_SIZE) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, STICKER_SIZE, STICKER_SIZE, true)
        }
        dest.parentFile?.mkdirs()
        FileOutputStream(dest).use { out ->
            exact.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (exact !== bitmap) exact.recycle()
        return dest.length()
    }

    fun saveTrayIcon96(source: Bitmap, dest: File): Long {
        val scaled = Bitmap.createScaledBitmap(source, TRAY_ICON_SIZE, TRAY_ICON_SIZE, true)
        dest.parentFile?.mkdirs()
        val pngStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 100, pngStream)
        var bytes = pngStream.toByteArray()
        if (bytes.size > MAX_TRAY_BYTES) {
            // Fall back to compressed WebP if PNG exceeds 50 KB
            @Suppress("DEPRECATION")
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            var q = 90
            while (q >= 20) {
                val s = ByteArrayOutputStream()
                scaled.compress(format, q, s)
                bytes = s.toByteArray()
                if (bytes.size <= MAX_TRAY_BYTES) break
                q -= 10
            }
        }
        FileOutputStream(dest).use { it.write(bytes) }
        if (scaled !== source) scaled.recycle()
        return dest.length()
    }

    /**
     * Validates a saved sticker file against official WhatsApp static sticker requirements:
     * 512x512 exact dimensions, <= 100 KB file size, readable WebP image.
     */
    fun validateStickerFile(file: File): StickerValidationResult {
        val issues = mutableListOf<String>()
        if (!file.exists()) {
            return StickerValidationResult(false, 0, 0, 0L, listOf("File does not exist"))
        }
        val sizeBytes = file.length()
        if (sizeBytes <= 0L) {
            issues.add("File is empty")
        }
        if (sizeBytes > MAX_STICKER_BYTES) {
            issues.add("File exceeds 100 KB (${sizeBytes / 1024} KB)")
        }
        if (!file.name.lowercase().endsWith(".webp")) {
            issues.add("Format must be WebP")
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth != STICKER_SIZE || opts.outHeight != STICKER_SIZE) {
            issues.add("Dimensions ${opts.outWidth}x${opts.outHeight} (must be 512x512)")
        }
        return StickerValidationResult(
            isValid = issues.isEmpty(),
            width = opts.outWidth,
            height = opts.outHeight,
            fileSizeBytes = sizeBytes,
            issues = issues
        )
    }

    /**
     * Converts a single gallery image into a crisp 512x512 transparent sticker
     * according to the chosen bulk Image to Sticker Packs options.
     * 100% offline — never calls any AI API.
     */
    fun renderBatchSticker(
        source: Bitmap,
        cropMode: com.example.data.model.BulkCropMode,
        cropConfig: com.example.data.model.BatchCropConfig,
        removeBg: Boolean,
        bgTolerance: Float,
        addWhiteBorder: Boolean,
        borderWidthPx: Float,
        outputSize: Int = STICKER_SIZE
    ): Bitmap {
        val working = ensureArgb8888(scaleToMax(source, 768))
        val cut = if (removeBg) {
            removeBackground(working, bgTolerance)
        } else {
            working
        }

        val subjectLayer = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val subjectCanvas = Canvas(subjectLayer)
        val marginFactor = if (addWhiteBorder && borderWidthPx > 0.5f) {
            (1f - (borderWidthPx / outputSize.toFloat()) * 2.4f).coerceIn(0.76f, 0.94f)
        } else {
            0.96f
        }

        when (cropMode) {
            com.example.data.model.BulkCropMode.AUTO_SQUARE -> {
                val side = min(cut.width, cut.height)
                val sx = (cut.width - side) / 2
                val sy = (cut.height - side) / 2
                val square = Bitmap.createBitmap(cut, sx, sy, side, side)
                val targetSide = outputSize * marginFactor
                val offset = (outputSize - targetSide) / 2f
                val dest = RectF(offset, offset, offset + targetSide, offset + targetSide)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                subjectCanvas.drawBitmap(square, null, dest, paint)
                if (square !== cut) square.recycle()
            }
            com.example.data.model.BulkCropMode.MANUAL_CROP -> {
                val coverScale = max(
                    (outputSize * marginFactor) / cut.width.toFloat(),
                    (outputSize * marginFactor) / cut.height.toFloat()
                ) * cropConfig.zoom.coerceIn(0.5f, 3.0f)
                val matrix = Matrix().apply {
                    postTranslate(-cut.width / 2f, -cut.height / 2f)
                    postScale(coverScale, coverScale)
                    postRotate(cropConfig.rotationDeg)
                    postTranslate(
                        outputSize / 2f + cropConfig.panX * outputSize * 0.5f,
                        outputSize / 2f + cropConfig.panY * outputSize * 0.5f
                    )
                }
                val targetSide = outputSize * marginFactor
                val offset = (outputSize - targetSide) / 2f
                subjectCanvas.save()
                subjectCanvas.clipRect(offset, offset, offset + targetSide, offset + targetSide)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                subjectCanvas.drawBitmap(cut, matrix, paint)
                subjectCanvas.restore()
            }
            com.example.data.model.BulkCropMode.FIT_TRANSPARENT -> {
                val fitScale = min(
                    (outputSize * marginFactor) / cut.width.toFloat(),
                    (outputSize * marginFactor) / cut.height.toFloat()
                )
                val matrix = Matrix().apply {
                    postTranslate(-cut.width / 2f, -cut.height / 2f)
                    postScale(fitScale, fitScale)
                    postRotate(cropConfig.rotationDeg)
                    postTranslate(outputSize / 2f, outputSize / 2f)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                subjectCanvas.drawBitmap(cut, matrix, paint)
            }
        }

        val result = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(result)
        val scaledBorder = borderWidthPx * (outputSize / STICKER_SIZE.toFloat())
        if (addWhiteBorder && scaledBorder > 0.5f) {
            val outline = extractWhiteOutline(subjectLayer, scaledBorder)
            outCanvas.drawBitmap(outline, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
            outline.recycle()
        }
        outCanvas.drawBitmap(subjectLayer, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        subjectLayer.recycle()
        if (cut !== working && cut !== source) cut.recycle()
        if (working !== source) working.recycle()
        return result
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}
