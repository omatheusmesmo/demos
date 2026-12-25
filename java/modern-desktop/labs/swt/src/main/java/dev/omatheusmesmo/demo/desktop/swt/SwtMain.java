package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.Monitor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

public final class SwtMain {

    private SwtMain() {
    }

    public static void main(String[] args) {
        Display display = new Display();
        Shell shell = new MonitorShell(display, new Monitor()).open();
        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }
        display.dispose();
    }
}
