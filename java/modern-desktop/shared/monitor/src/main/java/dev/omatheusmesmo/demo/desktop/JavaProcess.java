package dev.omatheusmesmo.demo.desktop;

import java.util.List;

/**
 * One application at one moment.
 *
 * @param history the memory in MB of the last samples, oldest first
 * @param regions the heap, region by region
 */
public record JavaProcess(long pid, String name, String uptime, int heapMb, double cpuPercent, int threads,
        double lastPauseMs, List<Integer> history, List<Region> regions) {

    public JavaProcess {
        history = List.copyOf(history);
        regions = List.copyOf(regions);
    }

    public int memoryMb() {
        return history.getLast();
    }

    public String details() {
        return "pid " + pid + "   Java 25   G1   up " + uptime;
    }

    public long count(Region region) {
        return regions.stream().filter(region::equals).count();
    }

    /** The top of the chart: a round number a little above the highest sample. */
    public int ceilingMb() {
        int highest = history.stream().mapToInt(Integer::intValue).max().orElseThrow();
        return (highest * 23 / 20 / 100 + 1) * 100;
    }

    /** The memory that a collection freed just before this sample, or zero when there was none. */
    public int freedMb(int sample) {
        return sample == 0 ? 0 : Math.max(0, history.get(sample - 1) - history.get(sample));
    }
}
