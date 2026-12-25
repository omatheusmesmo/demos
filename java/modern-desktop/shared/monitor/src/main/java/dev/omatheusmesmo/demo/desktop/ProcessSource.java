package dev.omatheusmesmo.demo.desktop;

import java.util.List;

public interface ProcessSource {

    List<JavaProcess> sample();

    void collectGarbage(long pid);

    /**
     * The invented processes, or the ones of this computer when {@code DEMO_SOURCE=live}.
     */
    static ProcessSource fromEnvironment() {
        return "live".equals(System.getenv("DEMO_SOURCE")) ? new LiveProcesses() : new SampleProcesses();
    }
}
