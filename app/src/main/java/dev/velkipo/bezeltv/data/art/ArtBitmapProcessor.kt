package dev.velkipo.bezeltv.data.art

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure math and memory-safe Android bitmap processor for CustomArt normalization:
 * - 16:9 icons -> 960x540 (WebP Lossless on API 30+, PNG on API 24–29)
 * - 1:1 icons accepted with confirmation -> centered on transparent 960x540 canvas
 * - Wallpapers -> centerCrop to 1920x1080 (WebP Lossless on API 30+, PNG on API 24–29)
 */
object ArtBitmapProcessor {

    const val ICON_TARGET_WIDTH = 960
    const val ICON_TARGET_HEIGHT = 540
    const val WALLPAPER_TARGET_WIDTH = 1920
    const val WALLPAPER_TARGET_HEIGHT = 1080
    private const val SQUARE_ICON_MAX_HEIGHT_RATIO = 0.68f

    data class ImageBounds(
        val width: Int,
        val height: Int
    )

    fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /**
     * Computes a center-crop source rectangle preserving the target aspect ratio without distortion.
     */
    fun computeCenterCropBounds(
        srcWidth: Int,
        srcHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): CropBounds {
        if (srcWidth <= 0 || srcHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
            return CropBounds(0, 0, max(1, srcWidth), max(1, srcHeight))
        }
        val srcAspect = srcWidth.toFloat() / srcHeight.toFloat()
        val targetAspect = targetWidth.toFloat() / targetHeight.toFloat()

        return if (srcAspect > targetAspect) {
            val cropWidth = max(1, (srcHeight * targetAspect).roundToInt().coerceAtMost(srcWidth))
            val left = (srcWidth - cropWidth) / 2
            CropBounds(left = left, top = 0, width = cropWidth, height = srcHeight)
        } else {
            val cropHeight = max(1, (srcWidth / targetAspect).roundToInt().coerceAtMost(srcHeight))
            val top = (srcHeight - cropHeight) / 2
            CropBounds(left = 0, top = top, width = srcWidth, height = cropHeight)
        }
    }

    data class CropBounds(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int
    )

    fun inspectImageBounds(streamProvider: () -> InputStream?): ImageBounds? {
        return runCatching {
            streamProvider()?.use { stream ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, bounds)
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    ImageBounds(bounds.outWidth, bounds.outHeight)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    fun decodeSampledBitmap(
        streamProvider: () -> InputStream?,
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        if (srcWidth <= 0 || srcHeight <= 0) return null
        return runCatching {
            streamProvider()?.use { stream ->
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(srcWidth, srcHeight, reqWidth, reqHeight)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inMutable = true
                }
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }.getOrNull()
    }

    fun renderCenterCropped(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val crop = computeCenterCropBounds(source.width, source.height, targetWidth, targetHeight)
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val srcRect = Rect(crop.left, crop.top, crop.left + crop.width, crop.top + crop.height)
        val dstRect = Rect(0, 0, targetWidth, targetHeight)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return out
    }

    /**
     * Centers a square (`1:1` or near-square) icon inside a transparent `16:9` (`960x540`) canvas
     * so it dynamically inherits any BezelTV card surface color.
     */
    fun renderSquareCenteredOnTransparent(
        source: Bitmap,
        targetWidth: Int = ICON_TARGET_WIDTH,
        targetHeight: Int = ICON_TARGET_HEIGHT
    ): Bitmap {
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val maxSide = (targetHeight * SQUARE_ICON_MAX_HEIGHT_RATIO).roundToInt().coerceAtLeast(1)
        val scale = minOf(maxSide.toFloat() / max(1, source.width), maxSide.toFloat() / max(1, source.height))
        val drawW = max(1, (source.width * scale).roundToInt())
        val drawH = max(1, (source.height * scale).roundToInt())
        val left = (targetWidth - drawW) / 2
        val top = (targetHeight - drawH) / 2
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val srcRect = Rect(0, 0, source.width, source.height)
        val dstRect = Rect(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return out
    }

    fun writeLossless(
        bitmap: Bitmap,
        destination: File,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        destination.parentFile?.mkdirs()
        val format = if (sdkInt >= Build.VERSION_CODES.R) {
            @Suppress("NewApi")
            Bitmap.CompressFormat.WEBP_LOSSLESS
        } else {
            Bitmap.CompressFormat.PNG
        }
        return runCatching {
            FileOutputStream(destination).use { out ->
                bitmap.compress(format, 100, out)
            }
        }.getOrDefault(false)
    }
}
