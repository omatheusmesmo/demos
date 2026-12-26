package dev.omatheusmesmo.demo.desktop.imgui;

import dev.omatheusmesmo.demo.desktop.Typeface;
import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImVec2;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Text and shapes in the draw list of the current window, measured from a corner that the caller chooses. */
record Pen(ImDrawList list, float left, float top) {

    private static final double ASCENT = 0.95;
    private static final Map<Typeface, double[]> SIZES = Map.of(
            Typeface.REGULAR, new double[] {11.5, 12, 13, 14},
            Typeface.BOLD, new double[] {14, 15, 20, 28, 46},
            Typeface.MONO, new double[] {11, 12, 13, 17});
    private static final Map<String, ImFont> FONTS = new HashMap<>();

    static Pen here() {
        return new Pen(ImGui.getWindowDrawList(), ImGui.getCursorScreenPosX(), ImGui.getCursorScreenPosY());
    }

    /**
     * Every size is drawn from the font file on its own, because a scaled letter is a blurred letter. Dear ImGui frees
     * the font when the window closes, which crashes when the bytes belong to Java, so it reads a file of its own.
     */
    static void loadFonts() {
        SIZES.forEach((typeface, sizes) -> {
            try {
                Path file = Files.createTempFile("heapscope", ".ttf");
                Files.write(file, typeface.bytes());
                for (double size : sizes) {
                    FONTS.put(typeface + " " + size, ImGui.getIO().getFonts()
                            .addFontFromFileTTF(file.toString(), Math.round(lineHeight(size))));
                }
                Files.delete(file);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    static ImFont font(Typeface typeface, double size) {
        return FONTS.get(typeface + " " + size);
    }

    static int color(int rgb, double alpha) {
        return (int) Math.round(alpha * 255) << 24 | (rgb & 0xff) << 16 | rgb & 0xff00 | rgb >> 16;
    }

    /** For Dear ImGui the size of a font is the height of its line, which in Recursive is 1.2 times the usual size. */
    static float lineHeight(double size) {
        return (float) (size * 1.2);
    }

    void text(Typeface typeface, double size, int rgb, String text, double x, double baseline) {
        list.addText(font(typeface, size), Math.round(lineHeight(size)), left + (float) x,
                Math.round(top + baseline - size * ASCENT), color(rgb, 1), text);
    }

    void textRight(Typeface typeface, double size, int rgb, String text, double right, double baseline) {
        text(typeface, size, rgb, text, right - width(typeface, size, text), baseline);
    }

    float width(Typeface typeface, double size, String text) {
        return font(typeface, size).calcTextSizeAX(Math.round(lineHeight(size)), Float.MAX_VALUE, 0, text);
    }

    void box(double x, double y, double width, double height, double radius, int rgb, double alpha) {
        list.addRectFilled(left + (float) x, top + (float) y, left + (float) (x + width), top + (float) (y + height),
                color(rgb, alpha), (float) radius);
    }

    void dot(double x, double y, double radius, int rgb, double alpha) {
        list.addCircleFilled(left + (float) x, top + (float) y, (float) radius, color(rgb, alpha));
    }

    void line(double x1, double y1, double x2, double y2, double width, int rgb) {
        list.addLine(left + (float) x1, top + (float) y1, left + (float) x2, top + (float) y2, color(rgb, 1), (float) width);
    }

    /** The area between two samples and the floor. The colour of each corner depends on its height. */
    void gradient(double x1, double y1, double x2, double y2, double ceiling, double floor, int rgb) {
        double[][] corners = {{x1, y1}, {x2, y2}, {x2, floor}, {x1, y1}, {x2, floor}, {x1, floor}};
        ImVec2 white = ImGui.getFontTexUvWhitePixel();
        list.primReserve(corners.length, corners.length);
        for (double[] corner : corners) {
            double alpha = 0.38 - 0.36 * (corner[1] - ceiling) / (floor - ceiling);
            list.primVtx(left + (float) corner[0], top + (float) corner[1], white.x, white.y, color(rgb, alpha));
        }
    }
}
