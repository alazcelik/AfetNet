package com.afetnet.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * AfetNet's own icons, drawn as SVG-style paths on a 24 x 24 grid.
 * "filled" paths are painted in, "lines" are drawn as rounded strokes.
 */
object AfIcons {
    private const val BUBBLE =
        "M12 3.6c4.97 0 9 3.33 9 7.45s-4.03 7.45-9 7.45c-1.07 0-2.1-.15-3.05-.44L4.4 20.1l1.33-3.82C4.03 14.92 3 13.07 3 11.05 3 6.93 7.03 3.6 12 3.6z"

    val ChatFilled = icon("chat") { fill(BUBBLE) }
    val ChatOutline = icon("chat_o") { line(BUBBLE, 1.8f) }

    /** A node sending radio waves to both sides. */
    val NodesFilled = icon("nodes") {
        fill("M12 9.6a2.4 2.4 0 1 1 0 4.8a2.4 2.4 0 1 1 0-4.8z")
        listOf(
            "M8.2 8.2a5.4 5.4 0 0 0 0 7.6", "M15.8 8.2a5.4 5.4 0 0 1 0 7.6",
            "M5.2 5.2a9.6 9.6 0 0 0 0 13.6", "M18.8 5.2a9.6 9.6 0 0 1 0 13.6",
        ).forEach { line(it, 2.2f) }
    }
    val NodesOutline = icon("nodes_o") {
        fill("M12 10.2a1.8 1.8 0 1 1 0 3.6a1.8 1.8 0 1 1 0-3.6z")
        listOf(
            "M8.2 8.2a5.4 5.4 0 0 0 0 7.6", "M15.8 8.2a5.4 5.4 0 0 1 0 7.6",
            "M5.2 5.2a9.6 9.6 0 0 0 0 13.6", "M18.8 5.2a9.6 9.6 0 0 1 0 13.6",
        ).forEach { line(it, 1.7f) }
    }

    val Sun = icon("sun") {
        line("M12 8a4 4 0 1 1 0 8a4 4 0 1 1 0-8z", 1.8f)
        listOf(
            "M12 2.6v1.9", "M12 19.5v1.9", "M2.6 12h1.9", "M19.5 12h1.9",
            "M5.35 5.35l1.35 1.35", "M17.3 17.3l1.35 1.35", "M5.35 18.65l1.35-1.35", "M17.3 6.7l1.35-1.35",
        ).forEach { line(it, 1.8f) }
    }
    val Moon = icon("moon") { fill("M20.4 14.6A8.6 8.6 0 0 1 9.4 3.6a8.6 8.6 0 1 0 11 11z") }

    /** Pinned chat. */
    val Pin = icon("pin") {
        fill("M14.6 3.2l6.2 6.2-1.6 1.1-1.1-.3-3.2 3.2.3 3.9-1.5 1.5-3.4-3.4-4.9 4.9-1.1.2.2-1.1 4.9-4.9-3.4-3.4 1.5-1.5 3.9.3 3.2-3.2-.3-1.1z")
    }

    /** Transmit power. */
    val Bolt = icon("bolt") { fill("M13.2 2.2L4.6 13.6h6.1L9.8 21.8l8.6-11.4h-6.1l.9-8.2z") }

    /** Radio settings (a mast). */
    val Antenna = icon("antenna") {
        line("M12 10.5V21", 1.9f)
        line("M8.6 21h6.8", 1.9f)
        fill("M12 7.4a1.9 1.9 0 1 1 0 3.8a1.9 1.9 0 1 1 0-3.8z")
        line("M8.4 5.6a5 5 0 0 0 0 7.2", 1.7f)
        line("M15.6 5.6a5 5 0 0 1 0 7.2", 1.7f)
    }

    val ArrowUp = icon("up") { line("M12 19V5", 2f); line("M6.5 10.5L12 5l5.5 5.5", 2f) }
    val ArrowDown = icon("down") { line("M12 5v14", 2f); line("M6.5 13.5L12 19l5.5-5.5", 2f) }

    /** Signal strength (for RSSI / SNR tiles). */
    val Signal = icon("signal") {
        fill("M4 16.5h3v4H4z"); fill("M9 12.5h3v8H9z"); fill("M14 8.5h3v12h-3z"); fill("M19 4h1.6v16.5H19z")
    }

    val Shield = icon("shield") {
        line("M12 3l7.5 3v5.6c0 4.4-3.1 8.2-7.5 9.4-4.4-1.2-7.5-5-7.5-9.4V6L12 3z", 1.8f)
        line("M12 8.2v4.6", 2f)
        fill("M12 15.2a1.1 1.1 0 1 1 0 2.2a1.1 1.1 0 1 1 0-2.2z")
    }

    private class B(val b: ImageVector.Builder) {
        fun fill(d: String) {
            b.addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
        }
        fun line(d: String, width: Float) {
            b.addPath(
                pathData = addPathNodes(d), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
    }

    private fun icon(name: String, draw: B.() -> Unit): ImageVector {
        val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        B(builder).draw()
        return builder.build()
    }
}
