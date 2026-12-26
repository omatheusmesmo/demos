package dev.omatheusmesmo.demo.desktop.sdl;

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

    void draw(Canvas canvas, JavaProcess process) {
        drawReadings(canvas, process);
        drawScale(canvas, process.ceilingMb());
        drawMemory(canvas, process);
    }

    private void drawReadings(Canvas canvas, JavaProcess process) {
        String memory = process.memoryMb() + " MB";
        canvas.text(Typeface.BOLD, 46, Palette.TEXT, memory, 0, 42);
        canvas.text(Typeface.REGULAR, 14, Palette.TEXT_DIM, "of a " + process.heapMb() + " MB heap",
                canvas.width(Typeface.BOLD, 46, memory) + 14, 42);
        reading(canvas, 2, "CPU", process.cpuPercent() + " %");
        reading(canvas, 1, "Threads", Integer.toString(process.threads()));
        reading(canvas, 0, "Last pause", process.lastPauseMs() + " ms");
    }

    private void reading(Canvas canvas, int fromRight, String title, String value) {
        double right = width - fromRight * 104;
        canvas.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, title, right, 16);
        canvas.textRight(Typeface.MONO, 17, Palette.TEXT, value, right, 42);
    }

    private void drawScale(Canvas canvas, int ceiling) {
        for (int line = 0; line <= 2; line++) {
            double y = Math.floor(plotY(ceiling * line / 2.0, ceiling));
            canvas.box(0, y, plotWidth(), 1, 0, Palette.HAIRLINE, 0.55);
            canvas.textRight(Typeface.MONO, 11, Palette.TEXT_DIM, Integer.toString(ceiling * line / 2), width, y + 4);
        }
        canvas.text(Typeface.REGULAR, 12, Palette.TEXT_DIM, "60 seconds ago", 0, height - 4);
        canvas.textRight(Typeface.REGULAR, 12, Palette.TEXT_DIM, "now", plotWidth(), height - 4);
    }

    private void drawMemory(Canvas canvas, JavaProcess process) {
        List<Integer> history = process.history();
        int ceiling = process.ceilingMb();
        double step = plotWidth() / (Monitor.HISTORY - 1.0);
        double slide = transition.samplesToSlide() * step;
        double floor = plotY(0, ceiling);
        for (int i = 0; i < history.size(); i++) {
            double end = i * step + slide;
            double from = Math.max(0, end - step);
            double to = Math.min(plotWidth(), end);
            if (from < to) {
                double before = plotY(history.get(Math.max(0, i - 1)), ceiling);
                double rise = (plotY(history.get(i), ceiling) - before) / step;
                double fromY = before + rise * (from - end + step);
                double toY = before + rise * (to - end + step);
                canvas.gradient(from, fromY, to, toY, TOP, floor, Palette.MINT);
                canvas.line(from, fromY, to, toY, 2.5, Palette.MINT);
            }
        }
        for (int i = 0; i < history.size(); i++) {
            if (process.freedMb(i) > 0 && i * step + slide < plotWidth()) {
                double x = i * step + slide;
                double y = plotY(history.get(i), ceiling);
                canvas.dot(x, y, 3.5, Palette.ROSE, 1);
                canvas.text(Typeface.MONO, 11, Palette.ROSE, "-" + process.freedMb(i), x - 8, y + 18);
            }
        }
        canvas.dot(plotWidth(), plotY(history.getLast(), ceiling), 9, Palette.MINT, 0.25);
        canvas.dot(plotWidth(), plotY(history.getLast(), ceiling), 4.5, Palette.MINT, 1);
    }

    private double plotWidth() {
        return width - RIGHT;
    }

    private double plotY(double memory, int ceiling) {
        return TOP + (height - TOP - BOTTOM) * (1 - memory / ceiling);
    }
}
