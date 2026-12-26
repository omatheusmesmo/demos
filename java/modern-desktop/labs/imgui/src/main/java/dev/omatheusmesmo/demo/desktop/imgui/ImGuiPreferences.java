package dev.omatheusmesmo.demo.desktop.imgui;

import dev.omatheusmesmo.demo.desktop.Preferences;
import imgui.ImGui;
import imgui.app.Application;
import imgui.app.Configuration;
import imgui.flag.ImGuiCond;
import imgui.type.ImBoolean;
import imgui.type.ImInt;
import imgui.type.ImString;

/** Dear ImGui as it comes: the look of the tools inside games and engines. */
public final class ImGuiPreferences extends Application {

    private final ImString name = new ImString(Preferences.NAME, 64);
    private final ImInt collector = new ImInt();
    private final int[] heap = {Preferences.HEAP_MB};
    private final ImBoolean refresh = new ImBoolean(true);
    private final ImBoolean warn = new ImBoolean();

    public static void main(String[] args) {
        launch(new ImGuiPreferences());
    }

    @Override
    protected void configure(Configuration config) {
        config.setTitle(Preferences.TITLE);
        config.setWidth(520);
        config.setHeight(420);
    }

    @Override
    public void process() {
        ImGui.setNextWindowPos(30, 60, ImGuiCond.Once);
        ImGui.setNextWindowSize(460, 300, ImGuiCond.Once);
        ImGui.begin(Preferences.TITLE);
        ImGui.inputText("Application", name);
        ImGui.combo("Collector", collector, Preferences.COLLECTORS.toArray(String[]::new));
        ImGui.sliderInt("Largest heap", heap, Preferences.HEAP_MIN_MB, Preferences.HEAP_MAX_MB);
        ImGui.checkbox("Refresh every second", refresh);
        ImGui.checkbox("Warn about long pauses", warn);
        ImGui.progressBar((float) Preferences.USED);
        ImGui.sameLine();
        ImGui.text("Heap in use");
        ImGui.button("Cancel");
        ImGui.sameLine();
        ImGui.button("Apply");
        ImGui.end();
    }
}
