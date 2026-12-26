package dev.omatheusmesmo.demo.desktop.javafx;

import dev.omatheusmesmo.demo.desktop.Typeface;
import javafx.scene.text.Font;

final class Fonts {

    private Fonts() {
    }

    /** After this, the style sheet can ask for the fonts by name. */
    static void load() {
        for (Typeface typeface : Typeface.values()) {
            Font.loadFont(typeface.stream(), 14);
        }
    }

    static Font font(Typeface typeface, double size) {
        return Font.font(typeface.family(), size);
    }
}
