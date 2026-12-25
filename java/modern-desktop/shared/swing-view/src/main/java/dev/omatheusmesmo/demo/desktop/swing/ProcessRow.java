package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;

/** One line of the list: the name, a small chart and the memory. */
final class ProcessRow extends JComponent implements ListCellRenderer<JavaProcess> {

    static final int HEIGHT = 48;

    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;

    private transient JavaProcess process;
    private boolean selected;

    ProcessRow() {
        setPreferredSize(new Dimension(0, HEIGHT));
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends JavaProcess> list, JavaProcess value, int index,
            boolean isSelected, boolean hasFocus) {
        process = value;
        selected = isSelected;
        return this;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.smooth(graphics);
        if (selected) {
            g.setColor(Theme.color(Palette.PANEL));
            g.fillRoundRect(0, 1, getWidth(), HEIGHT - 2, 20, 20);
        }
        g.setFont(Theme.font(selected ? Typeface.BOLD : Typeface.REGULAR, 14));
        g.setColor(Theme.color(selected ? Palette.CREMA : Palette.TEXT));
        g.drawString(process.name(), 14, 21);
        g.setFont(Theme.font(Typeface.REGULAR, 11.5f));
        g.setColor(Theme.color(Palette.TEXT_DIM));
        g.drawString(process.pid() + ", " + process.threads() + " threads", 14, 37);

        g.setFont(Theme.font(Typeface.MONO, 13));
        g.setColor(Theme.color(Palette.TEXT));
        String memory = Integer.toString(process.memoryMb());
        g.drawString(memory, getWidth() - 14 - g.getFontMetrics().stringWidth(memory), 29);

        g.translate(getWidth() - 14 - 42 - CHART_WIDTH, (HEIGHT - CHART_HEIGHT) / 2);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.color(selected ? Palette.CREMA : Palette.TEXT_DIM));
        g.draw(chart());
        g.dispose();
    }

    private Path2D chart() {
        List<Integer> history = process.history();
        Path2D line = new Path2D.Double();
        for (int i = 0; i < history.size(); i++) {
            double x = i * CHART_WIDTH / (Monitor.HISTORY - 1.0);
            double y = CHART_HEIGHT * (1 - history.get(i) / (double) process.ceilingMb());
            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
        }
        return line;
    }
}
