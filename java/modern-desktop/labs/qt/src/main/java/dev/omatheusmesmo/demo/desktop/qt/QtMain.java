package dev.omatheusmesmo.demo.desktop.qt;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import io.qt.core.QMetaObject;
import io.qt.core.QTimer;
import io.qt.core.Qt;
import io.qt.gui.QPaintEvent;
import io.qt.widgets.QApplication;
import io.qt.widgets.QFrame;
import io.qt.widgets.QHBoxLayout;
import io.qt.widgets.QLabel;
import io.qt.widgets.QLineEdit;
import io.qt.widgets.QListWidget;
import io.qt.widgets.QPushButton;
import io.qt.widgets.QVBoxLayout;
import io.qt.widgets.QWidget;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class QtMain extends QWidget {

    private final Monitor monitor = new Monitor();
    private final QListWidget processes = new QListWidget();
    private final QLabel status = named(new QLabel(), "status");
    private final QLabel name = named(new QLabel(), "name");
    private final QLabel details = named(new QLabel(), "details");
    private final HeapChart chart = new HeapChart();
    private final HeapMap map = new HeapMap();
    private final ProcessRow rows = new ProcessRow(() -> this.transition.snapshot());
    private final QTimer everySecond = new QTimer(this);
    private final QTimer everyFrame = new QTimer(this);
    private Transition transition;
    private boolean showing;

    public static void main(String[] args) {
        QApplication.initialize(args);
        Pen.loadFonts();
        QtMain window = new QtMain();
        window.show();
        QApplication.exec();
        QApplication.shutdown();
    }

    private QtMain() {
        setWindowTitle("heapscope");
        setWindowFlag(Qt.WindowType.FramelessWindowHint);
        resize(1160, 740);
        setStyleSheet(stylesheet());
        QHBoxLayout screen = new QHBoxLayout(this);
        screen.setContentsMargins(0, 0, 0, 0);
        screen.setSpacing(0);
        screen.addWidget(side());
        screen.addLayout(selectedProcess(), 1);

        show(Transition.still(monitor.snapshot()));
        everySecond.timeout.connect(() -> inBackground(monitor::refresh));
        everySecond.start(1000);
        everyFrame.timeout.connect(this::move);
    }

    @Override
    protected void paintEvent(QPaintEvent event) {
        super.paintEvent(event);
        QTimer.singleShot(0, this, () -> FirstFrame.shown(() -> onQtThread(this::close)));
    }

    private QFrame side() {
        QLineEdit search = new QLineEdit();
        search.setPlaceholderText("Search by name or pid");
        search.textChanged.connect(text -> inBackground(() -> monitor.search(text)));
        processes.setItemDelegate(rows);
        processes.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff);
        processes.currentRowChanged.connect(this::selected);

        QFrame side = named(new QFrame(), "side");
        side.setFixedWidth(304);
        QVBoxLayout column = new QVBoxLayout(side);
        column.setContentsMargins(14, 22, 14, 14);
        column.setSpacing(13);
        column.addWidget(named(new QLabel("heapscope"), "wordmark"));
        column.addWidget(search);
        column.addWidget(processes, 1);
        column.addWidget(status);
        return side;
    }

    private QVBoxLayout selectedProcess() {
        QPushButton collect = new QPushButton("Run garbage collector");
        collect.setFixedSize(204, 44);
        collect.clicked.connect(() -> inBackground(monitor::collectGarbage));
        QVBoxLayout titles = new QVBoxLayout();
        titles.setSpacing(0);
        titles.setAlignment(Qt.AlignmentFlag.AlignTop);
        titles.addWidget(name);
        titles.addWidget(details);
        QHBoxLayout header = new QHBoxLayout();
        header.addLayout(titles, 1);
        header.addWidget(collect, 0, Qt.AlignmentFlag.AlignTop);

        QVBoxLayout selected = new QVBoxLayout();
        selected.setContentsMargins(32, 24, 32, 26);
        selected.setSpacing(26);
        selected.addLayout(header);
        selected.addWidget(chart, 1);
        selected.addWidget(map);
        return selected;
    }

    private void selected(int row) {
        if (!showing && row >= 0) {
            long pid = transition.snapshot().rows().get(row).pid();
            inBackground(() -> monitor.select(pid));
        }
    }

    /** Sampling the processes may be slow, so it never runs on the thread of Qt. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> onQtThread(() -> {
            show(transition.next(snapshot));
            everyFrame.start(16);
        }));
    }

    private void onQtThread(Runnable work) {
        QMetaObject.invokeMethod(this, work::run, Qt.ConnectionType.QueuedConnection);
    }

    private void show(Transition next) {
        showing = true;
        transition = next;
        Snapshot snapshot = next.snapshot();
        processes.clear();
        snapshot.rows().forEach(process -> processes.addItem(process.name()));
        processes.setCurrentRow(snapshot.selectedRow());
        status.setText(snapshot.status());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        details.setText(snapshot.selected() == null ? "" : snapshot.selected().details());
        chart.show(next);
        map.show(next);
        showing = false;
    }

    private void move() {
        chart.update();
        map.update();
        if (!transition.running()) {
            everyFrame.stop();
        }
    }

    private static <T extends QWidget> T named(T widget, String name) {
        widget.setObjectName(name);
        return widget;
    }

    private static String stylesheet() {
        return """
                QWidget { background: %1$s; color: %2$s; font-family: "Recursive Demo"; font-size: 14px; }
                #side, #side QLabel, #side QListWidget { background: %3$s; }
                #wordmark { font-family: "Recursive Demo Bold"; font-size: 20px; margin: -4px 0; padding-left: 14px; }
                #name { font-family: "Recursive Demo Bold"; font-size: 28px; margin: -5px 0; }
                #details { font-size: 13px; color: %4$s; }
                #status { font-size: 12px; color: %4$s; padding-left: 14px; }
                QListWidget { border: none; outline: none; }
                QLineEdit { background: %5$s; border: 1px solid %5$s; border-radius: 10px; padding: 0 13px; min-height: 38px; }
                QLineEdit:focus { border-color: %6$s; }
                QPushButton { background: %6$s; color: %1$s; border-radius: 12px; font-family: "Recursive Demo Bold"; }
                QPushButton:hover { background: %2$s; }
                """.formatted(Palette.css(Palette.GROUND), Palette.css(Palette.TEXT), Palette.css(Palette.SIDE),
                Palette.css(Palette.TEXT_DIM), Palette.css(Palette.PANEL), Palette.css(Palette.CREMA));
    }
}
