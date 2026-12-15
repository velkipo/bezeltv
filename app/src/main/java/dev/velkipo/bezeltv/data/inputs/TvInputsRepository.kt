package dev.velkipo.bezeltv.data.inputs

import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads physical TV inputs (HDMI, Tuner, AV, etc.) via Android's standard [TvInputManager],
 * strictly offline and without proprietary vendor permissions.
 */
class TvInputsRepository(private val context: Context) {

    suspend fun loadTvInputs(): List<TvInputItem> = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
            ?: return@withContext emptyList()

        val debugEnabled = BezelDebugLogger.isEnabled(context)
        val rawList = runCatching { manager.tvInputList }
            .onFailure { err -> BezelDebugLogger.log(context, "TvInputs", "tvInputList failed", err) }
            .getOrNull()
            .orEmpty()
        val seenIds = HashSet<String>()
        val items = ArrayList<TvInputItem>()

        for (info in rawList) {
            val id = info.id?.takeIf { it.isNotBlank() } ?: continue
            if (!seenIds.add(id)) continue
            if (info.isHidden(context)) {
                if (debugEnabled) {
                    BezelDebugLogger.log(context, "TvInputs", "skipHidden id=$id")
                }
                continue
            }

            val kind = mapKind(info.type)
            val appFlags = info.serviceInfo?.applicationInfo?.flags ?: 0
            val isSystemService =
                (appFlags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
            val pkgName = info.serviceInfo?.packageName
            val hasLauncher = pkgName?.let { pkg ->
                runCatching {
                    context.packageManager.getLeanbackLaunchIntentForPackage(pkg) != null ||
                        context.packageManager.getLaunchIntentForPackage(pkg) != null
                }.getOrDefault(false)
            } == true
            if (!TvInputPolicy.isPhysicalInput(
                    isPassthrough = info.isPassthroughInput,
                    kind = kind,
                    isSystemService = isSystemService,
                    hasLauncherActivity = hasLauncher,
                    inputId = id,
                    parentId = info.parentId
                )
            ) {
                if (debugEnabled) {
                    BezelDebugLogger.log(
                        context,
                        "TvInputs",
                        "skipNonPhysical id=$id kind=$kind passthrough=${info.isPassthroughInput} sys=$isSystemService launcher=$hasLauncher parentId=${info.parentId}"
                    )
                }
                continue
            }

            val label = resolveLabel(info, kind)
            val state = runCatching { mapConnectionState(manager.getInputState(id)) }
                .getOrDefault(TvInputConnectionState.AVAILABLE)

            items.add(
                TvInputItem(
                    id = id,
                    label = label,
                    kind = kind,
                    connectionState = state,
                    isPassthrough = info.isPassthroughInput,
                    packageName = pkgName
                )
            )
        }

        val sorted = TvInputPolicy.sortInputs(items)
        if (debugEnabled) {
            BezelDebugLogger.log(
                context,
                "TvInputs",
                "discovered raw=${rawList.size} physical=${sorted.size} (${sorted.joinToString("; ") { "${it.id}(label=${it.label}, kind=${it.kind}, state=${it.connectionState})" }})"
            )
        }
        sorted
    }

    private fun resolveLabel(info: TvInputInfo, kind: TvInputKind): String {
        val customLabel = runCatching { info.loadCustomLabel(context)?.toString()?.trim() }.getOrNull()
        if (!customLabel.isNullOrEmpty()) return customLabel

        val systemLabel = runCatching { info.loadLabel(context).toString().trim() }.getOrNull()
        return TvInputPolicy.normalizeHardwareLabel(
            rawLabel = systemLabel,
            kind = kind,
            tunerLabel = context.getString(R.string.inputs_tuner_default_label),
            compositeLabel = context.getString(R.string.input_hw_composite),
            componentLabel = context.getString(R.string.input_hw_component),
            scartLabel = context.getString(R.string.input_hw_scart),
            fallbackId = info.id,
            analogTunerLabel = context.getString(R.string.input_hw_tuner_analog),
            digitalTunerLabel = context.getString(R.string.input_hw_tuner_digital),
            cableTunerLabel = context.getString(R.string.input_hw_tuner_cable),
            satelliteTunerLabel = context.getString(R.string.input_hw_tuner_satellite),
            audioAuxLabel = context.getString(R.string.input_hw_audio_aux),
            otherInputLabel = context.getString(R.string.input_hw_other)
        )
    }

    companion object {
        fun mapKind(androidType: Int): TvInputKind = when (androidType) {
            TvInputInfo.TYPE_TUNER -> TvInputKind.TUNER
            TvInputInfo.TYPE_HDMI -> TvInputKind.HDMI
            TvInputInfo.TYPE_COMPOSITE -> TvInputKind.COMPOSITE
            TvInputInfo.TYPE_COMPONENT -> TvInputKind.COMPONENT
            TvInputInfo.TYPE_SCART -> TvInputKind.SCART
            TvInputInfo.TYPE_VGA -> TvInputKind.VGA
            TvInputInfo.TYPE_DVI -> TvInputKind.DVI
            TvInputInfo.TYPE_DISPLAY_PORT -> TvInputKind.DISPLAY_PORT
            else -> TvInputKind.OTHER
        }

        fun mapConnectionState(state: Int): TvInputConnectionState = when (state) {
            TvInputManager.INPUT_STATE_CONNECTED -> TvInputConnectionState.CONNECTED
            TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> TvInputConnectionState.STANDBY
            else -> TvInputConnectionState.AVAILABLE
        }
    }
}
