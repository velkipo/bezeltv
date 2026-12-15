package dev.velkipo.bezeltv.data.art

import android.os.Build
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

/**
 * Classification of an entry inside a local `.zip` art pack.
 */
sealed interface ZipArtTarget {
    data class Icon(val key: String) : ZipArtTarget
    data class Wallpaper(val slug: String) : ZipArtTarget
}

/**
 * Optional metadata manifest (`bezeltv-pack.json`) placed at the root of a `.zip` art pack.
 */
@Serializable
data class ZipPackManifest(
    val format: String = "",
    val version: Int = 0,
    val name: String? = null,
    val author: String? = null,
    val preoptimized: Boolean = false
)

/**
 * Pure path, manifest, and filename sanitization rules for local `CustomArt` storage and `.zip` packs.
 */
object CustomArtPaths {

    const val ROOT_DIR = "custom_art"
    const val ICONS_DIR = "icons"
    const val WALLPAPERS_DIR = "wallpapers"
    const val PACK_MANIFEST_NAME = "bezeltv-pack.json"

    // Legacy internal folder names retained solely for non-destructive read fallback / migration.
    const val LEGACY_APP_ICONS_DIR = "app_icons"
    const val LEGACY_APP_BANNERS_DIR = "app_banners"
    const val LEGACY_INPUT_BANNERS_DIR = "input_banners"

    private val SUPPORTED_IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")
    private val SAFE_NAME_REGEX = Regex("[^a-zA-Z0-9._-]")
    private val MULTI_DOT_REGEX = Regex("\\.{2,}")

    fun sanitizeSlug(raw: String): String {
        val cleaned = raw.trim()
            .replace(SAFE_NAME_REGEX, "_")
            .replace(MULTI_DOT_REGEX, "_")
        return cleaned.trim('.', '_').ifEmpty { "custom" }
    }

    fun resolveSafeFile(dir: File, fileName: String?): File? {
        val trimmed = fileName?.trim().orEmpty()
        if (trimmed.isEmpty() ||
            trimmed.contains('/') ||
            trimmed.contains('\\') ||
            trimmed.contains("..")
        ) {
            return null
        }
        val target = File(dir, trimmed)
        return if (target.isFile && target.length() > 0L) target else null
    }

    fun isSupportedImageName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in SUPPORTED_IMAGE_EXTENSIONS
    }

    /**
     * Lossless storage format chosen per Android API level:
     * WebP Lossless on Android 11+ (API 30+), PNG on API 24–29.
     */
    fun outputExtensionForApi(sdkInt: Int = Build.VERSION.SDK_INT): String =
        if (sdkInt >= Build.VERSION_CODES.R) "webp" else "png"

    fun isPackManifestEntry(rawEntryPath: String): Boolean {
        val normalized = normalizeSafeRelativePath(rawEntryPath) ?: return false
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        return segments.size == 1 && segments.first().equals(PACK_MANIFEST_NAME, ignoreCase = true)
    }

    private val manifestJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * Parses `bezeltv-pack.json` if valid (`format == "bezeltv-pack"` and `version >= 1`).
     */
    fun parsePackManifest(rawJson: String): ZipPackManifest? {
        return runCatching {
            val parsed = manifestJson.decodeFromString<ZipPackManifest>(rawJson)
            if (!parsed.format.trim().equals("bezeltv-pack", ignoreCase = true) || parsed.version < 1) {
                return null
            }
            ZipPackManifest(
                format = "bezeltv-pack",
                version = parsed.version,
                name = parsed.name?.trim()?.takeIf { it.isNotEmpty() },
                author = parsed.author?.trim()?.takeIf { it.isNotEmpty() },
                preoptimized = parsed.preoptimized
            )
        }.getOrNull()
    }

    /**
     * Classifies a structured `.zip` entry path inside `icons/` or `wallpapers/`,
     * rejecting Zip-Slip attempts, macOS resource forks, and root files.
     */
    fun classifyZipEntry(rawEntryPath: String): ZipArtTarget? {
        val normalized = normalizeSafeRelativePath(rawEntryPath) ?: return null
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        if (segments.size < 2) return null

        val fileName = segments.last()
        if (fileName.startsWith("._") || !isSupportedImageName(fileName)) return null

        val folder = segments[segments.lastIndex - 1].lowercase(Locale.ROOT)
        val baseName = fileName.substringBeforeLast('.')
        if (baseName.isBlank()) return null

        return when (folder) {
            ICONS_DIR -> ZipArtTarget.Icon(sanitizeSlug(baseName))
            WALLPAPERS_DIR -> ZipArtTarget.Wallpaper(sanitizeSlug(baseName))
            else -> null
        }
    }

    /**
     * Returns true when [rawEntryPath] is an image placed directly in the `.zip` root (no subfolders).
     */
    fun isRootImageEntry(rawEntryPath: String): Boolean {
        val normalized = normalizeSafeRelativePath(rawEntryPath) ?: return false
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        if (segments.size != 1) return false
        val fileName = segments.first()
        return !fileName.startsWith("._") &&
            isSupportedImageName(fileName) &&
            fileName.substringBeforeLast('.').isNotBlank()
    }

    /**
     * Classifies a flat root image inside a `.zip` when the user chooses to import root images
     * either as icons or as wallpapers.
     */
    fun classifyFlatRootEntry(rawEntryPath: String, asWallpapers: Boolean): ZipArtTarget? {
        if (!isRootImageEntry(rawEntryPath)) return null
        val fileName = normalizeSafeRelativePath(rawEntryPath)!!.substringAfterLast('/')
        val baseName = fileName.substringBeforeLast('.')
        return if (asWallpapers) {
            ZipArtTarget.Wallpaper(sanitizeSlug(baseName))
        } else {
            ZipArtTarget.Icon(sanitizeSlug(baseName))
        }
    }

    fun extractDisplayFileName(rawEntryPath: String): String =
        rawEntryPath.replace('\\', '/').substringAfterLast('/').ifBlank { rawEntryPath }

    private fun normalizeSafeRelativePath(rawEntryPath: String): String? {
        val normalized = rawEntryPath.replace('\\', '/').trimStart('/')
        if (normalized.isEmpty() ||
            normalized.endsWith('/') ||
            normalized.contains("..") ||
            normalized.startsWith("__MACOSX/")
        ) {
            return null
        }
        return normalized
    }
}
