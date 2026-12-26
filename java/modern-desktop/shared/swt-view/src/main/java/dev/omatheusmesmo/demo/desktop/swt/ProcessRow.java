package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.function.Supplier;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Path;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;

/** Draws one line of the native table: the name, a small chart and the memory. */
final class ProcessRow {

    private static final int HEIGHT = 48;
    private static final int GTK_PADDING = 2;
    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;

    private final Table table;
    private final Supplier<Snapshot> shown;

    private ProcessRow(Table table, Supplier<Snapshot> shown) {
        this.table = table;
        this.shown = shown;
    }

    static void install(Table table, Supplier<Snapshot> shown) {
        ProcessRow row = new ProcessRow(table, shown);
        table.addListener(SWT.MeasureItem, event -> event.height = HEIGHT - GTK_PADDING);
        table.addListener(SWT.EraseItem, row::erase);
        table.addListener(SWT.PaintItem, row::paint);
    }

    /** Without this the system paints its own selection. */
    private void erase(Event event) {
        event.detail &= ~(SWT.SELECTED | SWT.HOT | SWT.FOREGROUND | SWT.BACKGROUND | SWT.FOCUSED);
        Rectangle place = event.getBounds();
        Pen pen = new Pen(event.gc);
        pen.box(0, place.y, table.getClientArea().width, place.height, 0, Palette.SIDE, 1);
        if (table.indexOf((TableItem) event.item) == shown.get().selectedRow()) {
            pen.box(0, place.y + 1.0, table.getClientArea().width, HEIGHT - 2, 10, Palette.PANEL, 1);
        }
    }

    private void paint(Event event) {
        int index = table.indexOf((TableItem) event.item);
        if (index >= shown.get().rows().size()) {
            return;
        }
        JavaProcess process = shown.get().rows().get(index);
        boolean selected = index == shown.get().selectedRow();
        int top = event.getBounds().y;
        int width = table.getClientArea().width;
        GC gc = event.gc;
        Pen pen = new Pen(gc);
        pen.text(selected ? Typeface.BOLD : Typeface.REGULAR, 14, selected ? Palette.CREMA : Palette.TEXT, process.name(), 14, top + 21);
        pen.text(Typeface.REGULAR, 11.5, Palette.TEXT_DIM, process.pid() + ", " + process.threads() + " threads", 14, top + 37);
        pen.textRight(Typeface.MONO, 13, Palette.TEXT, Integer.toString(process.memoryMb()), width - 14, top + 29);
        Path chart = new Path(gc.getDevice());
        for (int i = 0; i < process.history().size(); i++) {
            float x = (float) (width - 56 - CHART_WIDTH + i * CHART_WIDTH / (Monitor.HISTORY - 1.0));
            float y = top + (HEIGHT - CHART_HEIGHT) / 2f
                    + CHART_HEIGHT * (1 - process.history().get(i) / (float) process.ceilingMb());
            if (i == 0) {
                chart.moveTo(x, y);
            } else {
                chart.lineTo(x, y);
            }
        }
        pen.line(chart, 1, selected ? Palette.CREMA : Palette.TEXT_DIM);
        chart.dispose();
    }
}
