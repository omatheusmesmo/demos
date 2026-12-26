package dev.omatheusmesmo.demo.desktop.swt.quarkus;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.swt.MonitorShell;
import io.quarkiverse.desktop.swt.SwtStartupEvent;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

@Singleton
public class MainWindow {

    @Inject
    Monitor monitor;

    void open(@Observes SwtStartupEvent event) {
        new MonitorShell(event.display(), monitor).open();
    }
}
