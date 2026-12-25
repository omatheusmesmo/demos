package dev.omatheusmesmo.demo.desktop.qt;

import dev.omatheusmesmo.demo.desktop.Typeface;
import io.qt.core.QPointF;
import io.qt.core.QRectF;
import io.qt.core.Qt;
import io.qt.gui.QBrush;
import io.qt.gui.QColor;
import io.qt.gui.QFont;
import io.qt.gui.QFontDatabase;
import io.qt.gui.QFontMetricsF;
import io.qt.gui.QLinearGradient;
import io.qt.gui.QPainter;
import io.qt.gui.QPen;
import io.qt.gui.QPolygonF;

/** Text and shapes over a painter of Qt. */
record Pen(QPainter painter) {

    Pen {
        painter.setRenderHint(QPainter.RenderHint.Antialiasing);
    }

    /** After this, style sheets and painters can ask for the fonts by name. */
    static void loadFonts() {
        for (Typeface typeface : Typeface.values()) {
            QFontDatabase.addApplicationFontFromData(typeface.bytes());
        }
    }

    void text(Typeface typeface, double size, int rgb, String text, double x, double baseline) {
        painter.setFont(font(typeface, size));
        painter.setPen(color(rgb, 1));
        painter.drawText(new QPointF(x, baseline), text);
    }

    void textRight(Typeface typeface, double size, int rgb, String text, double right, double baseline) {
        text(typeface, size, rgb, text, right - width(typeface, size, text), baseline);
    }

    double width(Typeface typeface, double size, String text) {
        return new QFontMetricsF(font(typeface, size)).horizontalAdvance(text);
    }

    void box(double x, double y, double width, double height, double radius, int rgb, double alpha) {
        painter.setPen(Qt.PenStyle.NoPen);
        painter.setBrush(color(rgb, alpha));
        painter.drawRoundedRect(new QRectF(x, y, width, height), radius, radius);
    }

    void dot(double x, double y, double radius, int rgb, double alpha) {
        painter.setPen(Qt.PenStyle.NoPen);
        painter.setBrush(color(rgb, alpha));
        painter.drawEllipse(new QPointF(x, y), radius, radius);
    }

    void line(QPolygonF points, double width, int rgb) {
        painter.setPen(new QPen(new QBrush(color(rgb, 1)), width, Qt.PenStyle.SolidLine, Qt.PenCapStyle.RoundCap,
                Qt.PenJoinStyle.RoundJoin));
        painter.drawPolyline(points);
    }

    void gradient(QPolygonF points, double top, double bottom, int rgb) {
        QLinearGradient gradient = new QLinearGradient(0, top, 0, bottom);
        gradient.setColorAt(0, color(rgb, 0.38));
        gradient.setColorAt(1, color(rgb, 0.02));
        painter.setPen(Qt.PenStyle.NoPen);
        painter.setBrush(new QBrush(gradient));
        painter.drawPolygon(points);
    }

    private static QFont font(Typeface typeface, double size) {
        QFont font = new QFont(typeface.family());
        font.setPixelSize((int) Math.round(size));
        return font;
    }

    private static QColor color(int rgb, double alpha) {
        return new QColor(rgb >> 16, rgb >> 8 & 0xff, rgb & 0xff, (int) Math.round(alpha * 255));
    }
}
