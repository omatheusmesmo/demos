package dev.omatheusmesmo.demo.desktop.sdl;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/** Rectangles, text and lines as triangles. The whole screen reaches the GPU in one call. */
final class Canvas {

    private static final int MAX_VERTICES = 60_000;
    private static final int FLOATS = 8;

    private final MemorySegment renderer;
    private final MemorySegment texture;
    private final MemorySegment vertices = Arena.global().allocate(ValueLayout.JAVA_FLOAT, (long) MAX_VERTICES * FLOATS);
    private final Font font = Font.load();
    private int count;

    Canvas(MemorySegment window) {
        renderer = Sdl.createRenderer(window);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rgba = arena.allocate(font.pixels().length * 4L);
            for (int i = 0; i < font.pixels().length; i++) {
                rgba.set(ValueLayout.JAVA_INT, i * 4L, font.pixels()[i] << 24 | 0xffffff);
            }
            texture = Sdl.createTexture(renderer, font.side(), rgba);
        }
    }

    void fill(float x, float y, float width, float height, int rgb) {
        quad(new float[] {x, y, x + width, y, x + width, y + height, x, y + height}, rgb, 1, 1);
    }

    void box(float x, float y, float width, float height, int border, int inside) {
        fill(x, y, width, height, border);
        fill(x + 1, y + 1, width - 2, height - 2, inside);
    }

    float text(String text, int size, float x, float y, int rgb) {
        Font.Face face = font.faces().get(size);
        for (char character : text.toCharArray()) {
            Font.Letter letter = face.letter(character);
            float left = Math.round(x);
            float right = left + letter.width();
            float bottom = y + face.height();
            float u = letter.x();
            float v = letter.y();
            vertex(left, y, rgb, 1, u, v);
            vertex(right, y, rgb, 1, u + letter.width(), v);
            vertex(right, bottom, rgb, 1, u + letter.width(), v + face.height());
            vertex(left, y, rgb, 1, u, v);
            vertex(right, bottom, rgb, 1, u + letter.width(), v + face.height());
            vertex(left, bottom, rgb, 1, u, v + face.height());
            x += letter.advance();
        }
        return x;
    }

    void textRight(String text, int size, float right, float y, int rgb) {
        text(text, size, right - font.faces().get(size).width(text), y, rgb);
    }

    void textCentered(String text, int size, float center, float y, int rgb) {
        text(text, size, center - font.faces().get(size).width(text) / 2, y, rgb);
    }

    /** The area between a line and the bottom of a chart. */
    void area(float x1, float y1, float x2, float y2, float bottom, int rgb, float alpha) {
        quad(new float[] {x1, y1, x2, y2, x2, bottom, x1, bottom}, rgb, alpha, alpha);
    }

    /** A line two pixels wide. Its edges fade out over one more pixel, which is all the smoothing it gets. */
    void line(float x1, float y1, float x2, float y2, int rgb) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        float nx = -(y2 - y1) / length;
        float ny = (x2 - x1) / length;
        quad(new float[] {x1 - nx, y1 - ny, x2 - nx, y2 - ny, x2 + nx, y2 + ny, x1 + nx, y1 + ny}, rgb, 1, 1);
        quad(new float[] {x1 - nx, y1 - ny, x2 - nx, y2 - ny, x2 - 2 * nx, y2 - 2 * ny, x1 - 2 * nx, y1 - 2 * ny}, rgb, 1, 0);
        quad(new float[] {x1 + nx, y1 + ny, x2 + nx, y2 + ny, x2 + 2 * nx, y2 + 2 * ny, x1 + 2 * nx, y1 + 2 * ny}, rgb, 1, 0);
    }

    void present() {
        Sdl.renderTriangles(renderer, texture, vertices, count);
        Sdl.present(renderer);
        count = 0;
    }

    private void quad(float[] corners, int rgb, float firstTwo, float lastTwo) {
        for (int corner : new int[] {0, 1, 2, 0, 2, 3}) {
            vertex(corners[corner * 2], corners[corner * 2 + 1], rgb, corner < 2 ? firstTwo : lastTwo, 2, 2);
        }
    }

    private void vertex(float x, float y, int rgb, float alpha, float u, float v) {
        long at = (long) count++ * FLOATS;
        put(at, x);
        put(at + 1, y);
        put(at + 2, (rgb >> 16) / 255f);
        put(at + 3, (rgb >> 8 & 0xff) / 255f);
        put(at + 4, (rgb & 0xff) / 255f);
        put(at + 5, alpha);
        put(at + 6, u / font.side());
        put(at + 7, v / font.side());
    }

    private void put(long index, float value) {
        vertices.setAtIndex(ValueLayout.JAVA_FLOAT, index, value);
    }
}
