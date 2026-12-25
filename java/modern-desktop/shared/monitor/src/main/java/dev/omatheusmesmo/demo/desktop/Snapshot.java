package dev.omatheusmesmo.demo.desktop;

import java.util.List;

/**
 * Everything the screen shows at one moment. It never changes, so any thread can build it and the UI thread can draw it.
 *
 * @param selected the process in the large part of the window, or {@code null} when no process matches the search
 */
public record Snapshot(List<JavaProcess> rows, JavaProcess selected, String status) {

    public Snapshot {
        rows = List.copyOf(rows);
    }

    public int selectedRow() {
        return selected == null ? -1 : rows.indexOf(selected);
    }
}
