package dev.omatheusmesmo.demo.desktop;

/** The colours of the screen as RGB, the same ones in every toolkit. */
public final class Palette {

    public static final int GROUND = 0x1d1922;
    public static final int SIDE = 0x17131b;
    public static final int PANEL = 0x2a2431;
    public static final int FREE = 0x282330;
    public static final int HAIRLINE = 0x463f52;
    public static final int TEXT = 0xece4f2;
    public static final int TEXT_DIM = 0xa79db4;
    /** The main button and the selected process. The benchmark waits for the button to have this colour. */
    public static final int CREMA = 0xecc58a;
    public static final int MINT = 0x8fd6bd;
    public static final int ROSE = 0xee93ab;
    public static final int LILAC = 0xb7a6f2;
    public static final int SKY = 0x86b9ec;

    private Palette() {
    }

    public static String css(int rgb) {
        return "#%06x".formatted(rgb);
    }

    /** The colour between two others: {@code 0} gives the first one and {@code 1} the second one. */
    public static int mix(int from, int to, double amount) {
        int red = channel(from >> 16, to >> 16, amount);
        int green = channel(from >> 8, to >> 8, amount);
        return red << 16 | green << 8 | channel(from, to, amount);
    }

    private static int channel(int from, int to, double amount) {
        return (int) Math.round((from & 0xff) + ((to & 0xff) - (from & 0xff)) * amount);
    }
}
