package dev.omatheusmesmo.demo.desktop;

/** The colours of the screen as RGB, the same ones in every toolkit. */
public final class Palette {

    public static final int GROUND = 0x1d1922;
    public static final int PANEL = 0x26212c;
    public static final int HAIRLINE = 0x463f52;
    public static final int TEXT = 0xece4f2;
    public static final int TEXT_DIM = 0xa79db4;
    /** The strip at the top of the window. The benchmark waits for this colour, so nothing else may use it. */
    public static final int STRIP = 0xecc58a;
    public static final int ACCENT = 0x8fd6bd;

    private Palette() {
    }

    public static String css(int rgb) {
        return "#%06x".formatted(rgb);
    }
}
