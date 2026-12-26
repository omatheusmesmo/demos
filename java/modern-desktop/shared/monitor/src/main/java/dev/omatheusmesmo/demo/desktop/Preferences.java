package dev.omatheusmesmo.demo.desktop;

import java.util.List;

/** What the second window of every lab shows with the standard components of its toolkit and no styling at all. */
public final class Preferences {

    public static final String TITLE = "Preferences";
    public static final String NAME = "orders-api";
    public static final List<String> COLLECTORS = List.of("G1", "ZGC", "Parallel", "Serial");
    public static final int HEAP_MIN_MB = 128;
    public static final int HEAP_MAX_MB = 4096;
    public static final int HEAP_MB = 1152;
    public static final double USED = 0.62;

    private Preferences() {
    }
}
