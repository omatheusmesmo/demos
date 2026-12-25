package dev.omatheusmesmo.demo.desktop.sdl;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class SdlMain {

    private static final int WIDTH = 1080;
    private static final int HEIGHT = 680;
    private static final int TABLE_TOP = 82;
    private static final int TABLE_BOTTOM = 630;
    private static final int TABLE_RIGHT = 676;
    private static final int ROW = 36;
    private static final int DETAILS_LEFT = 696;
    private static final int DETAILS_RIGHT = 1056;
    private static final int CHART_TOP = 222;
    private static final int CHART_BOTTOM = 588;
    private static final int BUTTON_TOP = 600;
    private static final int BACKSPACE = 8;

    private final Monitor monitor = Monitor.started();
    private volatile Snapshot shown = monitor.snapshot();
    private String search = "";

    public static void main(String[] args) {
        Sdl.init();
        new SdlMain().run();
        Sdl.shutDown();
    }

    private void run() {
        MemorySegment window = Sdl.createWindow("Java processes", WIDTH, HEIGHT);
        Canvas canvas = new Canvas(window);
        Sdl.startTextInput(window);
        try (ScheduledExecutorService everySecond = Executors.newSingleThreadScheduledExecutor()) {
            everySecond.scheduleAtFixedRate(() -> inBackground(monitor::refresh), 1, 1, TimeUnit.SECONDS);
            MemorySegment event = Arena.global().allocate(Sdl.EVENT_BYTES, 8);
            do {
                draw(canvas);
                canvas.present();
                FirstFrame.shown(() -> Sdl.pushEvent(Sdl.QUIT));
                Sdl.waitEvent(event);
            } while (handle(event));
            everySecond.shutdownNow();
        }
    }

    /** SDL has no widgets, so finding out what was clicked is up to the application. */
    private boolean handle(MemorySegment event) {
        switch (event.get(ValueLayout.JAVA_INT, 0)) {
            case Sdl.QUIT -> {
                return false;
            }
            case Sdl.TEXT_INPUT -> searchFor(search
                    + event.get(ValueLayout.ADDRESS, 24).reinterpret(Long.MAX_VALUE).getString(0));
            case Sdl.KEY_DOWN -> {
                if (event.get(ValueLayout.JAVA_INT, 28) == BACKSPACE && !search.isEmpty()) {
                    searchFor(search.substring(0, search.length() - 1));
                }
            }
            case Sdl.MOUSE_BUTTON_DOWN ->
                    click(event.get(ValueLayout.JAVA_FLOAT, 28), event.get(ValueLayout.JAVA_FLOAT, 32));
            default -> {
            }
        }
        return true;
    }

    private void searchFor(String text) {
        search = text;
        inBackground(() -> monitor.search(text));
    }

    private void click(float x, float y) {
        int row = (int) (y - TABLE_TOP - ROW) / ROW;
        if (x > DETAILS_LEFT && x < DETAILS_RIGHT && y > BUTTON_TOP && y < TABLE_BOTTOM) {
            inBackground(monitor::collectGarbage);
        } else if (x < TABLE_RIGHT && y > TABLE_TOP + ROW && row < shown.rows().size()) {
            long pid = shown.rows().get(row).pid();
            inBackground(() -> monitor.select(pid));
        }
    }

    /** Sampling the processes may be slow, so it never runs on the thread of the window. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> {
            shown = snapshot;
            Sdl.pushEvent(Sdl.WAKE_UP);
        });
    }

    private void draw(Canvas canvas) {
        Snapshot snapshot = shown;
        canvas.fill(0, 0, WIDTH, HEIGHT, Palette.GROUND);
        canvas.fill(0, 0, WIDTH, 6, Palette.STRIP);
        canvas.text("Java processes", 26, 24, 26, Palette.TEXT);
        canvas.box(800, 24, 256, 32, Palette.ACCENT, Palette.PANEL);
        float cursor = 808;
        if (search.isEmpty()) {
            canvas.text("Search by name or PID", 14, 812, 32, Palette.TEXT_DIM);
        } else {
            cursor = canvas.text(search, 14, 808, 32, Palette.TEXT);
        }
        canvas.fill(cursor, 31, 1, 18, Palette.TEXT);
        table(canvas, snapshot);
        details(canvas, snapshot);
        canvas.text(snapshot.status(), 14, 24, 646, Palette.TEXT_DIM);
    }

    private static void table(Canvas canvas, Snapshot snapshot) {
        canvas.box(24, TABLE_TOP, TABLE_RIGHT - 24, TABLE_BOTTOM - TABLE_TOP, Palette.HAIRLINE, Palette.PANEL);
        row(canvas, TABLE_TOP, "PID", "Application", "Memory (MB)", "CPU %", "Threads");
        canvas.fill(24, TABLE_TOP + ROW, TABLE_RIGHT - 24, 1, Palette.HAIRLINE);
        float y = TABLE_TOP + ROW;
        for (JavaProcess process : snapshot.rows()) {
            if (process.equals(snapshot.selected())) {
                canvas.fill(25, y + 1, TABLE_RIGHT - 26, ROW, Palette.HAIRLINE);
            }
            row(canvas, y, Long.toString(process.pid()), process.name(), Integer.toString(process.memoryMb()),
                    Double.toString(process.cpuPercent()), Integer.toString(process.threads()));
            y += ROW;
        }
    }

    private static void row(Canvas canvas, float y, String pid, String name, String memory, String cpu, String threads) {
        canvas.textRight(pid, 14, 104, y + 10, Palette.TEXT);
        canvas.text(name, 14, 124, y + 10, Palette.TEXT);
        canvas.textRight(memory, 14, 450, y + 10, Palette.TEXT);
        canvas.textRight(cpu, 14, 560, y + 10, Palette.TEXT);
        canvas.textRight(threads, 14, 664, y + 10, Palette.TEXT);
    }

    private static void details(Canvas canvas, Snapshot snapshot) {
        JavaProcess selected = snapshot.selected();
        canvas.text(selected == null ? "No process" : selected.name(), 18, DETAILS_LEFT, 84, Palette.TEXT);
        canvas.text(selected == null ? "-" : selected.memoryMb() + " MB", 40, DETAILS_LEFT, 108, Palette.ACCENT);
        chart(canvas, snapshot.history(), snapshot.historyCeiling());
        canvas.box(DETAILS_LEFT, BUTTON_TOP, DETAILS_RIGHT - DETAILS_LEFT, 30, Palette.HAIRLINE, Palette.PANEL);
        canvas.textCentered("Run garbage collector", 14, (DETAILS_LEFT + DETAILS_RIGHT) / 2f, BUTTON_TOP + 7, Palette.TEXT);
    }

    private static void chart(Canvas canvas, List<Integer> history, int ceiling) {
        float height = CHART_BOTTOM - CHART_TOP;
        for (int line = 0; line <= 4; line++) {
            canvas.fill(DETAILS_LEFT, Math.round(CHART_TOP + line * height / 4), DETAILS_RIGHT - DETAILS_LEFT, 1, Palette.HAIRLINE);
        }
        float step = (DETAILS_RIGHT - DETAILS_LEFT) / (Monitor.HISTORY - 1f);
        for (int i = 1; i < history.size(); i++) {
            float x = DETAILS_LEFT + i * step;
            float before = CHART_BOTTOM - height * history.get(i - 1) / ceiling;
            float now = CHART_BOTTOM - height * history.get(i) / ceiling;
            canvas.area(x - step, before, x, now, CHART_BOTTOM, Palette.ACCENT, 0.18f);
            canvas.line(x - step, before, x, now, Palette.ACCENT);
        }
    }
}
