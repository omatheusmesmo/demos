package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Region;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;

/** Every region of the heap as one square, in the colour of what G1 keeps there. */
final class HeapMap extends Canvas {

    private static final int TOP = 34;
    private static final int CELL = 18;
    private static final int PITCH = 22;
    private static final int WIDTH = Monitor.REGIONS_IN_ROW * PITCH;

    private Transition transition;

    HeapMap(Composite parent) {
        super(parent, SWT.DOUBLE_BUFFERED);
        addPaintListener(event -> paint(event.gc));
    }

    @Override
    public Point computeSize(int widthHint, int heightHint, boolean changed) {
        return new Point(WIDTH, TOP + Monitor.REGIONS / Monitor.REGIONS_IN_ROW * PITCH - (PITCH - CELL));
    }

    void show(Transition next) {
        transition = next;
        redraw();
    }

    private void paint(GC gc) {
        JavaProcess process = transition.snapshot().selected();
        if (process == null) {
            return;
        }
        Pen pen = new Pen(gc);
        pen.text(Typeface.BOLD, 15, Palette.TEXT, "Heap regions", 0, 14);
        drawLegend(pen, process);
        for (int region = 0; region < Monitor.REGIONS; region++) {
            pen.box(region % Monitor.REGIONS_IN_ROW * PITCH, TOP + region / Monitor.REGIONS_IN_ROW * PITCH, CELL, CELL, 4.5,
                    transition.regionRgb(region), 1);
        }
    }

    private static void drawLegend(Pen pen, JavaProcess process) {
        double right = WIDTH - (PITCH - CELL);
        for (Region kind : new Region[] {Region.FREE, Region.OLD, Region.SURVIVOR, Region.EDEN}) {
            String count = Long.toString(process.count(kind));
            pen.textRight(Typeface.MONO, 12, Palette.TEXT, count, right, 14);
            right -= Math.max(22, pen.width(Typeface.MONO, 12, count)) + 7;
            pen.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, kind.title(), right, 14);
            right -= pen.width(Typeface.REGULAR, 12, kind.title()) + 17;
            pen.box(right, 4, 11, 11, 3, kind == Region.FREE ? Palette.HAIRLINE : kind.rgb(), 1);
            right -= 20;
        }
    }
}
