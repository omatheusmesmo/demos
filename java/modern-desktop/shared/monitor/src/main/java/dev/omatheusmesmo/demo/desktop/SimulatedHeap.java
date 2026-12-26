package dev.omatheusmesmo.demo.desktop;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Random;
import java.util.function.Supplier;

/**
 * An invented application whose heap behaves like one of G1: new objects fill free regions, a young collection moves the
 * few that are still in use, and what survives twice grows old.
 */
final class SimulatedHeap {

    private final long pid;
    private final String name;
    private final int regionMb;
    private final int allocation;
    private final int youngLimit;
    private final int threads;
    private final Random random;
    private final Region[] regions = new Region[Monitor.REGIONS];
    private final Deque<Integer> history = new ArrayDeque<>();
    private int uptimeSeconds;
    private double lastPauseMs;

    SimulatedHeap(long pid, String name, Random random) {
        this.pid = pid;
        this.name = name;
        this.random = random;
        regionMb = 1 << random.nextInt(3);
        allocation = 4 + random.nextInt(9);
        youngLimit = 70 + random.nextInt(70);
        threads = 18 + random.nextInt(60);
        uptimeSeconds = 600 + random.nextInt(90_000);
        Arrays.fill(regions, Region.FREE);
        Arrays.fill(regions, 0, 30 + random.nextInt(50), Region.OLD);
    }

    JavaProcess next() {
        uptimeSeconds++;
        if (count(Region.EDEN) > youngLimit) {
            collectYoung();
        } else {
            fill(Region.EDEN, allocation / 2 + random.nextInt(allocation));
        }
        history.addLast((Monitor.REGIONS - count(Region.FREE)) * regionMb);
        if (history.size() > Monitor.HISTORY) {
            history.removeFirst();
        }
        return new JavaProcess(pid, name, uptime(), Monitor.REGIONS * regionMb, Math.round(random.nextDouble() * 240) / 10.0,
                threads + random.nextInt(4), lastPauseMs, history.stream().toList(), Arrays.asList(regions));
    }

    /** What {@code jcmd GC.run} does: the young regions go and the old ones move together to the start of the heap. */
    void collectAll() {
        int old = Math.max(20, count(Region.OLD) * 3 / 5);
        Arrays.fill(regions, Region.FREE);
        Arrays.fill(regions, 0, old, Region.OLD);
        lastPauseMs = 30 + random.nextInt(200) / 10.0;
    }

    private void collectYoung() {
        if (count(Region.OLD) > Monitor.REGIONS / 3) {
            replace(Region.OLD, () -> random.nextInt(3) == 0 ? Region.FREE : Region.OLD);
        }
        replace(Region.SURVIVOR, () -> random.nextInt(3) == 0 ? Region.OLD : Region.FREE);
        replace(Region.EDEN, () -> Region.FREE);
        fill(Region.SURVIVOR, 5 + random.nextInt(7));
        lastPauseMs = 2 + random.nextInt(90) / 10.0;
    }

    private void replace(Region kind, Supplier<Region> next) {
        for (int i = 0; i < regions.length; i++) {
            if (regions[i] == kind) {
                regions[i] = next.get();
            }
        }
    }

    /** G1 hands out free regions in short runs, so the map gets its patches from here. */
    private void fill(Region kind, int amount) {
        int region = random.nextInt(regions.length);
        for (int left = Math.min(amount, count(Region.FREE)); left > 0; region = (region + 1) % regions.length) {
            if (regions[region] == Region.FREE) {
                regions[region] = kind;
                left--;
                if (random.nextInt(4) == 0) {
                    region = random.nextInt(regions.length);
                }
            }
        }
    }

    private int count(Region kind) {
        return (int) Arrays.stream(regions).filter(kind::equals).count();
    }

    private String uptime() {
        return "%d h %02d min".formatted(uptimeSeconds / 3600, uptimeSeconds / 60 % 60);
    }
}
