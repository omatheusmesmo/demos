package dev.omatheusmesmo.demo.desktop.imgui;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImVec4;
import imgui.app.Application;
import imgui.app.Backend;
import imgui.app.Configuration;
import imgui.extension.implot.ImPlot;
import imgui.extension.implot.ImPlotSpec;
import imgui.extension.implot.flag.ImPlotAxisFlags;
import imgui.extension.implot.flag.ImPlotCol;
import imgui.extension.implot.flag.ImPlotFlags;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiSelectableFlags;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiTableColumnFlags;
import imgui.flag.ImGuiTableFlags;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.lwjgl.glfw.GLFW;

public final class ImGuiMain extends Application {

    private static final String FONT = System.getenv().getOrDefault("DEMO_FONT", "/usr/share/fonts/liberation/LiberationSans-");
    private static final int WINDOW = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoSavedSettings;

    private final Monitor monitor = Monitor.started();
    private final ImString search = new ImString(64);
    private volatile Snapshot shown = monitor.snapshot();
    private ImPlotSpec line;
    private ImPlotSpec area;
    private ImFont regular;
    private ImFont bold;
    private long refreshedAt = System.nanoTime();
    private int frames;

    public static void main(String[] args) {
        launch(new ImGuiMain());
    }

    @Override
    protected void configure(Configuration config) {
        config.setTitle("Java processes");
        config.setWidth(1080);
        config.setHeight(680);
        config.setBackend(Backend.GLFW);
    }

    @Override
    protected void initImGui(Configuration config) {
        super.initImGui(config);
        ImPlot.createContext();
        ImGui.getIO().setIniFilename(null);
        regular = ImGui.getIO().getFonts().addFontFromFileTTF(FONT + "Regular.ttf", 15);
        bold = ImGui.getIO().getFonts().addFontFromFileTTF(FONT + "Bold.ttf", 26);
        colors();
        ImVec4 accent = ImGui.colorConvertU32ToFloat4(abgr(Palette.ACCENT, 255));
        line = new ImPlotSpec();
        line.setLineColor(accent);
        line.setLineWeight(2);
        area = new ImPlotSpec();
        area.setFillColor(accent);
        area.setFillAlpha(0.18f);
    }

    /** Dear ImGui keeps no widgets: this method describes the whole screen again for every frame. */
    @Override
    public void process() {
        refreshEverySecond();
        Snapshot snapshot = shown;
        float width = ImGui.getIO().getDisplaySizeX();
        float height = ImGui.getIO().getDisplaySizeY();
        ImGui.getBackgroundDrawList().addRectFilled(0, 0, width, 6, abgr(Palette.STRIP, 255));
        ImGui.setNextWindowPos(0, 6);
        ImGui.setNextWindowSize(width, height - 6);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 24, 18);
        ImGui.begin("monitor", WINDOW);
        ImGui.popStyleVar();

        text(bold, 26, Palette.TEXT, "Java processes");
        ImGui.sameLine(width - 24 - 256);
        ImGui.setNextItemWidth(256);
        if (ImGui.inputTextWithHint("##search", "Search by name or PID", search)) {
            String text = search.get();
            inBackground(() -> monitor.search(text));
        }
        ImGui.dummy(0, 8);

        float middle = ImGui.getContentRegionAvailY() - 34;
        table(snapshot, width - 48 - 380, middle);
        ImGui.sameLine(0, 20);
        ImGui.beginChild("details", 360, middle);
        details(snapshot);
        ImGui.endChild();
        text(regular, 14, Palette.TEXT_DIM, snapshot.status());
        ImGui.end();

        if (++frames == 2) {
            long window = GLFW.glfwGetCurrentContext();
            FirstFrame.shown(() -> GLFW.glfwSetWindowShouldClose(window, true));
        }
    }

    private void table(Snapshot snapshot, float width, float height) {
        int flags = ImGuiTableFlags.BordersOuter | ImGuiTableFlags.ScrollY;
        if (!ImGui.beginTable("processes", 5, flags, width, height)) {
            return;
        }
        ImGui.tableSetupColumn("PID", ImGuiTableColumnFlags.WidthFixed, 80);
        ImGui.tableSetupColumn("Application", ImGuiTableColumnFlags.WidthStretch);
        ImGui.tableSetupColumn("Memory (MB)", ImGuiTableColumnFlags.WidthFixed, 110);
        ImGui.tableSetupColumn("CPU %", ImGuiTableColumnFlags.WidthFixed, 90);
        ImGui.tableSetupColumn("Threads", ImGuiTableColumnFlags.WidthFixed, 90);
        ImGui.tableHeadersRow();
        for (JavaProcess process : snapshot.rows()) {
            ImGui.tableNextRow(0, 36);
            ImGui.tableNextColumn();
            if (ImGui.selectable(Long.toString(process.pid()), process.equals(snapshot.selected()),
                    ImGuiSelectableFlags.SpanAllColumns, 0, 30)) {
                inBackground(() -> monitor.select(process.pid()));
            }
            ImGui.tableNextColumn();
            ImGui.text(process.name());
            number(Integer.toString(process.memoryMb()));
            number(Double.toString(process.cpuPercent()));
            number(Integer.toString(process.threads()));
        }
        ImGui.endTable();
    }

    private void details(Snapshot snapshot) {
        text(bold, 18, Palette.TEXT, snapshot.selected() == null ? "No process" : snapshot.selected().name());
        text(bold, 40, Palette.ACCENT, snapshot.selected() == null ? "-" : snapshot.selected().memoryMb() + " MB");
        if (ImPlot.beginPlot("##memory", 360, ImGui.getContentRegionAvailY() - 40, ImPlotFlags.CanvasOnly)) {
            ImPlot.setupAxes("", "", ImPlotAxisFlags.NoTickLabels | ImPlotAxisFlags.NoGridLines, ImPlotAxisFlags.None);
            ImPlot.setupAxesLimits(0, Monitor.HISTORY - 1.0, 0, snapshot.historyCeiling(), ImGuiCond.Always);
            int[] history = snapshot.history().stream().mapToInt(Integer::intValue).toArray();
            ImPlot.plotShaded("memory", history, 0, 1, 0, area);
            ImPlot.plotLine("memory", history, 1, 0, line);
            ImPlot.endPlot();
        }
        if (ImGui.button("Run garbage collector", 360, 30)) {
            inBackground(monitor::collectGarbage);
        }
    }

    private void refreshEverySecond() {
        if (System.nanoTime() - refreshedAt > 1_000_000_000L) {
            refreshedAt = System.nanoTime();
            inBackground(monitor::refresh);
        }
    }

    /** Sampling the processes may be slow, so it never runs between two frames. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAccept(snapshot -> shown = snapshot);
    }

    private static void number(String text) {
        ImGui.tableNextColumn();
        ImGui.setCursorPosX(ImGui.getCursorPosX() + ImGui.getContentRegionAvailX() - ImGui.calcTextSizeX(text) - 6);
        ImGui.text(text);
    }

    private static void text(ImFont font, float size, int rgb, String text) {
        ImGui.pushFont(font, size);
        ImGui.pushStyleColor(ImGuiCol.Text, abgr(rgb, 255));
        ImGui.text(text);
        ImGui.popStyleColor();
        ImGui.popFont();
    }

    private static void colors() {
        int[][] colors = {
                {ImGuiCol.WindowBg, Palette.GROUND}, {ImGuiCol.ChildBg, Palette.GROUND}, {ImGuiCol.Text, Palette.TEXT},
                {ImGuiCol.TextDisabled, Palette.TEXT_DIM}, {ImGuiCol.FrameBg, Palette.PANEL}, {ImGuiCol.Button, Palette.PANEL},
                {ImGuiCol.ButtonHovered, Palette.HAIRLINE}, {ImGuiCol.Header, Palette.HAIRLINE},
                {ImGuiCol.HeaderHovered, Palette.HAIRLINE}, {ImGuiCol.TableHeaderBg, Palette.PANEL},
                {ImGuiCol.TableRowBg, Palette.PANEL}, {ImGuiCol.TableBorderStrong, Palette.HAIRLINE},
                {ImGuiCol.TableBorderLight, Palette.HAIRLINE}
        };
        for (int[] color : colors) {
            ImGui.getStyle().setColor(color[0], abgr(color[1], 255));
        }
        ImPlot.pushStyleColor(ImPlotCol.FrameBg, abgr(Palette.GROUND, 255));
        ImPlot.pushStyleColor(ImPlotCol.PlotBg, abgr(Palette.GROUND, 255));
        ImPlot.pushStyleColor(ImPlotCol.PlotBorder, abgr(Palette.HAIRLINE, 255));
    }

    private static int abgr(int rgb, int alpha) {
        return alpha << 24 | (rgb & 0xff) << 16 | rgb & 0xff00 | rgb >> 16;
    }
}
