package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.awt.BasicStroke;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.JComponent;

/** The memory of the last minute, with a mark where the garbage collector ran. */
final class HeapChart extends JComponent {

    private static final int TOP = 92;
    private static final int BOTTOM = 26;
    private static final int RIGHT = 52;

    private transient Transition transition;

    void show(Transition next) {
        transition = next;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        JavaProcess process = transition.snapshot().selected();
        if (process == null) {
            return;
        }
        Graphics2D g = Theme.smooth(graphics);
        paintReadings(g, process);
        paintScale(g, process.ceilingMb());
        paintMemory(g, process);
        g.dispose();
    }

    private void paintReadings(Graphics2D g, JavaProcess process) {
        String memory = process.memoryMb() + " MB";
        g.setColor(Theme.color(Palette.TEXT));
        g.setFont(Theme.font(Typeface.BOLD, 46));
        g.drawString(memory, 0, 42);
        int end = g.getFontMetrics().stringWidth(memory);
        g.setColor(Theme.color(Palette.TEXT_DIM));
        g.setFont(Theme.font(Typeface.REGULAR, 14));
        g.drawString("of a " + process.heapMb() + " MB heap", end + 14, 42);

        reading(g, 2, "CPU", process.cpuPercent() + " %");
        reading(g, 1, "Threads", Integer.toString(process.threads()));
        reading(g, 0, "Last pause", process.lastPauseMs() + " ms");
    }

    private void reading(Graphics2D g, int fromRight, String title, String value) {
        int right = getWidth() - fromRight * 104;
        g.setColor(Theme.color(Palette.TEXT_DIM));
        g.setFont(Theme.font(Typeface.REGULAR, 12));
        g.drawString(title, right - g.getFontMetrics().stringWidth(title), 16);
        g.setColor(Theme.color(Palette.TEXT));
        g.setFont(Theme.font(Typeface.MONO, 17));
        g.drawString(value, right - g.getFontMetrics().stringWidth(value), 42);
    }

    private void paintScale(Graphics2D g, int ceiling) {
        g.setFont(Theme.font(Typeface.MONO, 11));
        for (int line = 0; line <= 2; line++) {
            double y = plotY(ceiling * line / 2.0, ceiling);
            g.setColor(Theme.color(Palette.HAIRLINE, 0.55));
            g.draw(new Line2D.Double(0, y, plotWidth(), y));
            g.setColor(Theme.color(Palette.TEXT_DIM));
            String value = Integer.toString(ceiling * line / 2);
            g.drawString(value, getWidth() - g.getFontMetrics().stringWidth(value), (float) y + 4);
        }
        g.setFont(Theme.font(Typeface.REGULAR, 12));
        g.drawString("60 seconds ago", 0, getHeight() - 4);
        g.drawString("now", plotWidth() - g.getFontMetrics().stringWidth("now"), getHeight() - 4);
    }

    private void paintMemory(Graphics2D g, JavaProcess process) {
        List<Integer> history = process.history();
        int ceiling = process.ceilingMb();
        double step = plotWidth() / (Monitor.HISTORY - 1.0);
        double slide = transition.samplesToSlide() * step;
        double floor = plotY(0, ceiling);
        Graphics2D plot = (Graphics2D) g.create(0, 0, plotWidth() + 1, getHeight());

        Path2D line = new Path2D.Double();
        line.moveTo(slide - step, plotY(history.getFirst(), ceiling));
        for (int i = 0; i < history.size(); i++) {
            line.lineTo(i * step + slide, plotY(history.get(i), ceiling));
        }
        Path2D area = new Path2D.Double(line);
        area.lineTo(plotWidth() + slide, floor);
        area.lineTo(slide - step, floor);
        plot.setPaint(new GradientPaint(0, TOP, Theme.color(Palette.MINT, 0.38), 0, (float) floor, Theme.color(Palette.MINT, 0.02)));
        plot.fill(area);
        plot.setColor(Theme.color(Palette.MINT));
        plot.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        plot.draw(line);

        plot.setFont(Theme.font(Typeface.MONO, 11));
        plot.setColor(Theme.color(Palette.ROSE));
        for (int i = 0; i < history.size(); i++) {
            if (process.freedMb(i) > 0) {
                double x = i * step + slide;
                double y = plotY(history.get(i), ceiling);
                dot(plot, x, y, 3.5);
                plot.drawString("-" + process.freedMb(i), (float) x - 8, (float) y + 18);
            }
        }
        plot.dispose();

        double now = plotY(history.getLast(), ceiling);
        g.setColor(Theme.color(Palette.MINT, 0.25));
        dot(g, plotWidth(), now, 9);
        g.setColor(Theme.color(Palette.MINT));
        dot(g, plotWidth(), now, 4.5);
    }

    private static void dot(Graphics2D g, double x, double y, double radius) {
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    private int plotWidth() {
        return getWidth() - RIGHT;
    }

    private double plotY(double memory, int ceiling) {
        return TOP + (getHeight() - TOP - BOTTOM) * (1 - memory / ceiling);
    }
}
