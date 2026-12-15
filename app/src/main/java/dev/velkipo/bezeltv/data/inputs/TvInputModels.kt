package dev.velkipo.bezeltv.data.inputs

/**
 * Hardware classification for standard Android TV inputs.
 */
enum class TvInputKind {
    TUNER,
    HDMI,
    COMPOSITE,
    COMPONENT,
    SCART,
    VGA,
    DVI,
    DISPLAY_PORT,
    OTHER
}

/**
 * Physical connection state reported by [android.media.tv.TvInputManager].
 */
enum class TvInputConnectionState {
    CONNECTED,
    STANDBY,
    AVAILABLE
}

/**
 * Built-in minimalist visual preset selectable for any TV input.
 */
enum class InputPreset(val key: String) {
    AUTO("auto"),
    TV("tv"),
    CONSOLE("console"),
    STREAMING("streaming"),
    PC("pc"),
    AUDIO("audio"),
    DECODER("decoder");

    companion object {
        fun fromKey(value: String?): InputPreset =
            entries.firstOrNull { it.key == value } ?: AUTO
    }
}

/**
 * Represents a single TV input discovered via Android's standard TV Input Framework.
 */
data class TvInputItem(
    val id: String,
    val label: String,
    val kind: TvInputKind,
    val connectionState: TvInputConnectionState,
    val isPassthrough: Boolean,
    val packageName: String?
)

/**
 * Pure policy helpers for filtering, naming, and resolving visual presets of physical TV inputs.
 */
object TvInputPolicy {

    private val HARDWARE_INPUT_ID_REGEX = Regex(".*/HW\\d+$")
    private val HDMI_CEC_LOGICAL_ID_REGEX = Regex(".*/HDMI[0-9A-Fa-f]{4,}$")

    fun isPhysicalInput(
        isPassthrough: Boolean,
        kind: TvInputKind,
        isSystemService: Boolean = true,
        hasLauncherActivity: Boolean = false,
        inputId: String = "",
        parentId: String? = null
    ): Boolean {
        if (!parentId.isNullOrBlank()) return false
        if (kind == TvInputKind.HDMI && HDMI_CEC_LOGICAL_ID_REGEX.matches(inputId)) return false
        if (isPassthrough) return true
        if (kind != TvInputKind.TUNER) return false
        if (!isSystemService || hasLauncherActivity) return false
        return HARDWARE_INPUT_ID_REGEX.matches(inputId)
    }

    fun resolveHomeInputs(
        inputs: List<TvInputItem>,
        homeInputIds: List<String>,
        hiddenInputs: Set<String> = emptySet(),
        legacyShowAllOnHome: Boolean = false
    ): List<TvInputItem> {
        if (homeInputIds.isNotEmpty()) {
            val visibleById = inputs.filter { it.id !in hiddenInputs }.associateBy { it.id }
            return homeInputIds.mapNotNull { id -> visibleById[id] }
        }
        return if (legacyShowAllOnHome) {
            resolveVisibleInputs(inputs, hiddenInputs)
        } else {
            emptyList()
        }
    }

    fun moveHomeInput(
        currentHomeIds: List<String>,
        allInputs: List<TvInputItem>,
        inputId: String,
        delta: Int,
        hiddenInputs: Set<String> = emptySet(),
        legacyShowAllOnHome: Boolean = false
    ): List<String> {
        val visibleIds = resolveHomeInputs(
            inputs = allInputs,
            homeInputIds = currentHomeIds,
            hiddenInputs = hiddenInputs,
            legacyShowAllOnHome = legacyShowAllOnHome
        ).map { it.id }.toMutableList()
        val index = visibleIds.indexOf(inputId)
        if (index == -1) return visibleIds

        val target = (index + delta).coerceIn(0, visibleIds.lastIndex)
        if (target == index) return visibleIds

        val item = visibleIds.removeAt(index)
        visibleIds.add(target, item)
        return visibleIds
    }

    fun resolveDisplayLabel(input: TvInputItem, customLabels: Map<String, String>): String {
        val custom = customLabels[input.id]?.trim().orEmpty()
        return custom.ifEmpty { input.label }
    }

    fun resolveVisibleInputs(
        inputs: List<TvInputItem>,
        hiddenInputs: Set<String>
    ): List<TvInputItem> {
        if (hiddenInputs.isEmpty()) return inputs
        return inputs.filterNot { it.id in hiddenInputs }
    }

    fun resolveEffectivePreset(
        input: TvInputItem,
        customPresets: Map<String, InputPreset>
    ): InputPreset {
        val chosen = customPresets[input.id] ?: InputPreset.AUTO
        if (chosen != InputPreset.AUTO) return chosen
        return when (input.kind) {
            TvInputKind.TUNER -> InputPreset.TV
            TvInputKind.VGA, TvInputKind.DVI, TvInputKind.DISPLAY_PORT -> InputPreset.PC
            else -> InputPreset.AUTO
        }
    }

    fun sortInputs(inputs: List<TvInputItem>): List<TvInputItem> {
        return inputs.sortedWith(
            compareBy<TvInputItem> { if (it.kind == TvInputKind.TUNER) 0 else 1 }
                .thenBy {
                    when (it.connectionState) {
                        TvInputConnectionState.CONNECTED -> 0
                        TvInputConnectionState.STANDBY -> 1
                        TvInputConnectionState.AVAILABLE -> 2
                    }
                }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        )
    }

    fun normalizeHardwareLabel(
        rawLabel: String?,
        kind: TvInputKind,
        tunerLabel: String,
        compositeLabel: String,
        componentLabel: String,
        scartLabel: String,
        fallbackId: String = "",
        analogTunerLabel: String = tunerLabel,
        digitalTunerLabel: String = tunerLabel,
        cableTunerLabel: String = tunerLabel,
        satelliteTunerLabel: String = tunerLabel,
        audioAuxLabel: String = "Audio / AUX",
        otherInputLabel: String = fallbackId
    ): String {
        val raw = rawLabel?.trim().orEmpty()
        val lower = raw.lowercase()

        if (raw.isEmpty() ||
            lower.contains("droidlogic") ||
            lower.contains("tvinputservice") ||
            lower == "tvinput"
        ) {
            return when (kind) {
                TvInputKind.TUNER -> tunerLabel
                TvInputKind.HDMI -> "HDMI"
                TvInputKind.COMPOSITE -> compositeLabel
                TvInputKind.COMPONENT -> componentLabel
                TvInputKind.SCART -> scartLabel
                TvInputKind.VGA -> "VGA"
                TvInputKind.DVI -> "DVI"
                TvInputKind.DISPLAY_PORT -> "DisplayPort"
                TvInputKind.OTHER -> otherInputLabel.ifEmpty { raw }
            }
        }

        if (kind == TvInputKind.TUNER) {
            if (TUNER_ANALOG_REGEX.matches(raw)) return analogTunerLabel
            if (TUNER_DIGITAL_REGEX.matches(raw)) return digitalTunerLabel
            if (TUNER_CABLE_REGEX.matches(raw)) return cableTunerLabel
            if (TUNER_SATELLITE_REGEX.matches(raw)) return satelliteTunerLabel
            if (lower in GENERIC_TUNER_LABELS) return tunerLabel
        }

        PORT_COMPOSITE_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$compositeLabel $num" else compositeLabel
        }
        PORT_COMPONENT_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$componentLabel $num" else componentLabel
        }
        PORT_SCART_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$scartLabel $num" else scartLabel
        }
        PORT_SVIDEO_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[1].trim()
            return if (num.isNotEmpty()) "S-Video $num" else "S-Video"
        }
        PORT_HDMI_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[1].trim()
            return "HDMI $num"
        }
        PORT_VGA_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[1].trim()
            return if (num.isNotEmpty()) "VGA $num" else "VGA"
        }
        PORT_DVI_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[1].trim()
            return if (num.isNotEmpty()) "DVI $num" else "DVI"
        }
        PORT_DP_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "DisplayPort $num" else "DisplayPort"
        }
        PORT_AUDIO_REGEX.matchEntire(raw)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$audioAuxLabel $num" else audioAuxLabel
        }
        if (lower == "other" || lower == "unknown") {
            return otherInputLabel.ifEmpty { raw }
        }

        return raw
    }

    private val GENERIC_TUNER_LABELS = setOf(
        "tv", "tuner", "adtv", "live tv", "antenna", "antenna / tv", "air", "aerial",
        "broadcast tv", "terrestrial", "channels", "channel"
    )
    private val TUNER_ANALOG_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:atv|analog)\\s*\\)?|atv|analog(?:\\s+tv)?|cable\\s*\\(\\s*atv\\s*\\))$",
        RegexOption.IGNORE_CASE
    )
    private val TUNER_DIGITAL_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:dtv|digital|tdt|dvb-?t2?)\\s*\\)?|dtv|digital(?:\\s+tv)?|dvb-?t2?|tdt|atsc|isdb-?t?)$",
        RegexOption.IGNORE_CASE
    )
    private val TUNER_CABLE_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:c|cable|catv|dvb-?c)\\s*\\)?|cable(?:\\s+tv)?|catv|dvb-?c)$",
        RegexOption.IGNORE_CASE
    )
    private val TUNER_SATELLITE_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:s|sat|satellite|dvb-?s2?)\\s*\\)?|sat(?:ellite)?(?:\\s+tv)?|dvb-?s2?)$",
        RegexOption.IGNORE_CASE
    )
    private val PORT_COMPOSITE_REGEX = Regex("^(composite(?:\\s+video)?|av(?:\\s+in)?|cvbs|rca|video)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_COMPONENT_REGEX = Regex("^(component|ypbpr|ycbcr)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_SCART_REGEX = Regex("^(scart|euroconector|ext)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_SVIDEO_REGEX = Regex("^s[-\\s]?video\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_HDMI_REGEX = Regex("^hdmi\\s*([0-9]+)$", RegexOption.IGNORE_CASE)
    private val PORT_VGA_REGEX = Regex("^(?:vga|pc|d[-\\s]?sub|rgb)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_DVI_REGEX = Regex("^dvi\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_DP_REGEX = Regex("^(display\\s*port|dp)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_AUDIO_REGEX = Regex("^(audio(?:\\s+in)?|aux(?:iliary)?|line\\s+in)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
}
