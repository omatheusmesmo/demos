package dev.omatheusmesmo.demo.desktop.gtk;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.gnome.adw.Application;
import org.gnome.adw.ColorScheme;
import org.gnome.adw.StyleManager;
import org.gnome.gdk.Display;
import org.gnome.gio.ApplicationFlags;
import org.gnome.glib.GLib;
import org.gnome.gtk.Align;
import org.gnome.gtk.Box;
import org.gnome.gtk.Button;
import org.gnome.gtk.CssProvider;
import org.gnome.gtk.Gtk;
import org.gnome.gtk.Label;
import org.gnome.gtk.ListItem;
import org.gnome.gtk.ListView;
import org.gnome.gtk.Orientation;
import org.gnome.gtk.PolicyType;
import org.gnome.gtk.ScrolledWindow;
import org.gnome.gtk.SearchEntry;
import org.gnome.gtk.SignalListItemFactory;
import org.gnome.gtk.SingleSelection;
import org.gnome.gtk.StringList;
import org.gnome.gtk.StringObject;
import org.gnome.gtk.Window;
import org.javagi.base.GErrorException;

public final class GtkMain {

    private final Monitor monitor = new Monitor();
    private final StringList rowNumbers = new StringList(new String[0]);
    private final SingleSelection<StringObject> selection = new SingleSelection<>(rowNumbers);
    private final Label status = styled("status");
    private final Label name = styled("name");
    private final Label details = styled("details");
    private final HeapChart chart = new HeapChart();
    private final HeapMap map = new HeapMap();
    private Transition transition = Transition.still(monitor.snapshot());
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

        Window window = new Window();
        loadFonts(window);
        Box screen = new Box(Orientation.HORIZONTAL, 0);
        screen.append(side());
        screen.append(selectedProcess());
        window.setApplication(application);
        window.setTitle("heapscope");
        window.setDecorated(false);
        window.setDefaultSize(1160, 740);
        window.setChild(screen);
        show(transition);
        window.present();

        int[] ticks = {0};
        window.addTickCallback((widget, clock) -> {
            if (++ticks[0] == 2) {
                FirstFrame.shown(() -> GLib.idleAddOnce(window::close));
            }
            if (transition.running()) {
                chart.queueDraw();
                map.queueDraw();
            }
            return GLib.SOURCE_CONTINUE;
        });
        GLib.timeoutAddSeconds(GLib.PRIORITY_DEFAULT, 1, () -> {
            inBackground(monitor::refresh);
            return GLib.SOURCE_CONTINUE;
        });
    }

    private Box side() {
        Label wordmark = styled("wordmark");
        wordmark.setText("heapscope");
        SearchEntry search = new SearchEntry();
        search.setPlaceholderText("Search by name or pid");
        search.onSearchChanged(() -> {
            String text = search.getText();
            inBackground(() -> monitor.search(text));
        });
        ScrolledWindow scroll = new ScrolledWindow();
        scroll.setPolicy(PolicyType.NEVER, PolicyType.AUTOMATIC);
        scroll.setVexpand(true);
        scroll.setChild(processes());

        Box side = new Box(Orientation.VERTICAL, 13);
        side.addCssClass("side");
        side.setSizeRequest(304, -1);
        side.append(wordmark);
        side.append(search);
        side.append(scroll);
        side.append(status);
        return side;
    }

    /** The list holds only row numbers: each line reads its process from the last snapshot when GTK binds it. */
    private ListView processes() {
        SignalListItemFactory rows = new SignalListItemFactory();
        rows.onSetup(item -> ((ListItem) item).setChild(new ProcessRow()));
        rows.onBind(item -> {
            ListItem line = (ListItem) item;
            Snapshot snapshot = transition.snapshot();
            ((ProcessRow) line.getChild()).show(snapshot.rows().get(line.getPosition()),
                    line.getPosition() == snapshot.selectedRow());
        });
        selection.onSelectionChanged((position, count) -> {
            Snapshot snapshot = transition.snapshot();
            if (!showing && selection.getSelected() < snapshot.rows().size()) {
                long pid = snapshot.rows().get(selection.getSelected()).pid();
                inBackground(() -> monitor.select(pid));
            }
        });
        return new ListView(selection, rows);
    }

    private Box selectedProcess() {
        Button collect = Button.withLabel("Run garbage collector");
        collect.addCssClass("collect");
        collect.setValign(Align.START);
        collect.onClicked(() -> inBackground(monitor::collectGarbage));
        Box titles = new Box(Orientation.VERTICAL, 0);
        titles.setHexpand(true);
        titles.append(name);
        titles.append(details);
        Box header = new Box(Orientation.HORIZONTAL, 0);
        header.append(titles);
        header.append(collect);

        chart.setVexpand(true);
        Box selected = new Box(Orientation.VERTICAL, 26);
        selected.addCssClass("selected-process");
        selected.setHexpand(true);
        selected.append(header);
        selected.append(chart);
        selected.append(map);
        return selected;
    }

    /** Sampling the processes may be slow, so it never runs on the thread of GTK. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work)
                .thenAccept(snapshot -> GLib.idleAddOnce(() -> show(transition.next(snapshot))));
    }

    private void show(Transition next) {
        showing = true;
        transition = next;
        Snapshot snapshot = next.snapshot();
        String[] numbers = IntStream.range(0, snapshot.rows().size()).mapToObj(Integer::toString).toArray(String[]::new);
        rowNumbers.splice(0, rowNumbers.getNItems(), numbers);
        if (snapshot.selected() != null) {
            selection.setSelected(snapshot.selectedRow());
        }
        status.setText(snapshot.status());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        details.setText(snapshot.selected() == null ? "" : snapshot.selected().details());
        chart.show(next);
        map.show(next);
        showing = false;
    }

    private static void loadFonts(Window window) {
        for (Typeface typeface : Typeface.values()) {
            try {
                window.getPangoContext().getFontMap().addFontFile(typeface.file().toString());
            } catch (GErrorException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static Label styled(String styleClass) {
        Label label = new Label("");
        label.setHalign(Align.START);
        label.addCssClass(styleClass);
        return label;
    }

    private static String stylesheet() {
        return """
                window { background: %1$s; color: %2$s; font-family: "Recursive Demo"; font-size: 14px; }
                .side { background: %3$s; padding: 22px 14px 14px 14px; }
                .selected-process { padding: 24px 32px 26px 32px; }
                .wordmark, .name, .collect { font-family: "Recursive Demo Bold"; font-weight: normal; }
                .wordmark { font-size: 20px; padding: 0 14px; }
                .name { font-size: 28px; }
                .details { font-size: 13px; color: %4$s; }
                .status { font-size: 12px; padding: 0 14px; color: %4$s; }
                entry { min-height: 38px; border-radius: 10px; background: %5$s; }
                listview, scrolledwindow { background: none; }
                listview row { padding: 0; border-radius: 10px; }
                listview row:selected { background: %5$s; }
                .collect { background: %6$s; color: %1$s; border-radius: 12px; min-width: 172px; min-height: 34px; }
                .collect:hover { background: %2$s; }
                """.formatted(Palette.css(Palette.GROUND), Palette.css(Palette.TEXT), Palette.css(Palette.SIDE),
                Palette.css(Palette.TEXT_DIM), Palette.css(Palette.PANEL), Palette.css(Palette.CREMA));
    }
}
