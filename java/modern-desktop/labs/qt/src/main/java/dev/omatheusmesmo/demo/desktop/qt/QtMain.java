package dev.omatheusmesmo.demo.desktop.qt;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import io.qt.core.QMetaObject;
import io.qt.core.QTimer;
import io.qt.core.Qt;
import io.qt.gui.QPaintEvent;
import io.qt.widgets.QAbstractItemView;
import io.qt.widgets.QApplication;
import io.qt.widgets.QFrame;
import io.qt.widgets.QHBoxLayout;
import io.qt.widgets.QHeaderView;
import io.qt.widgets.QLabel;
import io.qt.widgets.QLineEdit;
import io.qt.widgets.QPushButton;
import io.qt.widgets.QTableWidget;
import io.qt.widgets.QTableWidgetItem;
import io.qt.widgets.QVBoxLayout;
import io.qt.widgets.QWidget;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class QtMain extends QWidget {

    private final Monitor monitor = Monitor.started();
    private final QTableWidget table = new QTableWidget(0, 5);
    private final QLabel name = named(new QLabel(), "name");
    private final QLabel memory = named(new QLabel(), "memory");
    private final QLabel status = named(new QLabel(), "status");
    private final MemoryChart chart = new MemoryChart();
    private final QTimer everySecond = new QTimer(this);
    private Snapshot shown;
    private boolean showing;

    public static void main(String[] args) {
        QApplication.initialize(args);
        QtMain window = new QtMain();
        window.show();
        QApplication.exec();
        QApplication.shutdown();
    }

    private QtMain() {
        setWindowTitle("Java processes");
        setWindowFlag(Qt.WindowType.FramelessWindowHint);
        resize(1080, 680);
        setStyleSheet(stylesheet());

        QVBoxLayout screen = new QVBoxLayout(this);
        screen.setContentsMargins(0, 0, 0, 0);
        screen.setSpacing(0);
        QFrame strip = named(new QFrame(), "strip");
        strip.setFixedHeight(6);
        screen.addWidget(strip);
        screen.addLayout(content());

        show(monitor.snapshot());
        everySecond.timeout.connect(() -> inBackground(monitor::refresh));
        everySecond.start(1000);
    }

    @Override
    protected void paintEvent(QPaintEvent event) {
        super.paintEvent(event);
        QTimer.singleShot(0, this, () -> FirstFrame.shown(() -> onQtThread(this::close)));
    }

    private QVBoxLayout content() {
        QLineEdit search = new QLineEdit();
        search.setPlaceholderText("Search by name or PID");
        search.setFixedWidth(256);
        search.textChanged.connect(text -> inBackground(() -> monitor.search(text)));
        QHBoxLayout header = new QHBoxLayout();
        header.addWidget(named(new QLabel("Java processes"), "title"));
        header.addStretch();
        header.addWidget(search);

        table.setHorizontalHeaderLabels(List.of("PID", "Application", "Memory (MB)", "CPU %", "Threads"));
        table.horizontalHeader().setSectionResizeMode(1, QHeaderView.ResizeMode.Stretch);
        table.verticalHeader().hide();
        table.verticalHeader().setDefaultSectionSize(36);
        table.setShowGrid(false);
        table.setSelectionBehavior(QAbstractItemView.SelectionBehavior.SelectRows);
        table.setSelectionMode(QAbstractItemView.SelectionMode.SingleSelection);
        table.setEditTriggers(QAbstractItemView.EditTrigger.NoEditTriggers);
        table.itemSelectionChanged.connect(this::selected);

        QPushButton collect = new QPushButton("Run garbage collector");
        collect.clicked.connect(() -> inBackground(monitor::collectGarbage));
        QWidget details = new QWidget();
        details.setFixedWidth(360);
        QVBoxLayout column = new QVBoxLayout(details);
        column.setContentsMargins(0, 0, 0, 0);
        column.addWidget(name);
        column.addWidget(memory);
        column.addWidget(chart, 1);
        column.addWidget(collect);

        QHBoxLayout middle = new QHBoxLayout();
        middle.setSpacing(20);
        middle.addWidget(table, 1);
        middle.addWidget(details);

        QVBoxLayout content = new QVBoxLayout();
        content.setContentsMargins(24, 18, 24, 14);
        content.setSpacing(16);
        content.addLayout(header);
        content.addLayout(middle, 1);
        content.addWidget(status);
        return content;
    }

    private void selected() {
        int row = table.currentRow();
        if (!showing && row >= 0) {
            long pid = shown.rows().get(row).pid();
            inBackground(() -> monitor.select(pid));
        }
    }

    /** Sampling the processes may be slow, so it never runs on the thread of Qt. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> onQtThread(() -> show(snapshot)));
    }

    private void onQtThread(Runnable work) {
        QMetaObject.invokeMethod(this, work::run, Qt.ConnectionType.QueuedConnection);
    }

    private void show(Snapshot snapshot) {
        showing = true;
        shown = snapshot;
        table.setRowCount(snapshot.rows().size());
        for (int row = 0; row < snapshot.rows().size(); row++) {
            JavaProcess process = snapshot.rows().get(row);
            cell(row, 0, Long.toString(process.pid()));
            cell(row, 1, process.name());
            cell(row, 2, Integer.toString(process.memoryMb()));
            cell(row, 3, Double.toString(process.cpuPercent()));
            cell(row, 4, Integer.toString(process.threads()));
        }
        table.selectRow(snapshot.selectedRow());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        memory.setText(snapshot.selected() == null ? "-" : snapshot.selected().memoryMb() + " MB");
        status.setText(snapshot.status());
        chart.show(snapshot);
        showing = false;
    }

    private void cell(int row, int column, String text) {
        QTableWidgetItem item = table.item(row, column);
        if (item == null) {
            item = new QTableWidgetItem();
            item.setTextAlignment(column == 1 ? Qt.AlignmentFlag.AlignLeft : Qt.AlignmentFlag.AlignRight,
                    Qt.AlignmentFlag.AlignVCenter);
            table.setItem(row, column, item);
        }
        item.setText(text);
    }

    private static <T extends QWidget> T named(T widget, String name) {
        widget.setObjectName(name);
        return widget;
    }

    private static String stylesheet() {
        return """
                QWidget { background: %1$s; color: %4$s; font-size: 13px; }
                #strip { background: %6$s; }
                #title { font-size: 26px; font-weight: bold; }
                #name { font-size: 18px; font-weight: bold; }
                #memory { font-size: 40px; font-weight: bold; color: %7$s; }
                #status { color: %5$s; }
                QLineEdit, QPushButton { background: %2$s; border: 1px solid %3$s; border-radius: 3px; padding: 6px; }
                QLineEdit:focus, QPushButton:hover { border-color: %7$s; }
                QTableWidget, QHeaderView::section { background: %2$s; border: 1px solid %3$s; }
                QTableWidget::item { padding: 0 6px; }
                QTableWidget::item:selected { background: %3$s; color: %4$s; }
                """.formatted(Palette.css(Palette.GROUND), Palette.css(Palette.PANEL), Palette.css(Palette.HAIRLINE),
                Palette.css(Palette.TEXT), Palette.css(Palette.TEXT_DIM), Palette.css(Palette.STRIP),
                Palette.css(Palette.ACCENT));
    }
}
