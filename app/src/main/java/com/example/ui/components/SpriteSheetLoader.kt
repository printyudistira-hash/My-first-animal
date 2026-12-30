package com.example.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.LruCache
import androidx.annotation.DrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.ArrayDeque
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class SpriteChromaKey {
    GREEN,   // Pure #00FF00 background (keeps whites, pinks, yellows, browns, blues 100% crisp)
    MAGENTA  // Pure #FF00FF background (keeps greens & teals 100% crisp for frog, snake, dino)
}

/**
 * Decoded, border-flood-filled, despilled, baseline-aligned 4-frame animation cycle:
 *  - frame 0: Contact / Alert standing / Crouch ready
 *  - frame 1: Stride / Airborne leap / Wings up / Uncoiled wave A
 *  - frame 2: Opposite contact / Passing / Wings down / Wave B
 *  - frame 3: Expressive calling frame (squinted smiling eyes + wide-open painted mouth!)
 */
data class AnimalSpriteCycle(
    val frames: List<Bitmap>,
    val aspectRatio: Float // width / height after tight trim (normalized across all 4 frames)
)

object SpriteSheetLoader {
    private val cache = object : LruCache<Int, AnimalSpriteCycle>(32) {}

    fun getCached(@DrawableRes resId: Int): AnimalSpriteCycle? = synchronized(cache) {
        cache.get(resId)
    }

    suspend fun load(
        resources: Resources,
        @DrawableRes resId: Int,
        keyType: SpriteChromaKey,
        targetFrameMaxDim: Int = 360
    ): AnimalSpriteCycle? {
        getCached(resId)?.let { return it }
        return withContext(Dispatchers.Default) {
            getCached(resId)?.let { return@withContext it }

            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val sheet = BitmapFactory.decodeResource(resources, resId, opts) ?: return@withContext null

            try {
                val halfW = sheet.width / 2
                val halfH = sheet.height / 2
                // Trim 2.2% around each quadrant edge to strip any thin divider lines cleanly
                val insetX = (halfW * 0.022f).roundToInt().coerceAtLeast(2)
                val insetY = (halfH * 0.022f).roundToInt().coerceAtLeast(2)

                val rawRects = listOf(
                    intArrayOf(insetX, insetY, halfW - insetX, halfH - insetY),
                    intArrayOf(halfW + insetX, insetY, sheet.width - insetX, halfH - insetY),
                    intArrayOf(insetX, halfH + insetY, halfW - insetX, sheet.height - insetY),
                    intArrayOf(halfW + insetX, halfH + insetY, sheet.width - insetX, sheet.height - insetY)
                )

                val cleanedQuads = mutableListOf<Bitmap>()
                val tightBounds = mutableListOf<IntArray>()

                for (rect in rawRects) {
                    val qw = (rect[2] - rect[0]).coerceAtLeast(4)
                    val qh = (rect[3] - rect[1]).coerceAtLeast(4)
                    val quad = Bitmap.createBitmap(sheet, rect[0], rect[1], qw, qh)
                    val (cleanBmp, bounds) = chromaKeyFloodFill(quad, keyType)
                    if (cleanBmp !== quad) quad.recycle()
                    cleanedQuads.add(cleanBmp)
                    tightBounds.add(bounds)
                }

                // Compute unified bounding box dimensions so all 4 frames share exact foot baseline & scale
                val maxContentW = tightBounds.maxOf { (it[2] - it[0]).coerceAtLeast(1) }
                val maxContentH = tightBounds.maxOf { (it[3] - it[1]).coerceAtLeast(1) }
                val padX = (maxContentW * 0.04f).roundToInt().coerceAtLeast(2)
                val padY = (maxContentH * 0.04f).roundToInt().coerceAtLeast(2)
                val canvasW = maxContentW + padX * 2
                val canvasH = maxContentH + padY * 2

                val scale = min(
                    1f,
                    targetFrameMaxDim.toFloat() / max(canvasW, canvasH).coerceAtLeast(1)
                )
                val outW = (canvasW * scale).roundToInt().coerceAtLeast(16)
                val outH = (canvasH * scale).roundToInt().coerceAtLeast(16)

                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
                val alignedFrames = mutableListOf<Bitmap>()
                for (i in cleanedQuads.indices) {
                    val src = cleanedQuads[i]
                    val b = tightBounds[i]
                    val cw = (b[2] - b[0]).coerceAtLeast(1)
                    val ch = (b[3] - b[1]).coerceAtLeast(1)
                    // Center horizontally and align FEET cleanly to the shared bottom baseline!
                    val dstLeft = (((canvasW - cw) / 2f) * scale)
                    val dstTop = ((canvasH - padY - ch) * scale)
                    val dstRight = dstLeft + cw * scale
                    val dstBottom = dstTop + ch * scale

                    val frameBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(frameBmp)
                    canvas.drawBitmap(
                        src,
                        android.graphics.Rect(b[0], b[1], b[2], b[3]),
                        android.graphics.RectF(dstLeft, dstTop, dstRight, dstBottom),
                        paint
                    )
                    src.recycle()
                    alignedFrames.add(frameBmp)
                }

                val cycle = AnimalSpriteCycle(
                    frames = alignedFrames,
                    aspectRatio = outW.toFloat() / outH.toFloat()
                )
                synchronized(cache) {
                    cache.put(resId, cycle)
                }
                cycle
            } finally {
                sheet.recycle()
            }
        }
    }

    /**
     * Border-connected BFS flood fill + edge feathering + color despill.
     * ONLY removes background color connected to the quadrant's outer edges, so interior
     * details (pink tongues, rosy cheeks, eye highlights, green markings) remain 100% intact!
     */
    private fun chromaKeyFloodFill(src: Bitmap, keyType: SpriteChromaKey): Pair<Bitmap, IntArray> {
        val w = src.width
        val h = src.height
        val total = w * h
        val pixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(total)
        val queue = ArrayDeque<Int>(w * 2 + h * 2)

        fun isBgColor(pixel: Int): Boolean {
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)
            return when (keyType) {
                SpriteChromaKey.GREEN -> {
                    val gExcess = g - max(r, b)
                    gExcess > 26 && g > 65
                }
                SpriteChromaKey.MAGENTA -> {
                    val mExcess = min(r, b) - g
                    mExcess > 36 && r > 120 && b > 120
                }
            }
        }

        // Seed BFS along all 4 quadrant borders
        for (x in 0 until w) {
            val topIdx = x
            val botIdx = (h - 1) * w + x
            if (!visited[topIdx] && isBgColor(pixels[topIdx])) {
                visited[topIdx] = true
                queue.add(topIdx)
            }
            if (!visited[botIdx] && isBgColor(pixels[botIdx])) {
                visited[botIdx] = true
                queue.add(botIdx)
            }
        }
        for (y in 0 until h) {
            val leftIdx = y * w
            val rightIdx = y * w + (w - 1)
            if (!visited[leftIdx] && isBgColor(pixels[leftIdx])) {
                visited[leftIdx] = true
                queue.add(leftIdx)
            }
            if (!visited[rightIdx] && isBgColor(pixels[rightIdx])) {
                visited[rightIdx] = true
                queue.add(rightIdx)
            }
        }

        // BFS flood fill through background pixels connected to border
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            pixels[idx] = Color.TRANSPARENT
            val x = idx % w
            val y = idx / w
            if (x > 0) {
                val n = idx - 1
                if (!visited[n] && isBgColor(pixels[n])) {
                    visited[n] = true
                    queue.add(n)
                }
            }
            if (x < w - 1) {
                val n = idx + 1
                if (!visited[n] && isBgColor(pixels[n])) {
                    visited[n] = true
                    queue.add(n)
                }
            }
            if (y > 0) {
                val n = idx - w
                if (!visited[n] && isBgColor(pixels[n])) {
                    visited[n] = true
                    queue.add(n)
                }
            }
            if (y < h - 1) {
                val n = idx + w
                if (!visited[n] && isBgColor(pixels[n])) {
                    visited[n] = true
                    queue.add(n)
                }
            }
        }

        // Smooth 1-2px edge despill + anti-alias alpha feather on pixels bordering transparent background
        val outPixels = pixels.copyOf()
        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val idx = rowOff + x
                val px = pixels[idx]
                if (px == Color.TRANSPARENT) continue

                val touchesBg =
                    (x > 0 && pixels[idx - 1] == Color.TRANSPARENT) ||
                        (x < w - 1 && pixels[idx + 1] == Color.TRANSPARENT) ||
                        (y > 0 && pixels[idx - w] == Color.TRANSPARENT) ||
                        (y < h - 1 && pixels[idx + w] == Color.TRANSPARENT)

                var r = Color.red(px)
                var g = Color.green(px)
                var b = Color.blue(px)
                var a = 255

                if (touchesBg) {
                    when (keyType) {
                        SpriteChromaKey.GREEN -> {
                            val gExcess = g - max(r, b)
                            if (gExcess > 10) {
                                // Feather edge & suppress neon green spill completely
                                a = ((54 - gExcess) / 44f * 255f).roundToInt().coerceIn(0, 255)
                                g = min(g, max(r, b) + 6)
                            }
                        }
                        SpriteChromaKey.MAGENTA -> {
                            val mExcess = min(r, b) - g
                            if (mExcess > 10) {
                                a = ((52 - mExcess) / 42f * 255f).roundToInt().coerceIn(0, 255)
                                val cap = g + 14
                                r = min(r, cap)
                                b = min(b, cap)
                            }
                        }
                    }
                    outPixels[idx] = if (a < 28) Color.TRANSPARENT else Color.argb(a, r, g, b)
                }

                // Also softly clear any tiny isolated background holes strictly inside closed leg loops
                if (!touchesBg) {
                    when (keyType) {
                        SpriteChromaKey.GREEN -> {
                            val gExcess = g - max(r, b)
                            if (gExcess > 95 && g > 170) {
                                outPixels[idx] = Color.TRANSPARENT
                            } else if (gExcess > 55 && g > 150) {
                                outPixels[idx] = Color.argb(90, r, min(g, max(r, b) + 6), b)
                            }
                        }
                        SpriteChromaKey.MAGENTA -> {
                            val mExcess = min(r, b) - g
                            if (mExcess > 105 && r > 180 && b > 180 && g < 70) {
                                outPixels[idx] = Color.TRANSPARENT
                            }
                        }
                    }
                }

                if (outPixels[idx] != Color.TRANSPARENT && Color.alpha(outPixels[idx]) > 40) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val clean = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        clean.setPixels(outPixels, 0, w, 0, 0, w, h)

        val bounds = if (minX <= maxX && minY <= maxY) {
            intArrayOf(minX, minY, maxX + 1, maxY + 1)
        } else {
            intArrayOf(0, 0, w, h)
        }
        return clean to bounds
    }
}
