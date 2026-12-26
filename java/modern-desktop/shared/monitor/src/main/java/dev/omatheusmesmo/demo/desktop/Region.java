package dev.omatheusmesmo.demo.desktop;

/** What G1 keeps in one region of the heap. */
public enum Region {
    FREE("Free", Palette.FREE),
    EDEN("Eden", Palette.MINT),
    SURVIVOR("Survivor", Palette.LILAC),
    OLD("Old", Palette.SKY);

    private final String title;
    private final int rgb;

    Region(String title, int rgb) {
        this.title = title;
        this.rgb = rgb;
    }

    public String title() {
        return title;
    }

    public int rgb() {
        return rgb;
    }
}
