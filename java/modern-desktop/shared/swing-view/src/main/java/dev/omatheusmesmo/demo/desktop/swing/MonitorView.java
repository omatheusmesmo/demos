package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Graphics;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** The whole screen. Whoever creates the window decides where the monitor comes from: main, CDI or Spring. */
public final class MonitorView extends JPanel {

    private final transient Monitor monitor;
    private final ProcessTable processes = new ProcessTable();
    private final JTable table = new JTable(processes);
    private final JTextField search = new JTextField(22);
    private final JLabel name = label(18, Palette.TEXT);
    private final JLabel memory = label(40, Palette.ACCENT);
    private final JLabel status = label(13, Palette.TEXT_DIM);
    private final MemoryChart chart = new MemoryChart();
    private final Timer everySecond = new Timer(1000, tick -> refresh());
    private boolean showing;

    public MonitorView(Monitor monitor) {
        super(new BorderLayout());
        this.monitor = monitor;
        setPreferredSize(new Dimension(1080, 680));
        add(strip(), BorderLayout.NORTH);
        add(content(), BorderLayout.CENTER);
        listen();
        show(monitor.snapshot());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        everySecond.start();
    }

    @Override
    public void removeNotify() {
        everySecond.stop();
        super.removeNotify();
    }

    @Override
    public void paint(Graphics graphics) {
        super.paint(graphics);
        EventQueue.invokeLater(() -> FirstFrame.shown(() ->
                EventQueue.invokeLater(() -> SwingUtilities.getWindowAncestor(this).dispose())));
    }

    private JPanel strip() {
        JPanel strip = new JPanel();
        strip.setBackground(Theme.color(Palette.STRIP));
        strip.setPreferredSize(new Dimension(0, 6));
        return strip;
    }

    private JPanel content() {
        JPanel header = new JPanel(new BorderLayout());
        header.add(titled("Java processes"), BorderLayout.WEST);
        header.add(search, BorderLayout.EAST);
        search.putClientProperty("JTextField.placeholderText", "Search by name or PID");

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);

        JPanel content = new JPanel(new BorderLayout(20, 16));
        content.setBorder(BorderFactory.createEmptyBorder(18, 24, 14, 24));
        content.add(header, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(details(), BorderLayout.EAST);
        content.add(status, BorderLayout.SOUTH);
        return content;
    }

    private JPanel details() {
        JPanel numbers = new JPanel(new BorderLayout());
        numbers.add(name, BorderLayout.NORTH);
        numbers.add(memory, BorderLayout.CENTER);

        JButton collect = new JButton("Run garbage collector");
        collect.addActionListener(click -> inBackground(monitor::collectGarbage));

        JPanel details = new JPanel(new BorderLayout(0, 18));
        details.setPreferredSize(new Dimension(360, 0));
        details.add(numbers, BorderLayout.NORTH);
        details.add(chart, BorderLayout.CENTER);
        details.add(collect, BorderLayout.SOUTH);
        return details;
    }

    private void listen() {
        table.getSelectionModel().addListSelectionListener(selection -> {
            int row = table.getSelectedRow();
            if (!showing && !selection.getValueIsAdjusting() && row >= 0) {
                JavaProcess process = processes.at(row);
                inBackground(() -> monitor.select(process.pid()));
            }
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                searched();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                searched();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                searched();
            }
        });
    }

    private void searched() {
        String text = search.getText();
        inBackground(() -> monitor.search(text));
    }

    private void refresh() {
        inBackground(monitor::refresh);
    }

    /** Sampling the processes may be slow, so it never runs on the event dispatch thread. */
    private void inBackground(Supplier<Snapshot> work) {
        new SwingWorker<Snapshot, Void>() {
            @Override
            protected Snapshot doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                show(resultNow());
            }
        }.execute();
    }

    private void show(Snapshot snapshot) {
        showing = true;
        processes.show(snapshot.rows());
        if (snapshot.selected() == null) {
            table.clearSelection();
        } else {
            table.setRowSelectionInterval(snapshot.selectedRow(), snapshot.selectedRow());
        }
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        memory.setText(snapshot.selected() == null ? "-" : snapshot.selected().memoryMb() + " MB");
        chart.show(snapshot);
        status.setText(snapshot.status());
        showing = false;
    }

    private static JLabel titled(String text) {
        JLabel title = label(26, Palette.TEXT);
        title.setText(text);
        return title;
    }

    private static JLabel label(int size, int rgb) {
        JLabel label = new JLabel();
        label.setFont(label.getFont().deriveFont(size > 13 ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(Theme.color(rgb));
        return label;
    }
}
