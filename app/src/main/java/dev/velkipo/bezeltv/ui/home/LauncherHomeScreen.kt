package dev.velkipo.bezeltv.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed as rowItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.BuildConfig
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.art.ArtImportProgress
import dev.velkipo.bezeltv.data.art.ArtValidationPolicy
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.art.CustomArtPaths
import dev.velkipo.bezeltv.data.art.IconImportOutcome
import dev.velkipo.bezeltv.data.art.WallpaperImportOutcome
import dev.velkipo.bezeltv.data.art.ZipInspectionResult
import dev.velkipo.bezeltv.data.art.ZipPackManifest
import dev.velkipo.bezeltv.data.helper.CompanionUpdateInfoPayload
import dev.velkipo.bezeltv.data.helper.HelperBridgeClient
import dev.velkipo.bezeltv.data.helper.HelperRemoteStatus
import dev.velkipo.bezeltv.data.helper.HelperVersionPolicy
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputPolicy
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import dev.velkipo.bezeltv.data.settings.HomeLayoutMode
import dev.velkipo.bezeltv.data.settings.HomeOrderPolicy
import dev.velkipo.bezeltv.data.settings.HomeTileItem
import dev.velkipo.bezeltv.data.settings.LauncherPreferencesRepository
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.data.system.SystemActions
import dev.velkipo.bezeltv.data.system.SystemStatsReader
import dev.velkipo.bezeltv.data.system.SystemStatsSnapshot
import dev.velkipo.bezeltv.ui.components.ArtImportProgressDialog
import dev.velkipo.bezeltv.ui.components.ArtImportSummaryDialog
import dev.velkipo.bezeltv.ui.components.FlatZipModeDialog
import dev.velkipo.bezeltv.ui.components.SquareIconWarningDialog
import dev.velkipo.bezeltv.ui.components.formatArtRejectReason
import dev.velkipo.bezeltv.ui.components.SettingsQuickMenuDialog
import dev.velkipo.bezeltv.ui.components.TileActionDialog
import dev.velkipo.bezeltv.ui.components.ignoreStaleKeyUp
import dev.velkipo.bezeltv.ui.customize.AppCustomizeDialog
import dev.velkipo.bezeltv.ui.customize.CustomizeAppsOverlay
import dev.velkipo.bezeltv.ui.inputs.InputCustomizeDialog
import dev.velkipo.bezeltv.ui.inputs.InputTileCard
import dev.velkipo.bezeltv.ui.inputs.InputsOverlay
import dev.velkipo.bezeltv.ui.library.AppLibraryOverlay
import dev.velkipo.bezeltv.ui.screensaver.OledClockScreensaver
import dev.velkipo.bezeltv.ui.settings.SettingsOverlay
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.focusBlockedWhen
import dev.velkipo.bezeltv.ui.theme.focusTrap
import dev.velkipo.bezeltv.ui.theme.isTouchInputMode
import dev.velkipo.bezeltv.ui.theme.tvTouchClick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ActiveOverlay {
    NONE,
    APPS_LIBRARY,
    INPUTS,
    SETTINGS
}

private enum class SettingsChildOverlay {
    NONE,
    CUSTOMIZE_APPS,
    CUSTOMIZE_INPUTS
}

private sealed interface PendingPick {
    data class AppBanner(val packageName: String) : PendingPick
    data class InputBanner(val inputId: String) : PendingPick
    data object Wallpaper : PendingPick
}

private data class PendingSquareIcon(
    val uri: Uri,
    val pick: PendingPick,
    val width: Int,
    val height: Int
)

private data class PendingFlatZip(
    val uri: Uri,
    val imageCount: Int,
    val manifest: ZipPackManifest?
)

private data class ArtImportSummaryState(
    val title: String,
    val lines: List<String>,
    val skippedDetails: List<String> = emptyList()
)

/**
 * Main Pure-Dark OLED Home experience for BezelTV.
 */
@Composable
fun LauncherHomeScreen(
    installedApps: List<InstalledApp>,
    tvInputs: List<TvInputItem>,
    settings: LauncherSettings,
    settingsLoaded: Boolean = true,
    currentLocaleTag: String,
    externalAction: String? = null,
    resumeTick: Long = 0L,
    onConsumeExternalAction: () -> Unit = {},
    onChangeLocale: (String) -> Unit,
    artLoader: AppArtLoader,
    customArtManager: CustomArtManager,
    preferencesRepository: LauncherPreferencesRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var settingsChildOverlay by remember { mutableStateOf(SettingsChildOverlay.NONE) }
    var settingsQuickMenuOpen by remember { mutableStateOf(false) }
    var tileMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var tileMenuInput by remember { mutableStateOf<TvInputItem?>(null) }
    var customizingApp by remember { mutableStateOf<InstalledApp?>(null) }
    var customizingInput by remember { mutableStateOf<TvInputItem?>(null) }
    var reorderModeActive by remember { mutableStateOf(false) }
    var reorderingTileKey by remember { mutableStateOf<String?>(null) }
    var appliedInitialFocus by remember { mutableStateOf(false) }
    var pendingHomeResetOnResume by remember { mutableStateOf(false) }
    var pendingPick by remember { mutableStateOf<PendingPick?>(null) }
    var artImportProgress by remember { mutableStateOf<ArtImportProgress?>(null) }
    var pendingSquareConfirm by remember { mutableStateOf<PendingSquareIcon?>(null) }
    var pendingFlatZipChoice by remember { mutableStateOf<PendingFlatZip?>(null) }
    var importSummaryDialog by remember { mutableStateOf<ArtImportSummaryState?>(null) }
    var wallpaperRevision by remember { mutableIntStateOf(0) }
    var helperVerified by remember { mutableStateOf(false) }
    var verifiedHelperPackage by remember { mutableStateOf<HelperBridgeClient.VerifiedHelperPackage?>(null) }
    var helperStatus by remember { mutableStateOf<HelperRemoteStatus?>(null) }
    val helperVersionEval = remember(verifiedHelperPackage) {
        verifiedHelperPackage?.let { pkg ->
            HelperVersionPolicy.evaluate(
                installedVersionCode = pkg.versionCode,
                installedVersionName = pkg.versionName,
                knownVersionCode = BuildConfig.KNOWN_HELPER_VERSION_CODE,
                knownVersionName = BuildConfig.KNOWN_HELPER_VERSION_NAME,
                minCompatibleVersionCode = BuildConfig.MIN_COMPATIBLE_HELPER_VERSION_CODE
            )
        }
    }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var screensaverActive by remember { mutableStateOf(false) }
    var developerModeEnabled by remember { mutableStateOf(BezelDebugLogger.isEnabled(context)) }
    var developerPrivacyMode by remember { mutableStateOf(BezelDebugLogger.isPrivacyMode(context)) }
    var developerLogBytes by remember { mutableLongStateOf(BezelDebugLogger.getLogSizeBytes(context)) }
    val canShowBluetoothButton = remember(context) { SystemActions.hasBluetoothHardware(context) }
    val canShowNetworkButton = remember(context) { SystemActions.hasNetworkSettings(context) }
    val canShowInputsButton = remember(context, tvInputs) {
        tvInputs.isNotEmpty() || SystemActions.hasSystemInputSwitcher(context)
    }

    val refreshDeveloperLogState = {
        developerModeEnabled = BezelDebugLogger.isEnabled(context)
        developerPrivacyMode = BezelDebugLogger.isPrivacyMode(context)
        developerLogBytes = BezelDebugLogger.getLogSizeBytes(context)
    }

    val developerLogSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = BezelDebugLogger.writeToUri(context, uri)
        showToast(
            context,
            context.getString(
                if (ok) R.string.settings_developer_saved_ok else R.string.settings_developer_saved_err
            )
        )
    }

    fun buildDeveloperSnapshot(): String = buildString {
        val dm = context.resources.displayMetrics
        val stats = SystemStatsReader.readSnapshot(context)
        val defaultHome = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            context.packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        }.getOrNull() ?: "none"
        val inputsSummary = if (tvInputs.isEmpty()) {
            "none"
        } else {
            tvInputs.joinToString("; ") {
                "${it.id}(label=${it.label}, kind=${it.kind}, passthrough=${it.isPassthrough}, state=${it.connectionState})"
            }
        }
        appendLine("FireOS=${SystemActions.isFireOs(context)} | ABI=${android.os.Build.SUPPORTED_ABIS.firstOrNull()} | Display=${dm.widthPixels}x${dm.heightPixels}@${dm.densityDpi}dpi | Locale=${currentLocaleTag.ifBlank { "system" }}")
        appendLine("Resources: RAM=${stats.ramText} | Disk=${stats.diskText} | DefaultHome=$defaultHome")
        appendLine(BezelDebugLogger.describeInputEnvironment(context))
        appendLine("Capabilities: inputsBtn=$canShowInputsButton (switcher=${SystemActions.hasSystemInputSwitcher(context)}) | bt=$canShowBluetoothButton | net=$canShowNetworkButton | homeSettings=${SystemActions.hasDefaultHomeSettings(context)}")
        appendLine("Layout=${settings.homeLayoutMode} cols=${settings.columns} singleRow=${settings.homeSingleRowCount} vaultCols=${settings.libraryColumns} vaultFilters=${settings.showVaultFilters}(${settings.visibleVaultFilters.joinToString(",")})")
        appendLine("TopBar: apps=${settings.showAppsButton} inputs=${settings.showInputsButton} bt=${settings.showBluetoothButton} net=${settings.showNetworkButton} stats=${settings.showSystemStats}")
        appendLine("Clock=${settings.clockFormat} focusFirst=${settings.focusFirstAppOnStart} screensaver=${settings.screensaverEnabled}/${settings.screensaverTimeoutMinutes}m wallpaper=${settings.wallpaperFile ?: "none"} dim=${settings.wallpaperDimmingPercent}%")
        val resolvedHomeTileCount = HomeOrderPolicy.resolveHomeApps(installedApps, settings.pinnedPackages, settings.hiddenPackages).size +
            TvInputPolicy.resolveHomeInputs(tvInputs, settings.homeInputIds, settings.hiddenInputs, settings.showInputsOnHome).size
        appendLine("Catalog: installedApps=${installedApps.size} hiddenApps=${settings.hiddenPackages.size} hiddenInputs=${settings.hiddenInputs.size} pinned=${settings.pinnedPackages?.size ?: -1} homeTiles=$resolvedHomeTileCount homeOrder=${settings.homeItemOrder.size} customAppLabels=${settings.customAppLabels.size} customInputLabels=${settings.customInputLabels.size} customBanners=${settings.customAppBanners.size}")
        val helperVersionDiag = helperVersionEval?.let {
            "installedCode=${it.installedVersionCode} knownCode=${it.knownVersionCode} minCode=${it.minCompatibleVersionCode} updateLevel=${it.level}"
        } ?: "not_installed"
        appendLine("Helper: verified=$helperVerified serviceRunning=${helperStatus?.accessibilityServiceRunning} setting=${helperStatus?.accessibilitySettingEnabled} fireOs=${helperStatus?.fireOsDetected} adb=${helperStatus?.writeSecureSettingsGranted} version=${verifiedHelperPackage?.versionName ?: helperStatus?.versionName} ($helperVersionDiag)")
        append("Inputs (${tvInputs.size}): $inputsSummary")
    }

    LaunchedEffect(externalAction) {
        when (externalAction) {
            "dev.velkipo.bezeltv.action.OPEN_INPUTS" -> {
                screensaverActive = false
                settingsQuickMenuOpen = false
                settingsChildOverlay = SettingsChildOverlay.NONE
                activeOverlay = ActiveOverlay.INPUTS
                onConsumeExternalAction()
            }
            "dev.velkipo.bezeltv.action.OPEN_LIBRARY" -> {
                screensaverActive = false
                settingsQuickMenuOpen = false
                settingsChildOverlay = SettingsChildOverlay.NONE
                activeOverlay = ActiveOverlay.APPS_LIBRARY
                onConsumeExternalAction()
            }
            "dev.velkipo.bezeltv.action.APPLY_HOME_FOCUS" -> {
                screensaverActive = false
                settingsQuickMenuOpen = false
                settingsChildOverlay = SettingsChildOverlay.NONE
                activeOverlay = ActiveOverlay.NONE
                tileMenuApp = null
                tileMenuInput = null
                customizingApp = null
                customizingInput = null
                reorderingTileKey = null
                reorderModeActive = false
                pendingHomeResetOnResume = true
                if (settingsLoaded && settings.focusFirstAppOnStart) {
                    appliedInitialFocus = false
                }
                onConsumeExternalAction()
            }
        }
    }

    LaunchedEffect(activeOverlay, settingsChildOverlay, installedApps) {
        if (activeOverlay == ActiveOverlay.SETTINGS || activeOverlay == ActiveOverlay.NONE) {
            refreshDeveloperLogState()
            val verifiedInfo = withContext(Dispatchers.IO) {
                HelperBridgeClient.resolveVerifiedHelperInfo(context)
            }
            verifiedHelperPackage = verifiedInfo
            helperVerified = verifiedInfo != null
            helperStatus = if (verifiedInfo != null) {
                withContext(Dispatchers.IO) { HelperBridgeClient.fetchStatus(context) }
            } else {
                null
            }
        }
    }

    val availableWallpapers = remember(settings.wallpaperFile, wallpaperRevision) {
        customArtManager.listWallpapers()
    }
    val wallpaperFile = remember(settings.wallpaperFile, wallpaperRevision) {
        customArtManager.resolveWallpaperFile(settings.wallpaperFile)
    }
    val isOfficialWallpaper = false
    val wallpaperBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = wallpaperFile?.let { "${it.absolutePath}:${it.lastModified()}" },
        key2 = settings.wallpaperDimmingPercent,
        key3 = isOfficialWallpaper
    ) {
        value = artLoader.loadWallpaper(
            file = wallpaperFile,
            dimmingPercent = settings.wallpaperDimmingPercent,
            isOfficialWallpaper = isOfficialWallpaper
        )
    }

    val runIconImport: (Uri, PendingPick, Boolean) -> Unit = { uri, pick, allowSquare ->
        scope.launch {
            artImportProgress = ArtImportProgress(current = 0, total = 1)
            val key = when (pick) {
                is PendingPick.AppBanner -> pick.packageName
                is PendingPick.InputBanner -> "input_${pick.inputId}"
                PendingPick.Wallpaper -> return@launch
            }
            val outcome = try {
                customArtManager.importIcon(
                    uri = uri,
                    targetKey = key,
                    allowSquare = allowSquare,
                    onProgress = { progress -> artImportProgress = progress }
                )
            } finally {
                artImportProgress = null
            }
            when (outcome) {
                is IconImportOutcome.Imported -> {
                    artLoader.clear()
                    when (pick) {
                        is PendingPick.AppBanner -> {
                            preferencesRepository.setCustomAppBanner(pick.packageName, outcome.fileName)
                            BezelDebugLogger.log(context, "Art", "Imported icon for ${pick.packageName} -> ${outcome.fileName}")
                        }
                        is PendingPick.InputBanner -> {
                            preferencesRepository.setCustomInputBanner(pick.inputId, outcome.fileName)
                            BezelDebugLogger.log(context, "Art", "Imported icon for ${pick.inputId} -> ${outcome.fileName}")
                        }
                        PendingPick.Wallpaper -> Unit
                    }
                }
                is IconImportOutcome.NeedsSquareConfirmation -> {
                    pendingSquareConfirm = PendingSquareIcon(
                        uri = uri,
                        pick = pick,
                        width = outcome.width,
                        height = outcome.height
                    )
                }
                is IconImportOutcome.Failed -> {
                    BezelDebugLogger.log(context, "Art", "Rejected icon import: ${outcome.reason}")
                    importSummaryDialog = ArtImportSummaryState(
                        title = context.getString(R.string.custom_art_import_error),
                        lines = listOf(
                            formatArtRejectReason(
                                context = context,
                                reason = outcome.reason,
                                width = outcome.width,
                                height = outcome.height,
                                isIcon = true
                            )
                        )
                    )
                }
            }
            refreshDeveloperLogState()
        }
    }

    val runZipImport: (Uri, Int, Boolean?, ZipPackManifest?) -> Unit = { uri, totalExpected, flatAsWallpapers, manifest ->
        scope.launch {
            artImportProgress = ArtImportProgress(current = 0, total = totalExpected)
            val result = try {
                customArtManager.importZipPack(
                    uri = uri,
                    totalExpected = totalExpected,
                    flatRootAsWallpapers = flatAsWallpapers,
                    preloadedManifest = manifest,
                    onProgress = { progress -> artImportProgress = progress }
                )
            } finally {
                artImportProgress = null
            }

            if (result == null) {
                importSummaryDialog = ArtImportSummaryState(
                    title = context.getString(R.string.custom_art_import_error),
                    lines = listOf(context.getString(R.string.art_zip_invalid))
                )
                return@launch
            }
            if (result.totalCount == 0 && result.skippedEntries.isEmpty()) {
                importSummaryDialog = ArtImportSummaryState(
                    title = context.getString(R.string.art_zip_summary_title),
                    lines = listOf(context.getString(R.string.custom_art_zip_empty))
                )
                return@launch
            }

            val pkgBySlug = installedApps.associateBy { CustomArtPaths.sanitizeSlug(it.packageName) }
            val inputBySlug = tvInputs.associateBy { CustomArtPaths.sanitizeSlug(it.id) }
            val matchedAppIcons = LinkedHashMap<String, String>()
            val matchedInputIcons = LinkedHashMap<String, String>()
            result.importedIcons.forEach { (slugKey, savedFile) ->
                pkgBySlug[slugKey]?.let { matchedAppIcons[it.packageName] = savedFile }
                inputBySlug[slugKey]?.let { matchedInputIcons[it.id] = savedFile }
            }

            artLoader.clear()
            wallpaperRevision++
            preferencesRepository.mergeImportedZipArt(
                appIcons = matchedAppIcons,
                inputIcons = matchedInputIcons,
                selectedWallpaper = result.importedWallpapers.firstOrNull()
            )

            val summaryLine = context.getString(
                R.string.custom_art_zip_imported,
                result.importedIcons.size,
                result.importedWallpapers.size
            )
            if (result.adaptedSquareCount == 0 && result.skippedEntries.isEmpty()) {
                showToast(context, summaryLine)
            } else {
                val lines = buildList {
                    add(summaryLine)
                    if (result.adaptedSquareCount > 0) {
                        add(context.getString(R.string.custom_art_zip_adapted_square, result.adaptedSquareCount))
                    }
                }
                val skipped = result.skippedEntries.map { entry ->
                    val isIconReason = entry.reason == ArtValidationPolicy.RejectReason.ICON_TOO_SMALL ||
                        entry.reason == ArtValidationPolicy.RejectReason.ICON_BAD_ASPECT
                    val reasonText = formatArtRejectReason(
                        context = context,
                        reason = entry.reason,
                        width = entry.width,
                        height = entry.height,
                        isIcon = isIconReason
                    )
                    "${entry.fileName}: $reasonText"
                }
                importSummaryDialog = ArtImportSummaryState(
                    title = context.getString(R.string.art_zip_summary_title),
                    lines = lines,
                    skippedDetails = skipped
                )
            }
            refreshDeveloperLogState()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val request = pendingPick
        pendingPick = null
        if (uri == null || request == null) return@rememberLauncherForActivityResult

        when (request) {
            is PendingPick.AppBanner,
            is PendingPick.InputBanner -> runIconImport(uri, request, false)

            PendingPick.Wallpaper -> {
                scope.launch {
                    artImportProgress = ArtImportProgress(current = 0, total = 1)
                    val outcome = try {
                        customArtManager.importWallpaper(
                            uri = uri,
                            onProgress = { progress -> artImportProgress = progress }
                        )
                    } finally {
                        artImportProgress = null
                    }
                    when (outcome) {
                        is WallpaperImportOutcome.Imported -> {
                            wallpaperRevision++
                            preferencesRepository.setWallpaperFile(outcome.fileName)
                            BezelDebugLogger.log(context, "Art", "Imported wallpaper -> ${outcome.fileName}")
                        }
                        is WallpaperImportOutcome.Failed -> {
                            BezelDebugLogger.log(context, "Art", "Rejected wallpaper import: ${outcome.reason}")
                            importSummaryDialog = ArtImportSummaryState(
                                title = context.getString(R.string.custom_art_import_error),
                                lines = listOf(
                                    formatArtRejectReason(
                                        context = context,
                                        reason = outcome.reason,
                                        width = outcome.width,
                                        height = outcome.height,
                                        isIcon = false
                                    )
                                )
                            )
                        }
                    }
                    refreshDeveloperLogState()
                }
            }
        }
    }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            artImportProgress = ArtImportProgress(current = 0, total = 0)
            val inspection = try {
                customArtManager.inspectZipPack(uri)
            } finally {
                artImportProgress = null
            }
            when (inspection) {
                ZipInspectionResult.InvalidArchive -> {
                    importSummaryDialog = ArtImportSummaryState(
                        title = context.getString(R.string.custom_art_import_error),
                        lines = listOf(context.getString(R.string.art_zip_invalid))
                    )
                }
                ZipInspectionResult.Empty -> {
                    importSummaryDialog = ArtImportSummaryState(
                        title = context.getString(R.string.art_zip_summary_title),
                        lines = listOf(context.getString(R.string.custom_art_zip_empty))
                    )
                }
                is ZipInspectionResult.TooManyEntries -> {
                    importSummaryDialog = ArtImportSummaryState(
                        title = context.getString(R.string.custom_art_import_error),
                        lines = listOf(context.getString(R.string.art_zip_too_many_entries, inspection.maxEntries))
                    )
                }
                is ZipInspectionResult.TooLarge -> {
                    importSummaryDialog = ArtImportSummaryState(
                        title = context.getString(R.string.custom_art_import_error),
                        lines = listOf(context.getString(R.string.art_zip_too_large, inspection.maxMegabytes))
                    )
                }
                is ZipInspectionResult.InsufficientSpace -> {
                    val neededText = android.text.format.Formatter.formatShortFileSize(context, inspection.neededBytes)
                    val availText = android.text.format.Formatter.formatShortFileSize(context, inspection.availableBytes)
                    importSummaryDialog = ArtImportSummaryState(
                        title = context.getString(R.string.custom_art_import_error),
                        lines = listOf(context.getString(R.string.art_zip_insufficient_space, neededText, availText))
                    )
                }
                is ZipInspectionResult.NeedsFlatChoice -> {
                    pendingFlatZipChoice = PendingFlatZip(
                        uri = uri,
                        imageCount = inspection.imageCount,
                        manifest = inspection.manifest
                    )
                }
                is ZipInspectionResult.Ready -> {
                    runZipImport(uri, inspection.totalTargets, null, inspection.manifest)
                }
            }
        }
    }

    val homeApps = remember(installedApps, settings.pinnedPackages, settings.hiddenPackages) {
        HomeOrderPolicy.resolveHomeApps(
            installedApps = installedApps,
            pinnedPackages = settings.pinnedPackages,
            hiddenPackages = settings.hiddenPackages
        )
    }
    val visibleHomeInputs = remember(
        tvInputs,
        settings.homeInputIds,
        settings.hiddenInputs,
        settings.showInputsOnHome
    ) {
        TvInputPolicy.resolveHomeInputs(
            inputs = tvInputs,
            homeInputIds = settings.homeInputIds,
            hiddenInputs = settings.hiddenInputs,
            legacyShowAllOnHome = settings.showInputsOnHome
        )
    }

    val homeTiles = remember(homeApps, visibleHomeInputs, settings.homeItemOrder) {
        HomeOrderPolicy.resolveHomeTiles(
            homeApps = homeApps,
            homeInputs = visibleHomeInputs,
            homeItemOrder = settings.homeItemOrder
        )
    }

    val firstTileFocus = remember { FocusRequester() }
    val idleFocusAnchor = remember { FocusRequester() }
    var idleAnchorEnabled by remember { mutableStateOf(true) }
    var idleAnchorWasFocused by remember { mutableStateOf(false) }
    var idleAnchorPendingFocus by remember { mutableStateOf(false) }
    val screensaverFocus = remember { FocusRequester() }
    val appsButtonFocus = remember { FocusRequester() }
    val settingsButtonFocus = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val rowState = rememberLazyListState()
    val tileFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var lastFocusedHomeTileKey by remember { mutableStateOf<String?>(null) }
    var wasQuickMenuOpen by remember { mutableStateOf(false) }
    val hasAnyHomeTiles = homeTiles.isNotEmpty()

    val lifecycleOwner = LocalLifecycleOwner.current
    var systemStats by remember { mutableStateOf<SystemStatsSnapshot?>(null) }
    val isIdleHome = activeOverlay == ActiveOverlay.NONE &&
        !settingsQuickMenuOpen &&
        tileMenuApp == null &&
        tileMenuInput == null &&
        customizingApp == null &&
        customizingInput == null &&
        !reorderModeActive
    val isActivelyOnHome = settings.showSystemStats && isIdleHome

    fun requestTopBarFocus() {
        val target = if (settings.showAppsButton) appsButtonFocus else settingsButtonFocus
        runCatching { target.requestFocus() }
    }

    fun requestIdleFocusAnchor() {
        idleAnchorEnabled = true
        idleAnchorWasFocused = false
        idleAnchorPendingFocus = true
        if (runCatching { idleFocusAnchor.requestFocus() }.getOrDefault(false)) {
            idleAnchorPendingFocus = false
        }
    }

    LaunchedEffect(idleAnchorEnabled, idleAnchorPendingFocus) {
        if (idleAnchorEnabled && idleAnchorPendingFocus) {
            withFrameNanos { }
            idleAnchorPendingFocus = false
            runCatching { idleFocusAnchor.requestFocus() }
        }
    }

    LaunchedEffect(settings.hiddenPackages, helperVerified) {
        if (helperVerified) {
            withContext(Dispatchers.IO) {
                HelperBridgeClient.syncHiddenPackages(context, settings.hiddenPackages)
            }
        }
    }

    LaunchedEffect(verifiedHelperPackage?.packageName, verifiedHelperPackage?.versionCode) {
        if (verifiedHelperPackage != null) {
            val payload = CompanionUpdateInfoPayload(
                bezelVersionCode = BuildConfig.VERSION_CODE.toLong(),
                bezelVersionName = BuildConfig.VERSION_NAME,
                knownHelperVersionCode = BuildConfig.KNOWN_HELPER_VERSION_CODE,
                knownHelperVersionName = BuildConfig.KNOWN_HELPER_VERSION_NAME,
                minCompatibleHelperVersionCode = BuildConfig.MIN_COMPATIBLE_HELPER_VERSION_CODE
            )
            withContext(Dispatchers.IO) {
                HelperBridgeClient.syncCompanionInfo(context, payload)
            }
        }
    }

    LaunchedEffect(isActivelyOnHome, lifecycleOwner) {
        if (!isActivelyOnHome) {
            if (!settings.showSystemStats) systemStats = null
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                systemStats = withContext(Dispatchers.IO) {
                    SystemStatsReader.readSnapshot(context)
                }
                delay(5_000L)
            }
        }
    }

    LaunchedEffect(settings.screensaverEnabled, settings.screensaverTimeoutMinutes, isIdleHome, screensaverActive, lifecycleOwner) {
        if (!settings.screensaverEnabled || !isIdleHome) {
            if (!settings.screensaverEnabled && screensaverActive) {
                screensaverActive = false
            }
            return@LaunchedEffect
        }
        if (screensaverActive) {
            withFrameNanos { }
            runCatching { screensaverFocus.requestFocus() }
            return@LaunchedEffect
        }
        val timeoutMs = settings.screensaverTimeoutMinutes * 60_000L
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val elapsed = System.currentTimeMillis() - lastInteractionMs
                val remaining = timeoutMs - elapsed
                if (remaining <= 0L) {
                    screensaverActive = true
                    break
                }
                delay(remaining.coerceAtMost(10_000L))
            }
        }
    }

    fun focusFirstTileOrApps() {
        val firstKey = homeTiles.firstOrNull()?.tileKey
        if (firstKey != null) {
            runCatching {
                tileFocusRequesters.getOrPut(firstKey) { FocusRequester() }.requestFocus()
            }
        } else {
            requestTopBarFocus()
        }
    }

    fun focusFirstVisibleOrHomeTile() {
        if (settings.homeLayoutMode == HomeLayoutMode.SINGLE_ROW) {
            val visibleIdx = rowState.firstVisibleItemIndex.coerceAtLeast(0)
            val targetTile = homeTiles.getOrNull(visibleIdx)
            if (targetTile != null) {
                runCatching { tileFocusRequesters[targetTile.tileKey]?.requestFocus() }
                return
            }
            focusFirstTileOrApps()
            return
        }
        val visibleItems = gridState.layoutInfo.visibleItemsInfo
        val lastKey = lastFocusedHomeTileKey
        if (lastKey != null) {
            val lastIdx = homeTiles.indexOfFirst { it.tileKey == lastKey }
            if (lastIdx >= 0 && visibleItems.any { it.index == lastIdx }) {
                runCatching { tileFocusRequesters[lastKey]?.requestFocus() }
                return
            }
        }
        val firstVisibleIdx = visibleItems.minByOrNull { it.index }?.index ?: 0
        val tileAtVisible = homeTiles.getOrNull(firstVisibleIdx)
        if (tileAtVisible != null) {
            runCatching { tileFocusRequesters[tileAtVisible.tileKey]?.requestFocus() }
            return
        }
        focusFirstTileOrApps()
    }

    LaunchedEffect(Unit) {
        if (!settingsLoaded) {
            requestIdleFocusAnchor()
        }
    }

    LaunchedEffect(settingsLoaded, settings.focusFirstAppOnStart, hasAnyHomeTiles) {
        if (!settingsLoaded) return@LaunchedEffect
        if (!appliedInitialFocus) {
            if (settings.focusFirstAppOnStart) {
                if (hasAnyHomeTiles) {
                    withFrameNanos { }
                    withFrameNanos { }
                    appliedInitialFocus = true
                    focusFirstTileOrApps()
                }
            } else {
                withFrameNanos { }
                appliedInitialFocus = true
                requestIdleFocusAnchor()
            }
        }
    }

    LaunchedEffect(resumeTick, pendingHomeResetOnResume) {
        if (resumeTick <= 0L && !pendingHomeResetOnResume) return@LaunchedEffect
        if (!settingsLoaded || !isIdleHome || screensaverActive) return@LaunchedEffect
        lastInteractionMs = System.currentTimeMillis()
        withFrameNanos { }
        if (pendingHomeResetOnResume) {
            pendingHomeResetOnResume = false
            if (settings.focusFirstAppOnStart && hasAnyHomeTiles) {
                if (settings.homeLayoutMode == HomeLayoutMode.SINGLE_ROW) {
                    rowState.scrollToItem(0)
                } else {
                    gridState.scrollToItem(0)
                }
                withFrameNanos { }
                focusFirstTileOrApps()
            } else {
                requestIdleFocusAnchor()
            }
            return@LaunchedEffect
        }
        val focusedKey = lastFocusedHomeTileKey
        when {
            focusedKey != null -> {
                val tileIdx = homeTiles.indexOfFirst { it.tileKey == focusedKey }
                if (tileIdx >= 0) {
                    if (settings.homeLayoutMode == HomeLayoutMode.SINGLE_ROW) {
                        if (rowState.layoutInfo.visibleItemsInfo.none { it.index == tileIdx }) {
                            rowState.scrollToItem(tileIdx)
                            withFrameNanos { }
                        }
                    } else if (gridState.layoutInfo.visibleItemsInfo.none { it.index == tileIdx }) {
                        gridState.scrollToItem(tileIdx)
                        withFrameNanos { }
                    }
                    runCatching { tileFocusRequesters[focusedKey]?.requestFocus() }
                } else if (settings.focusFirstAppOnStart) {
                    focusFirstVisibleOrHomeTile()
                } else {
                    requestIdleFocusAnchor()
                }
            }
            settings.focusFirstAppOnStart && hasAnyHomeTiles -> focusFirstVisibleOrHomeTile()
            else -> requestIdleFocusAnchor()
        }
    }

    LaunchedEffect(reorderModeActive) {
        if (reorderModeActive && reorderingTileKey == null) {
            withFrameNanos { }
            focusFirstTileOrApps()
        }
    }

    LaunchedEffect(reorderingTileKey, homeTiles) {
        val targetKey = reorderingTileKey ?: return@LaunchedEffect
        val tileIdx = homeTiles.indexOfFirst { it.tileKey == targetKey }
        if (tileIdx >= 0) {
            if (settings.homeLayoutMode == HomeLayoutMode.SINGLE_ROW) {
                if (rowState.layoutInfo.visibleItemsInfo.none { it.index == tileIdx }) {
                    rowState.scrollToItem(tileIdx)
                }
            } else if (gridState.layoutInfo.visibleItemsInfo.none { it.index == tileIdx }) {
                gridState.scrollToItem(tileIdx)
            }
        }
        withFrameNanos { }
        runCatching {
            tileFocusRequesters[targetKey]?.requestFocus()
        }
    }

    var previousOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    LaunchedEffect(activeOverlay) {
        if (activeOverlay != previousOverlay) {
            BezelDebugLogger.log(context, "UI", "overlay $previousOverlay -> $activeOverlay")
        }
        if (activeOverlay == ActiveOverlay.NONE &&
            previousOverlay != ActiveOverlay.NONE &&
            !reorderModeActive &&
            reorderingTileKey == null
        ) {
            withFrameNanos { }
            if (previousOverlay == ActiveOverlay.SETTINGS && settings.focusFirstAppOnStart && hasAnyHomeTiles) {
                focusFirstTileOrApps()
            } else {
                requestTopBarFocus()
            }
        }
        previousOverlay = activeOverlay
    }

    val isForegroundModalOpen = tileMenuApp != null ||
        tileMenuInput != null ||
        customizingApp != null ||
        customizingInput != null ||
        settingsQuickMenuOpen
    var wasForegroundModalOpen by remember { mutableStateOf(false) }
    var wasScreensaverActive by remember { mutableStateOf(false) }
    LaunchedEffect(screensaverActive) {
        if (wasScreensaverActive && !screensaverActive && isIdleHome) {
            withFrameNanos { }
            if (settings.focusFirstAppOnStart && hasAnyHomeTiles) {
                focusFirstVisibleOrHomeTile()
            } else {
                requestIdleFocusAnchor()
            }
        }
        wasScreensaverActive = screensaverActive
    }
    LaunchedEffect(isForegroundModalOpen, activeOverlay, reorderingTileKey, reorderModeActive) {
        if (wasForegroundModalOpen &&
            !isForegroundModalOpen &&
            activeOverlay == ActiveOverlay.NONE &&
            reorderingTileKey == null &&
            !reorderModeActive
        ) {
            if (wasQuickMenuOpen) {
                runCatching { settingsButtonFocus.requestFocus() }
            } else {
                val lastKey = lastFocusedHomeTileKey
                if (lastKey != null && homeTiles.any { it.tileKey == lastKey }) {
                    runCatching { tileFocusRequesters[lastKey]?.requestFocus() }
                } else {
                    focusFirstTileOrApps()
                }
            }
        }
        wasQuickMenuOpen = settingsQuickMenuOpen
        wasForegroundModalOpen = isForegroundModalOpen
    }

    BackHandler(
        enabled = activeOverlay == ActiveOverlay.NONE &&
            !settingsQuickMenuOpen &&
            !screensaverActive &&
            tileMenuApp == null &&
            tileMenuInput == null &&
            customizingApp == null &&
            customizingInput == null &&
            (reorderModeActive || reorderingTileKey != null)
    ) {
        reorderingTileKey = null
        reorderModeActive = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BezelColors.SurfaceTheme)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                lastInteractionMs = System.currentTimeMillis()
                if (screensaverActive) {
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        screensaverActive = false
                    }
                    return@onPreviewKeyEvent true
                }
                if (keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_SETTINGS &&
                    activeOverlay == ActiveOverlay.NONE &&
                    !settingsQuickMenuOpen &&
                    tileMenuApp == null &&
                    tileMenuInput == null &&
                    customizingApp == null &&
                    customizingInput == null
                ) {
                    activeOverlay = ActiveOverlay.SETTINGS
                    true
                } else {
                    false
                }
            }
    ) {
        if (activeOverlay == ActiveOverlay.NONE &&
            !settingsQuickMenuOpen &&
            !screensaverActive &&
            tileMenuApp == null &&
            tileMenuInput == null &&
            customizingApp == null &&
            customizingInput == null
        ) {
            // Invisible 1dp D-pad wake-up anchor when Focus First App on Start is off
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .focusRequester(idleFocusAnchor)
                    .focusProperties { canFocus = idleAnchorEnabled }
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            idleAnchorWasFocused = true
                            idleAnchorPendingFocus = false
                        } else if (idleAnchorWasFocused && !idleAnchorPendingFocus) {
                            idleAnchorEnabled = false
                        }
                    }
                    .focusable()
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_UP -> {
                                requestTopBarFocus()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_DOWN,
                            KeyEvent.KEYCODE_DPAD_LEFT,
                            KeyEvent.KEYCODE_DPAD_RIGHT,
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                focusFirstVisibleOrHomeTile()
                                true
                            }
                            KeyEvent.KEYCODE_MENU -> {
                                focusFirstVisibleOrHomeTile()
                                val firstApp = homeApps.firstOrNull()
                                if (firstApp != null) {
                                    tileMenuApp = firstApp
                                } else {
                                    visibleHomeInputs.firstOrNull()?.let { tileMenuInput = it }
                                }
                                true
                            }
                            else -> false
                        }
                    }
            )
        }
        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        val isReorderBannerVisible = reorderModeActive || reorderingTileKey != null
        val hasImportModal = artImportProgress != null ||
            pendingSquareConfirm != null ||
            pendingFlatZipChoice != null ||
            importSummaryDialog != null
        val hasOverlayOrModal = activeOverlay != ActiveOverlay.NONE ||
            settingsQuickMenuOpen ||
            screensaverActive ||
            tileMenuApp != null ||
            tileMenuInput != null ||
            customizingApp != null ||
            customizingInput != null ||
            hasImportModal

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .focusBlockedWhen(hasOverlayOrModal || !settingsLoaded)
        ) {
            val screenWidth = maxWidth
            val compactHome = screenWidth < 760.dp
            val resolvedHomeColumns = LauncherSettings.resolveEffectiveHomeColumns(
                configuredColumns = settings.columns,
                itemCount = homeTiles.size
            )
            val effectiveHomeColumns = resolvedHomeColumns.coerceAtMost(
                when {
                    screenWidth < 480.dp -> 2
                    screenWidth < 760.dp -> 3
                    else -> resolvedHomeColumns
                }
            )
            val outerHorizontalPad = if (compactHome) 20.dp else 56.dp
            val innerHorizontalPad = if (compactHome) 4.dp else 12.dp
            val homeTopSpacer = if (compactHome) 20.dp else 172.dp
            val homeRowTopPad = if (compactHome) 20.dp else 24.dp
            val homeRowBottomPad = if (compactHome) 20.dp else 18.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(top = if (compactHome) 18.dp else 28.dp)
            ) {
                TopBar(
                    clockFormat = settings.clockFormat,
                    showAppsButton = settings.showAppsButton,
                    showNetworkButton = settings.showNetworkButton,
                    showBluetoothButton = settings.showBluetoothButton,
                    showInputsButton = settings.showInputsButton,
                    systemStats = if (settings.showSystemStats) systemStats else null,
                    onOpenApps = { activeOverlay = ActiveOverlay.APPS_LIBRARY },
                    onOpenInputs = {
                        if (tvInputs.isNotEmpty()) {
                            activeOverlay = ActiveOverlay.INPUTS
                        } else {
                            SystemActions.openTvInputs(context)
                        }
                    },
                    onOpenBluetooth = { SystemActions.openBluetoothSettings(context) },
                    onOpenNetwork = { SystemActions.openNetworkSettings(context) },
                    onOpenSettings = { activeOverlay = ActiveOverlay.SETTINGS },
                    onLongClickSettings = { settingsQuickMenuOpen = true },
                    appsButtonFocus = appsButtonFocus,
                    settingsButtonFocus = settingsButtonFocus,
                    compact = compactHome,
                    modifier = Modifier
                        .padding(horizontal = outerHorizontalPad)
                        .focusProperties { up = FocusRequester.Cancel }
                )

                if (isReorderBannerVisible) {
                    val touchMode = isTouchInputMode()
                    Spacer(modifier = Modifier.height(if (compactHome) 14.dp else 32.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = outerHorizontalPad)
                            .background(BezelColors.SurfaceMatteCarbon, RoundedCornerShape(10.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                when {
                                    touchMode -> R.string.settings_reorder_label
                                    reorderingTileKey != null -> R.string.home_reorder_moving_hint
                                    else -> R.string.home_reorder_pick_hint
                                }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = BezelColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (touchMode) {
                            Button(
                                onClick = {
                                    reorderingTileKey = null
                                    reorderModeActive = false
                                },
                                modifier = Modifier
                                    .focusProperties { canFocus = false }
                                    .tvTouchClick(onClick = {
                                        reorderingTileKey = null
                                        reorderModeActive = false
                                    }),
                                colors = ButtonDefaults.colors(
                                    containerColor = BezelColors.UiAccent,
                                    contentColor = BezelColors.UiOnAccent
                                )
                            ) {
                                Text(text = stringResource(R.string.action_close))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(if (compactHome) 8.dp else 30.dp))
                } else {
                    Spacer(modifier = Modifier.height(homeTopSpacer))
                }

                if (!hasAnyHomeTiles) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerHorizontalPad),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_empty_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = BezelColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.home_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BezelColors.TextSecondary
                        )
                        Button(
                            onClick = { activeOverlay = ActiveOverlay.APPS_LIBRARY },
                            modifier = Modifier.tvTouchClick(onClick = { activeOverlay = ActiveOverlay.APPS_LIBRARY }),
                            colors = ButtonDefaults.colors(
                                containerColor = BezelColors.SurfaceMatteCarbon,
                                contentColor = BezelColors.TextPrimary,
                                focusedContainerColor = BezelColors.TextPrimary,
                                focusedContentColor = BezelColors.SurfaceTheme
                            )
                        ) {
                            Text(text = stringResource(R.string.action_apps))
                        }
                    }
                }
            } else if (settings.homeLayoutMode == HomeLayoutMode.SINGLE_ROW) {
                val rowSpacing = if (compactHome) 14.dp else 24.dp
                val totalHorizontalInset = outerHorizontalPad + innerHorizontalPad
                val visibleRowCount = settings.homeSingleRowCount.coerceAtMost(
                    when {
                        screenWidth < 480.dp -> 2
                        screenWidth < 760.dp -> 3
                        else -> settings.homeSingleRowCount
                    }
                ).coerceAtLeast(1)
                val viewportWidth = (screenWidth - totalHorizontalInset * 2).coerceAtLeast(180.dp)
                val singleTileWidth = ((viewportWidth - rowSpacing * (visibleRowCount - 1)) / visibleRowCount)
                    .coerceAtLeast(120.dp)

                val topBarTarget = if (settings.showAppsButton) appsButtonFocus else settingsButtonFocus
                val moveTileByDelta: (String, Int) -> Unit = { key, delta ->
                    val nextOrder = HomeOrderPolicy.moveHomeTile(
                        currentTiles = homeTiles,
                        tileKey = key,
                        delta = delta
                    )
                    BezelDebugLogger.log(context, "Reorder", "carousel key=$key delta=$delta -> count=${nextOrder.size}")
                    scope.launch { preferencesRepository.setHomeItemOrder(nextOrder) }
                }

                LazyRow(
                    state = rowState,
                    contentPadding = PaddingValues(
                        start = totalHorizontalInset,
                        end = totalHorizontalInset,
                        top = homeRowTopPad,
                        bottom = homeRowBottomPad
                    ),
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItemsIndexed(
                        items = homeTiles,
                        key = { _, item -> item.tileKey }
                    ) { index, item ->
                        val baseMod = Modifier
                            .onFocusChanged {
                                if (it.isFocused) {
                                    lastFocusedHomeTileKey = item.tileKey
                                }
                            }
                            .focusRequester(
                                tileFocusRequesters.getOrPut(item.tileKey) { FocusRequester() }
                            )
                            .let { reqMod ->
                                if (index == 0) Modifier.focusRequester(firstTileFocus).then(reqMod) else reqMod
                            }
                        val edgeMod = if (!reorderModeActive) {
                            baseMod.focusProperties {
                                if (index == 0) {
                                    up = topBarTarget
                                    left = FocusRequester.Cancel
                                }
                                if (index == homeTiles.lastIndex) {
                                    right = FocusRequester.Cancel
                                }
                            }
                        } else {
                            baseMod
                        }
                        HomeTileItemCard(
                            item = item,
                            settings = settings,
                            artLoader = artLoader,
                            customArtManager = customArtManager,
                            reorderModeActive = reorderModeActive,
                            isReordering = reorderingTileKey == item.tileKey,
                            onOpenApp = { app ->
                                lastFocusedHomeTileKey = item.tileKey
                                SystemActions.launchApp(context, app)
                            },
                            onMenuApp = { app ->
                                lastFocusedHomeTileKey = item.tileKey
                                tileMenuApp = app
                            },
                            onOpenInput = { input, label ->
                                lastFocusedHomeTileKey = item.tileKey
                                SystemActions.launchTvInput(context, input, label)
                            },
                            onMenuInput = { input ->
                                lastFocusedHomeTileKey = item.tileKey
                                tileMenuInput = input
                            },
                            onGrabForReorder = { reorderingTileKey = item.tileKey },
                            onMoveLeft = { moveTileByDelta(item.tileKey, -1) },
                            onMoveRight = { moveTileByDelta(item.tileKey, 1) },
                            onExitReorder = { reorderingTileKey = null },
                            containerModifier = Modifier.width(singleTileWidth),
                            modifier = edgeMod
                        )
                    }
                }
            } else {
                val showTopFade by remember { derivedStateOf { gridState.canScrollBackward } }
                val showBottomFade by remember { derivedStateOf { gridState.canScrollForward } }
                val topFadeStrength by animateFloatAsState(
                    targetValue = if (showTopFade) 1f else 0f,
                    label = "home_grid_top_fade"
                )
                val bottomFadeStrength by animateFloatAsState(
                    targetValue = if (showBottomFade) 1f else 0f,
                    label = "home_grid_bottom_fade"
                )

                val topBarTarget = if (settings.showAppsButton) appsButtonFocus else settingsButtonFocus
                val moveTileByDelta: (String, Int) -> Unit = { key, delta ->
                    val nextOrder = HomeOrderPolicy.moveHomeTile(
                        currentTiles = homeTiles,
                        tileKey = key,
                        delta = delta
                    )
                    BezelDebugLogger.log(context, "Reorder", "grid key=$key delta=$delta -> count=${nextOrder.size}")
                    scope.launch { preferencesRepository.setHomeItemOrder(nextOrder) }
                }

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(effectiveHomeColumns),
                    contentPadding = PaddingValues(
                        start = outerHorizontalPad + innerHorizontalPad,
                        end = outerHorizontalPad + innerHorizontalPad,
                        top = homeRowTopPad,
                        bottom = homeRowBottomPad
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (compactHome) 14.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactHome) 14.dp else 24.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalFadingEdges(
                            topFadeStrength = topFadeStrength,
                            topFadeHeight = if (compactHome) 28.dp else 48.dp,
                            bottomFadeStrength = bottomFadeStrength,
                            bottomFadeHeight = if (compactHome) 18.dp else 28.dp
                        )
                ) {
                    itemsIndexed(
                        items = homeTiles,
                        key = { _, item -> item.tileKey }
                    ) { index, item ->
                        val baseMod = Modifier
                            .onFocusChanged {
                                if (it.isFocused) {
                                    lastFocusedHomeTileKey = item.tileKey
                                }
                            }
                            .focusRequester(
                                tileFocusRequesters.getOrPut(item.tileKey) { FocusRequester() }
                            )
                            .let { reqMod ->
                                if (index == 0) Modifier.focusRequester(firstTileFocus).then(reqMod) else reqMod
                            }
                        val edgeMod = if (!reorderModeActive) {
                            val col = index % effectiveHomeColumns
                            baseMod.focusProperties {
                                if (index == 0) up = topBarTarget
                                if (col == 0) left = FocusRequester.Cancel
                                if (col == effectiveHomeColumns - 1 || index == homeTiles.lastIndex) {
                                    right = FocusRequester.Cancel
                                }
                            }
                        } else {
                            baseMod
                        }
                        HomeTileItemCard(
                            item = item,
                            settings = settings,
                            artLoader = artLoader,
                            customArtManager = customArtManager,
                            reorderModeActive = reorderModeActive,
                            isReordering = reorderingTileKey == item.tileKey,
                            onOpenApp = { app ->
                                lastFocusedHomeTileKey = item.tileKey
                                SystemActions.launchApp(context, app)
                            },
                            onMenuApp = { app ->
                                lastFocusedHomeTileKey = item.tileKey
                                tileMenuApp = app
                            },
                            onOpenInput = { input, label ->
                                lastFocusedHomeTileKey = item.tileKey
                                SystemActions.launchTvInput(context, input, label)
                            },
                            onMenuInput = { input ->
                                lastFocusedHomeTileKey = item.tileKey
                                tileMenuInput = input
                            },
                            onGrabForReorder = { reorderingTileKey = item.tileKey },
                            onMoveLeft = { moveTileByDelta(item.tileKey, -1) },
                            onMoveRight = { moveTileByDelta(item.tileKey, 1) },
                            onMoveUp = { moveTileByDelta(item.tileKey, -effectiveHomeColumns) },
                            onMoveDown = { moveTileByDelta(item.tileKey, effectiveHomeColumns) },
                            onExitReorder = { reorderingTileKey = null },
                            modifier = edgeMod
                        )
                    }
                }
            }
            }
        }

        if (settingsQuickMenuOpen) {
            SettingsQuickMenuDialog(
                helperInstalled = helperVerified,
                onOpenBezelSettings = {
                    settingsQuickMenuOpen = false
                    activeOverlay = ActiveOverlay.SETTINGS
                },
                onOpenHelperSettings = {
                    settingsQuickMenuOpen = false
                    if (!HelperBridgeClient.openHelperApp(context)) {
                        showToast(context, context.getString(R.string.error_cannot_open, context.getString(R.string.helper_overlay_title)))
                    }
                },
                onOpenSystemSettings = {
                    settingsQuickMenuOpen = false
                    SystemActions.openSystemSettings(context)
                },
                onDismiss = { settingsQuickMenuOpen = false }
            )
        }

        val menuApp = tileMenuApp
        if (menuApp != null) {
            TileActionDialog(
                title = HomeOrderPolicy.resolveDisplayLabel(menuApp, settings.customAppLabels),
                isPinnedOnHome = true,
                showMoveAction = homeTiles.size > 1,
                onOpen = {
                    tileMenuApp = null
                    SystemActions.launchApp(context, menuApp)
                },
                onMove = {
                    tileMenuApp = null
                    reorderModeActive = true
                    reorderingTileKey = HomeOrderPolicy.appTileKey(menuApp.packageName)
                },
                onCustomize = {
                    tileMenuApp = null
                    customizingApp = menuApp
                },
                onTogglePin = {
                    val updated = HomeOrderPolicy.togglePin(
                        currentPinned = settings.pinnedPackages,
                        installedApps = installedApps,
                        packageName = menuApp.packageName,
                        hiddenPackages = settings.hiddenPackages
                    )
                    tileMenuApp = null
                    scope.launch { preferencesRepository.setPinnedPackages(updated) }
                },
                onDismiss = { tileMenuApp = null }
            )
        }

        val menuInput = tileMenuInput
        if (menuInput != null) {
            val inputDisplayLabel = TvInputPolicy.resolveDisplayLabel(menuInput, settings.customInputLabels)
            TileActionDialog(
                title = inputDisplayLabel,
                isPinnedOnHome = true,
                showMoveAction = homeTiles.size > 1,
                onOpen = {
                    tileMenuInput = null
                    SystemActions.launchTvInput(context, menuInput, inputDisplayLabel)
                },
                onMove = {
                    tileMenuInput = null
                    reorderModeActive = true
                    reorderingTileKey = HomeOrderPolicy.inputTileKey(menuInput.id)
                },
                onCustomize = {
                    tileMenuInput = null
                    customizingInput = menuInput
                },
                onTogglePin = {
                    tileMenuInput = null
                    scope.launch {
                        preferencesRepository.setHomeInputVisible(
                            inputId = menuInput.id,
                            visible = false,
                            allInputIds = tvInputs.map { it.id }
                        )
                    }
                },
                onDismiss = { tileMenuInput = null }
            )
        }

        if (activeOverlay != ActiveOverlay.NONE) {
            val hasForegroundModal = tileMenuApp != null ||
                tileMenuInput != null ||
                customizingApp != null ||
                customizingInput != null
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusBlockedWhen(hasForegroundModal)
            ) {
                when (activeOverlay) {
            ActiveOverlay.APPS_LIBRARY -> {
                AppLibraryOverlay(
                    installedApps = installedApps,
                    settings = settings,
                    artLoader = artLoader,
                    customArtManager = customArtManager,
                    isModalOpen = customizingApp != null,
                    onOpenApp = { app ->
                        activeOverlay = ActiveOverlay.NONE
                        SystemActions.launchApp(context, app)
                    },
                    onCustomizeApp = { app -> customizingApp = app },
                    onTogglePin = { packageName ->
                        val updated = HomeOrderPolicy.togglePin(
                            currentPinned = settings.pinnedPackages,
                            installedApps = installedApps,
                            packageName = packageName,
                            hiddenPackages = settings.hiddenPackages
                        )
                        scope.launch { preferencesRepository.setPinnedPackages(updated) }
                    },
                    onToggleHidden = { packageName ->
                        val nowHidden = packageName !in settings.hiddenPackages
                        scope.launch { preferencesRepository.setAppHidden(packageName, nowHidden) }
                    },
                    onOpenAppInfo = { app ->
                        SystemActions.openAppInfo(
                            context,
                            app.packageName,
                            HomeOrderPolicy.resolveDisplayLabel(app, settings.customAppLabels)
                        )
                    },
                    onDismiss = { activeOverlay = ActiveOverlay.NONE }
                )
            }

            ActiveOverlay.INPUTS -> {
                InputsOverlay(
                    allInputs = tvInputs,
                    settings = settings,
                    isModalOpen = customizingInput != null,
                    onSelectInput = { input ->
                        activeOverlay = ActiveOverlay.NONE
                        val label = TvInputPolicy.resolveDisplayLabel(input, settings.customInputLabels)
                        SystemActions.launchTvInput(context, input, label)
                    },
                    onCustomizeInput = { input -> customizingInput = input },
                    onOpenSystemSwitcher = {
                        activeOverlay = ActiveOverlay.NONE
                        SystemActions.openTvInputs(context)
                    },
                    onDismiss = { activeOverlay = ActiveOverlay.NONE }
                )
            }

            ActiveOverlay.SETTINGS -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    SettingsOverlay(
                        settings = settings,
                        currentLocaleTag = currentLocaleTag,
                        wallpaperBitmap = wallpaperBitmap,
                        availableWallpapers = availableWallpapers,
                        homeAppsCount = homeApps.size,
                        tvInputsCount = tvInputs.size,
                        tvInputs = tvInputs,
                        helperVerified = helperVerified,
                        helperServiceRunning = helperStatus?.let {
                            it.accessibilitySettingEnabled && it.accessibilityServiceRunning
                        } == true,
                        helperVersionName = verifiedHelperPackage?.versionName ?: helperStatus?.versionName,
                        helperUpdateEvaluation = helperVersionEval,
                        isChildOverlayOpen = settingsChildOverlay != SettingsChildOverlay.NONE || hasImportModal,
                        canShowInputsButton = canShowInputsButton,
                        canShowBluetoothButton = canShowBluetoothButton,
                        canShowNetworkButton = canShowNetworkButton,
                        onStartReorder = {
                            settingsChildOverlay = SettingsChildOverlay.NONE
                            activeOverlay = ActiveOverlay.NONE
                            reorderModeActive = true
                            reorderingTileKey = null
                            BezelDebugLogger.log(context, "Reorder", "Entered Home reorder mode from Settings (tiles=${homeTiles.size})")
                        },
                        onSetColumns = { cols -> scope.launch { preferencesRepository.setColumns(cols) } },
                        onSetHomeLayoutMode = { mode -> scope.launch { preferencesRepository.setHomeLayoutMode(mode) } },
                        onSetHomeSingleRowCount = { count -> scope.launch { preferencesRepository.setHomeSingleRowCount(count) } },
                        onSetLibraryColumns = { cols -> scope.launch { preferencesRepository.setLibraryColumns(cols) } },
                        onSetShowVaultFilters = { visible -> scope.launch { preferencesRepository.setShowVaultFilters(visible) } },
                        onToggleVaultFilter = { key, visible ->
                            scope.launch { preferencesRepository.setVaultFilterVisible(key, visible) }
                        },
                        onSetScreensaverEnabled = { enabled ->
                            scope.launch { preferencesRepository.setScreensaverEnabled(enabled) }
                        },
                        onSetScreensaverTimeoutMinutes = { mins ->
                            scope.launch { preferencesRepository.setScreensaverTimeoutMinutes(mins) }
                        },
                        onSetClockFormat = { fmt -> scope.launch { preferencesRepository.setClockFormat(fmt) } },
                        onSetLocaleTag = onChangeLocale,
                        onSetFocusFirstApp = { enabled ->
                            scope.launch { preferencesRepository.setFocusFirstAppOnStart(enabled) }
                        },
                        onSetShowAppsButton = { visible ->
                            scope.launch { preferencesRepository.setShowAppsButton(visible) }
                        },
                        onSetShowNetworkButton = { visible ->
                            scope.launch { preferencesRepository.setShowNetworkButton(visible) }
                        },
                        onSetShowBluetoothButton = { visible ->
                            scope.launch { preferencesRepository.setShowBluetoothButton(visible) }
                        },
                        onSetShowInputsButton = { visible ->
                            scope.launch { preferencesRepository.setShowInputsButton(visible) }
                        },
                        onSetShowSystemStats = { visible ->
                            scope.launch { preferencesRepository.setShowSystemStats(visible) }
                        },
                        onSetShowInputsOnHome = { visible ->
                            scope.launch { preferencesRepository.setShowInputsOnHome(visible) }
                        },
                        onToggleHomeInput = { inputId, visible ->
                            scope.launch {
                                preferencesRepository.setHomeInputVisible(
                                    inputId = inputId,
                                    visible = visible,
                                    allInputIds = tvInputs.map { it.id }
                                )
                            }
                        },
                        onClearHomeInputs = {
                            scope.launch { preferencesRepository.clearHomeInputs() }
                        },
                        onOpenCustomizeApps = { settingsChildOverlay = SettingsChildOverlay.CUSTOMIZE_APPS },
                        onOpenCustomizeInputs = { settingsChildOverlay = SettingsChildOverlay.CUSTOMIZE_INPUTS },
                        onOpenHelperSettings = {
                            if (!HelperBridgeClient.openHelperApp(context)) {
                                showToast(context, context.getString(R.string.error_cannot_open, context.getString(R.string.helper_overlay_title)))
                            }
                        },
                        onPickWallpaper = {
                            pendingPick = PendingPick.Wallpaper
                            launchDocumentPicker(
                                context = context,
                                launcher = imagePicker,
                                mimeTypes = arrayOf("image/*"),
                                fallbackDropPath = customArtManager.getExternalDropPath(),
                                onUnavailable = { pendingPick = null }
                            )
                        },
                        onSelectWallpaper = { fileName ->
                            scope.launch { preferencesRepository.setWallpaperFile(fileName) }
                        },
                        isOfficialWallpaper = isOfficialWallpaper,
                        onSetWallpaperDimmingPercent = { pct ->
                            scope.launch { preferencesRepository.setWallpaperDimmingPercent(pct) }
                        },
                        onImportZipPack = {
                            launchDocumentPicker(
                                context = context,
                                launcher = zipPicker,
                                mimeTypes = arrayOf("application/zip", "application/x-zip-compressed", "*/*"),
                                fallbackDropPath = customArtManager.getExternalDropPath()
                            )
                        },
                        onOpenDefaultHome = { SystemActions.openDefaultHomeSettings(context) },
                        developerModeEnabled = developerModeEnabled,
                        developerPrivacyMode = developerPrivacyMode,
                        developerLogBytes = developerLogBytes,
                        onToggleDeveloperMode = { enabled ->
                            BezelDebugLogger.setEnabled(
                                context = context,
                                enabled = enabled,
                                snapshotHeader = if (enabled) buildDeveloperSnapshot() else ""
                            )
                            refreshDeveloperLogState()
                        },
                        onToggleDeveloperPrivacyMode = { privacy ->
                            BezelDebugLogger.setPrivacyMode(context, privacy)
                            refreshDeveloperLogState()
                        },
                        onSaveDeveloperLog = {
                            if (BezelDebugLogger.getLogFileForShare(context) == null) {
                                showToast(context, context.getString(R.string.settings_developer_empty))
                            } else {
                                try {
                                    developerLogSaver.launch(
                                        BezelDebugLogger.suggestedExportFileName(privacyMode = developerPrivacyMode)
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    val exportedPath = BezelDebugLogger.exportToExternalFile(
                                        context = context,
                                        fileName = BezelDebugLogger.suggestedExportFileName(privacyMode = developerPrivacyMode)
                                    )
                                    showToast(
                                        context,
                                        if (exportedPath != null) {
                                            context.getString(R.string.settings_developer_saved_path, exportedPath)
                                        } else {
                                            context.getString(R.string.settings_developer_saved_err)
                                        }
                                    )
                                }
                            }
                        },
                        onShareDeveloperLog = {
                            val logFile = BezelDebugLogger.getLogFileForShare(context)
                            if (logFile == null) {
                                showToast(context, context.getString(R.string.settings_developer_empty))
                            } else {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    logFile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                try {
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            context.getString(R.string.settings_developer_share_chooser)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } catch (_: Exception) {
                                    showToast(
                                        context,
                                        context.getString(
                                            R.string.error_cannot_open,
                                            context.getString(R.string.settings_developer_share_btn)
                                        )
                                    )
                                }
                            }
                        },
                        onResetSettings = {
                            scope.launch {
                                BezelDebugLogger.setPrivacyMode(context, false)
                                BezelDebugLogger.setEnabled(context, false)
                                refreshDeveloperLogState()
                                customArtManager.clearAll()
                                preferencesRepository.resetToDefaults()
                                artLoader.clear()
                                wallpaperRevision++
                                if (currentLocaleTag.isNotEmpty()) {
                                    onChangeLocale("")
                                }
                                showToast(context, context.getString(R.string.settings_reset_done))
                            }
                        },
                        onDismiss = {
                            settingsChildOverlay = SettingsChildOverlay.NONE
                            activeOverlay = ActiveOverlay.NONE
                        }
                    )

                    when (settingsChildOverlay) {
                        SettingsChildOverlay.CUSTOMIZE_APPS -> {
                            CustomizeAppsOverlay(
                                installedApps = installedApps,
                                settings = settings,
                                artLoader = artLoader,
                                customArtManager = customArtManager,
                                isModalOpen = customizingApp != null,
                                onSelectApp = { app -> customizingApp = app },
                                onDismiss = { settingsChildOverlay = SettingsChildOverlay.NONE }
                            )
                        }

                        SettingsChildOverlay.CUSTOMIZE_INPUTS -> {
                            InputsOverlay(
                                allInputs = tvInputs,
                                settings = settings,
                                isModalOpen = customizingInput != null,
                                customizeMode = true,
                                onSelectInput = { input -> customizingInput = input },
                                onCustomizeInput = { input -> customizingInput = input },
                                onOpenSystemSwitcher = {
                                    settingsChildOverlay = SettingsChildOverlay.NONE
                                    activeOverlay = ActiveOverlay.NONE
                                    SystemActions.openTvInputs(context)
                                },
                                onDismiss = { settingsChildOverlay = SettingsChildOverlay.NONE }
                            )
                        }

                        SettingsChildOverlay.NONE -> Unit
                    }
                }
            }

            ActiveOverlay.NONE -> Unit
                }
            }
        }

        if (screensaverActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusTrap()
                    .focusRequester(screensaverFocus)
                    .focusable()
                    .ignoreStaleKeyUp()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            lastInteractionMs = System.currentTimeMillis()
                            screensaverActive = false
                        }
                    }
            ) {
                OledClockScreensaver(clockFormat = settings.clockFormat)
            }
        }

        val editApp = customizingApp
        if (editApp != null) {
            val visiblePickerApps = remember(installedApps, settings.hiddenPackages) {
                installedApps.filter { it.packageName !in settings.hiddenPackages }
            }
            val libraryBanners = remember(editApp.packageName, settings.customAppBanners, settings.customInputBanners) {
                customArtManager.listIcons()
            }
            val bannerFile = settings.customAppBanners[editApp.packageName]
            val bannerSourcePkg = settings.customAppBannerPackages[editApp.packageName]
            val bannerSourceLabel = bannerSourcePkg?.let { pkg ->
                installedApps.firstOrNull { it.packageName == pkg }
                    ?.let { HomeOrderPolicy.resolveDisplayLabel(it, settings.customAppLabels) }
                    ?: pkg
            }
            AppCustomizeDialog(
                app = editApp,
                installedApps = visiblePickerApps,
                libraryBanners = libraryBanners,
                artLoader = artLoader,
                settings = settings,
                customArtManager = customArtManager,
                customLabel = settings.customAppLabels[editApp.packageName],
                hasCustomBanner = customArtManager.resolveIconFile(bannerFile) != null || bannerSourcePkg != null,
                customBannerSourceLabel = bannerSourceLabel,
                isHidden = editApp.packageName in settings.hiddenPackages,
                onSaveLabel = { newLabel ->
                    scope.launch { preferencesRepository.setCustomAppLabel(editApp.packageName, newLabel) }
                },
                onPickBanner = {
                    pendingPick = PendingPick.AppBanner(editApp.packageName)
                    launchDocumentPicker(
                        context = context,
                        launcher = imagePicker,
                        mimeTypes = arrayOf("image/*"),
                        fallbackDropPath = customArtManager.getExternalDropPath(),
                        onUnavailable = { pendingPick = null }
                    )
                },
                onPickBannerFromApp = { sourcePkg ->
                    scope.launch {
                        preferencesRepository.setCustomAppBanner(editApp.packageName, null)
                        preferencesRepository.setCustomAppBannerPackage(editApp.packageName, sourcePkg)
                        artLoader.clear()
                    }
                },
                onPickBannerFromLibrary = { libraryFile ->
                    scope.launch {
                        preferencesRepository.setCustomAppBannerPackage(editApp.packageName, null)
                        preferencesRepository.setCustomAppBanner(editApp.packageName, libraryFile)
                        artLoader.clear()
                    }
                },
                onClearBanner = {
                    scope.launch {
                        preferencesRepository.setCustomAppBanner(editApp.packageName, null)
                        preferencesRepository.setCustomAppBannerPackage(editApp.packageName, null)
                        artLoader.clear()
                    }
                },
                onToggleHidden = {
                    val nowHidden = editApp.packageName !in settings.hiddenPackages
                    scope.launch { preferencesRepository.setAppHidden(editApp.packageName, nowHidden) }
                },
                onResetApp = {
                    scope.launch {
                        preferencesRepository.resetAppCustomization(editApp.packageName)
                        artLoader.clear()
                        showToast(context, context.getString(R.string.app_reset_done))
                    }
                },
                onDismiss = { customizingApp = null }
            )
        }

        val editInput = customizingInput
        if (editInput != null) {
            val visiblePickerApps = remember(installedApps, settings.hiddenPackages) {
                installedApps.filter { it.packageName !in settings.hiddenPackages }
            }
            val libraryBanners = remember(editInput.id, settings.customAppBanners, settings.customInputBanners) {
                customArtManager.listIcons()
            }
            val bannerFile = settings.customInputBanners[editInput.id]
            val bannerSourcePkg = settings.customInputBannerPackages[editInput.id]
            val bannerSourceLabel = bannerSourcePkg?.let { pkg ->
                installedApps.firstOrNull { it.packageName == pkg }
                    ?.let { HomeOrderPolicy.resolveDisplayLabel(it, settings.customAppLabels) }
                    ?: pkg
            }
            InputCustomizeDialog(
                input = editInput,
                installedApps = visiblePickerApps,
                libraryBanners = libraryBanners,
                artLoader = artLoader,
                settings = settings,
                customArtManager = customArtManager,
                customLabel = settings.customInputLabels[editInput.id],
                selectedPreset = settings.customInputPresets[editInput.id]
                    ?: dev.velkipo.bezeltv.data.inputs.InputPreset.AUTO,
                hasCustomBanner = customArtManager.resolveIconFile(bannerFile) != null || bannerSourcePkg != null,
                customBannerSourceLabel = bannerSourceLabel,
                isHidden = editInput.id in settings.hiddenInputs,
                onSaveLabel = { newLabel ->
                    scope.launch { preferencesRepository.setCustomInputLabel(editInput.id, newLabel) }
                },
                onSelectPreset = { preset ->
                    scope.launch {
                        preferencesRepository.setCustomInputBanner(editInput.id, null)
                        preferencesRepository.setCustomInputBannerPackage(editInput.id, null)
                        preferencesRepository.setCustomInputPreset(editInput.id, preset)
                        artLoader.clear()
                    }
                },
                onPickBanner = {
                    pendingPick = PendingPick.InputBanner(editInput.id)
                    launchDocumentPicker(
                        context = context,
                        launcher = imagePicker,
                        mimeTypes = arrayOf("image/*"),
                        fallbackDropPath = customArtManager.getExternalDropPath(),
                        onUnavailable = { pendingPick = null }
                    )
                },
                onPickBannerFromApp = { sourcePkg ->
                    scope.launch {
                        preferencesRepository.setCustomInputBanner(editInput.id, null)
                        preferencesRepository.setCustomInputBannerPackage(editInput.id, sourcePkg)
                        artLoader.clear()
                    }
                },
                onPickBannerFromLibrary = { libraryFile ->
                    scope.launch {
                        preferencesRepository.setCustomInputBannerPackage(editInput.id, null)
                        preferencesRepository.setCustomInputBanner(editInput.id, libraryFile)
                        artLoader.clear()
                    }
                },
                onClearBanner = {
                    scope.launch {
                        preferencesRepository.setCustomInputBanner(editInput.id, null)
                        preferencesRepository.setCustomInputBannerPackage(editInput.id, null)
                        preferencesRepository.setCustomInputPreset(
                            editInput.id,
                            dev.velkipo.bezeltv.data.inputs.InputPreset.AUTO
                        )
                        artLoader.clear()
                    }
                },
                onToggleHidden = {
                    val nowHidden = editInput.id !in settings.hiddenInputs
                    scope.launch { preferencesRepository.setInputHidden(editInput.id, nowHidden) }
                },
                onResetInput = {
                    scope.launch {
                        preferencesRepository.resetInputCustomization(editInput.id)
                        artLoader.clear()
                        showToast(context, context.getString(R.string.app_reset_done))
                    }
                },
                onDismiss = { customizingInput = null }
            )
        }

        val squareConfirm = pendingSquareConfirm
        if (squareConfirm != null) {
            SquareIconWarningDialog(
                width = squareConfirm.width,
                height = squareConfirm.height,
                onPickOther = {
                    val pick = squareConfirm.pick
                    pendingSquareConfirm = null
                    pendingPick = pick
                    launchDocumentPicker(
                        context = context,
                        launcher = imagePicker,
                        mimeTypes = arrayOf("image/*"),
                        fallbackDropPath = customArtManager.getExternalDropPath(),
                        onUnavailable = { pendingPick = null }
                    )
                },
                onConfirmCenter = {
                    pendingSquareConfirm = null
                    runIconImport(squareConfirm.uri, squareConfirm.pick, true)
                },
                onDismiss = { pendingSquareConfirm = null }
            )
        }

        val flatZip = pendingFlatZipChoice
        if (flatZip != null) {
            FlatZipModeDialog(
                imageCount = flatZip.imageCount,
                onImportAsIcons = {
                    pendingFlatZipChoice = null
                    runZipImport(flatZip.uri, flatZip.imageCount, false, flatZip.manifest)
                },
                onImportAsWallpapers = {
                    pendingFlatZipChoice = null
                    runZipImport(flatZip.uri, flatZip.imageCount, true, flatZip.manifest)
                },
                onDismiss = { pendingFlatZipChoice = null }
            )
        }

        val summary = importSummaryDialog
        if (summary != null) {
            ArtImportSummaryDialog(
                title = summary.title,
                lines = summary.lines,
                skippedDetails = summary.skippedDetails,
                onDismiss = { importSummaryDialog = null }
            )
        }

        val progress = artImportProgress
        if (progress != null) {
            ArtImportProgressDialog(progress = progress)
        }
    }
}

private fun launchDocumentPicker(
    context: Context,
    launcher: ActivityResultLauncher<Array<String>>,
    mimeTypes: Array<String>,
    fallbackDropPath: String,
    onUnavailable: () -> Unit = {}
) {
    try {
        launcher.launch(mimeTypes)
    } catch (_: ActivityNotFoundException) {
        onUnavailable()
        showToast(context, context.getString(R.string.custom_art_pick_unavailable, fallbackDropPath))
    }
}

private fun showToast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

/**
 * Applies real alpha fading masks via [BlendMode.DstIn] at scrolled edges so clipped rows blend
 * smoothly over both pure-dark backgrounds and custom wallpapers without drawing an opaque bar.
 */
private fun Modifier.verticalFadingEdges(
    topFadeStrength: Float,
    topFadeHeight: Dp,
    bottomFadeStrength: Float,
    bottomFadeHeight: Dp
): Modifier {
    if (topFadeStrength <= 0.001f && bottomFadeStrength <= 0.001f) return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawFadeMaskBand(strength = topFadeStrength, height = topFadeHeight, atTop = true)
            drawFadeMaskBand(strength = bottomFadeStrength, height = bottomFadeHeight, atTop = false)
        }
}

private fun DrawScope.drawFadeMaskBand(strength: Float, height: Dp, atTop: Boolean) {
    if (strength <= 0.001f) return
    val bandPx = height.toPx().coerceAtMost(size.height * 0.45f)
    if (bandPx <= 0f) return
    val edgeColor = Color.Black.copy(alpha = (1f - strength).coerceIn(0f, 1f))
    val colors = if (atTop) listOf(edgeColor, Color.Black) else listOf(Color.Black, edgeColor)
    val startY = if (atTop) 0f else (size.height - bandPx).coerceAtLeast(0f)
    val endY = if (atTop) bandPx else size.height
    drawRect(
        brush = Brush.verticalGradient(colors = colors, startY = startY, endY = endY),
        topLeft = Offset(0f, startY),
        size = Size(size.width, bandPx),
        blendMode = BlendMode.DstIn
    )
}

@Composable
private fun HomeTileItemCard(
    item: HomeTileItem,
    settings: LauncherSettings,
    artLoader: AppArtLoader,
    customArtManager: CustomArtManager,
    reorderModeActive: Boolean,
    isReordering: Boolean,
    onOpenApp: (InstalledApp) -> Unit,
    onMenuApp: (InstalledApp) -> Unit,
    onOpenInput: (TvInputItem, String) -> Unit,
    onMenuInput: (TvInputItem) -> Unit,
    onGrabForReorder: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onExitReorder: () -> Unit,
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier.fillMaxWidth()
) {
    when (item) {
        is HomeTileItem.App -> {
            val app = item.app
            val displayLabel = HomeOrderPolicy.resolveDisplayLabel(app, settings.customAppLabels)
            val customBannerFile = customArtManager.resolveIconFile(
                settings.customAppBanners[app.packageName]
            )
            AppTileCard(
                app = app,
                displayLabel = displayLabel,
                customBannerFile = customBannerFile,
                customBannerPackage = settings.customAppBannerPackages[app.packageName],
                artLoader = artLoader,
                reorderModeActive = reorderModeActive,
                isReordering = isReordering,
                onOpen = { onOpenApp(app) },
                onMenu = { onMenuApp(app) },
                onGrabForReorder = onGrabForReorder,
                onMoveLeft = onMoveLeft,
                onMoveRight = onMoveRight,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onExitReorder = onExitReorder,
                modifier = modifier,
                containerModifier = containerModifier
            )
        }
        is HomeTileItem.Input -> {
            val input = item.input
            val displayLabel = TvInputPolicy.resolveDisplayLabel(input, settings.customInputLabels)
            val preset = TvInputPolicy.resolveEffectivePreset(input, settings.customInputPresets)
            val customBannerFile = customArtManager.resolveIconFile(
                settings.customInputBanners[input.id]
            )
            InputTileCard(
                input = input,
                displayLabel = displayLabel,
                preset = preset,
                customBannerFile = customBannerFile,
                customBannerPackage = settings.customInputBannerPackages[input.id],
                artLoader = artLoader,
                reorderModeActive = reorderModeActive,
                isReordering = isReordering,
                onOpen = { onOpenInput(input, displayLabel) },
                onCustomize = { onMenuInput(input) },
                onMenu = { onMenuInput(input) },
                onGrabForReorder = onGrabForReorder,
                onMoveLeft = onMoveLeft,
                onMoveRight = onMoveRight,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onExitReorder = onExitReorder,
                modifier = modifier,
                containerModifier = containerModifier
            )
        }
    }
}
