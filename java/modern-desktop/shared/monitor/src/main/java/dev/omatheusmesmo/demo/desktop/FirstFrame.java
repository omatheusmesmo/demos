package dev.omatheusmesmo.demo.desktop;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Each application calls {@link #shown} when its toolkit has painted the window for the first time.
 */
public final class FirstFrame {

    private static final AtomicBoolean SHOWN = new AtomicBoolean();

    private FirstFrame() {
    }

    /**
     * With {@code DEMO_EXIT_AFTER_MS}, the application closes itself. The AOT cache is written when the JVM exits, so
     * its training run needs an application that ends without a user.
     *
     * @param close closes the window in the way of the toolkit, from any thread
     */
    public static void shown(Runnable close) {
        if (!SHOWN.compareAndSet(false, true)) {
            return;
        }
        System.out.println("first frame at " + System.currentTimeMillis());
        String delay = System.getenv("DEMO_EXIT_AFTER_MS");
        if (delay != null) {
            Thread.ofPlatform().daemon().start(() -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(Long.parseLong(delay));
                    close.run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
    }
}
