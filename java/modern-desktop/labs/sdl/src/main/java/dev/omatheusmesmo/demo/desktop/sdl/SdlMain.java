package dev.omatheusmesmo.demo.desktop.sdl;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class SdlMain {

    private static final int WIDTH = 1160;
    private static final int HEIGHT = 740;
    private static final int SIDE_WIDTH = 304;
    private static final int LIST_TOP = 112;
    private static final int ROW_WIDTH = SIDE_WIDTH - 28;
    private static final int ROW_HEIGHT = 48;
    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;
    private static final int MAIN_LEFT = SIDE_WIDTH + 32;
    private static final int MAIN_RIGHT = WIDTH - 32;
    private static final int BUTTON_LEFT = MAIN_RIGHT - 204;
    private static final int BUTTON_TOP = 24;
    private static final int BUTTON_HEIGHT = 44;
    private static final int CHART_TOP = 100;
    private static final int MAP_TOP = HEIGHT - 26 - HeapMap.HEIGHT;
    private static final int BACKSPACE = 8;
    private static final int FRAME_MS = 16;

    private final Monitor monitor = new Monitor();
    private volatile Transition transition = Transition.still(monitor.snapshot());
    private String search = "";

    public static void main(String[] args) {
        Sdl.init();
        new SdlMain().run();
        Sdl.shutDown();
    }

    /** While something moves there is a frame every 16 ms. After that the loop sleeps until the next event. */
    private void run() {
        MemorySegment window = Sdl.createWindow("heapscope", WIDTH, HEIGHT);
        Canvas canvas = new Canvas(window);
        Sdl.startTextInput(window);
        try (ScheduledExecutorService everySecond = Executors.newSingleThreadScheduledExecutor()) {
            everySecond.scheduleAtFixedRate(() -> inBackground(monitor::refresh), 1, 1, TimeUnit.SECONDS);
            MemorySegment event = Arena.global().allocate(Sdl.EVENT_BYTES, 8);
            boolean open = true;
            while (open) {
                boolean moving = transition.running();
                draw(canvas);
                canvas.present();
                FirstFrame.shown(() -> Sdl.pushEvent(Sdl.QUIT));
                if (moving) {
                    open = !Sdl.waitEvent(event, FRAME_MS) || handle(event);
                } else {
                    Sdl.waitEvent(event);
                    open = handle(event);
                }
            }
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
        int row = (int) (y - LIST_TOP) / ROW_HEIGHT;
        Snapshot snapshot = transition.snapshot();
        if (x >= BUTTON_LEFT && x < MAIN_RIGHT && y >= BUTTON_TOP && y < BUTTON_TOP + BUTTON_HEIGHT) {
            inBackground(monitor::collectGarbage);
        } else if (x < SIDE_WIDTH && y >= LIST_TOP && row < snapshot.rows().size()) {
            inBackground(() -> monitor.select(snapshot.rows().get(row).pid()));
        }
    }

    /** Sampling the processes may be slow, so it never runs on the thread of the window. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> {
            transition = transition.next(snapshot);
            Sdl.pushEvent(Sdl.WAKE_UP);
        });
    }

    private void draw(Canvas canvas) {
        Transition now = transition;
        JavaProcess selected = now.snapshot().selected();
        canvas.from(0, 0).box(0, 0, WIDTH, HEIGHT, 0, Palette.GROUND, 1);
        canvas.box(0, 0, SIDE_WIDTH, HEIGHT, 0, Palette.SIDE, 1);
        canvas.text(Typeface.BOLD, 20, Palette.TEXT, "heapscope", 28, 41);
        searchField(canvas);
        canvas.text(Typeface.REGULAR, 12, Palette.TEXT_DIM, now.snapshot().status(), 28, HEIGHT - 18);
        int top = LIST_TOP;
        for (JavaProcess process : now.snapshot().rows()) {
            row(canvas.from(14, top), process, process.equals(selected));
            top += ROW_HEIGHT;
        }
        if (selected != null) {
            selectedProcess(canvas.from(0, 0), selected);
            new HeapChart(now, MAIN_RIGHT - MAIN_LEFT, MAP_TOP - 26 - CHART_TOP).draw(canvas.from(MAIN_LEFT, CHART_TOP), selected);
            HeapMap.draw(canvas.from(MAIN_LEFT, MAP_TOP), now, selected);
        }
    }

    private void searchField(Canvas canvas) {
        canvas.box(14, 60, ROW_WIDTH, 40, 10, Palette.CREMA, 1);
        canvas.box(15, 61, ROW_WIDTH - 2, 38, 9, Palette.PANEL, 1);
        String text = search.isEmpty() ? "Search by name or pid" : search;
        canvas.text(Typeface.REGULAR, 14, search.isEmpty() ? Palette.TEXT_DIM : Palette.TEXT, text, 28, 85);
        canvas.box(28 + canvas.width(Typeface.REGULAR, 14, search), 71, 1, 18, 0, Palette.TEXT, 1);
    }

    private static void row(Canvas canvas, JavaProcess process, boolean selected) {
        if (selected) {
            canvas.box(0, 1, ROW_WIDTH, ROW_HEIGHT - 2, 10, Palette.PANEL, 1);
        }
        canvas.text(selected ? Typeface.BOLD : Typeface.REGULAR, 14, selected ? Palette.CREMA : Palette.TEXT, process.name(), 14, 21);
        canvas.text(Typeface.REGULAR, 11.5, Palette.TEXT_DIM, process.pid() + ", " + process.threads() + " threads", 14, 37);
        canvas.textRight(Typeface.MONO, 13, Palette.TEXT, Integer.toString(process.memoryMb()), ROW_WIDTH - 14, 29);
        double step = CHART_WIDTH / (Monitor.HISTORY - 1.0);
        for (int i = 1; i < process.history().size(); i++) {
            double x = ROW_WIDTH - 56 - CHART_WIDTH + i * step;
            canvas.line(x - step, chartY(process, i - 1), x, chartY(process, i), 1.5, selected ? Palette.CREMA : Palette.TEXT_DIM);
        }
    }

    private static double chartY(JavaProcess process, int sample) {
        return (ROW_HEIGHT - CHART_HEIGHT) / 2.0
                + CHART_HEIGHT * (1 - process.history().get(sample) / (double) process.ceilingMb());
    }

    private static void selectedProcess(Canvas canvas, JavaProcess process) {
        canvas.text(Typeface.BOLD, 28, Palette.TEXT, process.name(), MAIN_LEFT, 51);
        canvas.text(Typeface.REGULAR, 13, Palette.TEXT_DIM, process.details(), MAIN_LEFT, 71);
        canvas.box(BUTTON_LEFT, BUTTON_TOP, MAIN_RIGHT - BUTTON_LEFT, BUTTON_HEIGHT, 12, Palette.CREMA, 1);
        String label = "Run garbage collector";
        canvas.text(Typeface.BOLD, 14, Palette.GROUND, label,
                (BUTTON_LEFT + MAIN_RIGHT - canvas.width(Typeface.BOLD, 14, label)) / 2, BUTTON_TOP + 27);
    }
}
