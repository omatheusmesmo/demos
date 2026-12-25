package dev.omatheusmesmo.demo.desktop;

import java.util.List;

/**
 * Everything the screen shows at one moment. It never changes, so any thread can build it and the UI thread can draw it.
 *
 * @param selected the process in the panel on the right, or {@code null} when no process matches the search
 * @param history  the memory of the selected process in MB, oldest first
 */
public record Snapshot(List<JavaProcess> rows, JavaProcess selected, List<Integer> history, String status) {

    public Snapshot {
        rows = List.copyOf(rows);
        history = List.copyOf(history);
    }

    public int selectedRow() {
        return selected == null ? -1 : rows.indexOf(selected);
    }

    public int historyCeiling() {
        int highest = history.stream().mapToInt(Integer::intValue).max().orElse(0);
        return Math.max(100, (highest / 100 + 1) * 100);
    }
}
