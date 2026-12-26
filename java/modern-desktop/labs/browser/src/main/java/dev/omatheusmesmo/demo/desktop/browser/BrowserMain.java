package dev.omatheusmesmo.demo.desktop.browser;

import dev.omatheusmesmo.demo.desktop.FirstFrame;
import dev.omatheusmesmo.demo.desktop.JavaProcess;
import dev.omatheusmesmo.demo.desktop.Monitor;
import dev.omatheusmesmo.demo.desktop.Snapshot;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.awt.EventQueue;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.swing.JFrame;
import me.friwi.jcefmaven.CefAppBuilder;
import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.browser.CefMessageRouter;
import org.cef.callback.CefQueryCallback;
import org.cef.handler.CefMessageRouterHandlerAdapter;

/** The screen is a web page inside the window, drawn by the Chromium that comes with the application. */
public final class BrowserMain {

    /** Downloaded here the first time. On Linux it must use X11, because that is what the window of Swing is. */
    private static final File CHROMIUM = new File(System.getenv().getOrDefault("DEMO_CHROMIUM", "chromium"));

    private final Monitor monitor = new Monitor();
    private final JFrame window = new JFrame("heapscope");

    public static void main(String[] args) throws Exception {
        CefAppBuilder builder = new CefAppBuilder();
        builder.setInstallDir(CHROMIUM);
        builder.getCefSettings().windowless_rendering_enabled = false;
        builder.getCefSettings().root_cache_path = new File(CHROMIUM, "cache").getAbsolutePath();
        builder.addJcefArgs("--no-first-run");
        if (System.getProperty("os.name").equals("Linux")) {
            builder.addJcefArgs("--ozone-platform=x11");
        }
        CefApp chromium = builder.build();
        EventQueue.invokeLater(() -> new BrowserMain().open(chromium));
    }

    private void open(CefApp chromium) {
        CefClient client = chromium.createClient();
        client.addMessageRouter(CefMessageRouter.create(new Answers()));
        String page = Base64.getEncoder().encodeToString(page().getBytes(StandardCharsets.UTF_8));
        CefBrowser browser = client.createBrowser("data:text/html;base64," + page, false, false);
        window.add(browser.getUIComponent());
        window.setUndecorated(true);
        window.setSize(1160, 740);
        window.setLocationRelativeTo(null);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                chromium.dispose();
                window.dispose();
            }
        });
        window.setVisible(true);
    }

    /** What the page asks with {@code cefQuery}. Chromium calls this on a thread of its own, never on the one of Swing. */
    private final class Answers extends CefMessageRouterHandlerAdapter {

        @Override
        public boolean onQuery(CefBrowser browser, CefFrame frame, long id, String request, boolean persistent,
                CefQueryCallback callback) {
            String[] words = request.split(" ", 2);
            Snapshot answer = switch (words[0]) {
                case "refresh" -> monitor.refresh();
                case "search" -> monitor.search(words[1]);
                case "select" -> monitor.select(Long.parseLong(words[1]));
                case "collect" -> monitor.collectGarbage();
                case "painted" -> {
                    FirstFrame.shown(() -> window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING)));
                    yield monitor.snapshot();
                }
                default -> monitor.snapshot();
            };
            callback.success(json(answer));
            return true;
        }
    }

    private static String page() {
        String style = resource("style.css");
        for (Typeface typeface : Typeface.values()) {
            style = style.replace("{{" + typeface + "}}", Base64.getEncoder().encodeToString(typeface.bytes()));
        }
        return resource("index.html").replace("/*style.css*/", style).replace("/*app.js*/", resource("app.js"));
    }

    private static String resource(String name) {
        try (InputStream in = BrowserMain.class.getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String json(Snapshot snapshot) {
        String rows = snapshot.rows().stream().map(BrowserMain::json).collect(Collectors.joining(","));
        return "{\"status\":\"%s\",\"selected\":%d,\"rows\":[%s]}".formatted(snapshot.status(),
                snapshot.selected() == null ? -1 : snapshot.selected().pid(), rows);
    }

    private static String json(JavaProcess process) {
        String regions = process.regions().stream().map(region -> "\"" + region + "\"").collect(Collectors.joining(","));
        return String.format(Locale.ROOT, """
                {"pid":%d,"name":"%s","details":"%s","heap":%d,"memory":%d,"ceiling":%d,"cpu":%.1f,"threads":%d,\
                "pause":%.1f,"history":%s,"regions":[%s]}""", process.pid(), process.name(), process.details(),
                process.heapMb(), process.memoryMb(), process.ceilingMb(), process.cpuPercent(), process.threads(),
                process.lastPauseMs(), process.history(), regions);
    }
}
