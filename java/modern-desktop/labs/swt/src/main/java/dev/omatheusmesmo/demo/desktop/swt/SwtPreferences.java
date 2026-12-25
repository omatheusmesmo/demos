package dev.omatheusmesmo.demo.desktop.swt;

import dev.omatheusmesmo.demo.desktop.Preferences;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.ProgressBar;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/** The controls of the system. Whatever theme the desktop has, this window has it too. */
public final class SwtPreferences {

    private SwtPreferences() {
    }

    public static void main(String[] args) {
        Display display = new Display();
        Shell shell = new Shell(display);
        shell.setText(Preferences.TITLE);
        shell.setSize(520, 420);
        GridLayout layout = new GridLayout(2, false);
        layout.marginWidth = 32;
        layout.marginHeight = 28;
        layout.verticalSpacing = 14;
        layout.horizontalSpacing = 16;
        shell.setLayout(layout);

        label(shell, "Application");
        Text name = wide(new Text(shell, SWT.BORDER));
        name.setText(Preferences.NAME);
        label(shell, "Collector");
        Combo collector = wide(new Combo(shell, SWT.READ_ONLY));
        collector.setItems(Preferences.COLLECTORS.toArray(String[]::new));
        collector.select(0);
        label(shell, "Largest heap");
        Scale heap = wide(new Scale(shell, SWT.HORIZONTAL));
        heap.setMaximum(Preferences.HEAP_MAX_MB);
        heap.setMinimum(Preferences.HEAP_MIN_MB);
        heap.setSelection(Preferences.HEAP_MB);
        label(shell, "");
        button(shell, SWT.CHECK, "Refresh every second").setSelection(true);
        label(shell, "");
        button(shell, SWT.CHECK, "Warn about long pauses");
        label(shell, "Heap in use");
        wide(new ProgressBar(shell, SWT.HORIZONTAL)).setSelection((int) (Preferences.USED * 100));
        button(shell, SWT.PUSH, "Cancel");
        shell.setDefaultButton(button(shell, SWT.PUSH, "Apply"));

        shell.open();
        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }
        display.dispose();
    }

    private static void label(Shell shell, String text) {
        new Label(shell, SWT.NONE).setText(text);
    }

    private static Button button(Shell shell, int style, String text) {
        Button button = new Button(shell, style);
        button.setText(text);
        return button;
    }

    private static <T extends Control> T wide(T control) {
        control.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        return control;
    }
}
