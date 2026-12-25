package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.JComponent;

final class MemoryChart extends JComponent {

    private transient Snapshot snapshot;

    void show(Snapshot next) {
        snapshot = next;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (snapshot == null || snapshot.history().size() < 2) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.color(Palette.HAIRLINE));
        for (int line = 0; line <= 4; line++) {
            int y = line * (getHeight() - 1) / 4;
            g.drawLine(0, y, getWidth(), y);
        }
        Path2D memory = new Path2D.Double();
        double step = getWidth() / (Monitor.HISTORY - 1.0);
        for (int i = 0; i < snapshot.history().size(); i++) {
            double y = getHeight() * (1 - snapshot.history().get(i) / (double) snapshot.historyCeiling());
            if (i == 0) {
                memory.moveTo(0, y);
            } else {
                memory.lineTo(i * step, y);
            }
        }
        g.setColor(Theme.color(Palette.ACCENT));
        g.setStroke(new BasicStroke(2));
        g.draw(memory);
        memory.lineTo((snapshot.history().size() - 1) * step, getHeight());
        memory.lineTo(0, getHeight());
        g.setComposite(AlphaComposite.SrcOver.derive(0.18f));
        g.fill(memory);
        g.dispose();
    }
}
