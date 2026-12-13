package dev.omatheusmesmo.demo.profiling.reports;

import dev.omatheusmesmo.demo.profiling.events.AllocationBurstEvent;
import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;

/**
 * Builds account statement lines using temporary byte arrays and strings,
 * generating allocation pressure visible in allocation flamegraphs and JFR events.
 */
@ApplicationScoped
public class StatementExportService {

    private static final int LINE_BYTES = 256;
    // Volatile sink prevents JIT escape analysis from eliminating the allocations.
    private static volatile Object sink;

    public StatementSummary exportStatement(String accountId, int lines) {
        if (lines < 1) {
            throw new IllegalArgumentException("lines must be at least 1");
        }
        AllocationBurstEvent event = new AllocationBurstEvent();
        event.begin();
        int totalChars = 0;
        Object last = null;
        byte[] prefix = (accountId + ":").getBytes(StandardCharsets.ISO_8859_1);
        for (int i = 0; i < lines; i++) {
            byte[] row = new byte[LINE_BYTES];
            int copyLen = Math.min(prefix.length, row.length);
            System.arraycopy(prefix, 0, row, 0, copyLen);
            row[row.length - 1] = (byte) i;
            String formatted = new String(row, StandardCharsets.ISO_8859_1);
            last = formatted;
            totalChars += formatted.length();
        }
        sink = last;
        long allocatedBytes = (long) lines * LINE_BYTES;
        event.objects = lines;
        event.bytes = allocatedBytes;
        event.end();
        if (event.shouldCommit()) {
            event.commit();
        }
        return new StatementSummary(accountId, lines, allocatedBytes, totalChars);
    }

    public record StatementSummary(String accountId, int lines, long allocatedBytes, int totalChars) {
    }
}
