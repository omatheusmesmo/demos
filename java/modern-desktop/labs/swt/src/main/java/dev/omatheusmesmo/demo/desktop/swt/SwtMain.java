package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Path;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;

public final class SwtMain {

    private static final String[] COLUMNS = {"PID", "Application", "Memory (MB)", "CPU %", "Threads"};
    private static final int[] WIDTHS = {90, 200, 130, 110, 110};

    private final Monitor monitor = Monitor.started();
    private final Display display = new Display();
    private final Shell shell = new Shell(display);
    private final Table table;
    private final Label name;
    private final Label memory;
    private final Canvas chart;
    private final Label status;
    private Snapshot shown;

    public static void main(String[] args) {
        new SwtMain().run();
    }

    private SwtMain() {
        shell.setText("Java processes");
        shell.setSize(1080, 680);
        shell.setBackground(color(Palette.GROUND));
        shell.setBackgroundMode(SWT.INHERIT_FORCE);
        shell.setLayout(grid(1, 0, 0));

        Composite strip = new Composite(shell, SWT.NONE);
        strip.setBackground(color(Palette.STRIP));
        strip.setLayoutData(sized(new GridData(SWT.FILL, SWT.TOP, true, false), SWT.DEFAULT, 6));

        Composite content = new Composite(shell, SWT.NONE);
        content.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        content.setLayout(grid(2, 24, 16));

        label(content, 20, Palette.TEXT, SWT.BOLD).setText("Java processes");
        Text search = new Text(content, SWT.SEARCH);
        search.setMessage("Search by name or PID");
        search.setLayoutData(sized(new GridData(SWT.END, SWT.CENTER, false, false), 240, SWT.DEFAULT));

        table = table(content);

        Composite details = new Composite(content, SWT.NONE);
        details.setLayoutData(sized(new GridData(SWT.FILL, SWT.FILL, false, true), 360, SWT.DEFAULT));
        details.setLayout(grid(1, 0, 8));
        name = label(details, 14, Palette.TEXT, SWT.BOLD);
        memory = label(details, 30, Palette.ACCENT, SWT.BOLD);
        chart = new Canvas(details, SWT.DOUBLE_BUFFERED);
        chart.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        chart.addPaintListener(paint -> paintChart(paint.gc, chart.getClientArea()));
        Button collect = new Button(details, SWT.PUSH);
        collect.setText("Run garbage collector");
        collect.setLayoutData(new GridData(SWT.FILL, SWT.BOTTOM, true, false));

        status = label(content, 10, Palette.TEXT_DIM, SWT.NORMAL);

        search.addModifyListener(typed -> {
            String text = search.getText();
            inBackground(() -> monitor.search(text));
        });
        table.addListener(SWT.Selection, selection -> {
            long pid = shown.rows().get(table.getSelectionIndex()).pid();
            inBackground(() -> monitor.select(pid));
        });
        collect.addListener(SWT.Selection, click -> inBackground(monitor::collectGarbage));
        show(monitor.snapshot());
        search.setFocus();
    }

    private void run() {
        shell.open();
        everySecond();
        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }
        display.dispose();
    }

    private void everySecond() {
        display.timerExec(1000, () -> {
            inBackground(monitor::refresh);
            everySecond();
        });
    }

    /** Sampling the processes may be slow, so it never runs on the thread of the display. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> onDisplay(() -> show(snapshot)));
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

    private void show(Snapshot snapshot) {
        shown = snapshot;
        List<JavaProcess> rows = snapshot.rows();
        table.setItemCount(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            JavaProcess process = rows.get(i);
            TableItem item = table.getItem(i);
            item.setText(new String[] {Long.toString(process.pid()), process.name(), Integer.toString(process.memoryMb()),
                    Double.toString(process.cpuPercent()), Integer.toString(process.threads())});
        }
        table.setSelection(snapshot.selectedRow());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        memory.setText(snapshot.selected() == null ? "-" : snapshot.selected().memoryMb() + " MB");
        status.setText(snapshot.status());
        name.requestLayout();
        memory.requestLayout();
        status.requestLayout();
        chart.redraw();
    }

    private void paintChart(GC gc, Rectangle area) {
        gc.setForeground(color(Palette.HAIRLINE));
        for (int line = 0; line <= 4; line++) {
            int y = line * (area.height - 1) / 4;
            gc.drawLine(0, y, area.width, y);
        }
        List<Integer> history = shown.history();
        if (history.size() > 1) {
            gc.setAntialias(SWT.ON);
            Path path = new Path(display);
            float step = area.width / (Monitor.HISTORY - 1f);
            for (int i = 0; i < history.size(); i++) {
                float y = area.height * (1 - history.get(i) / (float) shown.historyCeiling());
                if (i == 0) {
                    path.moveTo(0, y);
                } else {
                    path.lineTo(i * step, y);
                }
            }
            gc.setForeground(color(Palette.ACCENT));
            gc.setBackground(color(Palette.ACCENT));
            gc.setLineWidth(2);
            gc.drawPath(path);
            path.lineTo((history.size() - 1) * step, area.height);
            path.lineTo(0, area.height);
            gc.setAlpha(46);
            gc.fillPath(path);
            path.dispose();
        }
        display.asyncExec(() -> FirstFrame.shown(() -> onDisplay(shell::dispose)));
    }

    private static Table table(Composite parent) {
        Table table = new Table(parent, SWT.SINGLE | SWT.FULL_SELECTION | SWT.BORDER);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        table.setHeaderVisible(true);
        table.setBackground(color(Palette.PANEL));
        table.setForeground(color(Palette.TEXT));
        table.setHeaderBackground(color(Palette.PANEL));
        table.setHeaderForeground(color(Palette.TEXT));
        for (int i = 0; i < COLUMNS.length; i++) {
            TableColumn column = new TableColumn(table, i == 1 ? SWT.LEFT : SWT.RIGHT);
            column.setText(COLUMNS[i]);
            column.setWidth(WIDTHS[i]);
        }
        return table;
    }

    private static Label label(Composite parent, int size, int rgb, int style) {
        Label label = new Label(parent, SWT.NONE);
        Font font = new Font(parent.getDisplay(), parent.getFont().getFontData()[0].getName(), size, style);
        label.setFont(font);
        label.addDisposeListener(disposed -> font.dispose());
        label.setForeground(color(rgb));
        return label;
    }

    private static Color color(int rgb) {
        return new Color(rgb >> 16, rgb >> 8 & 0xff, rgb & 0xff);
    }

    private static GridLayout grid(int columns, int margin, int spacing) {
        GridLayout layout = new GridLayout(columns, false);
        layout.marginWidth = margin;
        layout.marginHeight = margin * 3 / 4;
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
