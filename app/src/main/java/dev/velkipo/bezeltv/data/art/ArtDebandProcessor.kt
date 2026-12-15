package dev.velkipo.bezeltv.data.art

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 100% clean-room anti-banding, dimming, and fine 1x1 TPDF dithering engine tuned for
 * low RAM and modest ARM TV CPUs.
 */
object ArtDebandProcessor {

    private const val DARK_LUMA_THRESHOLD = 85
    private const val JOINT_CHANNEL_DIFF_THRESHOLD = 6
    private const val FINE_DITHER_LUMA_THRESHOLD = 92
    private const val FINE_DITHER_AMPLITUDE = 1.85f

    /**
     * Smooths 8-bit quantization bands inside dark areas (`max(R, G, B) <= 85`) while preserving
     * crisp edges, stars, and highlights using a joint RGB neighborhood check and a single reusable
     * scratch buffer (`~8 MiB` at `1080p`) for cache-friendly execution.
     */
    fun debandDarkGradientsInPlace(pixels: IntArray, width: Int, height: Int) {
        if (width <= 2 || height <= 2 || pixels.size < width * height) return

        val radius = max(18, (32f * width / 1920f).roundToInt())
        val stride = if (radius >= 24) 2 else 1
        val scratch = IntArray(width * height)

        // Horizontal pass: contiguous row reads -> contiguous writes into scratch.
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val center = pixels[rowOffset + x]
                val cr = (center ushr 16) and 0xff
                val cg = (center ushr 8) and 0xff
                val cb = center and 0xff
                if (max(cr, max(cg, cb)) > DARK_LUMA_THRESHOLD) {
                    scratch[rowOffset + x] = center
                    continue
                }
                var sumR = cr
                var sumG = cg
                var sumB = cb
                var count = 1

                val x0 = max(0, x - radius)
                val x1 = minOf(width - 1, x + radius)
                var nx = x0
                while (nx <= x1) {
                    if (nx != x) {
                        val sample = pixels[rowOffset + nx]
                        val sr = (sample ushr 16) and 0xff
                        val sg = (sample ushr 8) and 0xff
                        val sb = sample and 0xff
                        if (abs(sr - cr) <= JOINT_CHANNEL_DIFF_THRESHOLD &&
                            abs(sg - cg) <= JOINT_CHANNEL_DIFF_THRESHOLD &&
                            abs(sb - cb) <= JOINT_CHANNEL_DIFF_THRESHOLD
                        ) {
                            sumR += sr
                            sumG += sg
                            sumB += sb
                            count++
                        }
                    }
                    nx += stride
                }

                val alpha = center and 0xff000000.toInt()
                val outR = (sumR + count / 2) / count
                val outG = (sumG + count / 2) / count
                val outB = (sumB + count / 2) / count
                scratch[rowOffset + x] = alpha or (outR shl 16) or (outG shl 8) or outB
            }
        }

        // Transpose-chunked vertical pass into pixels so column neighbors are read in cache strips.
        val stripWidth = 32
        var bx = 0
        while (bx < width) {
            val stripEnd = minOf(width, bx + stripWidth)
            for (y in 0 until height) {
                val y0 = max(0, y - radius)
                val y1 = minOf(height - 1, y + radius)
                val rowOffset = y * width
                for (x in bx until stripEnd) {
                    val center = scratch[rowOffset + x]
                    val cr = (center ushr 16) and 0xff
                    val cg = (center ushr 8) and 0xff
                    val cb = center and 0xff
                    if (max(cr, max(cg, cb)) > DARK_LUMA_THRESHOLD) {
                        pixels[rowOffset + x] = center
                        continue
                    }

                    var sumR = cr
                    var sumG = cg
                    var sumB = cb
                    var count = 1
                    var ny = y0
                    while (ny <= y1) {
                        if (ny != y) {
                            val sample = scratch[ny * width + x]
                            val sr = (sample ushr 16) and 0xff
                            val sg = (sample ushr 8) and 0xff
                            val sb = sample and 0xff
                            if (abs(sr - cr) <= JOINT_CHANNEL_DIFF_THRESHOLD &&
                                abs(sg - cg) <= JOINT_CHANNEL_DIFF_THRESHOLD &&
                                abs(sb - cb) <= JOINT_CHANNEL_DIFF_THRESHOLD
                            ) {
                                sumR += sr
                                sumG += sg
                                sumB += sb
                                count++
                            }
                        }
                        ny += stride
                    }

                    val alpha = center and 0xff000000.toInt()
                    val outR = (sumR + count / 2) / count
                    val outG = (sumG + count / 2) / count
                    val outB = (sumB + count / 2) / count
                    pixels[rowOffset + x] = alpha or (outR shl 16) or (outG shl 8) or outB
                }
            }
            bx += stripWidth
        }
    }

    /**
     * Applies user-selected [dimmingPercent] (`0..75`) and fine `1x1` TPDF dithering across dark
     * regions in a single fast pass over [pixels].
     */
    fun applyDimmingAndFineDitherInPlace(
        pixels: IntArray,
        width: Int,
        height: Int,
        dimmingPercent: Int,
        seed: Long = 20261214L
    ) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return
        val clampedDim = dimmingPercent.coerceIn(0, 75)
        val scale = (100 - clampedDim) / 100f
        var rng = (seed xor (width.toLong() shl 16) xor height.toLong()).toInt()
        if (rng == 0) rng = 0x6D2B79F5

        val total = width * height
        for (i in 0 until total) {
            val px = pixels[i]
            val alpha = px and 0xff000000.toInt()
            val r = ((px ushr 16) and 0xff) * scale
            val g = ((px ushr 8) and 0xff) * scale
            val b = (px and 0xff) * scale

            val maxChannel = max(r, max(g, b))
            if (maxChannel < FINE_DITHER_LUMA_THRESHOLD) {
                rng = xorshift32(rng)
                val u1 = ((rng ushr 16) and 0xFFFF) / 65536f
                val u2 = (rng and 0xFFFF) / 65536f
                val dither = (u1 + u2 - 1f) * FINE_DITHER_AMPLITUDE
                val outR = (r + dither).roundToInt().coerceIn(0, 255)
                val outG = (g + dither).roundToInt().coerceIn(0, 255)
                val outB = (b + dither).roundToInt().coerceIn(0, 255)
                pixels[i] = alpha or (outR shl 16) or (outG shl 8) or outB
            } else if (clampedDim > 0) {
                val outR = r.roundToInt().coerceIn(0, 255)
                val outG = g.roundToInt().coerceIn(0, 255)
                val outB = b.roundToInt().coerceIn(0, 255)
                pixels[i] = alpha or (outR shl 16) or (outG shl 8) or outB
            }
        }
    }

    /**
     * Applies [debandDarkGradientsInPlace] directly to a mutable `ARGB_8888` [Bitmap].
     */
    fun debandBitmapInPlace(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 2 || h <= 2 || !bitmap.isMutable) return
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        debandDarkGradientsInPlace(pixels, w, h)
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Returns a bitmap with [dimmingPercent] and fine `1x1` TPDF dither applied once at load time.
     */
    fun applyDimmingAndFineDither(source: Bitmap, dimmingPercent: Int): Bitmap {
        val target = if (source.isMutable && source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true) ?: return source
        }
        val w = target.width
        val h = target.height
        val pixels = IntArray(w * h)
        target.getPixels(pixels, 0, w, 0, 0, w, h)
        applyDimmingAndFineDitherInPlace(pixels, w, h, dimmingPercent)
        target.setPixels(pixels, 0, w, 0, 0, w, h)
        return target
    }

    private fun xorshift32(state: Int): Int {
        var x = state
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        return x
    }
}
