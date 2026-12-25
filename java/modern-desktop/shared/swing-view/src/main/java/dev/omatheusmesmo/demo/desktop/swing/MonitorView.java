package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Graphics;
import java.awt.Insets;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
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
    private final JTextField search = new JTextField();
    private final JList<JavaProcess> processes = new JList<>();
    private final JLabel status = label(Typeface.REGULAR, 12, Palette.TEXT_DIM);
    private final JLabel name = label(Typeface.BOLD, 28, Palette.TEXT);
    private final JLabel details = label(Typeface.REGULAR, 13, Palette.TEXT_DIM);
    private final HeapChart chart = new HeapChart();
    private final HeapMap map = new HeapMap();
    private final Timer everySecond = new Timer(1000, tick -> refresh());
    private final Timer everyFrame = new Timer(16, tick -> move());
    private transient Transition transition;
    private boolean showing;

    public MonitorView(Monitor monitor) {
        super(new BorderLayout());
        this.monitor = monitor;
        setPreferredSize(new Dimension(1160, 740));
        add(side(), BorderLayout.WEST);
        add(selectedProcess(), BorderLayout.CENTER);
        listen();
        show(Transition.still(monitor.snapshot()));
    }

    @Override
    public void addNotify() {
        super.addNotify();
        everySecond.start();
    }

    @Override
    public void removeNotify() {
        everySecond.stop();
        everyFrame.stop();
        super.removeNotify();
    }

    @Override
    public void paint(Graphics graphics) {
        super.paint(graphics);
        EventQueue.invokeLater(() -> FirstFrame.shown(() ->
                EventQueue.invokeLater(() -> SwingUtilities.getWindowAncestor(this).dispose())));
    }

    private JPanel side() {
        JLabel title = label(Typeface.BOLD, 20, Palette.TEXT);
        title.setText("heapscope");
        title.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        search.setFont(Theme.font(Typeface.REGULAR, 14));
        search.setPreferredSize(new Dimension(0, 40));
        search.putClientProperty("JTextField.padding", new Insets(0, 12, 0, 12));
        search.putClientProperty("JTextField.placeholderText", "Search by name or pid");
        JPanel top = panel(new BorderLayout(0, 14), Palette.SIDE);
        top.add(title, BorderLayout.NORTH);
        top.add(search, BorderLayout.CENTER);

        processes.setBackground(Theme.color(Palette.SIDE));
        processes.setCellRenderer(new ProcessRow());
        processes.setFixedCellHeight(ProcessRow.HEIGHT);
        processes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        status.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));

        JPanel side = panel(new BorderLayout(0, 12), Palette.SIDE);
        side.setBorder(BorderFactory.createEmptyBorder(22, 14, 14, 14));
        side.setPreferredSize(new Dimension(304, 0));
        side.add(top, BorderLayout.NORTH);
        side.add(new JScrollPane(processes), BorderLayout.CENTER);
        side.add(status, BorderLayout.SOUTH);
        return side;
    }

    private JPanel selectedProcess() {
        JButton collect = new JButton("Run garbage collector");
        collect.setFont(Theme.font(Typeface.BOLD, 14));
        collect.setPreferredSize(new Dimension(204, 44));
        collect.putClientProperty("FlatLaf.style", Map.of("background", Theme.color(Palette.CREMA),
                "foreground", Theme.color(Palette.GROUND), "borderWidth", 0, "focusWidth", 0, "arc", 24));
        collect.addActionListener(click -> inBackground(monitor::collectGarbage));

        JPanel titles = panel(new BorderLayout(), Palette.GROUND);
        titles.add(name, BorderLayout.NORTH);
        titles.add(details, BorderLayout.SOUTH);
        JPanel header = panel(new BorderLayout(), Palette.GROUND);
        header.add(titles, BorderLayout.WEST);
        header.add(collect, BorderLayout.EAST);

        JPanel selected = panel(new BorderLayout(0, 26), Palette.GROUND);
        selected.setBorder(BorderFactory.createEmptyBorder(24, 32, 26, 32));
        selected.add(header, BorderLayout.NORTH);
        selected.add(chart, BorderLayout.CENTER);
        selected.add(map, BorderLayout.SOUTH);
        return selected;
    }

    private void listen() {
        processes.addListSelectionListener(selection -> {
            JavaProcess process = processes.getSelectedValue();
            if (!showing && !selection.getValueIsAdjusting() && process != null) {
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
                show(transition.next(resultNow()));
                everyFrame.start();
            }
        }.execute();
    }

    private void show(Transition next) {
        showing = true;
        transition = next;
        Snapshot snapshot = next.snapshot();
        processes.setListData(snapshot.rows().toArray(JavaProcess[]::new));
        processes.setSelectedIndex(snapshot.selectedRow());
        status.setText(snapshot.status());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        details.setText(snapshot.selected() == null ? " " : snapshot.selected().details());
        chart.show(next);
        map.show(next);
        showing = false;
    }

    private void move() {
        chart.repaint();
        map.repaint();
        if (!transition.running()) {
            everyFrame.stop();
        }
    }

    private static JPanel panel(BorderLayout layout, int rgb) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Theme.color(rgb));
        return panel;
    }

    private static JLabel label(Typeface typeface, int size, int rgb) {
        JLabel label = new JLabel();
        label.setFont(Theme.font(typeface, size));
        label.setForeground(Theme.color(rgb));
        return label;
    }
}
