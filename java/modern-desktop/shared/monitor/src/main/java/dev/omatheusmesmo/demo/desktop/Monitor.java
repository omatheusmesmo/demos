package dev.omatheusmesmo.demo.desktop;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What the application does, without any toolkit. Every method is safe to call from any thread and returns what to show.
 */
public final class Monitor {

    public static final int HISTORY = 60;

    private final ProcessSource source;
    private final Map<Long, Deque<Integer>> history = new HashMap<>();
    private List<JavaProcess> processes = List.of();
    private String search = "";
    private long selectedPid = -1;

    public Monitor(ProcessSource source) {
        this.source = source;
    }

    /** A monitor that already has a full chart, so that the first picture is complete. */
    public static Monitor started() {
        Monitor monitor = new Monitor(ProcessSource.fromEnvironment());
        int samples = "live".equals(System.getenv("DEMO_SOURCE")) ? 1 : HISTORY;
        for (int i = 0; i < samples; i++) {
            monitor.refresh();
        }
        return monitor;
    }

    public synchronized Snapshot refresh() {
        processes = source.sample();
        history.keySet().retainAll(processes.stream().map(JavaProcess::pid).toList());
        for (JavaProcess process : processes) {
            Deque<Integer> samples = history.computeIfAbsent(process.pid(), pid -> new ArrayDeque<>());
            samples.addLast(process.memoryMb());
            if (samples.size() > HISTORY) {
                samples.removeFirst();
            }
        }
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

    public Snapshot collectGarbage() {
        JavaProcess selected = snapshot().selected();
        if (selected != null) {
            source.collectGarbage(selected.pid());
        }
        return refresh();
    }

    public synchronized Snapshot snapshot() {
        List<JavaProcess> rows = processes.stream().filter(this::matches).toList();
        JavaProcess selected = rows.stream().filter(process -> process.pid() == selectedPid).findFirst()
                .orElse(rows.isEmpty() ? null : rows.getFirst());
        List<Integer> samples = selected == null ? List.of() : List.copyOf(history.get(selected.pid()));
        int memory = rows.stream().mapToInt(JavaProcess::memoryMb).sum();
        return new Snapshot(rows, selected, samples, String.format(Locale.ROOT, "%d processes, %,d MB in use", rows.size(), memory));
    }

    private boolean matches(JavaProcess process) {
        return process.name().toLowerCase(Locale.ROOT).contains(search) || Long.toString(process.pid()).contains(search);
    }
}
