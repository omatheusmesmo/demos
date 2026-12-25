package dev.omatheusmesmo.demo.desktop.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import dev.omatheusmesmo.demo.desktop.JavaProcess
import dev.omatheusmesmo.demo.desktop.Monitor
import dev.omatheusmesmo.demo.desktop.Palette
import dev.omatheusmesmo.demo.desktop.Region
import dev.omatheusmesmo.demo.desktop.Typeface

private const val TOP = 34
private const val CELL = 18
private const val PITCH = 22
private const val WIDTH = Monitor.REGIONS_IN_ROW * PITCH
private const val HEIGHT = TOP + Monitor.REGIONS / Monitor.REGIONS_IN_ROW * PITCH - (PITCH - CELL)

/** Every region of the heap as one square, in the colour of what G1 keeps there. */
@Composable
fun HeapMap(process: JavaProcess, regionRgb: (Int) -> Int) {
    val measurer = rememberTextMeasurer()
    Canvas(Modifier.size(WIDTH.dp, HEIGHT.dp)) {
        val pen = Pen(this, measurer)
        pen.text(Typeface.BOLD, 15.0, Palette.TEXT, "Heap regions", 0f, 14f)
        var right = (WIDTH - (PITCH - CELL)).toFloat()
        for (kind in listOf(Region.FREE, Region.OLD, Region.SURVIVOR, Region.EDEN)) {
            right -= maxOf(22, pen.textRight(Typeface.MONO, 12.0, Palette.TEXT, "${process.count(kind)}", right, 14f)) + 7
            right -= pen.textRight(Typeface.REGULAR, 12.0, Palette.TEXT_DIM, kind.title(), right, 14f) + 17
            pen.box(right, 4f, 11f, 3f, if (kind == Region.FREE) Palette.HAIRLINE else kind.rgb())
            right -= 20
        }
        repeat(Monitor.REGIONS) { region ->
            pen.box(
                (region % Monitor.REGIONS_IN_ROW * PITCH).toFloat(),
                (TOP + region / Monitor.REGIONS_IN_ROW * PITCH).toFloat(),
                CELL.toFloat(), 4.5f, regionRgb(region),
            )
        }
    }
}
