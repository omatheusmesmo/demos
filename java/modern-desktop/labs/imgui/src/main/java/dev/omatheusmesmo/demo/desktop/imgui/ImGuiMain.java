package dev.omatheusmesmo.demo.desktop.imgui;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import dev.omatheusmesmo.demo.desktop.Typeface;
import imgui.ImGui;
import imgui.app.Application;
import imgui.app.Backend;
import imgui.app.Configuration;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.lwjgl.glfw.GLFW;

public final class ImGuiMain extends Application {

    private static final int WINDOW = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoBackground;
    private static final int SIDE_WIDTH = 304;
    private static final int ROW_WIDTH = SIDE_WIDTH - 28;
    private static final int ROW_HEIGHT = 48;
    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;

    private final Monitor monitor = new Monitor();
    private final ImString search = new ImString(64);
    private volatile Transition transition = Transition.still(monitor.snapshot());
    private long refreshedAt = System.nanoTime();
    private int frames;

    public static void main(String[] args) {
        launch(new ImGuiMain());
    }

    @Override
    protected void configure(Configuration config) {
        config.setTitle("heapscope");
        config.setWidth(1160);
        config.setHeight(740);
        config.setBackend(Backend.GLFW);
    }

    @Override
    protected void initImGui(Configuration config) {
        super.initImGui(config);
        ImGui.getIO().setIniFilename(null);
        Pen.loadFonts();
        ImGui.getStyle().setFrameRounding(10);
        ImGui.getStyle().setWindowBorderSize(0);
        int[][] colors = {
                {ImGuiCol.Text, Palette.TEXT}, {ImGuiCol.TextDisabled, Palette.TEXT_DIM}, {ImGuiCol.FrameBg, Palette.PANEL},
                {ImGuiCol.Button, Palette.CREMA}, {ImGuiCol.ButtonHovered, Palette.TEXT}, {ImGuiCol.ButtonActive, Palette.CREMA}
        };
        for (int[] color : colors) {
            ImGui.getStyle().setColor(color[0], Pen.color(color[1], 1));
        }
    }

    /** Dear ImGui keeps no widgets: this method describes the whole screen again for every frame. */
    @Override
    public void process() {
        refreshEverySecond();
        float width = ImGui.getIO().getDisplaySizeX();
        float height = ImGui.getIO().getDisplaySizeY();
        ImGui.setNextWindowPos(0, 0);
        ImGui.setNextWindowSize(width, height);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushFont(Pen.font(Typeface.REGULAR, 14), Math.round(Pen.lineHeight(14)));
        ImGui.begin("heapscope", WINDOW);
        Pen pen = Pen.here();
        pen.box(0, 0, width, height, 0, Palette.GROUND, 1);
        pen.box(0, 0, SIDE_WIDTH, height, 0, Palette.SIDE, 1);
        side(pen, height);
        if (transition.snapshot().selected() != null) {
            selectedProcess(pen, transition.snapshot().selected(), width, height);
        }
        ImGui.end();
        ImGui.popFont();
        ImGui.popStyleVar();
        if (++frames == 2) {
            long window = GLFW.glfwGetCurrentContext();
            FirstFrame.shown(() -> GLFW.glfwSetWindowShouldClose(window, true));
        }
    }

    private void side(Pen pen, float height) {
        pen.text(Typeface.BOLD, 20, Palette.TEXT, "heapscope", 28, 41);
        ImGui.setCursorPos(14, 60);
        ImGui.setNextItemWidth(ROW_WIDTH);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 14, 11);
        if (ImGui.inputTextWithHint("##search", "Search by name or pid", search)) {
            String text = search.get();
            inBackground(() -> monitor.search(text));
        }
        ImGui.popStyleVar();
        int top = 112;
        for (JavaProcess process : transition.snapshot().rows()) {
            ImGui.setCursorPos(14, top);
            row(Pen.here(), process, process.equals(transition.snapshot().selected()));
            if (ImGui.invisibleButton(process.name(), ROW_WIDTH, ROW_HEIGHT)) {
                inBackground(() -> monitor.select(process.pid()));
            }
            top += ROW_HEIGHT;
        }
        pen.text(Typeface.REGULAR, 12, Palette.TEXT_DIM, transition.snapshot().status(), 28, height - 18);
    }

    private static void row(Pen pen, JavaProcess process, boolean selected) {
        if (selected) {
            pen.box(0, 1, ROW_WIDTH, ROW_HEIGHT - 2, 10, Palette.PANEL, 1);
        }
        pen.text(selected ? Typeface.BOLD : Typeface.REGULAR, 14, selected ? Palette.CREMA : Palette.TEXT, process.name(), 14, 21);
        pen.text(Typeface.REGULAR, 11.5, Palette.TEXT_DIM, process.pid() + ", " + process.threads() + " threads", 14, 37);
        pen.textRight(Typeface.MONO, 13, Palette.TEXT, Integer.toString(process.memoryMb()), ROW_WIDTH - 14, 29);
        double step = CHART_WIDTH / (Monitor.HISTORY - 1.0);
        for (int i = 1; i < process.history().size(); i++) {
            double x = ROW_WIDTH - 56 - CHART_WIDTH + i * step;
            pen.line(x - step, chartY(process, i - 1), x, chartY(process, i), 1.5, selected ? Palette.CREMA : Palette.TEXT_DIM);
        }
    }

    private static double chartY(JavaProcess process, int sample) {
        return (ROW_HEIGHT - CHART_HEIGHT) / 2.0
                + CHART_HEIGHT * (1 - process.history().get(sample) / (double) process.ceilingMb());
    }

    private void selectedProcess(Pen pen, JavaProcess process, float width, float height) {
        int left = SIDE_WIDTH + 32;
        pen.text(Typeface.BOLD, 28, Palette.TEXT, process.name(), left, 51);
        pen.text(Typeface.REGULAR, 13, Palette.TEXT_DIM, process.details(), left, 71);
        ImGui.setCursorPos(width - 32 - 204, 24);
        ImGui.pushFont(Pen.font(Typeface.BOLD, 14), Math.round(Pen.lineHeight(14)));
        ImGui.pushStyleColor(ImGuiCol.Text, Pen.color(Palette.GROUND, 1));
        ImGui.pushStyleVar(ImGuiStyleVar.FrameRounding, 12);
        if (ImGui.button("Run garbage collector", 204, 44)) {
            inBackground(monitor::collectGarbage);
        }
        ImGui.popStyleVar();
        ImGui.popStyleColor();
        ImGui.popFont();

        ImGui.setCursorPos(left, 100);
        new HeapChart(transition, width - left - 32, height - 26 - HeapMap.HEIGHT - 26 - 100).draw(Pen.here(), process);
        ImGui.setCursorPos(left, height - 26 - HeapMap.HEIGHT);
        HeapMap.draw(Pen.here(), transition, process);
    }

    private void refreshEverySecond() {
        if (System.nanoTime() - refreshedAt > 1_000_000_000L) {
            refreshedAt = System.nanoTime();
            inBackground(monitor::refresh);
        }
    }

    /** Sampling the processes may be slow, so it never runs between two frames. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> transition = transition.next(snapshot));
    }
}
