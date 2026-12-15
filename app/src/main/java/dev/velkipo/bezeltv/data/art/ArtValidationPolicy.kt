package dev.velkipo.bezeltv.data.art

/**
 * Pure validation thresholds and outcomes for imported icons, wallpapers, and `.zip` packs.
 */
object ArtValidationPolicy {

    const val MAX_ICON_BYTES: Int = 11 * 1024 * 1024
    const val MAX_WALLPAPER_BYTES: Int = 33 * 1024 * 1024
    const val MAX_ZIP_ENTRIES: Int = 200
    const val MAX_ZIP_UNCOMPRESSED_BYTES: Long = 500L * 1024L * 1024L
    const val MAX_PACK_MANIFEST_BYTES: Int = 64 * 1024

    const val MIN_WALLPAPER_WIDTH = 1280
    const val MIN_WALLPAPER_HEIGHT = 720
    const val WALLPAPER_MIN_ASPECT = 1.45f
    const val WALLPAPER_MAX_ASPECT = 2.40f

    const val MIN_ICON_WIDE_WIDTH = 320
    const val MIN_ICON_WIDE_HEIGHT = 180
    const val ICON_WIDE_MIN_ASPECT = 1.50f
    const val ICON_WIDE_MAX_ASPECT = 2.05f

    const val MIN_ICON_SQUARE_SIZE = 192
    const val ICON_SQUARE_MIN_ASPECT = 0.85f
    const val ICON_SQUARE_MAX_ASPECT = 1.18f

    enum class RejectReason {
        FILE_TOO_LARGE,
        INVALID_OR_CORRUPT,
        WALLPAPER_TOO_SMALL,
        WALLPAPER_BAD_ASPECT,
        ICON_TOO_SMALL,
        ICON_BAD_ASPECT
    }

    sealed interface IconValidation {
        data class ValidWide(val width: Int, val height: Int) : IconValidation
        data class ValidSquare(val width: Int, val height: Int) : IconValidation
        data class Invalid(
            val reason: RejectReason,
            val width: Int = 0,
            val height: Int = 0,
            val fileBytes: Long = 0L
        ) : IconValidation
    }

    sealed interface WallpaperValidation {
        data class Valid(val width: Int, val height: Int) : WallpaperValidation
        data class Invalid(
            val reason: RejectReason,
            val width: Int = 0,
            val height: Int = 0,
            val fileBytes: Long = 0L
        ) : WallpaperValidation
    }

    fun validateIcon(fileBytes: Long, width: Int, height: Int): IconValidation {
        if (fileBytes <= 0L) {
            return IconValidation.Invalid(RejectReason.INVALID_OR_CORRUPT, fileBytes = fileBytes)
        }
        if (fileBytes > MAX_ICON_BYTES) {
            return IconValidation.Invalid(RejectReason.FILE_TOO_LARGE, fileBytes = fileBytes)
        }
        if (width <= 0 || height <= 0) {
            return IconValidation.Invalid(RejectReason.INVALID_OR_CORRUPT, fileBytes = fileBytes)
        }
        val aspect = width.toFloat() / height.toFloat()
        return when {
            aspect in ICON_WIDE_MIN_ASPECT..ICON_WIDE_MAX_ASPECT -> {
                if (width < MIN_ICON_WIDE_WIDTH || height < MIN_ICON_WIDE_HEIGHT) {
                    IconValidation.Invalid(RejectReason.ICON_TOO_SMALL, width, height, fileBytes)
                } else {
                    IconValidation.ValidWide(width, height)
                }
            }
            aspect in ICON_SQUARE_MIN_ASPECT..ICON_SQUARE_MAX_ASPECT -> {
                if (width < MIN_ICON_SQUARE_SIZE || height < MIN_ICON_SQUARE_SIZE) {
                    IconValidation.Invalid(RejectReason.ICON_TOO_SMALL, width, height, fileBytes)
                } else {
                    IconValidation.ValidSquare(width, height)
                }
            }
            else -> IconValidation.Invalid(RejectReason.ICON_BAD_ASPECT, width, height, fileBytes)
        }
    }

    fun validateWallpaper(fileBytes: Long, width: Int, height: Int): WallpaperValidation {
        if (fileBytes <= 0L) {
            return WallpaperValidation.Invalid(RejectReason.INVALID_OR_CORRUPT, fileBytes = fileBytes)
        }
        if (fileBytes > MAX_WALLPAPER_BYTES) {
            return WallpaperValidation.Invalid(RejectReason.FILE_TOO_LARGE, fileBytes = fileBytes)
        }
        if (width <= 0 || height <= 0) {
            return WallpaperValidation.Invalid(RejectReason.INVALID_OR_CORRUPT, fileBytes = fileBytes)
        }
        val aspect = width.toFloat() / height.toFloat()
        if (aspect !in WALLPAPER_MIN_ASPECT..WALLPAPER_MAX_ASPECT) {
            return WallpaperValidation.Invalid(RejectReason.WALLPAPER_BAD_ASPECT, width, height, fileBytes)
        }
        if (width < MIN_WALLPAPER_WIDTH || height < MIN_WALLPAPER_HEIGHT) {
            return WallpaperValidation.Invalid(RejectReason.WALLPAPER_TOO_SMALL, width, height, fileBytes)
        }
        return WallpaperValidation.Valid(width, height)
    }
}
