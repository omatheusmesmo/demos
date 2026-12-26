package dev.omatheusmesmo.demo.desktop.gtk;

import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.List;
import org.freedesktop.cairo.Context;
import org.freedesktop.cairo.LinearGradient;
import org.gnome.gdk.RGBA;
import org.gnome.graphene.Point;
import org.gnome.graphene.Rect;
import org.gnome.graphene.Size;
import org.gnome.gsk.LineCap;
import org.gnome.gsk.LineJoin;
import org.gnome.gsk.Path;
import org.gnome.gsk.PathBuilder;
import org.gnome.gsk.RoundedRect;
import org.gnome.gsk.Stroke;
import org.gnome.gtk.Snapshot;
import org.gnome.gtk.Widget;
import org.gnome.pango.FontDescription;
import org.gnome.pango.Layout;
import org.gnome.pango.Pango;
import org.javagi.base.Out;

/** Text and shapes for a widget that draws itself. GTK records them in the snapshot and the GPU draws them later. */
record Pen(Widget widget, Snapshot snapshot) {

    void text(Typeface typeface, double size, int rgb, String text, double x, double baseline) {
        Layout layout = layout(typeface, size, text);
        snapshot.save();
        snapshot.translate(new Point((float) x, (float) baseline - layout.getBaseline() / (float) Pango.SCALE));
        snapshot.appendLayout(layout, rgba(rgb, 1));
        snapshot.restore();
    }

    void textRight(Typeface typeface, double size, int rgb, String text, double right, double baseline) {
        text(typeface, size, rgb, text, right - width(typeface, size, text), baseline);
    }

    int width(Typeface typeface, double size, String text) {
        Out<Integer> width = new Out<>();
        layout(typeface, size, text).getPixelSize(width, new Out<>());
        return width.get();
    }

    void box(double x, double y, double width, double height, double radius, int rgb, double alpha) {
        Rect rect = rect(x, y, width, height);
        snapshot.pushRoundedClip(new RoundedRect().initFromRect(rect, (float) radius));
        snapshot.appendColor(rgba(rgb, alpha), rect);
        snapshot.pop();
    }

    void dot(double x, double y, double radius, int rgb, double alpha) {
        box(x - radius, y - radius, radius * 2, radius * 2, radius, rgb, alpha);
    }

    void line(List<Point> points, double width, int rgb) {
        Stroke stroke = new Stroke((float) width);
        stroke.setLineCap(LineCap.ROUND);
        stroke.setLineJoin(LineJoin.ROUND);
        snapshot.appendStroke(path(points), stroke, rgba(rgb, 1));
    }

    /**
     * Drawn with cairo because Java-GI 1.0.0-RC3 puts four bytes too many in {@code GskColorStop}, so the gradient of
     * the snapshot gets the wrong colours.
     */
    void gradient(List<Point> points, double top, double bottom, int rgb) {
        LinearGradient gradient = LinearGradient.create(0, top, 0, bottom);
        gradient.addColorStopRGBA(0, (rgb >> 16) / 255.0, (rgb >> 8 & 0xff) / 255.0, (rgb & 0xff) / 255.0, 0.38);
        gradient.addColorStopRGBA(1, (rgb >> 16) / 255.0, (rgb >> 8 & 0xff) / 255.0, (rgb & 0xff) / 255.0, 0.02);
        Context cairo = snapshot.appendCairo(rect(0, top, widget.getWidth(), bottom - top));
        points.forEach(point -> cairo.lineTo(point.readX(), point.readY()));
        cairo.setSource(gradient);
        cairo.fill();
        cairo.destroy();
    }

    static Rect rect(double x, double y, double width, double height) {
        return new Rect(new Point((float) x, (float) y), new Size((float) width, (float) height));
    }

    private Layout layout(Typeface typeface, double size, String text) {
        FontDescription font = new FontDescription();
        font.setFamily(typeface.family());
        font.setAbsoluteSize(size * Pango.SCALE);
        Layout layout = widget.createPangoLayout(text);
        layout.setFontDescription(font);
        return layout;
    }

    private static Path path(List<Point> points) {
        PathBuilder path = new PathBuilder();
        path.moveTo(points.getFirst().readX(), points.getFirst().readY());
        points.stream().skip(1).forEach(point -> path.lineTo(point.readX(), point.readY()));
        return path.toPath();
    }

    private static RGBA rgba(int rgb, double alpha) {
        return new RGBA((rgb >> 16) / 255f, (rgb >> 8 & 0xff) / 255f, (rgb & 0xff) / 255f, (float) alpha);
    }
}
