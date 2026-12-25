package dev.omatheusmesmo.demo.desktop.sdl;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Region;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;

/** Every region of the heap as one square, in the colour of what G1 keeps there. */
final class HeapMap {

    private static final int TOP = 34;
    private static final int CELL = 18;
    private static final int PITCH = 22;
    private static final int WIDTH = Monitor.REGIONS_IN_ROW * PITCH;

    static final int HEIGHT = TOP + Monitor.REGIONS / Monitor.REGIONS_IN_ROW * PITCH - (PITCH - CELL);

    private HeapMap() {
    }

    static void draw(Canvas canvas, Transition transition, JavaProcess process) {
        canvas.text(Typeface.BOLD, 15, Palette.TEXT, "Heap regions", 0, 14);
        drawLegend(canvas, process);
        for (int region = 0; region < Monitor.REGIONS; region++) {
            canvas.box(region % Monitor.REGIONS_IN_ROW * PITCH, TOP + region / Monitor.REGIONS_IN_ROW * PITCH, CELL, CELL, 4.5,
                    transition.regionRgb(region), 1);
        }
    }

    private static void drawLegend(Canvas canvas, JavaProcess process) {
        double right = WIDTH - (PITCH - CELL);
        for (Region kind : new Region[] {Region.FREE, Region.OLD, Region.SURVIVOR, Region.EDEN}) {
            String count = Long.toString(process.count(kind));
            canvas.textRight(Typeface.MONO, 12, Palette.TEXT, count, right, 14);
            right -= Math.max(22, canvas.width(Typeface.MONO, 12, count)) + 7;
            canvas.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, kind.title(), right, 14);
            right -= canvas.width(Typeface.REGULAR, 12, kind.title()) + 17;
            canvas.box(right, 4, 11, 11, 3, kind == Region.FREE ? Palette.HAIRLINE : kind.rgb(), 1);
            right -= 20;
        }
    }
}
