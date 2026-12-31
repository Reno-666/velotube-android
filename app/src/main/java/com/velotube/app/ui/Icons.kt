package com.velotube.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Uniform 24dp / 2dp-stroke vector icon set (zero emoji icons, zero heavy icon-pack bloat).
 */
object VeloIcons {

    private fun strokeIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block
        )
    }

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5f, 9.5f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(9.5f)
            }
        }
    }

    val Shorts: ImageVector by lazy {
        strokeIcon("Shorts") {
            strokePath {
                moveTo(13.5f, 3f)
                lineTo(6.5f, 7.2f)
                curveTo(5.2f, 8f, 5.2f, 9.8f, 6.5f, 10.6f)
                lineTo(8.5f, 11.8f)
                lineTo(6.5f, 13f)
                curveTo(5.2f, 13.8f, 5.2f, 15.6f, 6.5f, 16.4f)
                lineTo(10.5f, 18.8f)
                curveTo(11.8f, 19.6f, 13.5f, 19.6f, 14.8f, 18.8f)
                lineTo(17.5f, 17.2f)
                curveTo(18.8f, 16.4f, 18.8f, 14.6f, 17.5f, 13.8f)
                lineTo(15.5f, 12.6f)
                lineTo(17.5f, 11.4f)
                curveTo(18.8f, 10.6f, 18.8f, 8.8f, 17.5f, 8f)
                close()
                moveTo(10.5f, 10f)
                lineTo(14.5f, 12f)
                lineTo(10.5f, 14f)
                close()
            }
        }
    }

    val Subscriptions: ImageVector by lazy {
        strokeIcon("Subscriptions") {
            strokePath {
                moveTo(6f, 4f)
                horizontalLineTo(18f)
                moveTo(4f, 8f)
                horizontalLineTo(20f)
                moveTo(3f, 12f)
                horizontalLineTo(21f)
                verticalLineTo(20f)
                horizontalLineTo(3f)
                close()
                moveTo(10.5f, 14.5f)
                lineTo(14.5f, 16f)
                lineTo(10.5f, 17.5f)
                close()
            }
        }
    }

    val You: ImageVector by lazy {
        strokeIcon("You") {
            strokePath {
                moveTo(12f, 11f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 4f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 11f)
                moveTo(5f, 20f)
                curveTo(5f, 16.5f, 8.1f, 14f, 12f, 14f)
                curveTo(15.9f, 14f, 19f, 16.5f, 19f, 20f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(12f)
                curveTo(19f, 16.5f, 16f, 19.8f, 12f, 21f)
                curveTo(8f, 19.8f, 5f, 16.5f, 5f, 12f)
                verticalLineTo(6f)
                close()
                moveTo(9.2f, 12.2f)
                lineTo(11.1f, 14.1f)
                lineTo(15f, 10.2f)
            }
        }
    }

    val ShieldOff: ImageVector by lazy {
        strokeIcon("ShieldOff") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(12f)
                curveTo(19f, 16.5f, 16f, 19.8f, 12f, 21f)
                curveTo(8f, 19.8f, 5f, 16.5f, 5f, 12f)
                verticalLineTo(6f)
                close()
                moveTo(4f, 4f)
                lineTo(20f, 20f)
            }
        }
    }

    val Brightness: ImageVector by lazy {
        strokeIcon("Brightness") {
            strokePath {
                moveTo(12f, 16f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 8f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 16f)
                moveTo(12f, 3f); verticalLineTo(5f)
                moveTo(12f, 19f); verticalLineTo(21f)
                moveTo(3f, 12f); horizontalLineTo(5f)
                moveTo(19f, 12f); horizontalLineTo(21f)
                moveTo(5.6f, 5.6f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Volume: ImageVector by lazy {
        strokeIcon("Volume") {
            strokePath {
                moveTo(4f, 9f)
                horizontalLineTo(8f)
                lineTo(13f, 5f)
                verticalLineTo(19f)
                lineTo(8f, 15f)
                horizontalLineTo(4f)
                close()
                moveTo(16.5f, 8.5f)
                curveTo(17.8f, 9.8f, 17.8f, 14.2f, 16.5f, 15.5f)
                moveTo(19.2f, 6.2f)
                curveTo(21.5f, 8.6f, 21.5f, 15.4f, 19.2f, 17.8f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        strokeIcon("VolumeOff") {
            strokePath {
                moveTo(4f, 9f)
                horizontalLineTo(8f)
                lineTo(13f, 5f)
                verticalLineTo(19f)
                lineTo(8f, 15f)
                horizontalLineTo(4f)
                close()
                moveTo(16.5f, 9.5f)
                lineTo(21f, 14f)
                moveTo(21f, 9.5f)
                lineTo(16.5f, 14f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("Sliders") {
            strokePath {
                moveTo(4f, 7f); horizontalLineTo(10f)
                moveTo(14f, 7f); horizontalLineTo(20f)
                moveTo(12f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 4.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 9.5f)
                moveTo(4f, 17f); horizontalLineTo(14f)
                moveTo(18f, 17f); horizontalLineTo(20f)
                moveTo(16f, 19.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 16f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 16f, 19.5f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        strokeIcon("Timer") {
            strokePath {
                moveTo(12f, 21f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 5f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 21f)
                moveTo(12f, 9f)
                verticalLineTo(13f)
                lineTo(15f, 14.5f)
                moveTo(9f, 2f)
                horizontalLineTo(15f)
            }
        }
    }

    val AspectRatio: ImageVector by lazy {
        strokeIcon("AspectRatio") {
            strokePath {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                verticalLineTo(18f)
                horizontalLineTo(3f)
                close()
                moveTo(7f, 12f)
                verticalLineTo(9f)
                horizontalLineTo(10f)
                moveTo(17f, 12f)
                verticalLineTo(15f)
                horizontalLineTo(14f)
            }
        }
    }

    val Quality: ImageVector by lazy {
        strokeIcon("Quality") {
            strokePath {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                verticalLineTo(18f)
                horizontalLineTo(3f)
                close()
                moveTo(7f, 9.5f); verticalLineTo(14.5f)
                moveTo(11f, 9.5f); verticalLineTo(14.5f)
                moveTo(7f, 12f); horizontalLineTo(11f)
                moveTo(14f, 9.5f); verticalLineTo(14.5f)
                moveTo(14f, 9.5f); horizontalLineTo(16f)
                curveTo(17.5f, 9.5f, 17.5f, 14.5f, 16f, 14.5f)
                horizontalLineTo(14f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        strokeIcon("Minus") {
            strokePath {
                moveTo(6f, 12f)
                horizontalLineTo(18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            strokePath {
                moveTo(12f, 6f)
                verticalLineTo(18f)
                moveTo(6f, 12f)
                horizontalLineTo(18f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            strokePath {
                moveTo(20f, 11f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18.3f, 16.5f)
                moveTo(20f, 4f)
                verticalLineTo(11f)
                horizontalLineTo(13f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Headphones: ImageVector by lazy {
        strokeIcon("Headphones") {
            strokePath {
                moveTo(4f, 14f)
                verticalLineTo(12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20f, 12f)
                verticalLineTo(14f)
                moveTo(4f, 14f)
                horizontalLineTo(7f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(17f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(17f)
                close()
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        strokeIcon("Sparkles") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(14.2f, 9.8f)
                lineTo(21f, 12f)
                lineTo(14.2f, 14.2f)
                lineTo(12f, 21f)
                lineTo(9.8f, 14.2f)
                lineTo(3f, 12f)
                lineTo(9.8f, 9.8f)
                close()
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        strokeIcon("EyeOff") {
            strokePath {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.6f, 10.6f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 13.4f, 13.4f)
                moveTo(9.9f, 5.2f)
                arcTo(9.5f, 9.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19.8f, 15.1f)
                moveTo(6.2f, 6.2f)
                curveTo(4.2f, 7.6f, 2.7f, 9.6f, 2f, 12f)
                curveTo(3.7f, 16.2f, 7.5f, 19f, 12f, 19f)
                curveTo(13.8f, 19f, 15.5f, 18.5f, 16.9f, 17.7f)
            }
        }
    }

    val WifiOff: ImageVector by lazy {
        strokeIcon("WifiOff") {
            strokePath {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(5f, 12.5f)
                arcTo(10f, 10f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.5f, 9.2f)
                moveTo(14.5f, 9.5f)
                arcTo(10f, 10f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 12.5f)
                moveTo(8.5f, 16.1f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.5f, 16.1f)
                moveTo(12f, 19.5f)
                lineTo(12.01f, 19.5f)
            }
        }
    }
}
