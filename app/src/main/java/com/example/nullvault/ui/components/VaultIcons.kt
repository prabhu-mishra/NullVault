package com.example.nullvault.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** One line-icon set, drawn for NullVault on a 24dp grid with a 1.8dp round stroke. */
object VaultIcons {
    val Home = line("M4 11 L12 4.2 L20 11 V18.2 A1.8 1.8 0 0 1 18.2 20 H5.8 A1.8 1.8 0 0 1 4 18.2 Z M9.5 15.6 H14.5")
    val Items = line("M5.8 4 H18.2 A1.8 1.8 0 0 1 20 5.8 V8.4 A1.8 1.8 0 0 1 18.2 10.2 H5.8 A1.8 1.8 0 0 1 4 8.4 V5.8 A1.8 1.8 0 0 1 5.8 4 Z M5.8 13.8 H18.2 A1.8 1.8 0 0 1 20 15.6 V18.2 A1.8 1.8 0 0 1 18.2 20 H5.8 A1.8 1.8 0 0 1 4 18.2 V15.6 A1.8 1.8 0 0 1 5.8 13.8 Z M7.4 7.1 H7.5 M7.4 16.9 H7.5")
    val Sliders = line("M4 8 H12 M18 8 H20 M4 16 H6 M12 16 H20 M12.4 8 A2.8 2.8 0 1 0 18 8 A2.8 2.8 0 1 0 12.4 8 Z M6.2 16 A2.8 2.8 0 1 0 11.8 16 A2.8 2.8 0 1 0 6.2 16 Z")
    val Lock = line("M7 10.5 H17 A2 2 0 0 1 19 12.5 V18 A2 2 0 0 1 17 20 H7 A2 2 0 0 1 5 18 V12.5 A2 2 0 0 1 7 10.5 Z M8 10.5 V8 A4 4 0 0 1 16 8 V10.5 M12 14.4 V16.2")
    val Search = line("M4.5 10.8 A6.3 6.3 0 1 0 17.1 10.8 A6.3 6.3 0 1 0 4.5 10.8 Z M15.4 15.4 L19.6 19.6")
    val Sort = line("M8 5 V19 M4.6 8.4 L8 5 L11.4 8.4 M16 19 V5 M12.6 15.6 L16 19 L19.4 15.6")
    val Layers = line("M12 4.5 L20 9 L12 13.5 L4 9 Z M4.5 12.8 L12 17 L19.5 12.8 M4.5 16.3 L12 20.5 L19.5 16.3")
    val Book = line("M12 7 C10 5.6 7.5 5.2 4.5 5.5 V17.5 C7.5 17.2 10 17.6 12 19 C14 17.6 16.5 17.2 19.5 17.5 V5.5 C16.5 5.2 14 5.6 12 7 Z M12 7 V19")
    val Share = line("M14.8 6.2 A2.4 2.4 0 1 0 19.6 6.2 A2.4 2.4 0 1 0 14.8 6.2 Z M4.4 12 A2.4 2.4 0 1 0 9.2 12 A2.4 2.4 0 1 0 4.4 12 Z M14.8 17.8 A2.4 2.4 0 1 0 19.6 17.8 A2.4 2.4 0 1 0 14.8 17.8 Z M8.9 10.8 L15.1 7.4 M8.9 13.2 L15.1 16.6")
    val Bug = line("M8 10.5 A4 4 0 0 1 16 10.5 V14.5 A4 4 0 0 1 8 14.5 Z M12 11 V18.5 M9.3 7.4 L7.4 5 M14.7 7.4 L16.6 5 M8 12.5 H4.5 M16 12.5 H19.5 M8 9.6 L5 8 M16 9.6 L19 8 M8.4 16 L5.4 18 M15.6 16 L18.6 18")
    val Code = line("M8 7.5 L3.8 12 L8 16.5 M16 7.5 L20.2 12 L16 16.5 M13.6 5.5 L10.4 18.5")
    val Check = line("M5.5 12.5 L10 17 L18.5 7.5")
    val Plus = line("M12 5 V19 M5 12 H19")
    val Close = line("M6.5 6.5 L17.5 17.5 M17.5 6.5 L6.5 17.5")
    val Back = line("M14.5 5.5 L8 12 L14.5 18.5")
    val ChevronDown = line("M6.5 9.5 L12 15 L17.5 9.5")
    val ChevronRight = line("M9.5 6.5 L15 12 L9.5 17.5")
    val Copy = line("M10 8.5 H17.5 A2 2 0 0 1 19.5 10.5 V17.5 A2 2 0 0 1 17.5 19.5 H10.5 A2 2 0 0 1 8.5 17.5 V10 A1.5 1.5 0 0 1 10 8.5 Z M15.5 5.3 A1.8 1.8 0 0 0 14 4.5 H6.5 A2 2 0 0 0 4.5 6.5 V14 A1.8 1.8 0 0 0 5.3 15.5")
    val Eye = line("M3.5 12 C6 7.6 9 6 12 6 C15 6 18 7.6 20.5 12 C18 16.4 15 18 12 18 C9 18 6 16.4 3.5 12 Z M9.4 12 A2.6 2.6 0 1 0 14.6 12 A2.6 2.6 0 1 0 9.4 12 Z")
    val EyeOff = line("M9.5 6.4 A8 8 0 0 1 12 6 C15 6 18 7.6 20.5 12 A15 15 0 0 1 18 15.2 M15.2 17.4 A8.4 8.4 0 0 1 12 18 C9 18 6 16.4 3.5 12 A15 15 0 0 1 6.4 8.5 M5 5 L19 19")
    val Refresh = line("M19 12 A7 7 0 1 1 16.6 6.7 L19 9 M19 4.8 V9 H14.8")
    val Edit = line("M5 19 L5.8 15 L15.8 5 A1.7 1.7 0 0 1 18.2 5 L19 5.8 A1.7 1.7 0 0 1 19 8.2 L9 18.2 Z M13.8 7 L17 10.2")
    val Trash = line("M5 7 H19 M9.5 7 V5.5 A1 1 0 0 1 10.5 4.5 H13.5 A1 1 0 0 1 14.5 5.5 V7 M6.8 7 L7.6 17.7 A2 2 0 0 0 9.6 19.5 H14.4 A2 2 0 0 0 16.4 17.7 L17.2 7 M10.3 11 V15.5 M13.7 11 V15.5")
    val OpenLink = line("M13.5 4.5 H19.5 V10.5 M19.5 4.5 L11.5 12.5 M10 6 H6.5 A2 2 0 0 0 4.5 8 V17.5 A2 2 0 0 0 6.5 19.5 H16 A2 2 0 0 0 18 17.5 V14")
    val Star = line("M12 4.2 L14.4 9.1 L19.8 9.9 L15.9 13.7 L16.8 19.1 L12 16.5 L7.2 19.1 L8.1 13.7 L4.2 9.9 L9.6 9.1 Z")
    val StarFilled = line("M12 4.2 L14.4 9.1 L19.8 9.9 L15.9 13.7 L16.8 19.1 L12 16.5 L7.2 19.1 L8.1 13.7 L4.2 9.9 L9.6 9.1 Z", filled = true)
    val Shield = line("M12 4 L18.5 6.4 V11.5 C18.5 15.6 15.8 18.6 12 20 C8.2 18.6 5.5 15.6 5.5 11.5 V6.4 Z M9.2 11.8 L11.2 13.8 L14.9 10")
    val Timer = line("M5 13 A7 7 0 1 0 19 13 A7 7 0 1 0 5 13 Z M12 9.5 V13 L14.2 14.6 M9.8 3.8 H14.2")
    val Palette = line("M12 4.5 A7.5 7.5 0 1 0 12 19.5 C13.6 19.5 13.7 18.3 13.2 17.4 C12.6 16.2 13.4 15 14.8 15 H16.5 A3 3 0 0 0 19.5 12 A7.5 7.5 0 0 0 12 4.5 Z M8.4 12.4 H8.5 M10 8.8 H10.1 M14 8.8 H14.1")
    val Fill = line("M5.5 7 H18.5 A1.8 1.8 0 0 1 20.3 8.8 V15.2 A1.8 1.8 0 0 1 18.5 17 H5.5 A1.8 1.8 0 0 1 3.7 15.2 V8.8 A1.8 1.8 0 0 1 5.5 7 Z M7.4 12 H7.5 M10.9 12 H11 M14.8 10 V14")
    val Clipboard = line("M9 5.5 H7.5 A2 2 0 0 0 5.5 7.5 V17.5 A2 2 0 0 0 7.5 19.5 H16.5 A2 2 0 0 0 18.5 17.5 V7.5 A2 2 0 0 0 16.5 5.5 H15 M10 4 H14 A1 1 0 0 1 15 5 V6.5 A1 1 0 0 1 14 7.5 H10 A1 1 0 0 1 9 6.5 V5 A1 1 0 0 1 10 4 Z")
    val Folder = line("M4 8 A2 2 0 0 1 6 6 H9.4 L11.6 8.4 H18 A2 2 0 0 1 20 10.4 V16.5 A2 2 0 0 1 18 18.5 H6 A2 2 0 0 1 4 16.5 Z")
    val Key = line("M4.5 15.5 A3.8 3.8 0 1 0 12.1 15.5 A3.8 3.8 0 1 0 4.5 15.5 Z M11 12.8 L19 4.8 M15.6 8.2 L18.2 10.8")
    val Upload = line("M12 15 V5 M8 9 L12 5 L16 9 M5 15.5 V17.5 A2 2 0 0 0 7 19.5 H17 A2 2 0 0 0 19 17.5 V15.5")
    val Download = line("M12 5 V15 M8 11 L12 15 L16 11 M5 15.5 V17.5 A2 2 0 0 0 7 19.5 H17 A2 2 0 0 0 19 17.5 V15.5")
    val Import = line("M4.5 12 H14 M10.5 8.5 L14 12 L10.5 15.5 M13 4.5 H17.5 A2 2 0 0 1 19.5 6.5 V17.5 A2 2 0 0 1 17.5 19.5 H13")
    val Note = line("M7.5 4.5 H13.5 L18.5 9.5 V17.5 A2 2 0 0 1 16.5 19.5 H7.5 A2 2 0 0 1 5.5 17.5 V6.5 A2 2 0 0 1 7.5 4.5 Z M13.5 4.5 V9.5 H18.5 M8.8 13 H15.2 M8.8 16 H13")
    val Card = line("M5.5 6 H18.5 A2 2 0 0 1 20.5 8 V16 A2 2 0 0 1 18.5 18 H5.5 A2 2 0 0 1 3.5 16 V8 A2 2 0 0 1 5.5 6 Z M3.5 10 H20.5 M7 14.5 H10")
    val Wifi = line("M3.8 9.8 A12 12 0 0 1 20.2 9.8 M6.8 13 A7.6 7.6 0 0 1 17.2 13 M9.8 16 A3.2 3.2 0 0 1 14.2 16 M12 18.8 H12.1")
    val Person = line("M8.4 8.2 A3.6 3.6 0 1 0 15.6 8.2 A3.6 3.6 0 1 0 8.4 8.2 Z M5 19.5 C5.6 15.9 8.4 14.4 12 14.4 C15.6 14.4 18.4 15.9 19 19.5")
    val Globe = line("M4.5 12 A7.5 7.5 0 1 0 19.5 12 A7.5 7.5 0 1 0 4.5 12 Z M4.5 12 H19.5 M12 4.5 C14.4 6.6 15.4 9.2 15.4 12 C15.4 14.8 14.4 17.4 12 19.5 C9.6 17.4 8.6 14.8 8.6 12 C8.6 9.2 9.6 6.6 12 4.5 Z")
    val History = line("M5 12 A7 7 0 1 0 7.4 6.7 L5 9 M5 4.8 V9 H9.2 M12 8.5 V12 L14.4 13.6")
    val Spark = line("M12 4 C12.6 9 15 11.4 20 12 C15 12.6 12.6 15 12 20 C11.4 15 9 12.6 4 12 C9 11.4 11.4 9 12 4 Z")
    val Info = line("M4.5 12 A7.5 7.5 0 1 0 19.5 12 A7.5 7.5 0 1 0 4.5 12 Z M12 11.2 V15.6 M12 8.3 V8.4")

    private fun line(path: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
            .build()
}
