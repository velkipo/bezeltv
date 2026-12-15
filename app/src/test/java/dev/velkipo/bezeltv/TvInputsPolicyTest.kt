package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.inputs.InputPreset
import dev.velkipo.bezeltv.data.inputs.TvInputConnectionState
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputKind
import dev.velkipo.bezeltv.data.inputs.TvInputPolicy
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TvInputsPolicyTest {

    private val hdmi1 = TvInputItem(
        id = "hdmi/1",
        label = "HDMI 1",
        kind = TvInputKind.HDMI,
        connectionState = TvInputConnectionState.AVAILABLE,
        isPassthrough = true,
        packageName = null
    )
    private val hdmi2 = TvInputItem(
        id = "hdmi/2",
        label = "HDMI 2",
        kind = TvInputKind.HDMI,
        connectionState = TvInputConnectionState.CONNECTED,
        isPassthrough = true,
        packageName = null
    )
    private val tuner = TvInputItem(
        id = "tuner/0",
        label = "Live TV",
        kind = TvInputKind.TUNER,
        connectionState = TvInputConnectionState.AVAILABLE,
        isPassthrough = false,
        packageName = null
    )

    @Test
    fun sortInputsPlacesTunerAndConnectedFirst() {
        val sorted = TvInputPolicy.sortInputs(listOf(hdmi1, hdmi2, tuner))
        assertEquals(listOf(tuner, hdmi2, hdmi1), sorted)
    }

    @Test
    fun resolveVisibleInputsAndCustomLabelsWorkCorrectly() {
        val visible = TvInputPolicy.resolveVisibleInputs(
            inputs = listOf(tuner, hdmi2, hdmi1),
            hiddenInputs = setOf("hdmi/1")
        )
        assertEquals(listOf(tuner, hdmi2), visible)

        val label = TvInputPolicy.resolveDisplayLabel(hdmi2, mapOf("hdmi/2" to "  Console  "))
        assertEquals("Console", label)
        assertEquals("HDMI 1", TvInputPolicy.resolveDisplayLabel(hdmi1, emptyMap()))
    }

    @Test
    fun resolveEffectivePresetRespectsExplicitChoiceOrHardwareKind() {
        assertEquals(InputPreset.TV, TvInputPolicy.resolveEffectivePreset(tuner, emptyMap()))
        assertEquals(
            InputPreset.CONSOLE,
            TvInputPolicy.resolveEffectivePreset(hdmi2, mapOf("hdmi/2" to InputPreset.CONSOLE))
        )
        assertEquals(InputPreset.AUTO, TvInputPolicy.resolveEffectivePreset(hdmi1, emptyMap()))
    }

    @Test
    fun isPhysicalInputFiltersOutVirtualHbbtvAndAppTuners() {
        assertTrue(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = true,
                kind = TvInputKind.HDMI,
                inputId = "com.droidlogic.tvinput/.Hdmi1InputService/HW5"
            )
        )
        assertTrue(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = false,
                kind = TvInputKind.TUNER,
                isSystemService = true,
                hasLauncherActivity = false,
                inputId = "com.droidlogic.tvinput/.ADTVInputService/HW16"
            )
        )
        assertFalse(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = false,
                kind = TvInputKind.OTHER,
                isSystemService = true,
                hasLauncherActivity = false,
                inputId = "com.example/.Other"
            )
        )
        assertFalse(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = false,
                kind = TvInputKind.TUNER,
                isSystemService = true,
                hasLauncherActivity = false,
                inputId = "com.vewd.core.tis/.TerrestrialHbbTvInputService"
            )
        )
        assertFalse(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = false,
                kind = TvInputKind.TUNER,
                isSystemService = true,
                hasLauncherActivity = true,
                inputId = "com.amazon.firebat/.FireTVInputService"
            )
        )
        assertFalse(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = false,
                kind = TvInputKind.TUNER,
                isSystemService = false,
                hasLauncherActivity = true,
                inputId = "com.pluto.tv/.PlutoInputService"
            )
        )
        assertFalse(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = true,
                kind = TvInputKind.HDMI,
                isSystemService = true,
                hasLauncherActivity = false,
                inputId = "com.mediatek.tvinput/.hdmi.HDMIInputService/HDMI200004",
                parentId = "com.mediatek.tvinput/.hdmi.HDMIInputService/HW6"
            )
        )
        assertFalse(
            TvInputPolicy.isPhysicalInput(
                isPassthrough = true,
                kind = TvInputKind.HDMI,
                isSystemService = true,
                hasLauncherActivity = false,
                inputId = "com.mediatek.tvinput/.hdmi.HDMIInputService/HDMI200004",
                parentId = null
            )
        )
    }

    @Test
    fun resolveHomeInputsUsesIndividualSelectionAndRespectsHidden() {
        val inputs = listOf(tuner, hdmi2, hdmi1)
        assertEquals(emptyList<TvInputItem>(), TvInputPolicy.resolveHomeInputs(inputs, emptyList()))
        assertEquals(
            listOf(hdmi2),
            TvInputPolicy.resolveHomeInputs(
                inputs = inputs,
                homeInputIds = listOf("hdmi/2", "hdmi/1"),
                hiddenInputs = setOf("hdmi/1")
            )
        )
        assertEquals(
            listOf(hdmi1, hdmi2),
            TvInputPolicy.resolveHomeInputs(
                inputs = inputs,
                homeInputIds = listOf("hdmi/1", "hdmi/2")
            )
        )
        assertEquals(
            listOf(tuner, hdmi2),
            TvInputPolicy.resolveHomeInputs(
                inputs = inputs,
                homeInputIds = emptyList(),
                hiddenInputs = setOf("hdmi/1"),
                legacyShowAllOnHome = true
            )
        )
    }

    @Test
    fun moveHomeInputReordersSelectedInputsWithinBounds() {
        val inputs = listOf(tuner, hdmi2, hdmi1)
        val movedRight = TvInputPolicy.moveHomeInput(
            currentHomeIds = listOf("tuner/0", "hdmi/2", "hdmi/1"),
            allInputs = inputs,
            inputId = "tuner/0",
            delta = 1
        )
        assertEquals(listOf("hdmi/2", "tuner/0", "hdmi/1"), movedRight)
        assertNotEquals(
            LauncherSettings(homeInputIds = listOf("tuner/0", "hdmi/2")),
            LauncherSettings(homeInputIds = listOf("hdmi/2", "tuner/0"))
        )

        val clamped = TvInputPolicy.moveHomeInput(
            currentHomeIds = movedRight,
            allInputs = inputs,
            inputId = "hdmi/2",
            delta = -1
        )
        assertEquals(movedRight, clamped)
    }

    @Test
    fun normalizeHardwareLabelTranslatesGenericPortsAndPreservesCustomNames() {
        val normalize: (String?, TvInputKind) -> String = { raw, kind ->
            TvInputPolicy.normalizeHardwareLabel(
                rawLabel = raw,
                kind = kind,
                tunerLabel = "Antena / TV",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                analogTunerLabel = "TV analógica",
                digitalTunerLabel = "TV digital (TDT)",
                cableTunerLabel = "TV por cable",
                satelliteTunerLabel = "TV por satélite",
                audioAuxLabel = "Audio / AUX",
                otherInputLabel = "Otra entrada"
            )
        }
        assertEquals("Antena / TV", normalize("DroidLogicTvInput", TvInputKind.TUNER))
        assertEquals("Antena / TV", normalize("Live TV", TvInputKind.TUNER))
        assertEquals("TV analógica", normalize("Tuner(ATV)", TvInputKind.TUNER))
        assertEquals("TV analógica", normalize("Tuner (ATV)", TvInputKind.TUNER))
        assertEquals("TV analógica", normalize("ATV", TvInputKind.TUNER))
        assertEquals("TV digital (TDT)", normalize("Tuner(DTV)", TvInputKind.TUNER))
        assertEquals("TV digital (TDT)", normalize("Tuner (DTV)", TvInputKind.TUNER))
        assertEquals("TV digital (TDT)", normalize("DTV", TvInputKind.TUNER))
        assertEquals("TV por cable", normalize("DVB-C", TvInputKind.TUNER))
        assertEquals("TV por satélite", normalize("Satellite", TvInputKind.TUNER))
        assertEquals("AV / Vídeo compuesto", normalize("Composite", TvInputKind.COMPOSITE))
        assertEquals("AV / Vídeo compuesto 2", normalize("AV2", TvInputKind.COMPOSITE))
        assertEquals("Componentes (YPbPr)", normalize("Component", TvInputKind.COMPONENT))
        assertEquals("Euroconector (SCART)", normalize("SCART", TvInputKind.SCART))
        assertEquals("S-Video", normalize("S-Video", TvInputKind.OTHER))
        assertEquals("Audio / AUX", normalize("AUX", TvInputKind.OTHER))
        assertEquals("Otra entrada", normalize("Other", TvInputKind.OTHER))
        assertEquals("VGA", normalize("PC", TvInputKind.VGA))
        assertEquals("HDMI 1", normalize("HDMI1", TvInputKind.HDMI))
        assertEquals("PlayStation 5", normalize("PlayStation 5", TvInputKind.HDMI))
    }
}
