package dev.omatheusmesmo.demo.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MonitorTest {

    private final Monitor monitor = Monitor.started();

    @Test
    void everyRunShowsTheSameNumbers() {
        assertEquals(monitor.snapshot(), Monitor.started().snapshot());
    }

    @Test
    void theFirstSnapshotHasAFullChart() {
        assertEquals(Monitor.HISTORY, monitor.snapshot().history().size());
        assertEquals(12, monitor.snapshot().rows().size());
    }

    @Test
    void theHistoryKeepsOnlyTheLastSamples() {
        Snapshot next = monitor.refresh();
        assertEquals(Monitor.HISTORY, next.history().size());
        assertEquals(next.selected().memoryMb(), next.history().getLast());
    }

    @Test
    void searchFindsNamesAndPidsAndMovesTheSelection() {
        Snapshot found = monitor.search("  Payments ");
        assertEquals("payments-api", found.selected().name());
        assertEquals(1, found.rows().size());
        assertEquals("orders-api", monitor.search("4100").selected().name());
    }

    @Test
    void theSelectionComesBackWhenTheSearchIsCleared() {
        long pid = monitor.snapshot().rows().get(5).pid();
        monitor.select(pid);
        monitor.search("orders");
        assertEquals(pid, monitor.search("").selected().pid());
    }

    @Test
    void aSearchWithoutResultsShowsNothing() {
        Snapshot empty = monitor.search("cobol");
        assertNull(empty.selected());
        assertTrue(empty.history().isEmpty());
        assertEquals(-1, empty.selectedRow());
        assertEquals("0 processes, 0 MB in use", empty.status());
    }

    @Test
    void garbageCollectionReducesTheMemoryOfTheSelectedProcess() {
        Snapshot before = highestPoint();
        assertTrue(monitor.collectGarbage().selected().memoryMb() < before.selected().memoryMb());
    }

    @Test
    void theChartHasRoomAboveTheHighestSample() {
        Snapshot snapshot = monitor.snapshot();
        assertTrue(snapshot.history().stream().allMatch(sample -> sample < snapshot.historyCeiling()));
    }

    private Snapshot highestPoint() {
        Snapshot now = monitor.refresh();
        Snapshot next = monitor.refresh();
        while (next.selected().memoryMb() > now.selected().memoryMb()) {
            now = next;
            next = monitor.refresh();
        }
        do {
            now = monitor.refresh();
        } while (now.selected().memoryMb() < next.selected().memoryMb() + 100);
        return now;
    }
}
