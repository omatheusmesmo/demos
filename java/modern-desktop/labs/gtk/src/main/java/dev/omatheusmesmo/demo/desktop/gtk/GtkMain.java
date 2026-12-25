package dev.omatheusmesmo.demo.desktop.gtk;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.freedesktop.cairo.Context;
import org.gnome.adw.Application;
import org.gnome.adw.ColorScheme;
import org.gnome.adw.StyleManager;
import org.gnome.gdk.Display;
import org.gnome.gio.ApplicationFlags;
import org.gnome.glib.GLib;
import org.gnome.gtk.Align;
import org.gnome.gtk.Box;
import org.gnome.gtk.Button;
import org.gnome.gtk.ColumnView;
import org.gnome.gtk.ColumnViewColumn;
import org.gnome.gtk.CssProvider;
import org.gnome.gtk.DrawingArea;
import org.gnome.gtk.Gtk;
import org.gnome.gtk.Label;
import org.gnome.gtk.ListItem;
import org.gnome.gtk.Orientation;
import org.gnome.gtk.SearchEntry;
import org.gnome.gtk.SignalListItemFactory;
import org.gnome.gtk.SingleSelection;
import org.gnome.gtk.StringList;
import org.gnome.gtk.StringObject;
import org.gnome.gtk.Window;

public final class GtkMain {

    private final Monitor monitor = Monitor.started();
    private final StringList rowNumbers = new StringList(new String[0]);
    private final SingleSelection<StringObject> selection = new SingleSelection<>(rowNumbers);
    private final Label name = styled("name");
    private final Label memory = styled("memory");
    private final Label status = styled("status");
    private final DrawingArea chart = new DrawingArea();
    private Snapshot shown = monitor.snapshot();
    private boolean showing;

    public static void main(String[] args) {
        Application application = new Application("dev.omatheusmesmo.demo.desktop", ApplicationFlags.NON_UNIQUE);
        application.onActivate(() -> new GtkMain().open(application));
        application.run(args);
    }

    private void open(Application application) {
        StyleManager.getDefault().setColorScheme(ColorScheme.FORCE_DARK);
        CssProvider css = new CssProvider();
        css.loadFromString(stylesheet());
        Gtk.styleContextAddProviderForDisplay(Display.getDefault(), css, Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION);

        Box screen = new Box(Orientation.VERTICAL, 0);
        Box strip = new Box(Orientation.HORIZONTAL, 0);
        strip.addCssClass("strip");
        screen.append(strip);
        screen.append(content());

        Window window = new Window();
        window.setApplication(application);
        window.setTitle("Java processes");
        window.setDecorated(false);
        window.setDefaultSize(1080, 680);
        window.setChild(screen);
        show(shown);
        window.present();

        int[] ticks = {0};
        window.addTickCallback((widget, clock) -> {
            if (++ticks[0] < 2) {
                return GLib.SOURCE_CONTINUE;
            }
            FirstFrame.shown(() -> GLib.idleAddOnce(window::close));
            return GLib.SOURCE_REMOVE;
        });
        GLib.timeoutAddSeconds(GLib.PRIORITY_DEFAULT, 1, () -> {
            inBackground(monitor::refresh);
            return GLib.SOURCE_CONTINUE;
        });
    }

    private Box content() {
        Label title = styled("title");
        title.setText("Java processes");
        title.setHexpand(true);
        SearchEntry search = new SearchEntry();
        search.setPlaceholderText("Search by name or PID");
        search.setSizeRequest(256, -1);
        search.onSearchChanged(() -> {
            String text = search.getText();
            inBackground(() -> monitor.search(text));
        });
        Box header = new Box(Orientation.HORIZONTAL, 20);
        header.append(title);
        header.append(search);

        Box middle = new Box(Orientation.HORIZONTAL, 20);
        middle.setVexpand(true);
        middle.append(table());
        middle.append(details());

        Box content = new Box(Orientation.VERTICAL, 16);
        content.addCssClass("content");
        content.append(header);
        content.append(middle);
        content.append(status);
        return content;
    }

    private ColumnView table() {
        ColumnView table = new ColumnView(selection);
        table.setHexpand(true);
        table.appendColumn(column("PID", false, process -> Long.toString(process.pid())));
        table.appendColumn(column("Application", true, JavaProcess::name));
        table.appendColumn(column("Memory (MB)", false, process -> Integer.toString(process.memoryMb())));
        table.appendColumn(column("CPU %", false, process -> Double.toString(process.cpuPercent())));
        table.appendColumn(column("Threads", false, process -> Integer.toString(process.threads())));
        selection.onSelectionChanged((position, count) -> {
            if (!showing && selection.getSelected() < shown.rows().size()) {
                long pid = shown.rows().get(selection.getSelected()).pid();
                inBackground(() -> monitor.select(pid));
            }
        });
        return table;
    }

    /** The list holds only row numbers: each cell reads its process from the last snapshot when GTK binds it. */
    private ColumnViewColumn column(String title, boolean text, Function<JavaProcess, String> value) {
        SignalListItemFactory cells = new SignalListItemFactory();
        cells.onSetup(item -> {
            Label label = new Label("");
            label.setXalign(text ? 0 : 1);
            ((ListItem) item).setChild(label);
        });
        cells.onBind(item -> {
            ListItem cell = (ListItem) item;
            ((Label) cell.getChild()).setText(value.apply(shown.rows().get(cell.getPosition())));
        });
        ColumnViewColumn column = new ColumnViewColumn(title, cells);
        column.setExpand(text);
        if (!text) {
            column.setFixedWidth(112);
        }
        return column;
    }

    private Box details() {
        chart.setVexpand(true);
        chart.setDrawFunc((area, cairo, width, height) -> paintChart(cairo, width, height));
        Button collect = Button.withLabel("Run garbage collector");
        collect.onClicked(() -> inBackground(monitor::collectGarbage));

        Box details = new Box(Orientation.VERTICAL, 8);
        details.setSizeRequest(360, -1);
        details.append(name);
        details.append(memory);
        details.append(chart);
        details.append(collect);
        return details;
    }

    /** Sampling the processes may be slow, so it never runs on the thread of GTK. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> GLib.idleAddOnce(() -> show(snapshot)));
    }

    private void show(Snapshot snapshot) {
        showing = true;
        shown = snapshot;
        String[] numbers = IntStream.range(0, snapshot.rows().size()).mapToObj(Integer::toString).toArray(String[]::new);
        rowNumbers.splice(0, rowNumbers.getNItems(), numbers);
        if (snapshot.selected() != null) {
            selection.setSelected(snapshot.selectedRow());
        }
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        memory.setText(snapshot.selected() == null ? "-" : snapshot.selected().memoryMb() + " MB");
        status.setText(snapshot.status());
        chart.queueDraw();
        showing = false;
    }

    private void paintChart(Context cairo, int width, int height) {
        source(cairo, Palette.HAIRLINE, 1);
        cairo.setLineWidth(1);
        for (int line = 0; line <= 4; line++) {
            double y = Math.floor(line * (height - 1) / 4.0) + 0.5;
            cairo.moveTo(0, y).lineTo(width, y).stroke();
        }
        List<Integer> history = shown.history();
        if (history.size() < 2) {
            return;
        }
        double step = width / (Monitor.HISTORY - 1.0);
        for (int i = 0; i < history.size(); i++) {
            cairo.lineTo(i * step, height * (1 - history.get(i) / (double) shown.historyCeiling()));
        }
        source(cairo, Palette.ACCENT, 1);
        cairo.setLineWidth(2);
        cairo.strokePreserve();
        cairo.lineTo((history.size() - 1) * step, height).lineTo(0, height);
        source(cairo, Palette.ACCENT, 0.18);
        cairo.fill();
    }

    private static void source(Context cairo, int rgb, double alpha) {
        cairo.setSourceRGBA((rgb >> 16) / 255.0, (rgb >> 8 & 0xff) / 255.0, (rgb & 0xff) / 255.0, alpha);
    }

    private static Label styled(String styleClass) {
        Label label = new Label("");
        label.setHalign(Align.START);
        label.addCssClass(styleClass);
        return label;
    }

    private static String stylesheet() {
        return """
                window { background: %1$s; color: %4$s; }
                .strip { background: %6$s; min-height: 6px; }
                .content { padding: 18px 24px 14px 24px; }
                .title { font-size: 26px; font-weight: bold; }
                .name { font-size: 18px; font-weight: bold; }
                .memory { font-size: 40px; font-weight: bold; color: %7$s; }
                .status { color: %5$s; }
                columnview { background: %2$s; border: 1px solid %3$s; }
                columnview row { min-height: 36px; }
                columnview row:selected { background: %3$s; }
                """.formatted(Palette.css(Palette.GROUND), Palette.css(Palette.PANEL), Palette.css(Palette.HAIRLINE),
                Palette.css(Palette.TEXT), Palette.css(Palette.TEXT_DIM), Palette.css(Palette.STRIP),
                Palette.css(Palette.ACCENT));
    }
}
