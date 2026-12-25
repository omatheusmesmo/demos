package dev.omatheusmesmo.demo.desktop.javafx;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.List;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/** The memory of the last minute, with a mark where the garbage collector ran. */
final class HeapChart extends Region {

    private static final double TOP = 92;
    private static final double BOTTOM = 26;
    private static final double RIGHT = 52;

    private final Canvas canvas = new Canvas();
    private Transition transition;

    HeapChart() {
        getChildren().add(canvas);
        setMinSize(0, 0);
    }

    @Override
    protected void layoutChildren() {
        canvas.setWidth(getWidth() + 10);
        canvas.setHeight(getHeight());
        draw(transition);
    }

    void draw(Transition next) {
        transition = next;
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        JavaProcess process = transition.snapshot().selected();
        if (process != null) {
            drawReadings(g, process);
            drawScale(g, process.ceilingMb());
            drawMemory(g, process);
        }
    }

    private void drawReadings(GraphicsContext g, JavaProcess process) {
        String memory = process.memoryMb() + " MB";
        text(g, Typeface.BOLD, 46, Palette.TEXT, TextAlignment.LEFT, memory, 0, 42);
        text(g, Typeface.REGULAR, 14, Palette.TEXT_DIM, TextAlignment.LEFT, "of a " + process.heapMb() + " MB heap",
                width(Typeface.BOLD, 46, memory) + 14, 42);
        reading(g, 2, "CPU", process.cpuPercent() + " %");
        reading(g, 1, "Threads", Integer.toString(process.threads()));
        reading(g, 0, "Last pause", process.lastPauseMs() + " ms");
    }

    private void reading(GraphicsContext g, int fromRight, String title, String value) {
        double right = getWidth() - fromRight * 104;
        text(g, Typeface.REGULAR, 12, Palette.TEXT_DIM, TextAlignment.RIGHT, title, right, 16);
        text(g, Typeface.MONO, 17, Palette.TEXT, TextAlignment.RIGHT, value, right, 42);
    }

    private void drawScale(GraphicsContext g, int ceiling) {
        g.setLineWidth(1);
        for (int line = 0; line <= 2; line++) {
            double y = Math.floor(plotY(ceiling * line / 2.0, ceiling)) + 0.5;
            g.setStroke(color(Palette.HAIRLINE, 0.55));
            g.strokeLine(0, y, plotWidth(), y);
            text(g, Typeface.MONO, 11, Palette.TEXT_DIM, TextAlignment.RIGHT, Integer.toString(ceiling * line / 2), getWidth(), y + 4);
        }
        text(g, Typeface.REGULAR, 12, Palette.TEXT_DIM, TextAlignment.LEFT, "60 seconds ago", 0, getHeight() - 4);
        text(g, Typeface.REGULAR, 12, Palette.TEXT_DIM, TextAlignment.RIGHT, "now", plotWidth(), getHeight() - 4);
    }

    private void drawMemory(GraphicsContext g, JavaProcess process) {
        List<Integer> history = process.history();
        int ceiling = process.ceilingMb();
        double step = plotWidth() / (Monitor.HISTORY - 1);
        double slide = transition.samplesToSlide() * step;
        double floor = plotY(0, ceiling);
        double[] x = new double[history.size() + 3];
        double[] y = new double[history.size() + 3];
        x[0] = slide - step;
        y[0] = plotY(history.getFirst(), ceiling);
        for (int i = 0; i < history.size(); i++) {
            x[i + 1] = i * step + slide;
            y[i + 1] = plotY(history.get(i), ceiling);
        }
        x[history.size() + 1] = plotWidth() + slide;
        x[history.size() + 2] = slide - step;
        y[history.size() + 1] = floor;
        y[history.size() + 2] = floor;

        g.save();
        g.beginPath();
        g.rect(0, 0, plotWidth(), getHeight());
        g.clip();
        g.setFill(new LinearGradient(0, TOP, 0, floor, false, CycleMethod.NO_CYCLE,
                new Stop(0, color(Palette.MINT, 0.38)), new Stop(1, color(Palette.MINT, 0.02))));
        g.fillPolygon(x, y, x.length);
        g.setStroke(color(Palette.MINT, 1));
        g.setLineWidth(2.5);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        g.strokePolyline(x, y, history.size() + 1);
        for (int i = 0; i < history.size(); i++) {
            if (process.freedMb(i) > 0) {
                dot(g, color(Palette.ROSE, 1), x[i + 1], y[i + 1], 3.5);
                text(g, Typeface.MONO, 11, Palette.ROSE, TextAlignment.LEFT, "-" + process.freedMb(i), x[i + 1] - 8, y[i + 1] + 18);
            }
        }
        g.restore();
        dot(g, color(Palette.MINT, 0.25), plotWidth(), plotY(history.getLast(), ceiling), 9);
        dot(g, color(Palette.MINT, 1), plotWidth(), plotY(history.getLast(), ceiling), 4.5);
    }

    private double plotWidth() {
        return getWidth() - RIGHT;
    }

    private double plotY(double memory, int ceiling) {
        return TOP + (getHeight() - TOP - BOTTOM) * (1 - memory / ceiling);
    }

    private static void dot(GraphicsContext g, Color color, double x, double y, double radius) {
        g.setFill(color);
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    }

    static void text(GraphicsContext g, Typeface typeface, double size, int rgb, TextAlignment side, String text, double x, double y) {
        g.setFont(Fonts.font(typeface, size));
        g.setTextAlign(side);
        g.setFill(color(rgb, 1));
        g.fillText(text, x, y);
    }

    static double width(Typeface typeface, double size, String text) {
        Text measured = new Text(text);
        measured.setFont(Fonts.font(typeface, size));
        return measured.getLayoutBounds().getWidth();
    }

    static Color color(int rgb, double alpha) {
        return Color.rgb(rgb >> 16, rgb >> 8 & 0xff, rgb & 0xff, alpha);
    }
}
