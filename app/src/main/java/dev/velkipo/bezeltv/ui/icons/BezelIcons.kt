package dev.velkipo.bezeltv.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import dev.velkipo.bezeltv.data.inputs.InputPreset

/**
 * Lightweight self-contained vector icons for BezelTV's top bar,
 * avoiding heavy icon-pack dependencies to keep the APK minimal.
 */
object BezelIcons {

    val AppsGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppsGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val fill = SolidColor(Color.White)
            // 2x2 minimalist grid of rounded squares
            path(fill = fill) {
                moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
                moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
            }
        }.build()
    }

    val TvInputs: ImageVector by lazy {
        ImageVector.Builder(
            name = "TvInputs",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            // Display bezel + input arrow
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 17f); lineTo(3f, 17f); close()
                moveTo(8f, 20f); lineTo(16f, 20f)
                moveTo(8f, 11f); lineTo(15f, 11f)
                moveTo(12.5f, 8.5f); lineTo(15f, 11f); lineTo(12.5f, 13.5f)
            }
        }.build()
    }

    val NetworkWifi: ImageVector by lazy {
        ImageVector.Builder(
            name = "NetworkWifi",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            val fill = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3.5f, 9.5f); quadTo(12f, 3.5f, 20.5f, 9.5f)
                moveTo(6.8f, 13.2f); quadTo(12f, 9.2f, 17.2f, 13.2f)
                moveTo(9.8f, 16.5f); quadTo(12f, 14.8f, 14.2f, 16.5f)
            }
            path(fill = fill) {
                moveTo(12f, 18.7f)
                arcTo(1.3f, 1.3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 18.7f)
                close()
            }
        }.build()
    }

    val Bluetooth: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bluetooth",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 7f); lineTo(17f, 16.5f); lineTo(12f, 21f); lineTo(12f, 3f); lineTo(17f, 7.5f); lineTo(7f, 17f)
            }
        }.build()
    }

    val SettingsGear: ImageVector by lazy {
        ImageVector.Builder(
            name = "SettingsGear",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Clean octagonal gear ring + inner circle
                moveTo(12f, 3f); lineTo(14f, 4.7f); lineTo(16.7f, 4.3f); lineTo(17.7f, 6.8f)
                lineTo(20.2f, 7.8f); lineTo(19.7f, 10.5f); lineTo(21f, 12f); lineTo(19.7f, 13.5f)
                lineTo(20.2f, 16.2f); lineTo(17.7f, 17.2f); lineTo(16.7f, 19.7f); lineTo(14f, 19.3f)
                lineTo(12f, 21f); lineTo(10f, 19.3f); lineTo(7.3f, 19.7f); lineTo(6.3f, 17.2f)
                lineTo(3.8f, 16.2f); lineTo(4.3f, 13.5f); lineTo(3f, 12f); lineTo(4.3f, 10.5f)
                lineTo(3.8f, 7.8f); lineTo(6.3f, 6.8f); lineTo(7.3f, 4.3f); lineTo(10f, 4.7f); close()
            }
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f
            ) {
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9f, 12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15f, 12f)
                close()
            }
        }.build()
    }

    val InputTv: ImageVector by lazy {
        ImageVector.Builder(
            name = "InputTv",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 3f); lineTo(12f, 7f); lineTo(16f, 3f)
                moveTo(3f, 7f); lineTo(21f, 7f); lineTo(21f, 19f); lineTo(3f, 19f); close()
            }
        }.build()
    }

    val InputConsole: ImageVector by lazy {
        ImageVector.Builder(
            name = "InputConsole",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 8f); lineTo(18f, 8f); lineTo(21f, 16f); lineTo(17.5f, 17.5f)
                lineTo(15.5f, 14.5f); lineTo(8.5f, 14.5f); lineTo(6.5f, 17.5f); lineTo(3f, 16f); close()
                moveTo(8f, 10.5f); lineTo(8f, 12.5f)
                moveTo(7f, 11.5f); lineTo(9f, 11.5f)
            }
        }.build()
    }

    val InputStreaming: ImageVector by lazy {
        ImageVector.Builder(
            name = "InputStreaming",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 18f); lineTo(4f, 18f); close()
                moveTo(10f, 9.5f); lineTo(15.5f, 12f); lineTo(10f, 14.5f); close()
            }
        }.build()
    }

    val InputPc: ImageVector by lazy {
        ImageVector.Builder(
            name = "InputPc",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 16f); lineTo(3f, 16f); close()
                moveTo(12f, 16f); lineTo(12f, 19.5f)
                moveTo(8f, 19.5f); lineTo(16f, 19.5f)
            }
        }.build()
    }

    val InputAudio: ImageVector by lazy {
        ImageVector.Builder(
            name = "InputAudio",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 4f); lineTo(18f, 4f); lineTo(18f, 20f); lineTo(6f, 20f); close()
                moveTo(15f, 14f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9f, 14f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15f, 14f)
                close()
            }
        }.build()
    }

    val InputDecoder: ImageVector by lazy {
        ImageVector.Builder(
            name = "InputDecoder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 9f); lineTo(21f, 9f); lineTo(21f, 16f); lineTo(3f, 16f); close()
                moveTo(7f, 12.5f); lineTo(11f, 12.5f)
                moveTo(16f, 12.5f); lineTo(17.5f, 12.5f)
            }
        }.build()
    }

    val Palette: ImageVector by lazy {
        ImageVector.Builder(
            name = "Palette",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(4f, 16f); lineTo(9.5f, 10.5f); lineTo(14f, 15f); lineTo(16.5f, 12.5f); lineTo(20f, 16f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(15.5f, 9f)
                arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15.49f, 9f)
                close()
            }
        }.build()
    }

    val Sliders: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sliders",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
                moveTo(9f, 5f); lineTo(9f, 9f)
                moveTo(15f, 10f); lineTo(15f, 14f)
                moveTo(10f, 15f); lineTo(10f, 19f)
            }
        }.build()
    }

    val PackZip: ImageVector by lazy {
        ImageVector.Builder(
            name = "PackZip",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f); lineTo(9.5f, 6f); lineTo(11.5f, 8f); lineTo(21f, 8f)
                lineTo(21f, 18.5f); lineTo(3f, 18.5f); close()
                moveTo(12f, 10.5f); lineTo(12f, 15.5f)
                moveTo(9.5f, 13f); lineTo(12f, 15.5f); lineTo(14.5f, 13f)
            }
        }.build()
    }

    val RemoteControl: ImageVector by lazy {
        ImageVector.Builder(
            name = "RemoteControl",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 3f); lineTo(16f, 3f); lineTo(16f, 21f); lineTo(8f, 21f); close()
                moveTo(12f, 7.5f); lineTo(12f, 11.5f)
                moveTo(10f, 9.5f); lineTo(14f, 9.5f)
                moveTo(10.5f, 16f); lineTo(13.5f, 16f)
            }
        }.build()
    }

    val Globe: ImageVector by lazy {
        ImageVector.Builder(
            name = "Globe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 21f, 12f)
                close()
                moveTo(3f, 12f); lineTo(21f, 12f)
                moveTo(12f, 3f); quadTo(16f, 12f, 12f, 21f)
                moveTo(12f, 3f); quadTo(8f, 12f, 12f, 21f)
            }
        }.build()
    }

    val ClockIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "ClockIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 21f, 12f)
                close()
                moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f)
            }
        }.build()
    }

    val ResetIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "ResetIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.White)
            path(
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6.3f, 17.6f)
                moveTo(4f, 7f); lineTo(4f, 12f); lineTo(9f, 12f)
            }
        }.build()
    }

    fun forInputPreset(preset: InputPreset): ImageVector = when (preset) {
        InputPreset.AUTO -> TvInputs
        InputPreset.TV -> InputTv
        InputPreset.CONSOLE -> InputConsole
        InputPreset.STREAMING -> InputStreaming
        InputPreset.PC -> InputPc
        InputPreset.AUDIO -> InputAudio
        InputPreset.DECODER -> InputDecoder
    }
}
