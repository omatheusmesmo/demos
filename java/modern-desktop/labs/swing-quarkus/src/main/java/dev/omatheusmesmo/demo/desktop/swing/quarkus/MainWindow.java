package dev.omatheusmesmo.demo.desktop.swing.quarkus;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.swing.MonitorView;
import dev.omatheusmesmo.demo.desktop.swing.Theme;
import io.quarkiverse.desktop.awt.DesktopStartupEvent;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import javax.swing.JFrame;

@Singleton
public class MainWindow extends JFrame {

    @Inject
    Monitor monitor;

    void open(@Observes DesktopStartupEvent event) {
        Theme.install();
        setTitle("Java processes");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        add(new MonitorView(monitor));
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }
}
