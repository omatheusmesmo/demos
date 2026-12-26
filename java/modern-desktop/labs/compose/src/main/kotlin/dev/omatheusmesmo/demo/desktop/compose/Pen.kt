package dev.omatheusmesmo.demo.desktop.compose

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp
import dev.omatheusmesmo.demo.desktop.Typeface

private val families = Typeface.entries.associateWith { FontFamily(Font(it.family(), it.bytes())) }

fun color(rgb: Int, alpha: Double = 1.0) = Color(rgb).copy(alpha = alpha.toFloat())

fun font(typeface: Typeface, size: Double, rgb: Int) =
    TextStyle(fontFamily = families[typeface], fontSize = size.sp, color = color(rgb))

/** Text over a canvas of Compose, placed by its baseline. */
class Pen(private val scope: DrawScope, private val measurer: TextMeasurer) {

    fun text(typeface: Typeface, size: Double, rgb: Int, text: String, x: Float, baseline: Float) = with(scope) {
        val layout = measurer.measure(text, font(typeface, size, rgb))
        drawText(layout, topLeft = Offset(x, baseline - layout.firstBaseline))
        layout.size.width
    }

    fun textRight(typeface: Typeface, size: Double, rgb: Int, text: String, right: Float, baseline: Float): Int {
        val width = measurer.measure(text, font(typeface, size, rgb)).size.width
        return text(typeface, size, rgb, text, right - width, baseline)
    }

    fun box(x: Float, y: Float, side: Float, radius: Float, rgb: Int) =
        scope.drawRoundRect(color(rgb), Offset(x, y), Size(side, side), CornerRadius(radius))
}
