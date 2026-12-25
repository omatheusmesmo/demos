package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.HashMap;
import java.util.Map;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Device;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Path;
import org.eclipse.swt.graphics.Pattern;

/** Text and shapes over a graphics context of SWT, which wants whole numbers for text and boxes. */
record Pen(GC gc) {

    private static final Map<String, Font> FONTS = new HashMap<>();

    Pen {
        gc.setAntialias(SWT.ON);
    }

    /** After this, fonts can be created by name. */
    static void loadFonts(Device device) {
        for (Typeface typeface : Typeface.values()) {
            device.loadFont(typeface.file().toString());
        }
        Pango.readFontsAgain();
    }

    /** SWT measures fonts in points and not in pixels. The fonts live as long as the display. */
    static Font font(Device device, Typeface typeface, double pixels) {
        return FONTS.computeIfAbsent(typeface + " " + pixels, key -> {
            FontData data = new FontData(typeface.family(), 1, SWT.NORMAL);
            data.height = (float) (pixels * 72 / device.getDPI().y);
            return new Font(device, data);
        });
    }

    static Color color(int rgb) {
        return new Color(rgb >> 16, rgb >> 8 & 0xff, rgb & 0xff);
    }

    void text(Typeface typeface, double size, int rgb, String text, double x, double baseline) {
        gc.setFont(font(gc.getDevice(), typeface, size));
        gc.setForeground(color(rgb));
        gc.drawString(text, (int) Math.round(x), (int) baseline - gc.getFontMetrics().getAscent(), true);
    }

    void textRight(Typeface typeface, double size, int rgb, String text, double right, double baseline) {
        text(typeface, size, rgb, text, right - width(typeface, size, text), baseline);
    }

    int width(Typeface typeface, double size, String text) {
        gc.setFont(font(gc.getDevice(), typeface, size));
        return gc.stringExtent(text).x;
    }

    void box(double x, double y, double width, double height, double radius, int rgb, double alpha) {
        gc.setBackground(color(rgb));
        gc.setAlpha((int) Math.round(alpha * 255));
        gc.fillRoundRectangle((int) x, (int) y, (int) width, (int) height, (int) (radius * 2), (int) (radius * 2));
        gc.setAlpha(255);
    }

    void dot(double x, double y, double radius, int rgb, double alpha) {
        Path circle = new Path(gc.getDevice());
        circle.addArc((float) (x - radius), (float) (y - radius), (float) radius * 2, (float) radius * 2, 0, 360);
        gc.setBackground(color(rgb));
        gc.setAlpha((int) Math.round(alpha * 255));
        gc.fillPath(circle);
        gc.setAlpha(255);
        circle.dispose();
    }

    void line(Path points, double width, int rgb) {
        gc.setForeground(color(rgb));
        gc.setLineWidth((int) Math.round(width));
        gc.setLineCap(SWT.CAP_ROUND);
        gc.setLineJoin(SWT.JOIN_ROUND);
        gc.drawPath(points);
    }

    void gradient(Path points, double top, double bottom, int rgb) {
        Pattern gradient = new Pattern(gc.getDevice(), 0, (float) top, 0, (float) bottom, color(rgb), 97, color(rgb), 5);
        gc.setBackgroundPattern(gradient);
        gc.fillPath(points);
        gc.setBackgroundPattern(null);
        gradient.dispose();
    }
}
