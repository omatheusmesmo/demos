package dev.omatheusmesmo.demo.desktop.gtk;

import dev.omatheusmesmo.demo.desktop.Preferences;
import org.gnome.adw.ActionRow;
import org.gnome.adw.Application;
import org.gnome.adw.ApplicationWindow;
import org.gnome.adw.ComboRow;
import org.gnome.adw.EntryRow;
import org.gnome.adw.HeaderBar;
import org.gnome.adw.PreferencesGroup;
import org.gnome.adw.PreferencesPage;
import org.gnome.adw.SwitchRow;
import org.gnome.adw.ToolbarView;
import org.gnome.gio.ApplicationFlags;
import org.gnome.gtk.Align;
import org.gnome.gtk.Button;
import org.gnome.gtk.Orientation;
import org.gnome.gtk.ProgressBar;
import org.gnome.gtk.Scale;
import org.gnome.gtk.StringList;
import org.gnome.gtk.Widget;

/** The preference rows of libadwaita, which are the ones that every GNOME application uses. */
public final class GtkPreferences {

    private GtkPreferences() {
    }

    public static void main(String[] args) {
        Application application = new Application("dev.omatheusmesmo.demo.preferences", ApplicationFlags.NON_UNIQUE);
        application.onActivate(() -> open(application));
        application.run(args);
    }

    private static void open(Application application) {
        EntryRow name = new EntryRow();
        name.setTitle("Application");
        name.setText(Preferences.NAME);
        ComboRow collector = new ComboRow();
        collector.setTitle("Collector");
        collector.setModel(new StringList(Preferences.COLLECTORS.toArray(String[]::new)));
        Scale heap = Scale.withRange(Orientation.HORIZONTAL, Preferences.HEAP_MIN_MB, Preferences.HEAP_MAX_MB, 1);
        heap.setValue(Preferences.HEAP_MB);
        ProgressBar used = new ProgressBar();
        used.setFraction(Preferences.USED);

        PreferencesGroup group = new PreferencesGroup();
        group.add(name);
        group.add(collector);
        group.add(row("Largest heap", heap));
        group.add(toggle("Refresh every second", true));
        group.add(toggle("Warn about long pauses", false));
        group.add(row("Heap in use", used));
        PreferencesPage page = new PreferencesPage();
        page.add(group);

        Button apply = Button.withLabel("Apply");
        apply.addCssClass("suggested-action");
        HeaderBar header = new HeaderBar();
        header.packStart(Button.withLabel("Cancel"));
        header.packEnd(apply);
        ToolbarView view = new ToolbarView();
        view.addTopBar(header);
        view.setContent(page);

        ApplicationWindow window = new ApplicationWindow(application);
        window.setTitle(Preferences.TITLE);
        window.setDefaultSize(520, 480);
        window.setContent(view);
        window.present();
    }

    private static ActionRow row(String title, Widget control) {
        control.setSizeRequest(200, -1);
        control.setValign(Align.CENTER);
        ActionRow row = new ActionRow();
        row.setTitle(title);
        row.addSuffix(control);
        return row;
    }

    private static SwitchRow toggle(String title, boolean active) {
        SwitchRow row = new SwitchRow();
        row.setTitle(title);
        row.setActive(active);
        return row;
    }
}
