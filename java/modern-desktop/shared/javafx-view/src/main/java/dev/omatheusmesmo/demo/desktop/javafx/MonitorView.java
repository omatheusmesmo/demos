package dev.omatheusmesmo.demo.desktop.javafx;

import atlantafx.base.theme.PrimerDark;
import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Transition;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/** The whole screen. Whoever starts JavaFX decides where the monitor comes from: main, CDI or Spring. */
public final class MonitorView extends HBox {

    private final Monitor monitor;
    private final TextField search = new TextField();
    private final ListView<JavaProcess> processes = new ListView<>();
    private final Label status = styled(new Label(), "dim");
    private final Label name = styled(new Label(), "name");
    private final Label details = styled(new Label(), "dim");
    private final HeapChart chart = new HeapChart();
    private final HeapMap map = new HeapMap();
    private final AnimationTimer everyFrame = new AnimationTimer() {
        @Override
        public void handle(long now) {
            move();
        }
    };
    private Transition transition;
    private boolean showing;

    public MonitorView(Monitor monitor) {
        this.monitor = monitor;
        VBox selected = selectedProcess();
        HBox.setHgrow(selected, Priority.ALWAYS);
        getChildren().addAll(side(), selected);
        listen();
        show(Transition.still(monitor.snapshot()));
        move();
    }

    /** Puts the screen on the stage, with the theme, and refreshes it every second. */
    public static void open(Stage stage, Monitor monitor) {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        Fonts.load();
        MonitorView view = new MonitorView(monitor);
        Scene scene = new Scene(view, 1160, 740);
        scene.getStylesheets().add(MonitorView.class.getResource("monitor.css").toExternalForm());
        stage.setTitle("heapscope");
        stage.setScene(scene);
        tellTheFirstFrame(stage);
        stage.show();

        Timeline everySecond = new Timeline(new KeyFrame(Duration.seconds(1), tick -> view.inBackground(monitor::refresh)));
        everySecond.setCycleCount(Animation.INDEFINITE);
        everySecond.play();
    }

    private VBox side() {
        search.setPromptText("Search by name or pid");
        processes.setCellFactory(list -> new ProcessCell());
        VBox.setVgrow(processes, Priority.ALWAYS);
        return styled(new VBox(13, styled(new Label("heapscope"), "wordmark"), search, processes, status), "side");
    }

    private VBox selectedProcess() {
        Button collect = new Button("Run garbage collector");
        collect.setOnAction(click -> inBackground(monitor::collectGarbage));
        BorderPane header = new BorderPane();
        header.setLeft(new VBox(name, details));
        header.setRight(collect);
        VBox.setVgrow(chart, Priority.ALWAYS);
        return styled(new VBox(26, header, chart, map), "selected-process");
    }

    private void listen() {
        search.textProperty().addListener((field, before, text) -> inBackground(() -> monitor.search(text)));
        processes.getSelectionModel().selectedItemProperty().addListener((model, before, process) -> {
            if (!showing && process != null) {
                inBackground(() -> monitor.select(process.pid()));
            }
        });
    }

    /** Sampling the processes may be slow, so it never runs on the JavaFX thread. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAcceptAsync(snapshot -> {
            show(transition.next(snapshot));
            everyFrame.start();
        }, Platform::runLater);
    }

    private void show(Transition next) {
        showing = true;
        transition = next;
        Snapshot snapshot = next.snapshot();
        processes.getItems().setAll(snapshot.rows());
        processes.getSelectionModel().select(snapshot.selectedRow());
        status.setText(snapshot.status());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        details.setText(snapshot.selected() == null ? "" : snapshot.selected().details());
        showing = false;
    }

    private void move() {
        chart.draw(transition);
        map.draw(transition);
        if (!transition.running()) {
            everyFrame.stop();
        }
    }

    /** The second pulse only comes after the first one was painted. */
    private static void tellTheFirstFrame(Stage stage) {
        new AnimationTimer() {
            private int pulses;

            @Override
            public void handle(long now) {
                if (stage.isShowing() && ++pulses == 2) {
                    stop();
                    FirstFrame.shown(() -> Platform.runLater(stage::hide));
                }
            }
        }.start();
    }

    static <T extends Region> T styled(T region, String styleClass) {
        region.getStyleClass().add(styleClass);
        return region;
    }
}
