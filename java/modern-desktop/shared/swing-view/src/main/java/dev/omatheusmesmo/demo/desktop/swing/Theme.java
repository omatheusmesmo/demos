package dev.omatheusmesmo.demo.desktop.swing;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import dev.omatheusmesmo.demo.desktop.Palette;
import dev.omatheusmesmo.demo.desktop.Typeface;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.Map;

/** FlatLaf with the colours and the font of the demo. Call it before the first component is created. */
public final class Theme {

    private static final Map<Typeface, Font> FONTS = new EnumMap<>(Typeface.class);

    private Theme() {
    }

    public static void install() {
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@background", Palette.css(Palette.GROUND),
                "@foreground", Palette.css(Palette.TEXT),
                "@componentBackground", Palette.css(Palette.PANEL),
                "@accentColor", Palette.css(Palette.CREMA),
                "TextComponent.arc", "20",
                "ScrollPane.border", "0,0,0,0"));
        FlatDarkLaf.setup();
    }

    static Color color(int rgb) {
        return new Color(rgb);
    }

    static Color color(int rgb, double alpha) {
        return new Color(rgb >> 16, rgb >> 8 & 0xff, rgb & 0xff, (int) Math.round(alpha * 255));
    }

    static Font font(Typeface typeface, float size) {
        return FONTS.computeIfAbsent(typeface, Theme::load).deriveFont(size);
    }

    static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    private static Font load(Typeface typeface) {
        try (InputStream in = typeface.stream()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (FontFormatException e) {
            throw new IllegalStateException(e);
        }
    }
}
