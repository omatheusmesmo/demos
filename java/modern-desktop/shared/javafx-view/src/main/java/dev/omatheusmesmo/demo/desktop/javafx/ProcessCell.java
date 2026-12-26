package dev.omatheusmesmo.demo.desktop.javafx;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Polyline;

/** One line of the list: the name, a small chart and the memory. */
final class ProcessCell extends ListCell<JavaProcess> {

    private static final int CHART_WIDTH = 60;
    private static final int CHART_HEIGHT = 20;

    private final Label title = MonitorView.styled(new Label(), "title");
    private final Label details = MonitorView.styled(new Label(), "dim");
    private final Label memory = MonitorView.styled(new Label(), "memory");
    private final Polyline chart = new Polyline();
    private final HBox row;

    ProcessCell() {
        chart.getStyleClass().add("spark");
        VBox names = new VBox(title, details);
        names.setMinWidth(USE_PREF_SIZE);
        names.setAlignment(Pos.CENTER_LEFT);
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        row = MonitorView.styled(new HBox(names, space, chart, memory), "row");
        setPrefWidth(0);
    }

    @Override
    protected void updateItem(JavaProcess process, boolean empty) {
        super.updateItem(process, empty);
        setGraphic(empty ? null : row);
        if (empty) {
            return;
        }
        title.setText(process.name());
        details.setText(process.pid() + ", " + process.threads() + " threads");
        memory.setText(Integer.toString(process.memoryMb()));
        Double[] points = new Double[process.history().size() * 2];
        for (int i = 0; i < process.history().size(); i++) {
            points[i * 2] = i * CHART_WIDTH / (Monitor.HISTORY - 1.0);
            points[i * 2 + 1] = CHART_HEIGHT * (1 - process.history().get(i) / (double) process.ceilingMb());
        }
        chart.getPoints().setAll(points);
    }
}
