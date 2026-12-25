package dev.omatheusmesmo.demo.desktop.sdl;

import dev.omatheusmesmo.demo.desktop.Typeface;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/** Boxes, text and lines as triangles. The whole screen reaches the GPU in one call. */
final class Canvas {

    private static final int MAX_VERTICES = 60_000;
    private static final int FLOATS = 8;
    private static final int[] TWO_TRIANGLES = {0, 1, 2, 0, 2, 3};
    /** The middle of the disc with three pixels, which is always white. */
    private static final double WHITE_X = Atlas.discX(3) + 1.5;
    private static final double WHITE_Y = 1.5;

    private final MemorySegment renderer;
    private final MemorySegment texture;
    private final MemorySegment vertices = Arena.global().allocate(ValueLayout.JAVA_FLOAT, (long) MAX_VERTICES * FLOATS);
    private final Atlas atlas = Atlas.load();
    private double left;
    private double top;
    private int count;

    Canvas(MemorySegment window) {
        renderer = Sdl.createRenderer(window);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rgba = arena.allocate(atlas.pixels().length * 4L);
            for (int i = 0; i < atlas.pixels().length; i++) {
                rgba.set(ValueLayout.JAVA_INT, i * 4L, atlas.pixels()[i] << 24 | 0xffffff);
            }
            texture = Sdl.createTexture(renderer, atlas.side(), rgba);
        }
    }

    /** Everything drawn after this is measured from this corner. */
    Canvas from(double x, double y) {
        left = x;
        top = y;
        return this;
    }

    void text(Typeface typeface, double size, int rgb, String text, double x, double baseline) {
        Atlas.Face face = atlas.face(typeface, size);
        double y = Math.round(baseline - face.ascent());
        for (char character : text.toCharArray()) {
            Atlas.Letter letter = face.letter(character);
            picture(Math.round(x) - 1.0, y, letter.width(), face.height(), letter.x(), letter.y(), letter.width(), face.height(), rgb, 1);
            x += letter.advance();
        }
    }

    void textRight(Typeface typeface, double size, int rgb, String text, double right, double baseline) {
        text(typeface, size, rgb, text, right - width(typeface, size, text), baseline);
    }

    float width(Typeface typeface, double size, String text) {
        return atlas.face(typeface, size).width(text);
    }

    /** Nine pieces: four quarters of a disc in the corners, and the middle of the disc stretched over the rest. */
    void box(double x, double y, double width, double height, double radius, int rgb, double alpha) {
        int diameter = (int) Math.round(radius * 2);
        if (diameter < 2) {
            quad(new double[] {x, y, x + width, y, x + width, y + height, x, y + height}, rgb, new double[] {alpha, alpha, alpha, alpha});
            return;
        }
        double half = diameter / 2.0;
        double[] across = {0, half, width - half, width};
        double[] down = {0, half, height - half, height};
        double[] inDisc = {0, half, half, diameter};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                picture(x + across[column], y + down[row], across[column + 1] - across[column], down[row + 1] - down[row],
                        Atlas.discX(diameter) + inDisc[column], inDisc[row], inDisc[column + 1] - inDisc[column],
                        inDisc[row + 1] - inDisc[row], rgb, alpha);
            }
        }
    }

    void dot(double x, double y, double radius, int rgb, double alpha) {
        box(x - radius, y - radius, radius * 2, radius * 2, radius, rgb, alpha);
    }

    /** The edges of the line fade out over one more pixel, which is all the smoothing it gets. */
    void line(double x1, double y1, double x2, double y2, double width, int rgb) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        double nx = -(y2 - y1) / length;
        double ny = (x2 - x1) / length;
        double solid = (width - 1) / 2;
        double faded = solid + 1;
        quad(new double[] {x1 - nx * solid, y1 - ny * solid, x2 - nx * solid, y2 - ny * solid,
                x2 + nx * solid, y2 + ny * solid, x1 + nx * solid, y1 + ny * solid}, rgb, new double[] {1, 1, 1, 1});
        for (int side = -1; side <= 1; side += 2) {
            quad(new double[] {x1 + nx * solid * side, y1 + ny * solid * side, x2 + nx * solid * side, y2 + ny * solid * side,
                    x2 + nx * faded * side, y2 + ny * faded * side, x1 + nx * faded * side, y1 + ny * faded * side},
                    rgb, new double[] {1, 1, 0, 0});
        }
    }

    /** The area between two samples and the floor. The alpha of each corner depends on its height. */
    void gradient(double x1, double y1, double x2, double y2, double ceiling, double floor, int rgb) {
        double slope = 0.36 / (floor - ceiling);
        quad(new double[] {x1, y1, x2, y2, x2, floor, x1, floor}, rgb,
                new double[] {0.38 - slope * (y1 - ceiling), 0.38 - slope * (y2 - ceiling), 0.02, 0.02});
    }

    void present() {
        Sdl.renderTriangles(renderer, texture, vertices, count);
        Sdl.present(renderer);
        count = 0;
    }

    private void picture(double x, double y, double width, double height, double u, double v, double uWidth, double vHeight,
            int rgb, double alpha) {
        double[] rights = {0, 1, 1, 0};
        double[] downs = {0, 0, 1, 1};
        for (int corner : TWO_TRIANGLES) {
            vertex(x + width * rights[corner], y + height * downs[corner], rgb, alpha,
                    u + uWidth * rights[corner], v + vHeight * downs[corner]);
        }
    }

    private void quad(double[] corners, int rgb, double[] alphas) {
        for (int corner : TWO_TRIANGLES) {
            vertex(corners[corner * 2], corners[corner * 2 + 1], rgb, alphas[corner], WHITE_X, WHITE_Y);
        }
    }

    private void vertex(double x, double y, int rgb, double alpha, double u, double v) {
        long at = (long) count++ * FLOATS;
        put(at, left + x);
        put(at + 1, top + y);
        put(at + 2, (rgb >> 16) / 255.0);
        put(at + 3, (rgb >> 8 & 0xff) / 255.0);
        put(at + 4, (rgb & 0xff) / 255.0);
        put(at + 5, alpha);
        put(at + 6, u / atlas.side());
        put(at + 7, v / atlas.side());
    }

    private void put(long index, double value) {
        vertices.setAtIndex(ValueLayout.JAVA_FLOAT, index, (float) value);
    }
}
