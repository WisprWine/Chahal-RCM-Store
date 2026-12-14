package com.ledgerops.counter.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom SF-Symbols-inspired vector icon set drawn on a crisp 24x24 grid.
 * Zero stock Material icons dependency.
 */
object AppIcons {
    private val strokeBrush = SolidColor(Color.Black)

    val Search: ImageVector by lazy {
        icon("Search") {
            path(stroke = strokeBrush, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(11f, 4f)
                arcToRelative(7f, 7f, 0f, true, true, 0f, 14f)
                arcToRelative(7f, 7f, 0f, true, true, 0f, -14f)
                moveTo(20.5f, 20.5f)
                lineTo(16.2f, 16.2f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(stroke = strokeBrush, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8.8f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, 6.4f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, -6.4f)
                moveTo(19.4f, 15f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 0.33f, 1.82f)
                lineToRelative(0.06f, 0.06f)
                arcToRelative(2f, 2f, 0f, false, true, -2.83f, 2.83f)
                lineToRelative(-0.06f, -0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.82f, -0.33f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1f, 1.51f)
                verticalLineTo(21f)
                arcToRelative(2f, 2f, 0f, false, true, -4f, 0f)
                verticalLineToRelative(-0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.08f, -1.51f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.82f, 0.33f)
                lineToRelative(-0.06f, 0.06f)
                arcToRelative(2f, 2f, 0f, false, true, -2.83f, -2.83f)
                lineToRelative(0.06f, -0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 0.33f, -1.82f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.51f, -1f)
                horizontalLineTo(3f)
                arcToRelative(2f, 2f, 0f, false, true, 0f, -4f)
                horizontalLineToRelative(0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.51f, -1.08f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -0.33f, -1.82f)
                lineToRelative(-0.06f, -0.06f)
                arcToRelative(2f, 2f, 0f, false, true, 2.83f, -2.83f)
                lineToRelative(0.06f, 0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.82f, 0.33f)
                horizontalLineToRelative(0.08f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1f, -1.51f)
                verticalLineTo(3f)
                arcToRelative(2f, 2f, 0f, false, true, 4f, 0f)
                verticalLineToRelative(0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1f, 1.51f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.82f, -0.33f)
                lineToRelative(0.06f, -0.06f)
                arcToRelative(2f, 2f, 0f, false, true, 2.83f, 2.83f)
                lineToRelative(-0.06f, 0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -0.33f, 1.82f)
                verticalLineToRelative(0.08f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.51f, 1f)
                horizontalLineTo(21f)
                arcToRelative(2f, 2f, 0f, false, true, 0f, 4f)
                horizontalLineToRelative(-0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.51f, 1f)
                close()
            }
        }
    }

    val Undo: ImageVector by lazy {
        icon("Undo") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f); verticalLineTo(13f); horizontalLineTo(9f)
                moveTo(21f, 17f); curveTo(21f, 12f, 17f, 8f, 12f, 8f); curveTo(9.3f, 8f, 6.9f, 9.1f, 5.2f, 11f); lineTo(3f, 13f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        icon("Sliders") {
            path(stroke = strokeBrush, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f); horizontalLineTo(7f)
                moveTo(11.5f, 7f); horizontalLineTo(20f)
                moveTo(4f, 17f); horizontalLineTo(12.5f)
                moveTo(17f, 17f); horizontalLineTo(20f)
            }
            path(stroke = strokeBrush, strokeLineWidth = 2.0f) {
                moveTo(9.2f, 4.8f); arcToRelative(2.2f, 2.2f, 0f, true, true, 0f, 4.4f); arcToRelative(2.2f, 2.2f, 0f, true, true, 0f, -4.4f)
                moveTo(14.8f, 14.8f); arcToRelative(2.2f, 2.2f, 0f, true, true, 0f, 4.4f); arcToRelative(2.2f, 2.2f, 0f, true, true, 0f, -4.4f)
            }
        }
    }

    val CounterGrid: ImageVector by lazy {
        icon("CounterGrid") {
            path(stroke = strokeBrush, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 3f); horizontalLineTo(9f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f); verticalLineTo(9f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f); horizontalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f); verticalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                moveTo(15f, 3f); horizontalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f); verticalLineTo(9f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f); horizontalLineTo(15f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f); verticalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                moveTo(4.5f, 13.5f); horizontalLineTo(9f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f); verticalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f); horizontalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f); verticalLineTo(15f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                moveTo(15f, 13.5f); horizontalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f); verticalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f); horizontalLineTo(15f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f); verticalLineTo(15f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
            }
        }
    }

    val Camera: ImageVector by lazy {
        icon("Camera") {
            path(stroke = strokeBrush, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 18.5f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(4f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(8.5f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); horizontalLineTo(7.5f); lineTo(9.5f, 4f); horizontalLineTo(14.5f); lineTo(16.5f, 6.5f); horizontalLineTo(20f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); close()
                moveTo(12f, 9.5f); arcToRelative(3.8f, 3.8f, 0f, true, true, 0f, 7.6f); arcToRelative(3.8f, 3.8f, 0f, true, true, 0f, -7.6f)
            }
        }
    }

    val Receipt: ImageVector by lazy {
        icon("Receipt") {
            path(stroke = strokeBrush, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 3f); horizontalLineTo(19f); verticalLineTo(21f); lineTo(16.5f, 19.3f); lineTo(14f, 21f); lineTo(12f, 19.3f); lineTo(10f, 21f); lineTo(7.5f, 19.3f); lineTo(5f, 21f); close()
                moveTo(8.5f, 8.5f); horizontalLineTo(15.5f)
                moveTo(8.5f, 13f); horizontalLineTo(13.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            path(stroke = strokeBrush, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); horizontalLineTo(19f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(19f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(13f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(7.5f, 11f); verticalLineTo(7.5f); arcToRelative(4.5f, 4.5f, 0f, false, true, 9f, 0f); verticalLineTo(11f)
            }
        }
    }

    val Fingerprint: ImageVector by lazy {
        icon("Fingerprint") {
            path(stroke = strokeBrush, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 10f); curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f); curveTo(10f, 13.02f, 9.9f, 14.51f, 9.74f, 16f)
                moveTo(14f, 13.12f); curveTo(14f, 15.5f, 14f, 19.5f, 13f, 22f)
                moveTo(17.29f, 21.02f); curveTo(17.41f, 20.42f, 17.72f, 18.72f, 17.79f, 18f)
                moveTo(2.5f, 12f); curveTo(2.5f, 6.75f, 6.75f, 2.5f, 12f, 2.5f); curveTo(15.2f, 2.5f, 18.04f, 4.1f, 19.75f, 6.55f)
                moveTo(5f, 19.5f); curveTo(5.5f, 18f, 6f, 15f, 6f, 12f); curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f); curveTo(15.31f, 6f, 18f, 8.69f, 18f, 12f); verticalLineTo(14f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(stroke = strokeBrush, strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 12.5f); lineTo(9.5f, 17.5f); lineTo(19.5f, 6.5f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        icon("ArrowRight") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12f); horizontalLineTo(19f)
                moveTo(12.5f, 5.5f); lineTo(19f, 12f); lineTo(12.5f, 18.5f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        icon("ChevronUp") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            path(stroke = strokeBrush, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        icon("Minus") {
            path(stroke = strokeBrush, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(stroke = strokeBrush, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Droplet: ImageVector by lazy {
        icon("Droplet") {
            path(stroke = strokeBrush, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.8f)
                curveTo(12f, 2.8f, 5.5f, 10.2f, 5.5f, 14.6f)
                arcToRelative(6.5f, 6.5f, 0f, false, false, 13f, 0f)
                curveTo(18.5f, 10.2f, 12f, 2.8f, 12f, 2.8f)
                close()
            }
        }
    }

    val Hold: ImageVector by lazy {
        icon("Hold") {
            path(stroke = strokeBrush, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(9f, 5.5f); verticalLineTo(18.5f)
                moveTo(15f, 5.5f); verticalLineTo(18.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            path(stroke = strokeBrush, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6.5f); horizontalLineTo(20f)
                moveTo(9.5f, 6.5f); verticalLineTo(4.5f); arcToRelative(1f, 1f, 0f, false, true, 1f, -1f); horizontalLineTo(13.5f); arcToRelative(1f, 1f, 0f, false, true, 1f, 1f); verticalLineTo(6.5f)
                moveTo(6.5f, 6.5f); lineTo(7.4f, 19f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, 1.4f); horizontalLineTo(15.1f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, -1.4f); lineTo(17.5f, 6.5f)
            }
        }
    }

    private inline fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
}
