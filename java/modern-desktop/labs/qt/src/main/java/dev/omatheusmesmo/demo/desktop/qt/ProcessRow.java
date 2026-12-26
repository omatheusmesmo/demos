package dev.omatheusmesmo.demo.desktop.qt;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Typeface;
import io.qt.core.QModelIndex;
import io.qt.core.QRect;
import io.qt.core.QSize;
import io.qt.gui.QPainter;
import io.qt.gui.QPolygonF;
import io.qt.widgets.QStyleOptionViewItem;
import io.qt.widgets.QStyledItemDelegate;
import java.util.function.Supplier;

/** Draws one line of the list: the name, a small chart and the memory. */
final class ProcessRow extends QStyledItemDelegate {

    private static final int HEIGHT = 48;
    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;

    private final Supplier<Snapshot> shown;

    ProcessRow(Supplier<Snapshot> shown) {
        this.shown = shown;
    }

    @Override
    public QSize sizeHint(QStyleOptionViewItem option, QModelIndex index) {
        return new QSize(0, HEIGHT);
    }

    @Override
    public void paint(QPainter painter, QStyleOptionViewItem option, QModelIndex index) {
        JavaProcess process = shown.get().rows().get(index.row());
        boolean selected = index.row() == shown.get().selectedRow();
        QRect place = option.rect();
        painter.save();
        painter.translate(place.x(), place.y());
        Pen pen = new Pen(painter);
        if (selected) {
            pen.box(0, 1, place.width(), HEIGHT - 2, 10, Palette.PANEL, 1);
        }
        pen.text(selected ? Typeface.BOLD : Typeface.REGULAR, 14, selected ? Palette.CREMA : Palette.TEXT, process.name(), 14, 21);
        pen.text(Typeface.REGULAR, 11.5, Palette.TEXT_DIM, process.pid() + ", " + process.threads() + " threads", 14, 37);
        pen.textRight(Typeface.MONO, 13, Palette.TEXT, Integer.toString(process.memoryMb()), place.width() - 14, 29);
        QPolygonF chart = new QPolygonF();
        for (int i = 0; i < process.history().size(); i++) {
            chart.append(place.width() - 56 - CHART_WIDTH + i * CHART_WIDTH / (Monitor.HISTORY - 1.0),
                    (HEIGHT - CHART_HEIGHT) / 2.0 + CHART_HEIGHT * (1 - process.history().get(i) / (double) process.ceilingMb()));
        }
        pen.line(chart, 1.5, selected ? Palette.CREMA : Palette.TEXT_DIM);
        painter.restore();
    }
}
