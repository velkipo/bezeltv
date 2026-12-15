package dev.velkipo.bezeltv

import android.os.Build
import dev.velkipo.bezeltv.data.art.ArtBitmapProcessor
import dev.velkipo.bezeltv.data.art.ArtDebandProcessor
import dev.velkipo.bezeltv.data.art.ArtMetadataReader
import dev.velkipo.bezeltv.data.art.ArtValidationPolicy
import dev.velkipo.bezeltv.data.art.CustomArtPaths
import dev.velkipo.bezeltv.data.art.ZipArtTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import kotlin.math.abs

class CustomArtTest {

    @Test
    fun sanitizeSlugStripsDangerousCharacters() {
        assertEquals("com.example.tv", CustomArtPaths.sanitizeSlug("com.example.tv"))
        assertEquals("my_app_1", CustomArtPaths.sanitizeSlug("my/app..1"))
        assertEquals("custom", CustomArtPaths.sanitizeSlug("..."))
    }

    @Test
    fun classifyZipEntryUsesUnifiedIconsAndWallpapersAndSupportsFlatRoot() {
        assertEquals(
            ZipArtTarget.Icon("org.example.video"),
            CustomArtPaths.classifyZipEntry("icons/org.example.video.png")
        )
        assertEquals(
            ZipArtTarget.Icon("hdmi_1"),
            CustomArtPaths.classifyZipEntry("pack/icons/hdmi_1.webp")
        )
        assertEquals(
            ZipArtTarget.Wallpaper("oled_night"),
            CustomArtPaths.classifyZipEntry("wallpapers/oled_night.jpg")
        )

        // Legacy folder names are no longer accepted in the new standard zip format.
        assertNull(CustomArtPaths.classifyZipEntry("pack/app_banners/org.example.video.webp"))
        assertNull(CustomArtPaths.classifyZipEntry("input_banners/hdmi_1.png"))
        assertNull(CustomArtPaths.classifyZipEntry("../evil/org.example.png"))
        assertNull(CustomArtPaths.classifyZipEntry("__MACOSX/icons/._foo.png"))
        assertNull(CustomArtPaths.classifyZipEntry("icons/readme.txt"))
        assertNull(CustomArtPaths.classifyZipEntry("root.png"))

        assertTrue(CustomArtPaths.isRootImageEntry("root.webp"))
        assertFalse(CustomArtPaths.isRootImageEntry("icons/root.webp"))
        assertFalse(CustomArtPaths.isRootImageEntry("._root.png"))
        assertEquals(
            ZipArtTarget.Icon("root"),
            CustomArtPaths.classifyFlatRootEntry("root.webp", asWallpapers = false)
        )
        assertEquals(
            ZipArtTarget.Wallpaper("root"),
            CustomArtPaths.classifyFlatRootEntry("root.webp", asWallpapers = true)
        )
    }

    @Test
    fun parsePackManifestAndOutputExtensionPerApi() {
        val manifest = CustomArtPaths.parsePackManifest(
            """{"format":"bezeltv-pack","version":1,"name":"OLED Pack","author":"velkipo_","preoptimized":true}"""
        )
        assertNotNull(manifest)
        assertEquals("OLED Pack", manifest?.name)
        assertTrue(manifest?.preoptimized == true)

        assertNull(CustomArtPaths.parsePackManifest("""{"format":"other","version":1}"""))
        assertNull(CustomArtPaths.parsePackManifest("""{"format":"bezeltv-pack","version":0}"""))

        assertEquals("png", CustomArtPaths.outputExtensionForApi(Build.VERSION_CODES.P))
        assertEquals("webp", CustomArtPaths.outputExtensionForApi(Build.VERSION_CODES.R))
    }

    @Test
    fun artValidationPolicyChecksSizeDimensionsAndAspect() {
        assertEquals(
            ArtValidationPolicy.WallpaperValidation.Valid(1920, 1080),
            ArtValidationPolicy.validateWallpaper(1024L * 1024L, 1920, 1080)
        )
        assertEquals(
            ArtValidationPolicy.WallpaperValidation.Valid(1280, 720),
            ArtValidationPolicy.validateWallpaper(500_000L, 1280, 720)
        )
        val smallWall = ArtValidationPolicy.validateWallpaper(200_000L, 960, 540)
        assertTrue(smallWall is ArtValidationPolicy.WallpaperValidation.Invalid)
        assertEquals(
            ArtValidationPolicy.RejectReason.WALLPAPER_TOO_SMALL,
            (smallWall as ArtValidationPolicy.WallpaperValidation.Invalid).reason
        )
        val squareWall = ArtValidationPolicy.validateWallpaper(200_000L, 1440, 1440)
        assertEquals(
            ArtValidationPolicy.RejectReason.WALLPAPER_BAD_ASPECT,
            (squareWall as ArtValidationPolicy.WallpaperValidation.Invalid).reason
        )
        val hugeWall = ArtValidationPolicy.validateWallpaper(34L * 1024L * 1024L, 3840, 2160)
        assertEquals(
            ArtValidationPolicy.RejectReason.FILE_TOO_LARGE,
            (hugeWall as ArtValidationPolicy.WallpaperValidation.Invalid).reason
        )

        assertEquals(
            ArtValidationPolicy.IconValidation.ValidWide(960, 540),
            ArtValidationPolicy.validateIcon(100_000L, 960, 540)
        )
        assertEquals(
            ArtValidationPolicy.IconValidation.ValidWide(320, 180),
            ArtValidationPolicy.validateIcon(100_000L, 320, 180)
        )
        assertEquals(
            ArtValidationPolicy.IconValidation.ValidSquare(256, 256),
            ArtValidationPolicy.validateIcon(100_000L, 256, 256)
        )
        val hugeIcon = ArtValidationPolicy.validateIcon(12L * 1024L * 1024L, 960, 540)
        assertEquals(
            ArtValidationPolicy.RejectReason.FILE_TOO_LARGE,
            (hugeIcon as ArtValidationPolicy.IconValidation.Invalid).reason
        )
        val tallIcon = ArtValidationPolicy.validateIcon(50_000L, 400, 900)
        assertEquals(
            ArtValidationPolicy.RejectReason.ICON_BAD_ASPECT,
            (tallIcon as ArtValidationPolicy.IconValidation.Invalid).reason
        )
    }

    @Test
    fun metadataReaderDetectsPngAndWebpLosslessPreoptimizedMarkers() {
        val pngBytes = buildMinimalPngWithText("bezeltv:preoptimized\u0000true")
        val pngResult = ArtMetadataReader.inspect(ByteArrayInputStream(pngBytes))
        assertEquals(ArtMetadataReader.LosslessContainer.PNG, pngResult.container)
        assertTrue(pngResult.isPreoptimizedLossless)

        val webpLossless = buildMinimalWebp(
            codecFourCc = "VP8L",
            xmpText = "<x:xmpmeta><rdf:Description bezeltv:preoptimized=\"true\"/></x:xmpmeta>"
        )
        val webpResult = ArtMetadataReader.inspect(ByteArrayInputStream(webpLossless))
        assertEquals(ArtMetadataReader.LosslessContainer.WEBP_LOSSLESS, webpResult.container)
        assertTrue(webpResult.isPreoptimizedLossless)

        val webpLossy = buildMinimalWebp(
            codecFourCc = "VP8 ",
            xmpText = "<x:xmpmeta><rdf:Description bezeltv:preoptimized=\"true\"/></x:xmpmeta>"
        )
        val lossyResult = ArtMetadataReader.inspect(ByteArrayInputStream(webpLossy))
        assertEquals(ArtMetadataReader.LosslessContainer.NONE, lossyResult.container)
        assertFalse(lossyResult.isPreoptimizedLossless)
    }

    @Test
    fun debandPreservesSharpBrightStarsAndAppliesDimmingWithFineDither() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val darkVal = if (xBandStep(y)) 16 else 18
            for (x in 0 until w) {
                pixels[y * w + x] = (0xFF shl 24) or (darkVal shl 16) or (darkVal shl 8) or darkVal
            }
        }
        // Bright crisp star pixel in the center must stay completely intact.
        val starIdx = 32 * w + 32
        pixels[starIdx] = (0xFF shl 24) or (250 shl 16) or (250 shl 8) or 250

        ArtDebandProcessor.debandDarkGradientsInPlace(pixels, w, h)
        assertEquals(0xFFFAFAFA.toInt(), pixels[starIdx])
        // Dark gradient step at border between 16 and 18 should be smoothed to 17.
        val smoothedMid = pixels[31 * w + 10] and 0xff
        assertTrue("Expected smoothed dark value near 17, got $smoothedMid", smoothedMid in 16..18)

        // Apply 50% dimming + fine 1x1 dither.
        val beforeDim = IntArray(w * h) { (0xFF shl 24) or (60 shl 16) or (60 shl 8) or 60 }
        ArtDebandProcessor.applyDimmingAndFineDitherInPlace(beforeDim, w, h, dimmingPercent = 50)
        val sample = beforeDim[10 * w + 10] and 0xff
        assertTrue("Expected ~50% dimmed dark pixel around 30 (+/- 3), got $sample", abs(sample - 30) <= 3)
    }

    @Test
    fun resolveSafeFileBlocksTraversalAndCenterCropPreservesAspect() {
        val dir = File("/tmp/nonexistent-bezeltv-test")
        assertNull(CustomArtPaths.resolveSafeFile(dir, "../secret.png"))
        assertNull(CustomArtPaths.resolveSafeFile(dir, "sub/file.png"))
        assertNull(CustomArtPaths.resolveSafeFile(dir, ""))

        val wideTo16x9 = ArtBitmapProcessor.computeCenterCropBounds(1920, 1080, 960, 540)
        assertEquals(0, wideTo16x9.left)
        assertEquals(0, wideTo16x9.top)
        assertEquals(1920, wideTo16x9.width)
        assertEquals(1080, wideTo16x9.height)

        val ultrawideTo16x9 = ArtBitmapProcessor.computeCenterCropBounds(2560, 1080, 1920, 1080)
        assertEquals(1920, ultrawideTo16x9.width)
        assertEquals(1080, ultrawideTo16x9.height)
        assertEquals(320, ultrawideTo16x9.left)

        val sample = ArtBitmapProcessor.calculateInSampleSize(3840, 2160, 960, 540)
        assertTrue(sample >= 2)
    }

    private fun xBandStep(y: Int): Boolean = y < 32

    private fun buildMinimalPngWithText(textData: String): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        writePngChunk(out, "IHDR", ByteArray(13))
        writePngChunk(out, "tEXt", textData.toByteArray(StandardCharsets.UTF_8))
        writePngChunk(out, "IEND", ByteArray(0))
        return out.toByteArray()
    }

    private fun writePngChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val len = data.size
        out.write((len ushr 24) and 0xff)
        out.write((len ushr 16) and 0xff)
        out.write((len ushr 8) and 0xff)
        out.write(len and 0xff)
        out.write(type.toByteArray(StandardCharsets.US_ASCII))
        out.write(data)
        out.write(ByteArray(4))
    }

    private fun buildMinimalWebp(codecFourCc: String, xmpText: String): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("RIFF".toByteArray(StandardCharsets.US_ASCII))
        out.write(ByteArray(4))
        out.write("WEBP".toByteArray(StandardCharsets.US_ASCII))
        writeWebpChunk(out, codecFourCc, ByteArray(4))
        writeWebpChunk(out, "XMP ", xmpText.toByteArray(StandardCharsets.UTF_8))
        return out.toByteArray()
    }

    private fun writeWebpChunk(out: ByteArrayOutputStream, fourCc: String, data: ByteArray) {
        out.write(fourCc.toByteArray(StandardCharsets.US_ASCII))
        val len = data.size
        out.write(len and 0xff)
        out.write((len ushr 8) and 0xff)
        out.write((len ushr 16) and 0xff)
        out.write((len ushr 24) and 0xff)
        out.write(data)
        if ((len and 1) == 1) out.write(0)
    }
}
