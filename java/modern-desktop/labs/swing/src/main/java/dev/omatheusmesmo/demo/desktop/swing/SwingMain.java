package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.Monitor;
import java.awt.EventQueue;
import javax.swing.JFrame;
import javax.swing.WindowConstants;

public final class SwingMain {

    private SwingMain() {
    }

    public static void main(String[] args) {
        Monitor monitor = Monitor.started();
        EventQueue.invokeLater(() -> {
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
