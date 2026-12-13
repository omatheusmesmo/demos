package dev.omatheusmesmo.demo.profiling.inventory;

import dev.omatheusmesmo.demo.profiling.events.LockContentionEvent;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.HashMap;
import java.util.Map;

/**
 * Coarse-grained synchronized inventory ledger that serializes all SKUs under one monitor.
 */
@ApplicationScoped
public class InventoryLedgerService {

    private final Object ledgerLock = new Object();
    private final Map<String, Integer> reservations = new HashMap<>();

    public ReservationRecord reserve(String sku, int quantity, long holdMillis) {
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1");
        }
        if (holdMillis < 0) {
            throw new IllegalArgumentException("holdMillis must be non-negative");
        }
        long start = System.nanoTime();
        LockContentionEvent event = new LockContentionEvent();
        event.begin();
        long waitNanos;
        long holdNanos;
        int totalReserved;
        synchronized (ledgerLock) {
            waitNanos = System.nanoTime() - start;
            long heldFrom = System.nanoTime();
            if (holdMillis > 0) {
                try {
                    Thread.sleep(holdMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            totalReserved = reservations.merge(sku, quantity, Integer::sum);
            holdNanos = System.nanoTime() - heldFrom;
        }
        event.waitNanos = waitNanos;
        event.holdNanos = holdNanos;
        event.end();
        if (event.shouldCommit()) {
            event.commit();
        }
        return new ReservationRecord(sku, quantity, totalReserved, waitNanos, holdNanos, Thread.currentThread().getName());
    }

    public record ReservationRecord(
            String sku,
            int quantity,
            int totalReserved,
            long waitNanos,
            long holdNanos,
            String thread) {
    }
}
