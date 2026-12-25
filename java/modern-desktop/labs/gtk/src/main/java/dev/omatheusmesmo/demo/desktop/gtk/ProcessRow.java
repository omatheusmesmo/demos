package dev.omatheusmesmo.demo.desktop.gtk;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.ArrayList;
import java.util.List;
import org.gnome.graphene.Point;
import org.gnome.gtk.Snapshot;
import org.gnome.gtk.Widget;

/** One line of the list: the name, a small chart and the memory. */
public final class ProcessRow extends Widget {

    private static final int HEIGHT = 48;
    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;

    private JavaProcess process;
    private boolean selected;

    void show(JavaProcess next, boolean isSelected) {
        process = next;
        selected = isSelected;
        setSizeRequest(-1, HEIGHT);
        queueDraw();
    }

    @Override
    protected void snapshot(Snapshot snapshot) {
        Pen pen = new Pen(this, snapshot);
        pen.text(selected ? Typeface.BOLD : Typeface.REGULAR, 14, selected ? Palette.CREMA : Palette.TEXT, process.name(), 14, 21);
        pen.text(Typeface.REGULAR, 11.5, Palette.TEXT_DIM, process.pid() + ", " + process.threads() + " threads", 14, 37);
        pen.textRight(Typeface.MONO, 13, Palette.TEXT, Integer.toString(process.memoryMb()), getWidth() - 14, 29);
        List<Point> chart = new ArrayList<>();
        for (int i = 0; i < process.history().size(); i++) {
            chart.add(new Point((float) (getWidth() - 56 - CHART_WIDTH + i * CHART_WIDTH / (Monitor.HISTORY - 1.0)),
                    (HEIGHT - CHART_HEIGHT) / 2f + CHART_HEIGHT * (1 - process.history().get(i) / (float) process.ceilingMb())));
        }
        pen.line(chart, 1.5, selected ? Palette.CREMA : Palette.TEXT_DIM);
    }
}
