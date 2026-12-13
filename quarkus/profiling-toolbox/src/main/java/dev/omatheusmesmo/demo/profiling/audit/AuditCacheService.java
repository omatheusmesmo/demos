package dev.omatheusmesmo.demo.profiling.audit;

import dev.omatheusmesmo.demo.profiling.events.RetainedMemoryEvent;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Unbounded in-memory audit snapshot cache with no eviction policy, creating a
 * deterministic dominator chain from a static GC root in heap dumps.
 */
@ApplicationScoped
public class AuditCacheService {

    private static final int MEGABYTE = 1024 * 1024;
    private static final List<AuditSnapshot> SNAPSHOT_CACHE = new ArrayList<>();

    public synchronized AuditCacheStatus retain(int megabytes, String source) {
        if (megabytes < 1) {
            throw new IllegalArgumentException("megabytes must be at least 1");
        }
        byte[] payload = new byte[megabytes * MEGABYTE];
        SNAPSHOT_CACHE.add(new AuditSnapshot(UUID.randomUUID().toString(), Instant.now(), source, payload));
        return recordState();
    }

    public synchronized AuditCacheStatus status() {
        return new AuditCacheStatus(SNAPSHOT_CACHE.size(), retainedBytes());
    }

    public synchronized AuditCacheStatus clear() {
        SNAPSHOT_CACHE.clear();
        return recordState();
    }

    private long retainedBytes() {
        long total = 0;
        for (AuditSnapshot snapshot : SNAPSHOT_CACHE) {
            total += snapshot.payload().length;
        }
        return total;
    }

    private AuditCacheStatus recordState() {
        long bytes = retainedBytes();
        RetainedMemoryEvent event = new RetainedMemoryEvent();
        event.begin();
        event.retainedBytes = bytes;
        event.end();
        if (event.shouldCommit()) {
            event.commit();
        }
        return new AuditCacheStatus(SNAPSHOT_CACHE.size(), bytes);
    }

    public record AuditSnapshot(String id, Instant capturedAt, String source, byte[] payload) {
    }

    public record AuditCacheStatus(int entries, long retainedBytes) {
    }
}
