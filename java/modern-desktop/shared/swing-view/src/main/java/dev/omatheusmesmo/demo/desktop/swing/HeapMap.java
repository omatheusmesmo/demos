package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Region;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;

/** Every region of the heap as one square, in the colour of what G1 keeps there. */
final class HeapMap extends JComponent {

    private static final int TOP = 34;
    private static final int CELL = 18;
    private static final int PITCH = 22;

    private transient Transition transition;

    HeapMap() {
        int rows = Monitor.REGIONS / Monitor.REGIONS_IN_ROW;
        setPreferredSize(new Dimension(Monitor.REGIONS_IN_ROW * PITCH, TOP + rows * PITCH - (PITCH - CELL)));
    }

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
        g.setColor(Theme.color(Palette.TEXT));
        g.setFont(Theme.font(Typeface.BOLD, 15));
        g.drawString("Heap regions", 0, 14);
        paintLegend(g, process);
        for (int region = 0; region < Monitor.REGIONS; region++) {
            g.setColor(Theme.color(transition.regionRgb(region)));
            g.fillRoundRect(region % Monitor.REGIONS_IN_ROW * PITCH, TOP + region / Monitor.REGIONS_IN_ROW * PITCH,
                    CELL, CELL, 9, 9);
        }
        g.dispose();
    }

    private void paintLegend(Graphics2D g, JavaProcess process) {
        int right = Monitor.REGIONS_IN_ROW * PITCH - (PITCH - CELL);
        for (Region kind : new Region[] {Region.FREE, Region.OLD, Region.SURVIVOR, Region.EDEN}) {
            g.setFont(Theme.font(Typeface.MONO, 12));
            String count = Long.toString(process.count(kind));
            right -= Math.max(22, g.getFontMetrics().stringWidth(count));
            g.setColor(Theme.color(Palette.TEXT));
            g.drawString(count, right, 14);
            g.setFont(Theme.font(Typeface.REGULAR, 12));
            right -= g.getFontMetrics().stringWidth(kind.title()) + 7;
            g.setColor(Theme.color(Palette.TEXT_DIM));
            g.drawString(kind.title(), right, 14);
            right -= 17;
            g.setColor(Theme.color(kind == Region.FREE ? Palette.HAIRLINE : kind.rgb()));
            g.fillRoundRect(right, 4, 11, 11, 6, 6);
            right -= 20;
        }
    }
}
