package dev.omatheusmesmo.demo.desktop.javafx;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.Styles;
import dev.omatheusmesmo.demo.desktop.Preferences;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/** The controls of JavaFX as AtlantaFX draws them. */
public final class JavaFxPreferences {

    private JavaFxPreferences() {
    }

    public static void main(String[] args) {
        Application.launch(Window.class, args);
    }

    public static final class Window extends Application {

        private final GridPane form = new GridPane(16, 16);

        @Override
        public void start(Stage stage) {
            setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
            ComboBox<String> collector = new ComboBox<>();
            collector.getItems().addAll(Preferences.COLLECTORS);
            collector.setValue(Preferences.COLLECTORS.getFirst());
            ToggleSwitch refresh = new ToggleSwitch("Refresh every second");
            refresh.setSelected(true);
            Button apply = new Button("Apply");
            apply.getStyleClass().add(Styles.ACCENT);
            ProgressBar used = new ProgressBar(Preferences.USED);
            used.setPrefWidth(260);

            form.setPadding(new Insets(32));
            add("Application", new TextField(Preferences.NAME));
            add("Collector", collector);
            add("Largest heap", new Slider(Preferences.HEAP_MIN_MB, Preferences.HEAP_MAX_MB, Preferences.HEAP_MB));
            add("", refresh);
            add("", new ToggleSwitch("Warn about long pauses"));
            add("Heap in use", used);
            add("", new HBox(8, new Button("Cancel"), apply));
            stage.setTitle(Preferences.TITLE);
            stage.setScene(new Scene(form, 520, 420));
            stage.show();
        }

        private void add(String title, Node control) {
            form.addRow(form.getRowCount(), new Label(title), control);
        }
    }
}
