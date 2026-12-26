package dev.omatheusmesmo.demo.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MonitorTest {

    private final Monitor monitor = new Monitor();

    @Test
    void everyRunShowsTheSameNumbers() {
        assertEquals(monitor.snapshot(), new Monitor().snapshot());
    }

    @Test
    void theFirstSnapshotHasAFullChart() {
        assertEquals(Monitor.HISTORY, monitor.snapshot().selected().history().size());
        assertEquals(12, monitor.snapshot().rows().size());
    }

    @Test
    void theHistoryKeepsOnlyTheLastSamples() {
        Snapshot next = monitor.refresh();
        assertEquals(Monitor.HISTORY, next.selected().history().size());
        assertEquals(monitor.snapshot().selected().history().get(1), monitor.refresh().selected().history().getFirst());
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
        assertEquals(-1, empty.selectedRow());
        assertEquals("0 processes, 0 MB in use", empty.status());
    }

    @Test
    void garbageCollectionEmptiesTheYoungRegionsOfTheSelectedProcess() {
        JavaProcess before = monitor.snapshot().selected();
        JavaProcess after = monitor.collectGarbage().selected();
        assertEquals(0, after.count(Region.SURVIVOR));
        assertTrue(after.count(Region.OLD) < before.count(Region.OLD));
        assertTrue(after.memoryMb() < before.memoryMb());
        assertEquals(before.memoryMb() - after.memoryMb(), after.freedMb(Monitor.HISTORY - 1));
    }

    @Test
    void theHeapNeverUsesMoreThanItsRegions() {
        for (int second = 0; second < 600; second++) {
            for (JavaProcess process : monitor.refresh().rows()) {
                assertEquals(Monitor.REGIONS, process.regions().size());
                assertTrue(process.memoryMb() > 0 && process.memoryMb() <= process.heapMb(), process.name());
            }
        }
    }

    @Test
    void theChartHasRoomAboveTheHighestSample() {
        for (JavaProcess process : monitor.snapshot().rows()) {
            assertTrue(process.history().stream().allMatch(sample -> sample < process.ceilingMb()));
        }
    }

    @Test
    void aStillTransitionDoesNotMoveAndANewSampleSlidesTheChart() {
        Transition still = Transition.still(monitor.snapshot());
        assertEquals(0, still.samplesToSlide());
        assertFalse(still.running());
        Transition moving = still.next(monitor.refresh());
        assertTrue(moving.running());
        assertTrue(moving.samplesToSlide() > 0);
    }

    @Test
    void mixingColoursReachesBothEnds() {
        assertEquals(Palette.MINT, Palette.mix(Palette.MINT, Palette.SKY, 0));
        assertEquals(Palette.SKY, Palette.mix(Palette.MINT, Palette.SKY, 1));
        assertEquals(0x808080, Palette.mix(0x000000, 0xffffff, 0.5));
    }
}
