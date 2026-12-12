package dev.omatheusmesmo.demos.invoicing.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class AuditLogTest {

    @TempDir
    public File folder;

    @Test
    public void appendsEveryEventOnItsOwnLine() throws Exception {
        File file = new File(folder, "audit.log");
        new AuditLog(file.getPath()).record("CREATED A");
        new AuditLog(file.getPath()).record("CREATED B");

        assertEquals(Arrays.asList("CREATED A", "CREATED B"), Files.readAllLines(file.toPath()));
    }
}
