package dev.omatheusmesmo.demo.desktop.imgui;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.List;

/** The memory of the last minute, with a mark where the garbage collector ran. */
record HeapChart(Transition transition, float width, float height) {

    private static final int TOP = 92;
    private static final int BOTTOM = 26;
    private static final int RIGHT = 52;

    void draw(Pen pen, JavaProcess process) {
        drawReadings(pen, process);
        drawScale(pen, process.ceilingMb());
        drawMemory(pen, process);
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
        double right = width - fromRight * 104;
        pen.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, title, right, 16);
        pen.textRight(Typeface.MONO, 17, Palette.TEXT, value, right, 42);
    }

    private void drawScale(Pen pen, int ceiling) {
        for (int line = 0; line <= 2; line++) {
            double y = Math.floor(plotY(ceiling * line / 2.0, ceiling));
            pen.box(0, y, plotWidth(), 1, 0, Palette.HAIRLINE, 0.55);
            pen.textRight(Typeface.MONO, 11, Palette.TEXT_DIM, Integer.toString(ceiling * line / 2), width, y + 4);
        }
        pen.text(Typeface.REGULAR, 12, Palette.TEXT_DIM, "60 seconds ago", 0, height - 4);
        pen.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, "now", plotWidth(), height - 4);
    }

    private void drawMemory(Pen pen, JavaProcess process) {
        List<Integer> history = process.history();
        int ceiling = process.ceilingMb();
        double step = plotWidth() / (Monitor.HISTORY - 1.0);
        double slide = transition.samplesToSlide() * step;
        double floor = plotY(0, ceiling);
        pen.list().pushClipRect(pen.left(), pen.top(), pen.left() + (float) plotWidth(), pen.top() + height, true);
        for (int i = 0; i < history.size(); i++) {
            double x = i * step + slide;
            double before = plotY(history.get(Math.max(0, i - 1)), ceiling);
            double now = plotY(history.get(i), ceiling);
            pen.gradient(x - step, before, x, now, TOP, floor, Palette.MINT);
            pen.line(x - step, before, x, now, 2.5, Palette.MINT);
        }
        for (int i = 0; i < history.size(); i++) {
            if (process.freedMb(i) > 0) {
                double x = i * step + slide;
                double y = plotY(history.get(i), ceiling);
                pen.dot(x, y, 3.5, Palette.ROSE, 1);
                pen.text(Typeface.MONO, 11, Palette.ROSE, "-" + process.freedMb(i), x - 8, y + 18);
            }
        }
        pen.list().popClipRect();
        pen.dot(plotWidth(), plotY(history.getLast(), ceiling), 9, Palette.MINT, 0.25);
        pen.dot(plotWidth(), plotY(history.getLast(), ceiling), 4.5, Palette.MINT, 1);
    }

    private double plotWidth() {
        return width - RIGHT;
    }

    private double plotY(double memory, int ceiling) {
        return TOP + (height - TOP - BOTTOM) * (1 - memory / ceiling);
    }
}
