package dev.omatheusmesmo.demo.desktop.qt;

import dev.omatheusmesmo.demo.desktop.Preferences;
import io.qt.core.Qt;
import io.qt.widgets.QApplication;
import io.qt.widgets.QCheckBox;
import io.qt.widgets.QComboBox;
import io.qt.widgets.QDialogButtonBox;
import io.qt.widgets.QFormLayout;
import io.qt.widgets.QLineEdit;
import io.qt.widgets.QProgressBar;
import io.qt.widgets.QSlider;
import io.qt.widgets.QWidget;

/** The widgets of Qt with the style that Qt picks for this desktop. */
public final class QtPreferences {

    private QtPreferences() {
    }

    public static void main(String[] args) {
        QApplication.initialize(args);
        QComboBox collector = new QComboBox();
        collector.addItems(Preferences.COLLECTORS);
        QSlider heap = new QSlider(Qt.Orientation.Horizontal);
        heap.setRange(Preferences.HEAP_MIN_MB, Preferences.HEAP_MAX_MB);
        heap.setValue(Preferences.HEAP_MB);
        QCheckBox refresh = new QCheckBox("Refresh every second");
        refresh.setChecked(true);
        QProgressBar used = new QProgressBar();
        used.setValue((int) (Preferences.USED * 100));

        QWidget window = new QWidget();
        QFormLayout form = new QFormLayout(window);
        form.setContentsMargins(32, 28, 32, 28);
        form.setSpacing(16);
        form.addRow("Application", new QLineEdit(Preferences.NAME));
        form.addRow("Collector", collector);
        form.addRow("Largest heap", heap);
        form.addRow("", refresh);
        form.addRow("", new QCheckBox("Warn about long pauses"));
        form.addRow("Heap in use", used);
        form.addRow("", new QDialogButtonBox(new QDialogButtonBox.StandardButtons(
                QDialogButtonBox.StandardButton.Cancel, QDialogButtonBox.StandardButton.Apply)));
        window.setWindowTitle(Preferences.TITLE);
        window.resize(520, 420);
        window.show();
        QApplication.exec();
        QApplication.shutdown();
    }
}
