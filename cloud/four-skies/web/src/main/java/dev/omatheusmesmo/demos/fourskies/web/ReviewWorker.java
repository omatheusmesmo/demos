package dev.omatheusmesmo.demos.fourskies.web;

import java.time.Duration;

import dev.omatheusmesmo.demos.fourskies.receipt.ReviewDesk;
import io.quarkus.logging.Log;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class ReviewWorker {

    private static final Duration PAUSE = Duration.ofMillis(200);

    private final ReviewDesk desk;
    private final boolean enabled;
    private Thread thread;

    ReviewWorker(ReviewDesk desk, @ConfigProperty(name = "four-skies.worker.enabled", defaultValue = "true") boolean enabled) {
        this.desk = desk;
        this.enabled = enabled;
    }

    void start(@Observes StartupEvent event) {
        if (enabled) {
            thread = Thread.ofVirtual().name("review-worker").start(this::work);
        }
    }

    void stop(@Observes ShutdownEvent event) throws InterruptedException {
        if (thread != null) {
            thread.interrupt();
            thread.join(Duration.ofSeconds(5));
        }
    }

    private void work() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                if (!desk.reviewNext()) {
                    Thread.sleep(PAUSE);
                }
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException e) {
                Log.warnf("The review stopped halfway: %s", e.getMessage());
            }
        }
    }
}
