package dev.omatheusmesmo.demo.desktop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Invented processes. The seed is fixed, so every toolkit draws the same numbers and no real process is on a screenshot.
 */
public final class SampleProcesses implements ProcessSource {

    private static final String[] NAMES = {
            "orders-api", "payments-api", "inventory-worker", "catalog-search", "mail-sender", "report-builder",
            "auth-gateway", "event-relay", "image-resizer", "price-watcher", "build-daemon", "language-server"
    };

    private final Random random = new Random(42);
    private final List<Heap> heaps = new ArrayList<>();

    public SampleProcesses() {
        for (int i = 0; i < NAMES.length; i++) {
            int floor = 60 + random.nextInt(260);
            heaps.add(new Heap(4100 + i * 137L, NAMES[i], floor, floor + 120 + random.nextInt(480), 18 + random.nextInt(60)));
        }
    }

    @Override
    public synchronized List<JavaProcess> sample() {
        return heaps.stream().map(heap -> heap.next(random)).toList();
    }

    @Override
    public synchronized void collectGarbage(long pid) {
        heaps.stream().filter(heap -> heap.pid == pid).forEach(Heap::collect);
    }

    /** A heap grows until its ceiling and falls back to its floor, which gives the usual saw shape. */
    private static final class Heap {

        private final long pid;
        private final String name;
        private final int floor;
        private final int ceiling;
        private final int threads;
        private int used;

        Heap(long pid, String name, int floor, int ceiling, int threads) {
            this.pid = pid;
            this.name = name;
            this.floor = floor;
            this.ceiling = ceiling;
            this.threads = threads;
            this.used = floor;
        }

        JavaProcess next(Random random) {
            used += 4 + random.nextInt(Math.max(1, (ceiling - floor) / 12));
            if (used > ceiling) {
                collect();
            }
            double cpu = Math.round(random.nextDouble() * 240) / 10.0;
            return new JavaProcess(pid, name, used, cpu, threads + random.nextInt(4));
        }

        void collect() {
            used = floor;
        }
    }
}
