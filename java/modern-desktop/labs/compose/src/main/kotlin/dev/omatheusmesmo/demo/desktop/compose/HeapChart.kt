package dev.omatheusmesmo.demo.desktop.compose

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.rememberTextMeasurer
import dev.omatheusmesmo.demo.desktop.JavaProcess
import dev.omatheusmesmo.demo.desktop.Monitor
import dev.omatheusmesmo.demo.desktop.Palette
import dev.omatheusmesmo.demo.desktop.Typeface
import kotlin.math.floor

private const val TOP = 92f
private const val BOTTOM = 26f
private const val RIGHT = 52f

/** The memory of the last minute, with a mark where the garbage collector ran. */
@Composable
fun HeapChart(process: JavaProcess, samplesToSlide: () -> Double, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val pen = Pen(this, measurer)
        readings(pen, process)
        scale(pen, process.ceilingMb())
        memory(pen, process, samplesToSlide())
    }
}

private fun DrawScope.readings(pen: Pen, process: JavaProcess) {
    val end = pen.text(Typeface.BOLD, 46.0, Palette.TEXT, "${process.memoryMb()} MB", 0f, 42f)
    pen.text(Typeface.REGULAR, 14.0, Palette.TEXT_DIM, "of a ${process.heapMb()} MB heap", end + 14f, 42f)
    listOf(
        "Last pause" to "${process.lastPauseMs()} ms",
        "Threads" to "${process.threads()}",
        "CPU" to "${process.cpuPercent()} %",
    ).forEachIndexed { fromRight, (title, value) ->
        val right = size.width - fromRight * 104
        pen.textRight(Typeface.REGULAR, 12.0, Palette.TEXT_DIM, title, right, 16f)
        pen.textRight(Typeface.MONO, 17.0, Palette.TEXT, value, right, 42f)
    }
}

private fun DrawScope.scale(pen: Pen, ceiling: Int) {
    for (value in listOf(0, ceiling / 2, ceiling)) {
        val y = floor(plotY(value, ceiling)) + 0.5f
        drawLine(color(Palette.HAIRLINE, 0.55), Offset(0f, y), Offset(plotWidth, y))
        pen.textRight(Typeface.MONO, 11.0, Palette.TEXT_DIM, "$value", size.width, y + 4)
    }
    pen.text(Typeface.REGULAR, 12.0, Palette.TEXT_DIM, "60 seconds ago", 0f, size.height - 4)
    pen.textRight(Typeface.REGULAR, 12.0, Palette.TEXT_DIM, "now", plotWidth, size.height - 4)
}

private fun DrawScope.memory(pen: Pen, process: JavaProcess, samplesToSlide: Double) {
    val ceiling = process.ceilingMb()
    val step = plotWidth / (Monitor.HISTORY - 1)
    val slide = (samplesToSlide * step).toFloat()
    val floor = plotY(0, ceiling)
    val points = process.history().mapIndexed { i, memory -> Offset(i * step + slide, plotY(memory, ceiling)) }
    val line = Path().apply {
        moveTo(slide - step, points.first().y)
        points.forEach { lineTo(it.x, it.y) }
    }
    val area = Path().apply {
        addPath(line)
        lineTo(plotWidth + slide, floor)
        lineTo(slide - step, floor)
    }
    clipRect(right = plotWidth) {
        drawPath(area, Brush.verticalGradient(listOf(color(Palette.MINT, 0.38), color(Palette.MINT, 0.02)), TOP, floor))
        drawPath(line, color(Palette.MINT), style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEachIndexed { i, point ->
            if (process.freedMb(i) > 0) {
                drawCircle(color(Palette.ROSE), 3.5f, point)
                pen.text(Typeface.MONO, 11.0, Palette.ROSE, "-${process.freedMb(i)}", point.x - 8, point.y + 18)
            }
        }
    }
    val now = Offset(plotWidth, points.last().y)
    drawCircle(color(Palette.MINT, 0.25), 9f, now)
    drawCircle(color(Palette.MINT), 4.5f, now)
}

private val DrawScope.plotWidth get() = size.width - RIGHT

private fun DrawScope.plotY(memory: Int, ceiling: Int) = TOP + (size.height - TOP - BOTTOM) * (1 - memory / ceiling.toFloat())
