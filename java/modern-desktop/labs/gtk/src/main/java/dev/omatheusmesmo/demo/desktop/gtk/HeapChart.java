package dev.omatheusmesmo.demo.desktop.gtk;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.ArrayList;
import java.util.List;
import org.gnome.graphene.Point;
import org.gnome.gtk.Snapshot;
import org.gnome.gtk.Widget;

/** The memory of the last minute, with a mark where the garbage collector ran. */
public final class HeapChart extends Widget {

    private static final int TOP = 92;
    private static final int BOTTOM = 26;
    private static final int RIGHT = 52;

    private Transition transition;

    void show(Transition next) {
        transition = next;
        queueDraw();
    }

    @Override
    protected void snapshot(Snapshot snapshot) {
        JavaProcess process = transition.snapshot().selected();
        if (process != null) {
            Pen pen = new Pen(this, snapshot);
            drawReadings(pen, process);
            drawScale(pen, process.ceilingMb());
            drawMemory(pen, process);
        }
    }

    private void drawReadings(Pen pen, JavaProcess process) {
        String memory = process.memoryMb() + " MB";
        pen.text(Typeface.BOLD, 46, Palette.TEXT, memory, 0, 42);
        pen.text(Typeface.REGULAR, 14, Palette.TEXT_DIM, "of a " + process.heapMb() + " MB heap",
                pen.width(Typeface.BOLD, 46, memory) + 14, 42);
        reading(pen, 2, "CPU", process.cpuPercent() + " %");
        reading(pen, 1, "Threads", Integer.toString(process.threads()));
        reading(pen, 0, "Last pause", process.lastPauseMs() + " ms");
    }

    private void reading(Pen pen, int fromRight, String title, String value) {
        int right = getWidth() - fromRight * 104;
        pen.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, title, right, 16);
        pen.textRight(Typeface.MONO, 17, Palette.TEXT, value, right, 42);
    }

    private void drawScale(Pen pen, int ceiling) {
        for (int line = 0; line <= 2; line++) {
            double y = Math.floor(plotY(ceiling * line / 2.0, ceiling));
            pen.box(0, y, plotWidth(), 1, 0, Palette.HAIRLINE, 0.55);
            pen.textRight(Typeface.MONO, 11, Palette.TEXT_DIM, Integer.toString(ceiling * line / 2), getWidth(), y + 4);
        }
        pen.text(Typeface.REGULAR, 12, Palette.TEXT_DIM, "60 seconds ago", 0, getHeight() - 4);
        pen.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, "now", plotWidth(), getHeight() - 4);
    }

    private void drawMemory(Pen pen, JavaProcess process) {
        List<Integer> history = process.history();
        int ceiling = process.ceilingMb();
        double step = plotWidth() / (Monitor.HISTORY - 1.0);
        double slide = transition.samplesToSlide() * step;
        double floor = plotY(0, ceiling);
        List<Point> line = new ArrayList<>();
        line.add(point(slide - step, plotY(history.getFirst(), ceiling)));
        for (int i = 0; i < history.size(); i++) {
            line.add(point(i * step + slide, plotY(history.get(i), ceiling)));
        }
        List<Point> area = new ArrayList<>(line);
        area.add(point(plotWidth() + slide, floor));
        area.add(point(slide - step, floor));

        pen.snapshot().pushClip(Pen.rect(0, 0, plotWidth(), getHeight()));
        pen.gradient(area, TOP, floor, Palette.MINT);
        pen.line(line, 2.5, Palette.MINT);
        for (int i = 0; i < history.size(); i++) {
            if (process.freedMb(i) > 0) {
                double x = i * step + slide;
                double y = plotY(history.get(i), ceiling);
                pen.dot(x, y, 3.5, Palette.ROSE, 1);
                pen.text(Typeface.MONO, 11, Palette.ROSE, "-" + process.freedMb(i), x - 8, y + 18);
            }
        }
        pen.snapshot().pop();
        pen.dot(plotWidth(), plotY(history.getLast(), ceiling), 9, Palette.MINT, 0.25);
        pen.dot(plotWidth(), plotY(history.getLast(), ceiling), 4.5, Palette.MINT, 1);
    }

    private int plotWidth() {
        return getWidth() - RIGHT;
    }

    private double plotY(double memory, int ceiling) {
        return TOP + (getHeight() - TOP - BOTTOM) * (1 - memory / ceiling);
    }

    private static Point point(double x, double y) {
        return new Point((float) x, (float) y);
    }
}
