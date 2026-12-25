package dev.omatheusmesmo.demo.desktop.swing;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import dev.omatheusmesmo.demo.desktop.Palette;
import java.awt.Color;
import java.util.Map;

/** FlatLaf with the colours of the demo. Call it before the first component is created. */
public final class Theme {

    private Theme() {
    }

    public static void install() {
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@background", Palette.css(Palette.GROUND),
                "@foreground", Palette.css(Palette.TEXT),
                "@componentBackground", Palette.css(Palette.PANEL),
                "@accentColor", Palette.css(Palette.ACCENT),
                "@selectionBackground", Palette.css(Palette.HAIRLINE),
                "@selectionForeground", Palette.css(Palette.TEXT),
                "Table.selectionBackground", Palette.css(Palette.HAIRLINE),
                "Table.selectionInactiveBackground", Palette.css(Palette.HAIRLINE),
                "Component.borderColor", Palette.css(Palette.HAIRLINE),
                "Table.rowHeight", "36"));
        FlatDarkLaf.setup();
    }

    static Color color(int rgb) {
        return new Color(rgb);
    }
}
