package com.mebudget.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Crisp, sharp-edged 24dp vector icon set for meBudget.
 * Keeps APK footprint tiny by avoiding material-icons-extended completely.
 */
object MeBudgetIcons {

    private fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.sPath(
        strokeWidth: Float = 1.85f,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Square,
            strokeLineJoin = StrokeJoin.Miter,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block
        )
    }

    val Add: ImageVector by lazy {
        strokeIcon("Add") {
            sPath(strokeWidth = 2.1f) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokeIcon("ArrowBack") {
            sPath(strokeWidth = 2f) {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            sPath(strokeWidth = 2.1f) {
                moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            sPath(strokeWidth = 2f) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            sPath(strokeWidth = 1.9f) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            sPath(strokeWidth = 1.9f) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("Calendar") {
            sPath {
                moveTo(3.5f, 6f); lineTo(20.5f, 6f); lineTo(20.5f, 20f); lineTo(3.5f, 20f); close()
                moveTo(3.5f, 10.5f); lineTo(20.5f, 10.5f)
                moveTo(8f, 3.5f); lineTo(8f, 7f)
                moveTo(16f, 3.5f); lineTo(16f, 7f)
            }
        }
    }

    val Contrast: ImageVector by lazy {
        strokeIcon("Contrast") {
            sPath {
                moveTo(12f, 3.5f); curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 3.5f); lineTo(12f, 20.5f)
                moveTo(12f, 8f); lineTo(16.5f, 8f)
                moveTo(12f, 12f); lineTo(19f, 12f)
                moveTo(12f, 16f); lineTo(16.5f, 16f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("Globe") {
            sPath {
                moveTo(12f, 3.5f); curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(3.8f, 12f); lineTo(20.2f, 12f)
                moveTo(12f, 3.5f); curveTo(8.8f, 7f, 8.8f, 17f, 12f, 20.5f)
                moveTo(12f, 3.5f); curveTo(15.2f, 7f, 15.2f, 17f, 12f, 20.5f)
            }
        }
    }

    val EditNote: ImageVector by lazy {
        strokeIcon("EditNote") {
            sPath {
                moveTo(4f, 6f); lineTo(15f, 6f)
                moveTo(4f, 10.5f); lineTo(15f, 10.5f)
                moveTo(4f, 15f); lineTo(10f, 15f)
                moveTo(13f, 18f); lineTo(14f, 14.5f); lineTo(19.5f, 9f); lineTo(21.5f, 11f)
                lineTo(16f, 16.5f); close()
            }
        }
    }

    val PieChart: ImageVector by lazy {
        strokeIcon("PieChart") {
            sPath {
                moveTo(11f, 4f); lineTo(11f, 13f); lineTo(20f, 13f)
                moveTo(11f, 4f); curveTo(6.5f, 4f, 3f, 7.6f, 3f, 12f)
                curveTo(3f, 16.4f, 6.6f, 20f, 11f, 20f)
                curveTo(15.4f, 20f, 19f, 17f, 19.8f, 13f)
                moveTo(14f, 3.5f); lineTo(14f, 10f); lineTo(20.5f, 10f)
                curveTo(20f, 6.5f, 17.5f, 4f, 14f, 3.5f); close()
            }
        }
    }

    val Tune: ImageVector by lazy {
        strokeIcon("Tune") {
            sPath {
                moveTo(4f, 7f); lineTo(10f, 7f)
                moveTo(14f, 7f); lineTo(20f, 7f)
                moveTo(10f, 4.5f); lineTo(14f, 4.5f); lineTo(14f, 9.5f); lineTo(10f, 9.5f); close()
                moveTo(4f, 17f); lineTo(12f, 17f)
                moveTo(16f, 17f); lineTo(20f, 17f)
                moveTo(12f, 14.5f); lineTo(16f, 14.5f); lineTo(16f, 19.5f); lineTo(12f, 19.5f); close()
            }
        }
    }

    val Mic: ImageVector by lazy {
        strokeIcon("Mic") {
            sPath {
                moveTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 12f); lineTo(9f, 12f); close()
                moveTo(6f, 10f); lineTo(6f, 12f); curveTo(6f, 15.3f, 8.7f, 17f, 12f, 17f)
                curveTo(15.3f, 17f, 18f, 15.3f, 18f, 12f); lineTo(18f, 10f)
                moveTo(12f, 17f); lineTo(12f, 20.5f)
                moveTo(8.5f, 20.5f); lineTo(15.5f, 20.5f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            sPath {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
                moveTo(5f, 19f); lineTo(19f, 19f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            sPath {
                moveTo(12f, 15f); lineTo(12f, 4f)
                moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f)
                moveTo(5f, 19f); lineTo(19f, 19f)
            }
        }
    }

    val CurrencyExchange: ImageVector by lazy {
        strokeIcon("CurrencyExchange") {
            sPath {
                moveTo(4f, 9f); lineTo(19f, 9f)
                moveTo(15f, 5f); lineTo(19f, 9f); lineTo(15f, 13f)
                moveTo(20f, 15f); lineTo(5f, 15f)
                moveTo(9f, 11f); lineTo(5f, 15f); lineTo(9f, 19f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        strokeIcon("Delete") {
            sPath {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
                moveTo(9f, 6.5f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 6.5f)
                moveTo(6.5f, 6.5f); lineTo(7.5f, 20f); lineTo(16.5f, 20f); lineTo(17.5f, 6.5f)
                moveTo(10.5f, 10f); lineTo(10.5f, 16.5f)
                moveTo(13.5f, 10f); lineTo(13.5f, 16.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("Lock") {
            sPath {
                moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 20f); lineTo(5f, 20f); close()
                moveTo(8f, 11f); lineTo(8f, 7.5f); curveTo(8f, 5f, 16f, 5f, 16f, 7.5f)
                lineTo(16f, 11f)
                moveTo(12f, 14.5f); lineTo(12f, 16.5f)
            }
        }
    }

    val School: ImageVector by lazy {
        strokeIcon("School") {
            sPath {
                moveTo(2.5f, 9.5f); lineTo(12f, 5f); lineTo(21.5f, 9.5f); lineTo(12f, 14f); close()
                moveTo(6.5f, 11.5f); lineTo(6.5f, 17f); lineTo(12f, 19.5f); lineTo(17.5f, 17f)
                lineTo(17.5f, 11.5f)
                moveTo(21.5f, 9.5f); lineTo(21.5f, 15.5f)
            }
        }
    }

    val GasStation: ImageVector by lazy {
        strokeIcon("GasStation") {
            sPath {
                moveTo(4.5f, 4.5f); lineTo(13.5f, 4.5f); lineTo(13.5f, 20f); lineTo(4.5f, 20f); close()
                moveTo(6.5f, 7f); lineTo(11.5f, 7f); lineTo(11.5f, 11f); lineTo(6.5f, 11f); close()
                moveTo(13.5f, 9f); lineTo(16.5f, 9f); lineTo(18f, 11f); lineTo(18f, 17f)
                curveTo(18f, 18.2f, 16f, 18.2f, 16f, 17f); lineTo(16f, 12.5f)
                moveTo(3f, 20f); lineTo(15f, 20f)
            }
        }
    }

    val Sports: ImageVector by lazy {
        strokeIcon("Sports") {
            sPath {
                moveTo(12f, 3.5f); curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 8f); lineTo(15.5f, 10.6f); lineTo(14.2f, 14.8f)
                lineTo(9.8f, 14.8f); lineTo(8.5f, 10.6f); close()
                moveTo(12f, 3.5f); lineTo(12f, 8f)
                moveTo(15.5f, 10.6f); lineTo(19.8f, 9.2f)
                moveTo(8.5f, 10.6f); lineTo(4.2f, 9.2f)
            }
        }
    }

    val Coffee: ImageVector by lazy {
        strokeIcon("Coffee") {
            sPath {
                moveTo(4.5f, 8.5f); lineTo(16.5f, 8.5f); lineTo(15.5f, 18f); lineTo(5.5f, 18f); close()
                moveTo(16.5f, 10f); lineTo(19.5f, 10f); lineTo(19.5f, 14f); lineTo(16f, 14f)
                moveTo(3.5f, 20.5f); lineTo(17.5f, 20.5f)
                moveTo(8.5f, 4f); lineTo(8.5f, 6.2f)
                moveTo(12.5f, 4f); lineTo(12.5f, 6.2f)
            }
        }
    }

    val Payments: ImageVector by lazy {
        strokeIcon("Payments") {
            sPath {
                moveTo(3.5f, 6.5f); lineTo(20.5f, 6.5f); lineTo(20.5f, 17.5f); lineTo(3.5f, 17.5f); close()
                moveTo(12f, 9.5f); lineTo(14.5f, 12f); lineTo(12f, 14.5f); lineTo(9.5f, 12f); close()
                moveTo(6.5f, 12f); lineTo(7f, 12f)
                moveTo(17f, 12f); lineTo(17.5f, 12f)
            }
        }
    }

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            sPath {
                moveTo(3.5f, 11f); lineTo(12f, 4f); lineTo(20.5f, 11f)
                moveTo(5.5f, 10.5f); lineTo(5.5f, 20f); lineTo(18.5f, 20f); lineTo(18.5f, 10.5f)
                moveTo(9.5f, 20f); lineTo(9.5f, 14f); lineTo(14.5f, 14f); lineTo(14.5f, 20f)
            }
        }
    }

    val Work: ImageVector by lazy {
        strokeIcon("Work") {
            sPath {
                moveTo(3.5f, 7.5f); lineTo(20.5f, 7.5f); lineTo(20.5f, 19.5f); lineTo(3.5f, 19.5f); close()
                moveTo(8.5f, 7.5f); lineTo(8.5f, 4.5f); lineTo(15.5f, 4.5f); lineTo(15.5f, 7.5f)
                moveTo(3.5f, 12.5f); lineTo(20.5f, 12.5f)
            }
        }
    }

    val Health: ImageVector by lazy {
        strokeIcon("Health") {
            sPath {
                moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 20f); lineTo(4f, 20f); close()
                moveTo(12f, 8f); lineTo(12f, 16f)
                moveTo(8f, 12f); lineTo(16f, 12f)
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        strokeIcon("ShoppingBag") {
            sPath {
                moveTo(5f, 8f); lineTo(19f, 8f); lineTo(20f, 20f); lineTo(4f, 20f); close()
                moveTo(8.5f, 8f); lineTo(8.5f, 6f); curveTo(8.5f, 3.8f, 15.5f, 3.8f, 15.5f, 6f)
                lineTo(15.5f, 8f)
            }
        }
    }

    val Handshake: ImageVector by lazy {
        strokeIcon("Handshake") {
            sPath {
                moveTo(3f, 8.5f); lineTo(8f, 8.5f); lineTo(11f, 11.5f); lineTo(14.5f, 8.5f)
                lineTo(21f, 8.5f)
                moveTo(3f, 15.5f); lineTo(6.5f, 15.5f); lineTo(10f, 19f); lineTo(14f, 15.5f)
                lineTo(17.5f, 15.5f); lineTo(21f, 12f)
                moveTo(7.5f, 12f); lineTo(10.5f, 15f); lineTo(15.5f, 10.5f)
            }
        }
    }

    val Receipt: ImageVector by lazy {
        strokeIcon("Receipt") {
            sPath {
                moveTo(5.5f, 3.5f); lineTo(18.5f, 3.5f); lineTo(18.5f, 20.5f)
                lineTo(16f, 18.5f); lineTo(14f, 20.5f); lineTo(12f, 18.5f)
                lineTo(10f, 20.5f); lineTo(8f, 18.5f); lineTo(5.5f, 20.5f); close()
                moveTo(8.5f, 8.5f); lineTo(15.5f, 8.5f)
                moveTo(8.5f, 12.5f); lineTo(13.5f, 12.5f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            sPath {
                moveTo(12f, 3f); lineTo(19.5f, 6f); lineTo(19.5f, 11.5f)
                curveTo(19.5f, 16f, 16.2f, 19.3f, 12f, 21f)
                curveTo(7.8f, 19.3f, 4.5f, 16f, 4.5f, 11.5f)
                lineTo(4.5f, 6f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15.2f, 9.8f)
            }
        }
    }

    val Mail: ImageVector by lazy {
        strokeIcon("Mail") {
            sPath {
                moveTo(3.5f, 6f); lineTo(20.5f, 6f); lineTo(20.5f, 18f); lineTo(3.5f, 18f); close()
                moveTo(3.5f, 7f); lineTo(12f, 13f); lineTo(20.5f, 7f)
            }
        }
    }

    fun categoryIconFor(categoryName: String?): ImageVector {
        val key = categoryName.orEmpty().lowercase()
        return when {
            key.contains("loan") || key.contains("lend") || key.contains("udhar") -> Handshake
            key.contains("uni") || key.contains("school") || key.contains("college") ||
                key.contains("study") || key.contains("tuition") -> School
            key.contains("travel") || key.contains("petrol") || key.contains("fuel") ||
                key.contains("gas") || key.contains("commut") || key.contains("bike") ||
                key.contains("car") -> GasStation
            key.contains("sport") || key.contains("foot") || key.contains("cricket") ||
                key.contains("gym") || key.contains("turf") -> Sports
            key.contains("work") || key.contains("office") || key.contains("job") -> Work
            key.contains("home") || key.contains("bill") || key.contains("rent") ||
                key.contains("house") -> Home
            key.contains("health") || key.contains("pharm") || key.contains("med") ||
                key.contains("clinic") -> Health
            key.contains("shop") || key.contains("cloth") || key.contains("personal") ||
                key.contains("grocer") || key.contains("mart") -> ShoppingBag
            key.contains("leisure") || key.contains("food") || key.contains("dining") ||
                key.contains("coffee") || key.contains("cafe") || key.contains("snack") ||
                key.contains("outing") -> Coffee
            key.contains("allow") || key.contains("income") || key.contains("salary") -> Payments
            else -> Receipt
        }
    }
}
