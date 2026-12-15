package dev.velkipo.bezeltv.data.art

import android.content.Context
import android.net.Uri
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

data class LibraryArtEntry(
    val fileName: String,
    val file: File
)

data class ArtImportProgress(
    val current: Int,
    val total: Int,
    val currentName: String? = null
) {
    val percent: Int
        get() = if (total <= 0) 0 else ((current * 100) / total).coerceIn(0, 100)
}

sealed interface IconImportOutcome {
    data class Imported(
        val fileName: String,
        val adaptedFromSquare: Boolean = false
    ) : IconImportOutcome

    data class NeedsSquareConfirmation(
        val width: Int,
        val height: Int
    ) : IconImportOutcome

    data class Failed(
        val reason: ArtValidationPolicy.RejectReason,
        val width: Int = 0,
        val height: Int = 0,
        val fileBytes: Long = 0L
    ) : IconImportOutcome
}

sealed interface WallpaperImportOutcome {
    data class Imported(val fileName: String) : WallpaperImportOutcome

    data class Failed(
        val reason: ArtValidationPolicy.RejectReason,
        val width: Int = 0,
        val height: Int = 0,
        val fileBytes: Long = 0L
    ) : WallpaperImportOutcome
}

data class ZipSkippedEntry(
    val fileName: String,
    val reason: ArtValidationPolicy.RejectReason,
    val width: Int = 0,
    val height: Int = 0,
    val fileBytes: Long = 0L
)

sealed interface ZipInspectionResult {
    data object InvalidArchive : ZipInspectionResult
    data object Empty : ZipInspectionResult
    data class TooManyEntries(val maxEntries: Int) : ZipInspectionResult
    data class TooLarge(val maxMegabytes: Int) : ZipInspectionResult
    data class InsufficientSpace(val neededBytes: Long, val availableBytes: Long) : ZipInspectionResult
    data class NeedsFlatChoice(
        val imageCount: Int,
        val manifest: ZipPackManifest?
    ) : ZipInspectionResult

    data class Ready(
        val totalTargets: Int,
        val manifest: ZipPackManifest?
    ) : ZipInspectionResult
}

/**
 * Summary of assets imported from a local `.zip` art pack.
 */
data class ZipPackImportResult(
    val importedIcons: Map<String, String>,
    val importedWallpapers: List<String>,
    val adaptedSquareCount: Int = 0,
    val skippedEntries: List<ZipSkippedEntry> = emptyList(),
    val manifest: ZipPackManifest? = null
) {
    val totalCount: Int
        get() = importedIcons.size + importedWallpapers.size
}

/**
 * 100% offline local manager for unified 16:9 icons (`icons/`), wallpapers (`wallpapers/`),
 * and streaming `.zip` art packs with pre-decode validation and clean-room anti-banding.
 */
class CustomArtManager(private val context: Context) {

    private val rootDir: File
        get() = File(context.filesDir, CustomArtPaths.ROOT_DIR)

    private val iconsDir: File
        get() = File(rootDir, CustomArtPaths.ICONS_DIR)

    private val wallpapersDir: File
        get() = File(rootDir, CustomArtPaths.WALLPAPERS_DIR)

    private val legacyDirs: List<File>
        get() = listOf(
            File(rootDir, CustomArtPaths.LEGACY_APP_BANNERS_DIR),
            File(rootDir, CustomArtPaths.LEGACY_INPUT_BANNERS_DIR),
            File(rootDir, CustomArtPaths.LEGACY_APP_ICONS_DIR)
        )

    /**
     * Optional app-specific external dropbox folder (zero permissions required on Android 4.4+)
     * for devices where the system SAF picker (`DocumentsUI`) is stripped.
     */
    fun getExternalDropPath(): String {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, CustomArtPaths.ROOT_DIR).absolutePath
    }

    fun resolveIconFile(fileName: String?): File? {
        CustomArtPaths.resolveSafeFile(iconsDir, fileName)?.let { return it }
        for (dir in legacyDirs) {
            CustomArtPaths.resolveSafeFile(dir, fileName)?.let { return it }
        }
        return null
    }

    fun resolveWallpaperFile(fileName: String?): File? =
        CustomArtPaths.resolveSafeFile(wallpapersDir, fileName)

    fun listIcons(): List<LibraryArtEntry> {
        val merged = linkedMapOf<String, LibraryArtEntry>()
        for (entry in listSortedImageEntries(iconsDir)) {
            merged.putIfAbsent(entry.fileName, entry)
        }
        for (dir in legacyDirs) {
            for (entry in listSortedImageEntries(dir)) {
                merged.putIfAbsent(entry.fileName, entry)
            }
        }
        return merged.values.sortedBy { it.fileName.lowercase(Locale.ROOT) }
    }

    fun listWallpapers(): List<String> =
        listSortedImageEntries(wallpapersDir).map { it.fileName }

    private fun listSortedImageEntries(dir: File): List<LibraryArtEntry> {
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.length() > 0L && CustomArtPaths.isSupportedImageName(it.name) }
            ?.map { LibraryArtEntry(fileName = it.name, file = it) }
            ?.sortedBy { it.fileName.lowercase(Locale.ROOT) }
            ?.toList()
            ?: emptyList()
    }

    suspend fun importIcon(
        uri: Uri,
        targetKey: String,
        allowSquare: Boolean = false,
        onProgress: (ArtImportProgress) -> Unit = {}
    ): IconImportOutcome = withContext(Dispatchers.IO) {
        onProgress(ArtImportProgress(current = 0, total = 1))
        val tempFile = createTempArtFile("icon_import")
        try {
            val copiedBytes = copyUriToTempFile(uri, tempFile, ArtValidationPolicy.MAX_ICON_BYTES)
                ?: return@withContext IconImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)
            if (copiedBytes > ArtValidationPolicy.MAX_ICON_BYTES) {
                return@withContext IconImportOutcome.Failed(
                    reason = ArtValidationPolicy.RejectReason.FILE_TOO_LARGE,
                    fileBytes = copiedBytes
                )
            }
            val result = processIconTempFile(
                tempFile = tempFile,
                fileBytes = copiedBytes,
                slugKey = targetKey,
                allowSquare = allowSquare,
                askSquareConfirmation = !allowSquare,
                packPreoptimized = false
            )
            onProgress(ArtImportProgress(current = 1, total = 1))
            result
        } finally {
            tempFile.delete()
        }
    }

    suspend fun importWallpaper(
        uri: Uri,
        onProgress: (ArtImportProgress) -> Unit = {}
    ): WallpaperImportOutcome = withContext(Dispatchers.IO) {
        onProgress(ArtImportProgress(current = 0, total = 1))
        val tempFile = createTempArtFile("wall_import")
        try {
            val copiedBytes = copyUriToTempFile(uri, tempFile, ArtValidationPolicy.MAX_WALLPAPER_BYTES)
                ?: return@withContext WallpaperImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)
            if (copiedBytes > ArtValidationPolicy.MAX_WALLPAPER_BYTES) {
                return@withContext WallpaperImportOutcome.Failed(
                    reason = ArtValidationPolicy.RejectReason.FILE_TOO_LARGE,
                    fileBytes = copiedBytes
                )
            }
            val baseSlug = "wallpaper_${System.currentTimeMillis()}"
            val result = processWallpaperTempFile(
                tempFile = tempFile,
                fileBytes = copiedBytes,
                baseSlug = baseSlug,
                packPreoptimized = false
            )
            onProgress(ArtImportProgress(current = 1, total = 1))
            result
        } finally {
            tempFile.delete()
        }
    }

    suspend fun inspectZipPack(uri: Uri): ZipInspectionResult = withContext(Dispatchers.IO) {
        val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            ?: return@withContext ZipInspectionResult.InvalidArchive

        var entriesProcessed = 0
        var totalUncompressed = 0L
        var structuredCount = 0
        var rootImagesCount = 0
        var manifest: ZipPackManifest? = null
        val drainBuffer = ByteArray(8192)

        val scanOk = runCatching {
            stream.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entriesProcessed++
                        if (entriesProcessed > ArtValidationPolicy.MAX_ZIP_ENTRIES) {
                            return@withContext ZipInspectionResult.TooManyEntries(ArtValidationPolicy.MAX_ZIP_ENTRIES)
                        }
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }

                        if (CustomArtPaths.isPackManifestEntry(entry.name)) {
                            val bytes = readBoundedStream(zip, ArtValidationPolicy.MAX_PACK_MANIFEST_BYTES)
                            zip.closeEntry()
                            if (bytes != null) {
                                totalUncompressed += bytes.size
                                manifest = CustomArtPaths.parsePackManifest(
                                    String(bytes, StandardCharsets.UTF_8)
                                )
                            }
                            continue
                        }

                        var entryBytes = 0L
                        while (true) {
                            val read = zip.read(drainBuffer)
                            if (read <= 0) break
                            entryBytes += read
                            totalUncompressed += read
                            if (totalUncompressed > ArtValidationPolicy.MAX_ZIP_UNCOMPRESSED_BYTES) {
                                zip.closeEntry()
                                val maxMb = (ArtValidationPolicy.MAX_ZIP_UNCOMPRESSED_BYTES / (1024L * 1024L)).toInt()
                                return@withContext ZipInspectionResult.TooLarge(maxMb)
                            }
                        }
                        zip.closeEntry()

                        when {
                            CustomArtPaths.classifyZipEntry(entry.name) != null -> structuredCount++
                            CustomArtPaths.isRootImageEntry(entry.name) -> rootImagesCount++
                        }
                    }
                }
            }
            true
        }.getOrDefault(false)

        if (!scanOk) {
            return@withContext ZipInspectionResult.InvalidArchive
        }

        val available = availableStorageBytes()
        val needed = totalUncompressed + MIN_FREE_STORAGE_MARGIN_BYTES
        if (available in 1 until needed) {
            return@withContext ZipInspectionResult.InsufficientSpace(
                neededBytes = needed,
                availableBytes = available
            )
        }

        when {
            structuredCount > 0 -> ZipInspectionResult.Ready(
                totalTargets = structuredCount,
                manifest = manifest
            )
            rootImagesCount > 0 -> ZipInspectionResult.NeedsFlatChoice(
                imageCount = rootImagesCount,
                manifest = manifest
            )
            else -> ZipInspectionResult.Empty
        }
    }

    suspend fun importZipPack(
        uri: Uri,
        totalExpected: Int,
        flatRootAsWallpapers: Boolean? = null,
        preloadedManifest: ZipPackManifest? = null,
        onProgress: (ArtImportProgress) -> Unit = {}
    ): ZipPackImportResult? = withContext(Dispatchers.IO) {
        val inputStream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            ?: return@withContext null

        val icons = LinkedHashMap<String, String>()
        val wallpapers = ArrayList<String>()
        val skipped = ArrayList<ZipSkippedEntry>()
        var adaptedSquareCount = 0
        var manifest = preloadedManifest
        var processedTargets = 0
        val tempFile = createTempArtFile("zip_entry")

        try {
            inputStream.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    var entriesCount = 0
                    while (entriesCount < ArtValidationPolicy.MAX_ZIP_ENTRIES) {
                        val entry = zip.nextEntry ?: break
                        entriesCount++
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }

                        if (CustomArtPaths.isPackManifestEntry(entry.name)) {
                            val bytes = readBoundedStream(zip, ArtValidationPolicy.MAX_PACK_MANIFEST_BYTES)
                            zip.closeEntry()
                            if (bytes != null) {
                                manifest = CustomArtPaths.parsePackManifest(
                                    String(bytes, StandardCharsets.UTF_8)
                                ) ?: manifest
                            }
                            continue
                        }

                        val target = CustomArtPaths.classifyZipEntry(entry.name)
                            ?: flatRootAsWallpapers?.let { asWallpapers ->
                                CustomArtPaths.classifyFlatRootEntry(entry.name, asWallpapers)
                            }

                        if (target == null) {
                            zip.closeEntry()
                            continue
                        }

                        val displayName = CustomArtPaths.extractDisplayFileName(entry.name)
                        processedTargets++
                        onProgress(
                            ArtImportProgress(
                                current = processedTargets,
                                total = maxOf(totalExpected, processedTargets),
                                currentName = displayName
                            )
                        )

                        val maxEntryBytes = when (target) {
                            is ZipArtTarget.Icon -> ArtValidationPolicy.MAX_ICON_BYTES
                            is ZipArtTarget.Wallpaper -> ArtValidationPolicy.MAX_WALLPAPER_BYTES
                        }
                        val copiedBytes = copyStreamToTempFile(zip, tempFile, maxEntryBytes)
                        zip.closeEntry()

                        if (copiedBytes > maxEntryBytes) {
                            skipped.add(
                                ZipSkippedEntry(
                                    fileName = displayName,
                                    reason = ArtValidationPolicy.RejectReason.FILE_TOO_LARGE,
                                    fileBytes = copiedBytes
                                )
                            )
                            continue
                        }

                        val packPreoptimized = manifest?.preoptimized == true
                        when (target) {
                            is ZipArtTarget.Icon -> {
                                when (
                                    val outcome = processIconTempFile(
                                        tempFile = tempFile,
                                        fileBytes = copiedBytes,
                                        slugKey = target.key,
                                        allowSquare = true,
                                        askSquareConfirmation = false,
                                        packPreoptimized = packPreoptimized
                                    )
                                ) {
                                    is IconImportOutcome.Imported -> {
                                        icons[target.key] = outcome.fileName
                                        if (outcome.adaptedFromSquare) adaptedSquareCount++
                                    }
                                    is IconImportOutcome.Failed -> {
                                        skipped.add(
                                            ZipSkippedEntry(
                                                fileName = displayName,
                                                reason = outcome.reason,
                                                width = outcome.width,
                                                height = outcome.height,
                                                fileBytes = outcome.fileBytes
                                            )
                                        )
                                    }
                                    is IconImportOutcome.NeedsSquareConfirmation -> Unit
                                }
                            }

                            is ZipArtTarget.Wallpaper -> {
                                when (
                                    val outcome = processWallpaperTempFile(
                                        tempFile = tempFile,
                                        fileBytes = copiedBytes,
                                        baseSlug = target.slug,
                                        packPreoptimized = packPreoptimized
                                    )
                                ) {
                                    is WallpaperImportOutcome.Imported -> {
                                        wallpapers.add(outcome.fileName)
                                    }
                                    is WallpaperImportOutcome.Failed -> {
                                        skipped.add(
                                            ZipSkippedEntry(
                                                fileName = displayName,
                                                reason = outcome.reason,
                                                width = outcome.width,
                                                height = outcome.height,
                                                fileBytes = outcome.fileBytes
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            tempFile.delete()
        }

        ZipPackImportResult(
            importedIcons = icons,
            importedWallpapers = wallpapers,
            adaptedSquareCount = adaptedSquareCount,
            skippedEntries = skipped,
            manifest = manifest
        )
    }

    fun deleteIcon(fileName: String?) {
        CustomArtPaths.resolveSafeFile(iconsDir, fileName)?.delete()
        for (dir in legacyDirs) {
            CustomArtPaths.resolveSafeFile(dir, fileName)?.delete()
        }
    }

    fun deleteWallpaper(fileName: String?) {
        CustomArtPaths.resolveSafeFile(wallpapersDir, fileName)?.delete()
    }

    fun clearAll() {
        rootDir.deleteRecursively()
    }

    private fun processIconTempFile(
        tempFile: File,
        fileBytes: Long,
        slugKey: String,
        allowSquare: Boolean,
        askSquareConfirmation: Boolean,
        packPreoptimized: Boolean
    ): IconImportOutcome {
        val bounds = ArtBitmapProcessor.inspectImageBounds { tempFile.inputStream() }
        val validation = ArtValidationPolicy.validateIcon(
            fileBytes = fileBytes,
            width = bounds?.width ?: 0,
            height = bounds?.height ?: 0
        )

        val isSquare: Boolean
        when (validation) {
            is ArtValidationPolicy.IconValidation.Invalid -> {
                return IconImportOutcome.Failed(
                    reason = validation.reason,
                    width = validation.width,
                    height = validation.height,
                    fileBytes = validation.fileBytes
                )
            }
            is ArtValidationPolicy.IconValidation.ValidSquare -> {
                if (askSquareConfirmation && !allowSquare) {
                    return IconImportOutcome.NeedsSquareConfirmation(validation.width, validation.height)
                }
                isSquare = true
            }
            is ArtValidationPolicy.IconValidation.ValidWide -> {
                isSquare = false
            }
        }

        val metadata = runCatching { tempFile.inputStream().use { ArtMetadataReader.inspect(it) } }.getOrNull()
        val isLosslessContainer = metadata?.container != null &&
            metadata.container != ArtMetadataReader.LosslessContainer.NONE
        val isPreoptimizedExact = !isSquare &&
            bounds != null &&
            bounds.width == ArtBitmapProcessor.ICON_TARGET_WIDTH &&
            bounds.height == ArtBitmapProcessor.ICON_TARGET_HEIGHT &&
            isLosslessContainer &&
            (packPreoptimized || metadata?.isPreoptimizedLossless == true)

        val cleanSlug = CustomArtPaths.sanitizeSlug(slugKey)
        if (isPreoptimizedExact) {
            val ext = if (metadata?.container == ArtMetadataReader.LosslessContainer.PNG) "png" else "webp"
            val fileName = "$cleanSlug.$ext"
            val dest = File(iconsDir, fileName)
            removeSiblingExtension(iconsDir, cleanSlug, keepExt = ext)
            val copied = copyFile(tempFile, dest)
            return if (copied) {
                IconImportOutcome.Imported(fileName = fileName, adaptedFromSquare = false)
            } else {
                IconImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)
            }
        }

        val decoded = ArtBitmapProcessor.decodeSampledBitmap(
            streamProvider = { tempFile.inputStream() },
            srcWidth = bounds!!.width,
            srcHeight = bounds.height,
            reqWidth = ArtBitmapProcessor.ICON_TARGET_WIDTH * 2,
            reqHeight = ArtBitmapProcessor.ICON_TARGET_HEIGHT * 2
        ) ?: return IconImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)

        val rendered = if (isSquare) {
            ArtBitmapProcessor.renderSquareCenteredOnTransparent(decoded)
        } else {
            ArtBitmapProcessor.renderCenterCropped(
                decoded,
                ArtBitmapProcessor.ICON_TARGET_WIDTH,
                ArtBitmapProcessor.ICON_TARGET_HEIGHT
            )
        }
        if (decoded !== rendered) decoded.recycle()

        val ext = CustomArtPaths.outputExtensionForApi()
        val fileName = "$cleanSlug.$ext"
        val dest = File(iconsDir, fileName)
        removeSiblingExtension(iconsDir, cleanSlug, keepExt = ext)
        val ok = ArtBitmapProcessor.writeLossless(rendered, dest)
        rendered.recycle()

        return if (ok) {
            IconImportOutcome.Imported(fileName = fileName, adaptedFromSquare = isSquare)
        } else {
            IconImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)
        }
    }

    private fun processWallpaperTempFile(
        tempFile: File,
        fileBytes: Long,
        baseSlug: String,
        packPreoptimized: Boolean
    ): WallpaperImportOutcome {
        val bounds = ArtBitmapProcessor.inspectImageBounds { tempFile.inputStream() }
        val validation = ArtValidationPolicy.validateWallpaper(
            fileBytes = fileBytes,
            width = bounds?.width ?: 0,
            height = bounds?.height ?: 0
        )
        if (validation is ArtValidationPolicy.WallpaperValidation.Invalid) {
            return WallpaperImportOutcome.Failed(
                reason = validation.reason,
                width = validation.width,
                height = validation.height,
                fileBytes = validation.fileBytes
            )
        }

        val metadata = runCatching { tempFile.inputStream().use { ArtMetadataReader.inspect(it) } }.getOrNull()
        val isLosslessContainer = metadata?.container != null &&
            metadata.container != ArtMetadataReader.LosslessContainer.NONE
        val skipDebanding = isLosslessContainer &&
            (packPreoptimized || metadata?.isPreoptimizedLossless == true)

        val cleanSlug = CustomArtPaths.sanitizeSlug(baseSlug)
        if (skipDebanding &&
            bounds!!.width == ArtBitmapProcessor.WALLPAPER_TARGET_WIDTH &&
            bounds.height == ArtBitmapProcessor.WALLPAPER_TARGET_HEIGHT
        ) {
            val ext = if (metadata?.container == ArtMetadataReader.LosslessContainer.PNG) "png" else "webp"
            val fileName = "$cleanSlug.$ext"
            val dest = File(wallpapersDir, fileName)
            removeSiblingExtension(wallpapersDir, cleanSlug, keepExt = ext)
            val copied = copyFile(tempFile, dest)
            return if (copied) {
                WallpaperImportOutcome.Imported(fileName)
            } else {
                WallpaperImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)
            }
        }

        val decoded = ArtBitmapProcessor.decodeSampledBitmap(
            streamProvider = { tempFile.inputStream() },
            srcWidth = bounds!!.width,
            srcHeight = bounds.height,
            reqWidth = ArtBitmapProcessor.WALLPAPER_TARGET_WIDTH,
            reqHeight = ArtBitmapProcessor.WALLPAPER_TARGET_HEIGHT
        ) ?: return WallpaperImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)

        val normalized = if (
            decoded.width == ArtBitmapProcessor.WALLPAPER_TARGET_WIDTH &&
            decoded.height == ArtBitmapProcessor.WALLPAPER_TARGET_HEIGHT &&
            decoded.isMutable
        ) {
            decoded
        } else {
            ArtBitmapProcessor.renderCenterCropped(
                decoded,
                ArtBitmapProcessor.WALLPAPER_TARGET_WIDTH,
                ArtBitmapProcessor.WALLPAPER_TARGET_HEIGHT
            ).also {
                if (decoded !== it) decoded.recycle()
            }
        }

        if (!skipDebanding) {
            ArtDebandProcessor.debandBitmapInPlace(normalized)
        }

        val ext = CustomArtPaths.outputExtensionForApi()
        val fileName = "$cleanSlug.$ext"
        val dest = File(wallpapersDir, fileName)
        removeSiblingExtension(wallpapersDir, cleanSlug, keepExt = ext)
        val ok = ArtBitmapProcessor.writeLossless(normalized, dest)
        normalized.recycle()

        return if (ok) {
            WallpaperImportOutcome.Imported(fileName)
        } else {
            WallpaperImportOutcome.Failed(ArtValidationPolicy.RejectReason.INVALID_OR_CORRUPT)
        }
    }

    private fun createTempArtFile(prefix: String): File {
        val dir = File(context.cacheDir, "art_import_tmp").apply { mkdirs() }
        return File.createTempFile(prefix, ".tmp", dir)
    }

    private fun copyUriToTempFile(uri: Uri, tempFile: File, maxBytes: Int): Long? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                copyStreamToTempFile(stream, tempFile, maxBytes)
            }
        }.getOrNull()
    }

    private fun copyStreamToTempFile(stream: InputStream, tempFile: File, maxBytes: Int): Long {
        val buffer = ByteArray(8192)
        var total = 0L
        FileOutputStream(tempFile).use { out ->
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    return total
                }
                out.write(buffer, 0, read)
            }
        }
        return total
    }

    private fun copyFile(src: File, dest: File): Boolean {
        dest.parentFile?.mkdirs()
        return runCatching {
            src.inputStream().use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun removeSiblingExtension(dir: File, baseSlug: String, keepExt: String) {
        val otherExt = if (keepExt == "webp") "png" else "webp"
        File(dir, "$baseSlug.$otherExt").takeIf { it.exists() }?.delete()
    }

    private fun availableStorageBytes(): Long = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        stat.availableBytes
    }.getOrDefault(0L)

    private fun readBoundedStream(stream: InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(4096)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private companion object {
        const val MIN_FREE_STORAGE_MARGIN_BYTES = 32L * 1024L * 1024L
    }
}
