package dev.omatheusmesmo.demo.desktop.swing;

import com.formdev.flatlaf.FlatDarkLaf;
import dev.omatheusmesmo.demo.desktop.Preferences;
import java.awt.EventQueue;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/** The components of Swing as FlatLaf draws them. Without FlatLaf they still look like Java did in 1998. */
public final class SwingPreferences {

    private final JPanel form = new JPanel(new GridBagLayout());
    private int row;

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            if (args.length == 0) {
                FlatDarkLaf.setup();
            }
            new SwingPreferences().open();
        });
    }

    private void open() {
        JProgressBar used = new JProgressBar();
        used.setValue((int) (Preferences.USED * 100));
        JPanel buttons = new JPanel();
        buttons.add(new JButton("Cancel"));
        JButton apply = new JButton("Apply");
        buttons.add(apply);

        add("Application", new JTextField(Preferences.NAME, 20));
        add("Collector", new JComboBox<>(Preferences.COLLECTORS.toArray()));
        add("Largest heap", new JSlider(Preferences.HEAP_MIN_MB, Preferences.HEAP_MAX_MB, Preferences.HEAP_MB));
        add("", new JCheckBox("Refresh every second", true));
        add("", new JCheckBox("Warn about long pauses"));
        add("Heap in use", used);
        add("", buttons);

        JFrame window = new JFrame(Preferences.TITLE);
        window.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        window.add(form);
        window.getRootPane().setDefaultButton(apply);
        window.setSize(520, 420);
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    private void add(String title, JComponent component) {
        Insets space = new Insets(8, 12, 8, 12);
        form.add(new JLabel(title), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_END, 0, space, 0, 0));
        form.add(component, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START,
                GridBagConstraints.HORIZONTAL, space, 0, 0));
    }
}
