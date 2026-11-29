package dev.ramondantas.habitus.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Cleanroom Tiny Bold–inspired vector icon set for Habitus.
 * All icons share a 24x24 viewport, uniform 2.2f rounded strokes, and ~3f optical padding.
 */
object HabitusIcons {

    val Check: ImageVector by lazy {
        habitusIcon("Check") {
            strokePath {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        habitusIcon("Plus") {
            strokePath {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        habitusIcon("Minus") {
            strokePath {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        habitusIcon("Menu") {
            strokePath {
                moveTo(4.5f, 7f)
                lineTo(19.5f, 7f)
                moveTo(4.5f, 12f)
                lineTo(19.5f, 12f)
                moveTo(4.5f, 17f)
                lineTo(19.5f, 17f)
            }
        }
    }

    val Chart: ImageVector by lazy {
        habitusIcon("Chart") {
            strokePath {
                moveTo(6.5f, 19f)
                lineTo(6.5f, 13f)
                moveTo(12f, 19f)
                lineTo(12f, 5.5f)
                moveTo(17.5f, 19f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        habitusIcon("Timer") {
            strokePath {
                moveTo(10f, 3.2f)
                lineTo(14f, 3.2f)
                circle(12f, 13f, 7f)
                moveTo(12f, 9.5f)
                lineTo(12f, 13f)
                lineTo(14.5f, 14.5f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        habitusIcon("Calendar") {
            strokePath {
                roundedRect(4f, 5.5f, 20f, 20f, 2.5f)
                moveTo(4f, 10f)
                lineTo(20f, 10f)
                moveTo(8.5f, 3.5f)
                lineTo(8.5f, 6.5f)
                moveTo(15.5f, 3.5f)
                lineTo(15.5f, 6.5f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        habitusIcon("ChevronLeft") {
            strokePath {
                moveTo(14.5f, 6f)
                lineTo(8.5f, 12f)
                lineTo(14.5f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        habitusIcon("ChevronRight") {
            strokePath {
                moveTo(9.5f, 6f)
                lineTo(15.5f, 12f)
                lineTo(9.5f, 18f)
            }
        }
    }

    val Journal: ImageVector by lazy {
        habitusIcon("Journal") {
            strokePath {
                roundedRect(5f, 3.5f, 19f, 20.5f, 2.5f)
                moveTo(9f, 3.5f)
                lineTo(9f, 20.5f)
                moveTo(12.5f, 9f)
                lineTo(15.5f, 9f)
                moveTo(12.5f, 13f)
                lineTo(15.5f, 13f)
            }
        }
    }

    val Tasks: ImageVector by lazy {
        habitusIcon("Tasks") {
            strokePath {
                moveTo(4.5f, 8f)
                lineTo(6.2f, 9.7f)
                lineTo(9.2f, 6.3f)
                moveTo(12f, 8f)
                lineTo(19.5f, 8f)
                moveTo(4.5f, 16f)
                lineTo(6.2f, 17.7f)
                lineTo(9.2f, 14.3f)
                moveTo(12f, 16f)
                lineTo(19.5f, 16f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        habitusIcon("Settings") {
            strokePath {
                circle(12f, 12f, 2.8f)
                circle(12f, 12f, 5.8f)
                moveTo(12f, 3.8f)
                lineTo(12f, 5.8f)
                moveTo(12f, 18.2f)
                lineTo(12f, 20.2f)
                moveTo(17f, 9.1f)
                lineTo(19.1f, 7.9f)
                moveTo(17f, 14.9f)
                lineTo(19.1f, 16.1f)
                moveTo(7f, 14.9f)
                lineTo(4.9f, 16.1f)
                moveTo(7f, 9.1f)
                lineTo(4.9f, 7.9f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        habitusIcon("Flame") {
            strokePath {
                moveTo(12f, 20.5f)
                curveTo(7.2f, 20.5f, 5.5f, 16.8f, 6f, 13f)
                curveTo(6.4f, 10f, 9.2f, 8.2f, 12f, 3.5f)
                curveTo(14.5f, 6.5f, 15f, 9f, 14.2f, 11f)
                curveTo(15.8f, 10.2f, 17f, 9f, 17.5f, 7.8f)
                curveTo(18.8f, 10.8f, 18.5f, 15.5f, 16.5f, 18f)
                curveTo(15.2f, 19.6f, 13.7f, 20.5f, 12f, 20.5f)
                close()
            }
        }
    }

    val Skip: ImageVector by lazy {
        habitusIcon("Skip") {
            strokePath {
                moveTo(5.5f, 6.5f)
                lineTo(14f, 12f)
                lineTo(5.5f, 17.5f)
                close()
                moveTo(18f, 6.5f)
                lineTo(18f, 17.5f)
            }
        }
    }

    val Block: ImageVector by lazy {
        habitusIcon("Block") {
            strokePath {
                circle(12f, 12f, 8f)
                moveTo(6.4f, 6.4f)
                lineTo(17.6f, 17.6f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        habitusIcon("Edit") {
            strokePath {
                moveTo(15.5f, 4.5f)
                lineTo(19.5f, 8.5f)
                lineTo(8.5f, 19.5f)
                lineTo(4.5f, 19.5f)
                lineTo(4.5f, 15.5f)
                close()
                moveTo(13.5f, 6.5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        habitusIcon("Trash") {
            strokePath {
                moveTo(4.5f, 6.5f)
                lineTo(19.5f, 6.5f)
                moveTo(9.5f, 6.5f)
                lineTo(9.5f, 4.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.5f, 3.5f)
                lineTo(13.5f, 3.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.5f, 4.5f)
                lineTo(14.5f, 6.5f)
                moveTo(6.5f, 6.5f)
                lineTo(7.3f, 18.5f)
                arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.1f, 20f)
                lineTo(14.9f, 20f)
                arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.7f, 18.5f)
                lineTo(17.5f, 6.5f)
                moveTo(10.2f, 10.5f)
                lineTo(10.2f, 16f)
                moveTo(13.8f, 10.5f)
                lineTo(13.8f, 16f)
            }
        }
    }

    val MoreHoriz: ImageVector by lazy {
        habitusIcon("MoreHoriz") {
            fillPath {
                circle(6f, 12f, 1.5f)
                circle(12f, 12f, 1.5f)
                circle(18f, 12f, 1.5f)
            }
        }
    }

    val Hash: ImageVector by lazy {
        habitusIcon("Hash") {
            strokePath {
                moveTo(5f, 9f)
                lineTo(19f, 9f)
                moveTo(5f, 15f)
                lineTo(19f, 15f)
                moveTo(9.5f, 4.5f)
                lineTo(8f, 19.5f)
                moveTo(16f, 4.5f)
                lineTo(14.5f, 19.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        habitusIcon("Lock") {
            strokePath {
                roundedRect(5f, 10.5f, 19f, 20f, 2.5f)
                moveTo(8f, 10.5f)
                lineTo(8f, 7.5f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 7.5f)
                lineTo(16f, 10.5f)
            }
            fillPath {
                circle(12f, 15.2f, 1.3f)
            }
        }
    }

    val Sync: ImageVector by lazy {
        habitusIcon("Sync") {
            strokePath {
                moveTo(5.5f, 9.4f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.5f, 9.4f)
                moveTo(15.5f, 9.6f)
                lineTo(18.5f, 9.4f)
                lineTo(18.7f, 6.4f)
                moveTo(18.5f, 14.6f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 14.6f)
                moveTo(8.5f, 14.4f)
                lineTo(5.5f, 14.6f)
                lineTo(5.3f, 17.6f)
            }
        }
    }

    val Search: ImageVector by lazy {
        habitusIcon("Search") {
            strokePath {
                circle(10.5f, 10.5f, 6f)
                moveTo(14.8f, 14.8f)
                lineTo(19.5f, 19.5f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        habitusIcon("Bell") {
            strokePath {
                moveTo(4.5f, 16.5f)
                lineTo(6f, 14.5f)
                lineTo(6f, 10f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 10f)
                lineTo(18f, 14.5f)
                lineTo(19.5f, 16.5f)
                close()
                moveTo(10.5f, 19.5f)
                lineTo(13.5f, 19.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        habitusIcon("Close") {
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Play: ImageVector by lazy {
        habitusIcon("Play") {
            strokePath {
                moveTo(7f, 5.5f)
                lineTo(18.5f, 12f)
                lineTo(7f, 18.5f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        habitusIcon("Pause") {
            strokePath {
                moveTo(8.5f, 6f)
                lineTo(8.5f, 18f)
                moveTo(15.5f, 6f)
                lineTo(15.5f, 18f)
            }
        }
    }

    val Stop: ImageVector by lazy {
        habitusIcon("Stop") {
            strokePath {
                roundedRect(6f, 6f, 18f, 18f, 2f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        habitusIcon("Refresh") {
            strokePath {
                moveTo(19f, 12f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17f, 7.1f)
                moveTo(13.5f, 7.5f)
                lineTo(17.2f, 7.3f)
                lineTo(17.4f, 3.6f)
            }
        }
    }
}

private inline fun habitusIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply(block).build()

private inline fun ImageVector.Builder.strokePath(
    block: PathBuilder.() -> Unit
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2.2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    )
}

private inline fun ImageVector.Builder.fillPath(
    block: PathBuilder.() -> Unit
) {
    path(
        fill = SolidColor(Color.Black),
        stroke = null,
        pathBuilder = block
    )
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx, cy - r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx, cy + r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx, cy - r)
    close()
}

private fun PathBuilder.roundedRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float
) {
    moveTo(left + radius, top)
    lineTo(right - radius, top)
    arcTo(radius, radius, 0f, isMoreThanHalf = false, isPositiveArc = true, right, top + radius)
    lineTo(right, bottom - radius)
    arcTo(radius, radius, 0f, isMoreThanHalf = false, isPositiveArc = true, right - radius, bottom)
    lineTo(left + radius, bottom)
    arcTo(radius, radius, 0f, isMoreThanHalf = false, isPositiveArc = true, left, bottom - radius)
    lineTo(left, top + radius)
    arcTo(radius, radius, 0f, isMoreThanHalf = false, isPositiveArc = true, left + radius, top)
    close()
}
