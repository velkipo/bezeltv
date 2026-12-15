package dev.velkipo.bezeltv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.art.ArtBitmapProcessor
import dev.velkipo.bezeltv.data.art.ArtImportProgress
import dev.velkipo.bezeltv.data.art.ArtValidationPolicy
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.art.CustomArtPaths
import dev.velkipo.bezeltv.data.art.IconImportOutcome
import dev.velkipo.bezeltv.data.art.WallpaperImportOutcome
import dev.velkipo.bezeltv.data.art.ZipInspectionResult
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.components.FlatZipModeDialog
import dev.velkipo.bezeltv.ui.components.SquareIconWarningDialog
import dev.velkipo.bezeltv.ui.settings.SettingsOverlay
import dev.velkipo.bezeltv.ui.theme.BezelTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * On-device instrumented tests covering CustomArt v2 validation, transparent 1:1 centering,
 * clean-room anti-banding + dimming + fine dither, streaming .zip packs, and Appearance UI.
 */
@RunWith(AndroidJUnit4::class)
class CustomArtDeviceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val targetContext: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val testFiles = mutableListOf<File>()

    @After
    fun cleanup() {
        CustomArtManager(targetContext).clearAll()
        testFiles.forEach { it.delete() }
        testFiles.clear()
    }

    @Test
    fun wallpaperImportValidatesAndLoadsWithDimmingAndFineDitherOnDevice() = runBlocking {
        val manager = CustomArtManager(targetContext)
        val loader = AppArtLoader(targetContext)

        val smallFile = writeSolidPng("small_wall.png", 960, 540, Color.rgb(20, 20, 20))
        val smallOutcome = manager.importWallpaper(Uri.fromFile(smallFile))
        assertTrue(smallOutcome is WallpaperImportOutcome.Failed)
        assertEquals(
            ArtValidationPolicy.RejectReason.WALLPAPER_TOO_SMALL,
            (smallOutcome as WallpaperImportOutcome.Failed).reason
        )

        val squareFile = writeSolidPng("square_wall.png", 1440, 1440, Color.rgb(20, 20, 20))
        val squareOutcome = manager.importWallpaper(Uri.fromFile(squareFile))
        assertTrue(squareOutcome is WallpaperImportOutcome.Failed)
        assertEquals(
            ArtValidationPolicy.RejectReason.WALLPAPER_BAD_ASPECT,
            (squareOutcome as WallpaperImportOutcome.Failed).reason
        )

        val bandFile = writeDarkGradientWithStarPng("band_wall.png", 1280, 720)
        val progressEvents = mutableListOf<ArtImportProgress>()
        val okOutcome = manager.importWallpaper(Uri.fromFile(bandFile)) { progressEvents.add(it) }
        assertTrue("Expected Imported wallpaper, got $okOutcome", okOutcome is WallpaperImportOutcome.Imported)
        assertTrue(progressEvents.isNotEmpty())

        val savedName = (okOutcome as WallpaperImportOutcome.Imported).fileName
        val expectedExt = CustomArtPaths.outputExtensionForApi()
        assertTrue("Expected .$expectedExt, got $savedName", savedName.endsWith(".$expectedExt"))

        val savedFile = manager.resolveWallpaperFile(savedName)
        assertNotNull(savedFile)
        val bounds = ArtBitmapProcessor.inspectImageBounds { savedFile!!.inputStream() }
        assertEquals(1920, bounds?.width)
        assertEquals(1080, bounds?.height)

        val loaded0 = loader.loadWallpaper(savedFile, dimmingPercent = 0, isOfficialWallpaper = false)
        assertNotNull(loaded0)
        assertEquals(1920, loaded0!!.width)
        assertEquals(1080, loaded0.height)

        val loaded50 = loader.loadWallpaper(savedFile, dimmingPercent = 50, isOfficialWallpaper = false)
        assertNotNull(loaded50)
        assertEquals(1920, loaded50!!.width)

        val loadedOfficial = loader.loadWallpaper(savedFile, dimmingPercent = 75, isOfficialWallpaper = true)
        assertNotNull(loadedOfficial)
    }

    @Test
    fun iconImportValidatesAndCentersSquareOnTransparentCanvas() = runBlocking {
        val manager = CustomArtManager(targetContext)

        val tallFile = writeSolidPng("tall_icon.png", 400, 900, Color.RED)
        val tallOutcome = manager.importIcon(Uri.fromFile(tallFile), "org.example.tall", allowSquare = false)
        assertTrue(tallOutcome is IconImportOutcome.Failed)
        assertEquals(
            ArtValidationPolicy.RejectReason.ICON_BAD_ASPECT,
            (tallOutcome as IconImportOutcome.Failed).reason
        )

        val squareFile = writeSolidPng("square_icon.png", 256, 256, Color.rgb(209, 119, 119))
        val warnOutcome = manager.importIcon(Uri.fromFile(squareFile), "org.example.square", allowSquare = false)
        assertEquals(IconImportOutcome.NeedsSquareConfirmation(256, 256), warnOutcome)

        val centeredOutcome = manager.importIcon(Uri.fromFile(squareFile), "org.example.square", allowSquare = true)
        assertTrue(centeredOutcome is IconImportOutcome.Imported)
        val imported = centeredOutcome as IconImportOutcome.Imported
        assertTrue(imported.adaptedFromSquare)

        val savedIcon = manager.resolveIconFile(imported.fileName)
        assertNotNull(savedIcon)
        val decoded = BitmapFactory.decodeFile(savedIcon!!.absolutePath)
        assertNotNull(decoded)
        assertEquals(960, decoded.width)
        assertEquals(540, decoded.height)
        // Corner pixel must remain fully transparent so card surface color stays dynamic.
        assertEquals(0, Color.alpha(decoded.getPixel(4, 4)))
        // Center pixel must contain the opaque square icon.
        assertEquals(255, Color.alpha(decoded.getPixel(480, 270)))
        decoded.recycle()
    }

    @Test
    fun zipImportHandlesPreoptimizedPackSkippedDetailsAndFlatRoot() = runBlocking {
        val manager = CustomArtManager(targetContext)

        val wideIcon = writeSolidPng("zip_wide.png", 960, 540, Color.BLUE)
        val squareIcon = writeSolidPng("zip_sq.png", 256, 256, Color.GREEN)
        val okWall = writeDarkGradientWithStarPng("zip_wall.png", 1280, 720)
        val badWall = writeSolidPng("zip_small_wall.png", 640, 360, Color.GRAY)

        val structuredZip = createTempFile("structured_pack.zip")
        ZipOutputStream(FileOutputStream(structuredZip)).use { zos ->
            zos.putNextEntry(ZipEntry("bezeltv-pack.json"))
            zos.write(
                """{"format":"bezeltv-pack","version":1,"name":"Test Pack","preoptimized":true}"""
                    .toByteArray(StandardCharsets.UTF_8)
            )
            zos.closeEntry()
            addFileToZip(zos, "icons/org.example.app.png", wideIcon)
            addFileToZip(zos, "icons/generic_sq.png", squareIcon)
            addFileToZip(zos, "wallpapers/night_ok.png", okWall)
            addFileToZip(zos, "wallpapers/too_small.png", badWall)
        }

        val inspection = manager.inspectZipPack(Uri.fromFile(structuredZip))
        assertTrue("Expected Ready, got $inspection", inspection is ZipInspectionResult.Ready)
        val ready = inspection as ZipInspectionResult.Ready
        assertEquals(4, ready.totalTargets)
        assertTrue(ready.manifest?.preoptimized == true)

        val progressList = mutableListOf<ArtImportProgress>()
        val result = manager.importZipPack(
            uri = Uri.fromFile(structuredZip),
            totalExpected = ready.totalTargets,
            flatRootAsWallpapers = null,
            preloadedManifest = ready.manifest,
            onProgress = { progressList.add(it) }
        )
        assertNotNull(result)
        assertEquals(2, result!!.importedIcons.size)
        assertEquals(1, result.importedWallpapers.size)
        assertEquals(1, result.adaptedSquareCount)
        assertEquals(1, result.skippedEntries.size)
        assertEquals("too_small.png", result.skippedEntries.first().fileName)
        assertEquals(ArtValidationPolicy.RejectReason.WALLPAPER_TOO_SMALL, result.skippedEntries.first().reason)
        assertTrue(progressList.any { it.current == 4 && it.total == 4 && it.percent == 100 })

        // Flat .zip without icons/ or wallpapers/ folders
        val flatZip = createTempFile("flat_pack.zip")
        ZipOutputStream(FileOutputStream(flatZip)).use { zos ->
            addFileToZip(zos, "one.png", wideIcon)
            addFileToZip(zos, "two.png", wideIcon)
        }
        val flatInspection = manager.inspectZipPack(Uri.fromFile(flatZip))
        assertTrue(flatInspection is ZipInspectionResult.NeedsFlatChoice)
        assertEquals(2, (flatInspection as ZipInspectionResult.NeedsFlatChoice).imageCount)
    }

    @Test
    fun appearanceDimmingVisibilityAndArtDialogsWorkOnDevice() {
        var currentSettings by mutableStateOf(LauncherSettings(wallpaperFile = null, wallpaperDimmingPercent = 0))
        var officialWall by mutableStateOf(false)
        var pickedDimming = -1

        val dimmingLabel = targetContext.getString(R.string.settings_wallpaper_dimming_label)
        val appearanceLabel = targetContext.getString(R.string.settings_tab_appearance)
        val pct50Label = targetContext.getString(R.string.settings_wallpaper_dimming_percent, 50)

        composeRule.setContent {
            BezelTheme {
                SettingsOverlay(
                    settings = currentSettings,
                    currentLocaleTag = "",
                    wallpaperBitmap = null,
                    availableWallpapers = emptyList(),
                    homeAppsCount = 4,
                    tvInputsCount = 1,
                    helperVerified = false,
                    helperServiceRunning = false,
                    helperVersionName = null,
                    isOfficialWallpaper = officialWall,
                    onSetWallpaperDimmingPercent = { pickedDimming = it },
                    onStartReorder = {},
                    onSetColumns = {},
                    onSetLibraryColumns = {},
                    onSetClockFormat = {},
                    onSetLocaleTag = {},
                    onSetFocusFirstApp = {},
                    onSetShowNetworkButton = {},
                    onSetShowInputsButton = {},
                    onSetShowInputsOnHome = {},
                    onOpenCustomizeApps = {},
                    onOpenCustomizeInputs = {},
                    onOpenHelperSettings = {},
                    onPickWallpaper = {},
                    onSelectWallpaper = {},
                    onImportZipPack = {},
                    onOpenDefaultHome = {},
                    onResetSettings = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText(appearanceLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(dimmingLabel).assertDoesNotExist()

        composeRule.runOnUiThread {
            currentSettings = currentSettings.copy(wallpaperFile = "custom_wall.png")
            officialWall = false
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(dimmingLabel).assertIsDisplayed()
        composeRule.onNodeWithText(pct50Label).performClick()
        assertEquals(50, pickedDimming)

        composeRule.runOnUiThread {
            officialWall = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(dimmingLabel).assertDoesNotExist()
    }

    @Test
    fun squareWarningAndFlatZipDialogsTriggerCallbacks() {
        var pickedOther = false
        var confirmedCenter = false
        var flatAsIcons = false
        var showFlat by mutableStateOf(false)

        val pickOtherLabel = targetContext.getString(R.string.art_square_warning_pick_other)
        val centerLabel = targetContext.getString(R.string.art_square_warning_center)
        val asIconsLabel = targetContext.getString(R.string.art_flat_zip_as_icons)

        composeRule.setContent {
            BezelTheme {
                if (!showFlat) {
                    SquareIconWarningDialog(
                        width = 256,
                        height = 256,
                        onPickOther = { pickedOther = true },
                        onConfirmCenter = { confirmedCenter = true },
                        onDismiss = {}
                    )
                } else {
                    FlatZipModeDialog(
                        imageCount = 3,
                        onImportAsIcons = { flatAsIcons = true },
                        onImportAsWallpapers = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(pickOtherLabel).performClick()
        composeRule.onNodeWithText(centerLabel).performClick()
        assertTrue(pickedOther)
        assertTrue(confirmedCenter)

        composeRule.runOnUiThread { showFlat = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(asIconsLabel).performClick()
        assertTrue(flatAsIcons)
    }

    private fun createTempFile(name: String): File {
        val dir = File(targetContext.cacheDir, "device_art_tests").apply { mkdirs() }
        return File(dir, name).also { testFiles.add(it) }
    }

    private fun writeSolidPng(name: String, width: Int, height: Int, color: Int): File {
        val file = createTempFile(name)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }

    private fun writeDarkGradientWithStarPng(name: String, width: Int, height: Int): File {
        val file = createTempFile(name)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val step = ((y * 32) / height).coerceIn(0, 32)
            val px = Color.argb(255, step, step, step)
            val rowOffset = y * width
            for (x in 0 until width) {
                pixels[rowOffset + x] = px
            }
        }
        pixels[(height / 2) * width + (width / 2)] = Color.WHITE
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }

    private fun addFileToZip(zos: ZipOutputStream, entryName: String, file: File) {
        zos.putNextEntry(ZipEntry(entryName))
        file.inputStream().use { it.copyTo(zos) }
        zos.closeEntry()
    }
}
