package dev.omatheusmesmo.demo.desktop.javafx;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Region;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.TextAlignment;

/** Every region of the heap as one square, in the colour of what G1 keeps there. */
final class HeapMap extends Canvas {

    private static final int TOP = 34;
    private static final int CELL = 18;
    private static final int PITCH = 22;

    HeapMap() {
        super(Monitor.REGIONS_IN_ROW * PITCH, TOP + Monitor.REGIONS / Monitor.REGIONS_IN_ROW * PITCH - (PITCH - CELL));
    }

    void draw(Transition transition) {
        GraphicsContext g = getGraphicsContext2D();
        g.clearRect(0, 0, getWidth(), getHeight());
        JavaProcess process = transition.snapshot().selected();
        if (process == null) {
            return;
        }
        HeapChart.text(g, Typeface.BOLD, 15, Palette.TEXT, TextAlignment.LEFT, "Heap regions", 0, 14);
        drawLegend(g, process);
        for (int region = 0; region < Monitor.REGIONS; region++) {
            g.setFill(HeapChart.color(transition.regionRgb(region), 1));
            g.fillRoundRect(region % Monitor.REGIONS_IN_ROW * PITCH, TOP + region / Monitor.REGIONS_IN_ROW * PITCH,
                    CELL, CELL, 9, 9);
        }
    }

    private void drawLegend(GraphicsContext g, JavaProcess process) {
        double right = getWidth() - (PITCH - CELL);
        for (Region kind : new Region[] {Region.FREE, Region.OLD, Region.SURVIVOR, Region.EDEN}) {
            String count = Long.toString(process.count(kind));
            HeapChart.text(g, Typeface.MONO, 12, Palette.TEXT, TextAlignment.RIGHT, count, right, 14);
            right -= Math.max(22, HeapChart.width(Typeface.MONO, 12, count)) + 7;
            HeapChart.text(g, Typeface.REGULAR, 12, Palette.TEXT_DIM, TextAlignment.RIGHT, kind.title(), right, 14);
            right -= HeapChart.width(Typeface.REGULAR, 12, kind.title()) + 17;
            g.setFill(HeapChart.color(kind == Region.FREE ? Palette.HAIRLINE : kind.rgb(), 1));
            g.fillRoundRect(right, 4, 11, 11, 6, 6);
            right -= 20;
        }
    }
}
