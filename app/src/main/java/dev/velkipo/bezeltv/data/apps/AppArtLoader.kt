package dev.velkipo.bezeltv.data.apps

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dev.velkipo.bezeltv.data.art.ArtDebandProcessor
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Resolved offline artwork for a single installed application or TV input.
 */
data class AppVisual(
    val banner: ImageBitmap?,
    val icon: ImageBitmap?
)

/**
 * 100% offline in-memory artwork loader combining user-imported local 16:9 CustomArt files
 * with native [PackageManager] banners (16:9) and fallback icons (1:1).
 */
class AppArtLoader(context: Context) {

    private val appContext: Context = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager

    // Cache up to ~16 MiB of decoded bitmaps to stay lightweight on modest TV boxes.
    private val cache = object : LruCache<String, CachedVisual>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: CachedVisual): Int = value.byteCount
    }

    private class CachedVisual(
        val visual: AppVisual,
        val byteCount: Int
    )

    suspend fun loadVisual(
        app: InstalledApp,
        customBannerFile: File? = null,
        customBannerPackage: String? = null
    ): AppVisual {
        val bannerStamp = customBannerFile?.let { "${it.name}:${it.lastModified()}" }.orEmpty()
        val bannerPkg = customBannerPackage.orEmpty()
        val cacheKey = "${app.packageName}/${app.activityName}|b=$bannerStamp|bp=$bannerPkg"
        cache.get(cacheKey)?.let { return it.visual }

        return withContext(Dispatchers.IO) {
            cache.get(cacheKey)?.let { return@withContext it.visual }

            val component = ComponentName(app.packageName, app.activityName)
            val bannerDrawable = if (customBannerFile == null && bannerPkg.isNotEmpty()) {
                loadPackageBannerDrawable(bannerPkg)
            } else if (customBannerFile == null) {
                loadBannerDrawable(component, app.packageName)
            } else {
                null
            }
            val bannerBitmap = decodeCustomBitmap(customBannerFile, MAX_BANNER_WIDTH, MAX_BANNER_HEIGHT)
                ?: bannerDrawable?.let { drawableToBitmap(it, MAX_BANNER_WIDTH, MAX_BANNER_HEIGHT) }

            val iconDrawable = if (bannerBitmap == null) {
                if (bannerPkg.isNotEmpty()) {
                    loadPackageIconDrawable(bannerPkg)
                } else {
                    loadIconDrawable(component, app.packageName)
                }
            } else {
                null
            }
            val iconBitmap = if (bannerBitmap == null) {
                iconDrawable?.let { drawableToBitmap(it, MAX_FALLBACK_ICON_SIZE, MAX_FALLBACK_ICON_SIZE) }
            } else {
                null
            }

            val visual = AppVisual(
                banner = bannerBitmap?.asImageBitmap(),
                icon = iconBitmap?.asImageBitmap()
            )
            val bytes = (bannerBitmap?.allocationByteCount ?: 0) + (iconBitmap?.allocationByteCount ?: 0)
            if (bytes > 0) {
                cache.put(cacheKey, CachedVisual(visual, bytes))
            }
            visual
        }
    }

    /**
     * Decodes a wallpaper in `ARGB_8888` and applies the effective dimming percentage
     * (`0%` forced automatically on official built-in wallpapers) plus fine `1x1` TPDF dithering
     * once at load time, avoiding per-frame overlay overdraw.
     */
    suspend fun loadWallpaper(
        file: File?,
        dimmingPercent: Int = LauncherSettings.DEFAULT_WALLPAPER_DIMMING_PERCENT,
        isOfficialWallpaper: Boolean = false
    ): ImageBitmap? {
        if (file == null || !file.isFile) return null
        val effectiveDim = if (isOfficialWallpaper) {
            0
        } else {
            LauncherSettings.clampWallpaperDimmingPercent(dimmingPercent)
        }
        return withContext(Dispatchers.Default) {
            val decoded = decodeCustomBitmap(
                file = file,
                maxWidth = MAX_WALLPAPER_WIDTH,
                maxHeight = MAX_WALLPAPER_HEIGHT,
                mutable = true
            ) ?: return@withContext null
            val processed = ArtDebandProcessor.applyDimmingAndFineDither(decoded, effectiveDim)
            if (processed !== decoded) decoded.recycle()
            processed.asImageBitmap()
        }
    }

    suspend fun loadInputVisual(
        bannerFile: File?,
        customBannerPackage: String? = null
    ): AppVisual {
        val bannerPkg = customBannerPackage?.trim().orEmpty()
        val hasBannerFile = bannerFile != null && bannerFile.isFile
        if (!hasBannerFile && bannerPkg.isEmpty()) {
            return AppVisual(banner = null, icon = null)
        }
        val bannerKey = bannerFile?.let { "${it.absolutePath}:${it.lastModified()}" }.orEmpty()
        val cacheKey = "input|$bannerKey|bp=$bannerPkg"
        cache.get(cacheKey)?.let { return it.visual }

        return withContext(Dispatchers.IO) {
            cache.get(cacheKey)?.let { return@withContext it.visual }

            val customBanner = decodeCustomBitmap(bannerFile, MAX_BANNER_WIDTH, MAX_BANNER_HEIGHT)
            val bannerBitmap = customBanner
                ?: bannerPkg.takeIf { it.isNotEmpty() }?.let { loadPackageBannerDrawable(it) }
                    ?.let { drawableToBitmap(it, MAX_BANNER_WIDTH, MAX_BANNER_HEIGHT) }
            val iconBitmap = if (bannerBitmap == null && bannerPkg.isNotEmpty()) {
                loadPackageIconDrawable(bannerPkg)
                    ?.let { drawableToBitmap(it, MAX_FALLBACK_ICON_SIZE, MAX_FALLBACK_ICON_SIZE) }
            } else {
                null
            }

            val visual = AppVisual(
                banner = bannerBitmap?.asImageBitmap(),
                icon = iconBitmap?.asImageBitmap()
            )
            val bytes = (bannerBitmap?.allocationByteCount ?: 0) + (iconBitmap?.allocationByteCount ?: 0)
            if (bytes > 0) {
                cache.put(cacheKey, CachedVisual(visual, bytes))
            }
            visual
        }
    }

    suspend fun loadLibraryPreview(file: File?): ImageBitmap? = loadInputVisual(file).banner

    fun clear() {
        cache.evictAll()
    }

    private fun decodeCustomBitmap(
        file: File?,
        maxWidth: Int,
        maxHeight: Int,
        mutable: Boolean = false
    ): Bitmap? {
        if (file == null || !file.isFile || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                BezelDebugLogger.log(appContext, "ArtLoader", "Invalid bounds (${bounds.outWidth}x${bounds.outHeight}) for ${file.absolutePath}")
                return null
            }

            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = mutable
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
            if (decoded == null) {
                BezelDebugLogger.log(appContext, "ArtLoader", "BitmapFactory returned null for ${file.absolutePath} (sample=$sample)")
            }
            decoded
        }.onFailure { err ->
            BezelDebugLogger.log(appContext, "ArtLoader", "Failed decoding ${file.absolutePath}", err)
        }.getOrNull()
    }

    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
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

    private fun loadBannerDrawable(component: ComponentName, packageName: String): Drawable? {
        runCatching { packageManager.getActivityBanner(component) }.getOrNull()?.let { return it }
        return runCatching { packageManager.getApplicationBanner(packageName) }.getOrNull()
    }

    private fun loadPackageBannerDrawable(packageName: String): Drawable? {
        val leanbackIntent = packageManager.getLeanbackLaunchIntentForPackage(packageName)
        leanbackIntent?.component?.let { comp ->
            runCatching { packageManager.getActivityBanner(comp) }.getOrNull()?.let { return it }
        }
        return runCatching { packageManager.getApplicationBanner(packageName) }.getOrNull()
    }

    private fun loadIconDrawable(component: ComponentName, packageName: String): Drawable? {
        runCatching { packageManager.getActivityIcon(component) }.getOrNull()?.let { return it }
        return runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    private fun loadPackageIconDrawable(packageName: String): Drawable? {
        val leanback = packageManager.getLeanbackLaunchIntentForPackage(packageName)
        leanback?.component?.let { comp ->
            runCatching { packageManager.getActivityIcon(comp) }.getOrNull()?.let { return it }
        }
        val standard = packageManager.getLaunchIntentForPackage(packageName)
        standard?.component?.let { comp ->
            runCatching { packageManager.getActivityIcon(comp) }.getOrNull()?.let { return it }
        }
        return runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, maxWidth: Int, maxHeight: Int): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxWidth && src.height <= maxHeight) {
                return src
            }
            val scale = minOf(maxWidth.toFloat() / src.width, maxHeight.toFloat() / src.height)
            val targetW = max(1, (src.width * scale).roundToInt())
            val targetH = max(1, (src.height * scale).roundToInt())
            return Bitmap.createScaledBitmap(src, targetW, targetH, true)
        }

        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxWidth
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeight
        val scale = minOf(1f, minOf(maxWidth.toFloat() / intrinsicW, maxHeight.toFloat() / intrinsicH))
        val width = max(1, (intrinsicW * scale).roundToInt())
        val height = max(1, (intrinsicH * scale).roundToInt())

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return bitmap
    }

    private companion object {
        const val MAX_BANNER_WIDTH = 960
        const val MAX_BANNER_HEIGHT = 540
        const val MAX_FALLBACK_ICON_SIZE = 256
        const val MAX_WALLPAPER_WIDTH = 1920
        const val MAX_WALLPAPER_HEIGHT = 1080
    }
}
