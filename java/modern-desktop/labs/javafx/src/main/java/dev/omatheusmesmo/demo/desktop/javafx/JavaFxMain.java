package dev.omatheusmesmo.demo.desktop.javafx;

import dev.omatheusmesmo.demo.desktop.Monitor;
import javafx.application.Application;
import javafx.stage.Stage;

public final class JavaFxMain {

    private JavaFxMain() {
    }

    public static void main(String[] args) {
        Application.launch(MonitorApplication.class, args);
    }

    public static final class MonitorApplication extends Application {

        @Override
        public void start(Stage stage) {
            MonitorView.open(stage, Monitor.started());
        }
    }
}
