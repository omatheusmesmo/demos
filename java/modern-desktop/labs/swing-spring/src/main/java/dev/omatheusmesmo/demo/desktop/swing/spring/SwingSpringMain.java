package dev.omatheusmesmo.demo.desktop.swing.spring;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.swing.MonitorView;
import dev.omatheusmesmo.demo.desktop.swing.Theme;
import java.awt.EventQueue;
import javax.swing.JFrame;
import javax.swing.WindowConstants;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SwingSpringMain {

    public static void main(String[] args) {
        new SpringApplicationBuilder(SwingSpringMain.class).headless(false).run(args);
    }

    @Bean
    Monitor monitor() {
        return Monitor.started();
    }

    @Bean
    ApplicationRunner window(Monitor monitor) {
        return args -> EventQueue.invokeLater(() -> {
            Theme.install();
            JFrame window = new JFrame("Java processes");
            window.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            window.add(new MonitorView(monitor));
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
