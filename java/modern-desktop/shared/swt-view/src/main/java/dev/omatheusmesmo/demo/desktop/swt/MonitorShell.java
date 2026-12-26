package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;

/** The window of the monitor. Whoever creates the display also runs its loop. */
public final class MonitorShell {

    private static final int FRAME_MS = 16;

    private final Monitor monitor;
    private final Display display;
    private final Shell shell;
    private final Table processes;
    private final Label status;
    private final Label name;
    private final Label details;
    private final HeapChart chart;
    private final HeapMap map;
    private Transition transition;

    public MonitorShell(Display display, Monitor monitor) {
        this.display = display;
        this.monitor = monitor;
        shell = new Shell(display);
        Pen.loadFonts(display);
        shell.setText("heapscope");
        shell.setSize(1160, 740);
        shell.setBackground(Pen.color(Palette.GROUND));
        shell.setBackgroundMode(SWT.INHERIT_FORCE);
        shell.setLayout(grid(2, 0, 0, 0));

        Composite side = new Composite(shell, SWT.NONE);
        side.setBackground(Pen.color(Palette.SIDE));
        side.setLayoutData(sized(new GridData(SWT.FILL, SWT.FILL, false, true), 304, SWT.DEFAULT));
        side.setLayout(grid(1, 14, 18, 13));
        label(side, Typeface.BOLD, 20, Palette.TEXT, 14).setText("heapscope");
        Text search = new Text(side, SWT.SEARCH);
        search.setMessage("Search by name or pid");
        search.setFont(Pen.font(display, Typeface.REGULAR, 14));
        search.setBackground(Pen.color(Palette.PANEL));
        search.setForeground(Pen.color(Palette.TEXT));
        search.setLayoutData(sized(new GridData(SWT.FILL, SWT.TOP, true, false), SWT.DEFAULT, 40));
        processes = new Table(side, SWT.SINGLE | SWT.FULL_SELECTION | SWT.NO_SCROLL);
        processes.setBackground(Pen.color(Palette.SIDE));
        processes.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        ProcessRow.install(processes, () -> transition.snapshot());
        status = label(side, Typeface.REGULAR, 12, Palette.TEXT_DIM, 14);

        Composite selected = new Composite(shell, SWT.NONE);
        selected.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        selected.setLayout(grid(1, 32, 24, 26));
        Composite header = new Composite(selected, SWT.NONE);
        header.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        header.setLayout(grid(2, 0, 0, 0));
        name = label(header, Typeface.BOLD, 28, Palette.TEXT, 0);
        Button collect = new Button(header, SWT.PUSH);
        collect.setText("Run garbage collector");
        collect.setFont(Pen.font(display, Typeface.BOLD, 14));
        collect.setBackground(Pen.color(Palette.CREMA));
        collect.setForeground(Pen.color(Palette.GROUND));
        GridData twoRows = sized(new GridData(SWT.END, SWT.CENTER, false, false), 204, 44);
        twoRows.verticalSpan = 2;
        collect.setLayoutData(twoRows);
        details = label(header, Typeface.REGULAR, 13, Palette.TEXT_DIM, 0);
        chart = new HeapChart(selected);
        chart.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        map = new HeapMap(selected);

        search.addModifyListener(typed -> {
            String text = search.getText();
            inBackground(() -> monitor.search(text));
        });
        processes.addListener(SWT.Selection, selection -> {
            long pid = transition.snapshot().rows().get(processes.getSelectionIndex()).pid();
            inBackground(() -> monitor.select(pid));
        });
        collect.addListener(SWT.Selection, click -> inBackground(monitor::collectGarbage));
        map.addPaintListener(paint -> display.asyncExec(() -> FirstFrame.shown(() -> onDisplay(shell::dispose))));
        show(Transition.still(monitor.snapshot()));
        search.setFocus();
    }

    public Shell open() {
        shell.open();
        everySecond();
        return shell;
    }

    private void everySecond() {
        display.timerExec(1000, () -> {
            if (shell.isDisposed()) {
                return;
            }
            inBackground(monitor::refresh);
            everySecond();
        });
    }

    private void move() {
        if (shell.isDisposed()) {
            return;
        }
        chart.redraw();
        map.redraw();
        if (transition.running()) {
            display.timerExec(FRAME_MS, this::move);
        }
    }

    /** Sampling the processes may be slow, so it never runs on the thread of the display. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> onDisplay(() -> {
            show(transition.next(snapshot));
            move();
        }));
    }

    private void onDisplay(Runnable work) {
        if (!display.isDisposed()) {
            display.asyncExec(() -> {
                if (!shell.isDisposed()) {
                    work.run();
                }
            });
        }
    }

    private void show(Transition next) {
        transition = next;
        Snapshot snapshot = next.snapshot();
        processes.setItemCount(snapshot.rows().size());
        processes.setSelection(snapshot.selectedRow());
        processes.redraw();
        status.setText(snapshot.status());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        details.setText(snapshot.selected() == null ? "" : snapshot.selected().details());
        shell.layout(new Label[] {status, name, details});
        chart.show(next);
        map.show(next);
    }

    private static Label label(Composite parent, Typeface typeface, double size, int rgb, int indent) {
        Label label = new Label(parent, SWT.NONE);
        label.setFont(Pen.font(parent.getDisplay(), typeface, size));
        label.setForeground(Pen.color(rgb));
        GridData data = new GridData(SWT.FILL, SWT.CENTER, true, false);
        data.horizontalIndent = indent;
        label.setLayoutData(data);
        return label;
    }

    private static GridLayout grid(int columns, int marginWidth, int marginHeight, int spacing) {
        GridLayout layout = new GridLayout(columns, false);
        layout.marginWidth = marginWidth;
        layout.marginHeight = marginHeight;
        layout.horizontalSpacing = spacing;
        layout.verticalSpacing = spacing;
        return layout;
    }

    private static GridData sized(GridData data, int width, int height) {
        data.widthHint = width;
        data.heightHint = height;
        return data;
    }
}
