package com.dmonly.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand-crafted minimal Compose ImageVectors.
 * Eliminates the multi-megabyte material-icons-extended dependency completely.
 */
object DmOnlyIcons {

    val Shield: ImageVector by lazy {
        vector("Shield") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19.5f, 6f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16.2f, 16.2f, 19.8f, 12f, 21f)
                curveTo(7.8f, 19.8f, 4.5f, 16.2f, 4.5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(8.8f, 12.2f)
                lineTo(11.1f, 14.5f)
                lineTo(15.6f, 9.8f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        vector("Sliders") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(10f, 6f)
                moveTo(14f, 6f); lineTo(20f, 6f)
                moveTo(4f, 12f); lineTo(14f, 12f)
                moveTo(18f, 12f); lineTo(20f, 12f)
                moveTo(4f, 18f); lineTo(7f, 18f)
                moveTo(11f, 18f); lineTo(20f, 18f)
                moveTo(12f, 4f); lineTo(12f, 8f)
                moveTo(16f, 10f); lineTo(16f, 14f)
                moveTo(9f, 16f); lineTo(9f, 20f)
            }
        }
    }

    val Inbox: ImageVector by lazy {
        vector("Inbox") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                verticalLineTo(18f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 13f)
                horizontalLineTo(8.5f)
                lineTo(10f, 15.2f)
                horizontalLineTo(14f)
                lineTo(15.5f, 13f)
                horizontalLineTo(20f)
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 12.5f)
                lineTo(9.5f, 17.5f)
                lineTo(19.5f, 7f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vector("Close") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        vector("Plus") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Alert: ImageVector by lazy {
        vector("Alert") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                lineTo(21f, 19.5f)
                horizontalLineTo(3f)
                close()
                moveTo(12f, 9.5f)
                verticalLineTo(13.8f)
                moveTo(12f, 16.5f)
                verticalLineTo(16.8f)
            }
        }
    }

    val ExternalLink: ImageVector by lazy {
        vector("ExternalLink") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f)
                moveTo(20f, 4f); lineTo(11f, 13f)
                moveTo(18f, 14f); verticalLineTo(19f); horizontalLineTo(5f); verticalLineTo(6f); horizontalLineTo(10f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        vector("Trash") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f); horizontalLineTo(20f)
                moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f)
                moveTo(6.5f, 7f); lineTo(7.5f, 20f); horizontalLineTo(16.5f); lineTo(17.5f, 7f)
                moveTo(10f, 11f); verticalLineTo(16.5f)
                moveTo(14f, 11f); verticalLineTo(16.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        vector("ChevronDown") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        vector("Sun") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 8f)
                curveTo(14.2f, 8f, 16f, 9.8f, 16f, 12f)
                curveTo(16f, 14.2f, 14.2f, 16f, 12f, 16f)
                curveTo(9.8f, 16f, 8f, 14.2f, 8f, 12f)
                curveTo(8f, 9.8f, 9.8f, 8f, 12f, 8f)
                moveTo(12f, 2.5f); verticalLineTo(5f)
                moveTo(12f, 19f); verticalLineTo(21.5f)
                moveTo(2.5f, 12f); horizontalLineTo(5f)
                moveTo(19f, 12f); horizontalLineTo(21.5f)
                moveTo(5.3f, 5.3f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.3f, 18.7f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        vector("Moon") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.5f, 14.5f)
                curveTo(18.4f, 18f, 15.1f, 20.5f, 11.2f, 20.5f)
                curveTo(6.4f, 20.5f, 2.5f, 16.6f, 2.5f, 11.8f)
                curveTo(2.5f, 7.9f, 5f, 4.6f, 8.5f, 3.5f)
                curveTo(7.7f, 6.2f, 8.4f, 9.3f, 10.6f, 11.5f)
                curveTo(12.8f, 13.7f, 16.8f, 14.9f, 19.5f, 14.5f)
                close()
            }
        }
    }

    val Play: ImageVector by lazy {
        vector("Play") {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 4.5f)
                lineTo(19f, 12f)
                lineTo(7f, 19.5f)
                close()
            }
        }
    }

    val Message: ImageVector by lazy {
        vector("Message") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(15.5f)
                horizontalLineTo(10f)
                lineTo(5.5f, 19.5f)
                verticalLineTo(15.5f)
                horizontalLineTo(4f)
                close()
            }
        }
    }

    val Bolt: ImageVector by lazy {
        vector("Bolt") {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.5f, 2.5f)
                lineTo(5.5f, 13f)
                horizontalLineTo(11.5f)
                lineTo(10.5f, 21.5f)
                lineTo(18.5f, 11f)
                horizontalLineTo(12.5f)
                close()
            }
        }
    }

    val Undo: ImageVector by lazy {
        vector("Undo") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 7f)
                lineTo(4f, 11f)
                lineTo(8f, 15f)
                moveTo(4f, 11f)
                horizontalLineTo(14.5f)
                curveTo(17.5f, 11f, 20f, 13.5f, 20f, 16.5f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        vector("ArrowRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f); lineTo(19f, 12f)
                moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f)
            }
        }
    }

    val Haptics: ImageVector by lazy {
        vector("Haptics") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 5f); horizontalLineTo(15f); verticalLineTo(19f); horizontalLineTo(9f); close()
                moveTo(5.5f, 8.5f); verticalLineTo(15.5f)
                moveTo(18.5f, 8.5f); verticalLineTo(15.5f)
                moveTo(2.5f, 10.5f); verticalLineTo(13.5f)
                moveTo(21.5f, 10.5f); verticalLineTo(13.5f)
            }
        }
    }

    private fun vector(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
