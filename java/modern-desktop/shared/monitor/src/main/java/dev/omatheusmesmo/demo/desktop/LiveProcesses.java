package dev.omatheusmesmo.demo.desktop;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Java processes of this computer. Memory and threads come from {@code /proc}, so they are zero outside Linux.
 */
public final class LiveProcesses implements ProcessSource {

    private record CpuTime(Duration used, long takenAt) {
    }

    private final Map<Long, CpuTime> previous = new HashMap<>();

    @Override
    public synchronized List<JavaProcess> sample() {
        return ProcessHandle.allProcesses().filter(LiveProcesses::isJava).map(this::describe).toList();
    }

    @Override
    public void collectGarbage(long pid) {
        try {
            new ProcessBuilder("jcmd", Long.toString(pid), "GC.run")
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException e) {
            throw new IllegalStateException("jcmd did not start, is the bin directory of a JDK on the PATH?", e);
        }
    }

    private static boolean isJava(ProcessHandle process) {
        return process.info().command().map(command -> Path.of(command).getFileName().toString())
                .filter(name -> name.equals("java") || name.equals("java.exe")).isPresent();
    }

    private JavaProcess describe(ProcessHandle process) {
        Map<String, String> status = status(process.pid());
        return new JavaProcess(process.pid(), "java", number(status.get("VmRSS")) / 1024, cpuPercent(process),
                number(status.get("Threads")));
    }

    private double cpuPercent(ProcessHandle process) {
        CpuTime now = new CpuTime(process.info().totalCpuDuration().orElse(Duration.ZERO), System.nanoTime());
        CpuTime before = previous.put(process.pid(), now);
        if (before == null || now.takenAt == before.takenAt) {
            return 0;
        }
        return Math.round(1000.0 * now.used.minus(before.used).toNanos() / (now.takenAt - before.takenAt)) / 10.0;
    }

    private static Map<String, String> status(long pid) {
        Map<String, String> fields = new HashMap<>();
        try {
            for (String line : Files.readAllLines(Path.of("/proc", Long.toString(pid), "status"))) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    fields.put(line.substring(0, colon), line.substring(colon + 1).strip());
                }
            }
        } catch (IOException processEndedOrNotLinux) {
            return Map.of();
        }
        return fields;
    }

    private static int number(String field) {
        return field == null ? 0 : Integer.parseInt(field.split(" ")[0]);
    }
}
