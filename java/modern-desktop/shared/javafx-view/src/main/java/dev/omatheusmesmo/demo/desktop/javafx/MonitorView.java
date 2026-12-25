package dev.omatheusmesmo.demo.desktop.javafx;

import atlantafx.base.theme.PrimerDark;
import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Scene;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/** The whole screen. Whoever starts JavaFX decides where the monitor comes from: main, CDI or Spring. */
public final class MonitorView extends BorderPane {

    private final Monitor monitor;
    private final TableView<JavaProcess> table = new TableView<>();
    private final TextField search = new TextField();
    private final Label name = styled(new Label(), "name");
    private final Label memory = styled(new Label(), "memory");
    private final Label status = styled(new Label(), "status");
    private final XYChart.Series<Number, Number> samples = new XYChart.Series<>();
    private final NumberAxis megabytes = new NumberAxis(0, 100, 25);
    private boolean showing;

    public MonitorView(Monitor monitor) {
        this.monitor = monitor;
        getStyleClass().add("monitor");
        setTop(styled(new Region(), "strip"));
        setCenter(content());
        listen();
        show(monitor.snapshot());
    }

    /** Puts the screen on the stage, with the theme, and refreshes it every second. */
    public static void open(Stage stage, Monitor monitor) {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        MonitorView view = new MonitorView(monitor);
        Scene scene = new Scene(view, 1080, 680);
        scene.getStylesheets().add(MonitorView.class.getResource("monitor.css").toExternalForm());
        stage.setTitle("Java processes");
        stage.setScene(scene);
        tellTheFirstFrame(stage);
        stage.show();

        Timeline everySecond = new Timeline(new KeyFrame(Duration.seconds(1), tick -> view.inBackground(monitor::refresh)));
        everySecond.setCycleCount(Animation.INDEFINITE);
        everySecond.play();
    }

    private VBox content() {
        Label title = styled(new Label("Java processes"), "title");
        search.setPromptText("Search by name or PID");
        search.setPrefWidth(256);
        HBox header = new HBox(title, spacer(), search);

        table.getColumns().add(column("PID", 80, JavaProcess::pid));
        table.getColumns().add(column("Application", 190, JavaProcess::name));
        table.getColumns().add(column("Memory (MB)", 130, JavaProcess::memoryMb));
        table.getColumns().add(column("CPU %", 100, JavaProcess::cpuPercent));
        table.getColumns().add(column("Threads", 100, JavaProcess::threads));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        HBox.setHgrow(table, Priority.ALWAYS);

        HBox middle = new HBox(20, table, details());
        VBox.setVgrow(middle, Priority.ALWAYS);
        return styled(new VBox(16, header, middle, status), "content");
    }

    private VBox details() {
        NumberAxis seconds = new NumberAxis(0, Monitor.HISTORY - 1.0, 10);
        seconds.setTickLabelsVisible(false);
        AreaChart<Number, Number> chart = new AreaChart<>(seconds, megabytes);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.getData().add(samples);
        VBox.setVgrow(chart, Priority.ALWAYS);

        Button collect = new Button("Run garbage collector");
        collect.setMaxWidth(Double.MAX_VALUE);
        collect.setOnAction(click -> inBackground(monitor::collectGarbage));

        VBox details = new VBox(name, memory, chart, collect);
        details.setMinWidth(360);
        details.setMaxWidth(360);
        return details;
    }

    private void listen() {
        search.textProperty().addListener((field, before, text) -> inBackground(() -> monitor.search(text)));
        table.getSelectionModel().selectedItemProperty().addListener((model, before, process) -> {
            if (!showing && process != null) {
                inBackground(() -> monitor.select(process.pid()));
            }
        });
    }

    /** Sampling the processes may be slow, so it never runs on the JavaFX thread. */
    private void inBackground(Supplier<Snapshot> work) {
        CompletableFuture.supplyAsync(work).thenAcceptAsync(this::show, Platform::runLater);
    }

    private void show(Snapshot snapshot) {
        showing = true;
        table.getItems().setAll(snapshot.rows());
        table.getSelectionModel().select(snapshot.selectedRow());
        name.setText(snapshot.selected() == null ? "No process" : snapshot.selected().name());
        memory.setText(snapshot.selected() == null ? "-" : snapshot.selected().memoryMb() + " MB");
        megabytes.setUpperBound(snapshot.historyCeiling());
        megabytes.setTickUnit(snapshot.historyCeiling() / 4.0);
        samples.getData().clear();
        for (int i = 0; i < snapshot.history().size(); i++) {
            samples.getData().add(new XYChart.Data<>(i, snapshot.history().get(i)));
        }
        status.setText(snapshot.status());
        showing = false;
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

    private static <T> TableColumn<JavaProcess, T> column(String title, double width, Function<JavaProcess, T> value) {
        TableColumn<JavaProcess, T> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(value.apply(row.getValue())));
        if (!title.equals("Application")) {
            column.getStyleClass().add("number");
        }
        return column;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private static <T extends Region> T styled(T region, String styleClass) {
        region.getStyleClass().add(styleClass);
        return region;
    }
}
