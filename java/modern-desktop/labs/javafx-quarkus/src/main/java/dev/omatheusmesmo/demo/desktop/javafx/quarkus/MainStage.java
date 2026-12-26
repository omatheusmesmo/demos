package dev.omatheusmesmo.demo.desktop.javafx.quarkus;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.javafx.MonitorView;
import io.quarkiverse.fx.FxPostStartupEvent;
import io.quarkus.runtime.Quarkus;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Singleton;
import javafx.stage.Stage;

@Singleton
class MainStage {

    void open(@Observes FxPostStartupEvent event, Monitor monitor) {
        Stage stage = event.getPrimaryStage();
        stage.setOnHidden(hidden -> Quarkus.asyncExit());
        MonitorView.open(stage, monitor);
    }
}
