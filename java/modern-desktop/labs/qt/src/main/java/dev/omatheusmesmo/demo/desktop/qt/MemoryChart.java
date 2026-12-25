package dev.omatheusmesmo.demo.desktop.qt;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import io.qt.core.Qt;
import io.qt.gui.QColor;
import io.qt.gui.QPaintEvent;
import io.qt.gui.QPainter;
import io.qt.gui.QPen;
import io.qt.gui.QPolygonF;
import io.qt.widgets.QWidget;
import java.util.List;

final class MemoryChart extends QWidget {

    private Snapshot shown;

    void show(Snapshot snapshot) {
        shown = snapshot;
        update();
    }

    @Override
    protected void paintEvent(QPaintEvent event) {
        QPainter painter = new QPainter(this);
        painter.setPen(new QColor(Palette.css(Palette.HAIRLINE)));
        for (int line = 0; line <= 4; line++) {
            int y = line * (height() - 1) / 4;
            painter.drawLine(0, y, width(), y);
        }
        List<Integer> history = shown.history();
        if (history.size() > 1) {
            QPolygonF memory = new QPolygonF();
            double step = width() / (Monitor.HISTORY - 1.0);
            for (int i = 0; i < history.size(); i++) {
                memory.append(i * step, height() * (1 - history.get(i) / (double) shown.historyCeiling()));
            }
            painter.setRenderHint(QPainter.RenderHint.Antialiasing);
            painter.setPen(new QPen(new QColor(Palette.css(Palette.ACCENT)), 2));
            painter.drawPolyline(memory);
            memory.append((history.size() - 1) * step, height());
            memory.append(0, height());
            QColor fill = new QColor(Palette.css(Palette.ACCENT));
            fill.setAlphaF(0.18f);
            painter.setPen(Qt.PenStyle.NoPen);
            painter.setBrush(fill);
            painter.drawPolygon(memory);
        }
        painter.end();
    }
}
