package dev.omatheusmesmo.demo.desktop.swt;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * On Linux, {@code Device.loadFont} adds the font to the system but Pango, which draws the text, has already read the
 * list of fonts. This tells Pango to read it again.
 */
final class Pango {

    private Pango() {
    }

    static void readFontsAgain() {
        if (!System.getProperty("os.name").equals("Linux")) {
            return;
        }
        MethodHandle defaultMap = function("libpangocairo-1.0.so.0", "pango_cairo_font_map_get_default",
                FunctionDescriptor.of(ValueLayout.ADDRESS));
        MethodHandle changed = function("libpangoft2-1.0.so.0", "pango_fc_font_map_config_changed",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        try {
            changed.invokeExact((MemorySegment) defaultMap.invokeExact());
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static MethodHandle function(String library, String name, FunctionDescriptor descriptor) {
        SymbolLookup symbols = SymbolLookup.libraryLookup(library, Arena.global());
        return Linker.nativeLinker().downcallHandle(symbols.findOrThrow(name), descriptor);
    }
}
