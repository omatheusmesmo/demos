package dev.omatheusmesmo.demo.desktop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * What the application does, without any toolkit. Every method is safe to call from any thread and returns what to show.
 *
 * <p>The processes are invented and the seed is fixed, so every toolkit draws the same numbers.
 */
public final class Monitor {

    public static final int HISTORY = 60;
    public static final int REGIONS = 288;
    public static final int REGIONS_IN_ROW = 36;

    private static final String[] NAMES = {
            "orders-api", "payments-api", "inventory-worker", "catalog-search", "mail-sender", "report-builder",
            "auth-gateway", "event-relay", "image-resizer", "price-watcher", "build-daemon", "language-server"
    };

    private final List<SimulatedHeap> heaps = new ArrayList<>();
    private List<JavaProcess> processes = List.of();
    private String search = "";
    private long selectedPid;

    /** The monitor starts with a full chart, so that the first picture is complete. */
    public Monitor() {
        Random random = new Random(42);
        for (int i = 0; i < NAMES.length; i++) {
            heaps.add(new SimulatedHeap(4100 + i * 137L, NAMES[i], random));
        }
        for (int i = 0; i < HISTORY; i++) {
            refresh();
        }
    }

    public synchronized Snapshot refresh() {
        processes = heaps.stream().map(SimulatedHeap::next).toList();
        return snapshot();
    }

    public synchronized Snapshot search(String text) {
        search = text.strip().toLowerCase(Locale.ROOT);
        return snapshot();
    }

    public synchronized Snapshot select(long pid) {
        selectedPid = pid;
        return snapshot();
    }

    public synchronized Snapshot collectGarbage() {
        JavaProcess selected = snapshot().selected();
        if (selected != null) {
            heaps.get(processes.indexOf(selected)).collectAll();
        }
        return refresh();
    }

    public synchronized Snapshot snapshot() {
        List<JavaProcess> rows = processes.stream().filter(this::matches).toList();
        JavaProcess selected = rows.stream().filter(process -> process.pid() == selectedPid).findFirst()
                .orElse(rows.isEmpty() ? null : rows.getFirst());
        int memory = rows.stream().mapToInt(JavaProcess::memoryMb).sum();
        String status = String.format(Locale.ROOT, "%d processes, %,d MB in use", rows.size(), memory);
        return new Snapshot(rows, selected, status);
    }

    private boolean matches(JavaProcess process) {
        return process.name().contains(search) || Long.toString(process.pid()).contains(search);
    }
}
