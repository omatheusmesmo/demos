package dev.omatheusmesmo.demo.desktop.javafx.spring;

import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.javafx.MonitorView;
import javafx.application.Application;
import javafx.stage.Stage;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class JavaFxSpringMain {

    public static void main(String[] args) {
        Application.launch(MonitorApplication.class, args);
    }

    @Bean
    Monitor monitor() {
        return Monitor.started();
    }

    /** JavaFX creates the application, so Spring starts inside it: in {@code init}, before the window. */
    public static final class MonitorApplication extends Application {

        private ConfigurableApplicationContext spring;

        @Override
        public void init() {
            spring = SpringApplication.run(JavaFxSpringMain.class, getParameters().getRaw().toArray(String[]::new));
        }

        @Override
        public void start(Stage stage) {
            MonitorView.open(stage, spring.getBean(Monitor.class));
        }

        @Override
        public void stop() {
            spring.close();
        }
    }
}
