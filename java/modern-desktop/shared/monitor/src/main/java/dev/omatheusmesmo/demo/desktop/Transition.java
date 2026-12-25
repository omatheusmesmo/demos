package dev.omatheusmesmo.demo.desktop;

/**
 * The short movement between two snapshots: the chart slides one sample to the left and the regions that changed fade to
 * their new colour, from left to right. Only the arithmetic is here, each toolkit draws in its own way.
 */
public final class Transition {

    private static final double LENGTH_NANOS = 600_000_000;

    private final Snapshot from;
    private final Snapshot to;
    private final long startedAt;

    private Transition(Snapshot from, Snapshot to, long startedAt) {
        this.from = from;
        this.to = to;
        this.startedAt = startedAt;
    }

    /** A screen that does not move. */
    public static Transition still(Snapshot snapshot) {
        return new Transition(snapshot, snapshot, System.nanoTime() - (long) LENGTH_NANOS);
    }

    public Transition next(Snapshot snapshot) {
        return new Transition(to, snapshot, System.nanoTime());
    }

    public Snapshot snapshot() {
        return to;
    }

    public boolean running() {
        return elapsed() < 1;
    }

    /** How many samples the chart is still to the right of its place, from one to zero. */
    public double samplesToSlide() {
        return sameProcess() && !from.selected().history().equals(to.selected().history()) ? 1 - eased(elapsed()) : 0;
    }

    public int regionRgb(int region) {
        int after = to.selected().regions().get(region).rgb();
        if (!sameProcess()) {
            return after;
        }
        double column = region % Monitor.REGIONS_IN_ROW / (double) Monitor.REGIONS_IN_ROW;
        double progress = Math.clamp(elapsed() * 2 - column, 0, 1);
        return Palette.mix(from.selected().regions().get(region).rgb(), after, eased(progress));
    }

    private boolean sameProcess() {
        return from.selected() != null && to.selected() != null && from.selected().pid() == to.selected().pid();
    }

    private double elapsed() {
        return Math.min(1, (System.nanoTime() - startedAt) / LENGTH_NANOS);
    }

    private static double eased(double progress) {
        return 1 - Math.pow(1 - progress, 3);
    }
}
