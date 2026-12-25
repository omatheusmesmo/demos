package dev.omatheusmesmo.demo.desktop.sdl;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BOOLEAN;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;

/** The functions of SDL3 that this screen needs, called through the Foreign Function and Memory API. No JNI, no wrapper. */
final class Sdl {

    static final int QUIT = 0x100;
    static final int KEY_DOWN = 0x300;
    static final int TEXT_INPUT = 0x303;
    static final int MOUSE_BUTTON_DOWN = 0x401;
    static final int WAKE_UP = 0x8000;
    static final int EVENT_BYTES = 128;

    private static final int INIT_VIDEO = 0x20;
    private static final int PIXELFORMAT_RGBA32 = 0x16762004;

    private static final Linker LINKER = Linker.nativeLinker();
    private static final SymbolLookup LIBRARY = SymbolLookup.libraryLookup(libraryName(), Arena.global());

    private static final MethodHandle INIT = function("SDL_Init", JAVA_BOOLEAN, JAVA_INT);
    private static final MethodHandle SHUT_DOWN = procedure("SDL_Quit");
    private static final MethodHandle GET_ERROR = function("SDL_GetError", ADDRESS);
    private static final MethodHandle CREATE_WINDOW =
            function("SDL_CreateWindow", ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_LONG);
    private static final MethodHandle CREATE_RENDERER = function("SDL_CreateRenderer", ADDRESS, ADDRESS, ADDRESS);
    private static final MethodHandle CREATE_TEXTURE =
            function("SDL_CreateTexture", ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT);
    private static final MethodHandle UPDATE_TEXTURE =
            function("SDL_UpdateTexture", JAVA_BOOLEAN, ADDRESS, ADDRESS, ADDRESS, JAVA_INT);
    private static final MethodHandle RENDER_GEOMETRY =
            function("SDL_RenderGeometry", JAVA_BOOLEAN, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, JAVA_INT);
    private static final MethodHandle RENDER_PRESENT = function("SDL_RenderPresent", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle START_TEXT_INPUT = function("SDL_StartTextInput", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle WAIT_EVENT = function("SDL_WaitEvent", JAVA_BOOLEAN, ADDRESS);
    private static final MethodHandle WAIT_EVENT_TIMEOUT =
            function("SDL_WaitEventTimeout", JAVA_BOOLEAN, ADDRESS, JAVA_INT);
    private static final MethodHandle PUSH_EVENT = function("SDL_PushEvent", JAVA_BOOLEAN, ADDRESS);

    private Sdl() {
    }

    static void init() {
        check((boolean) call(INIT, INIT_VIDEO));
    }

    static void shutDown() {
        call(SHUT_DOWN);
    }

    static MemorySegment createWindow(String title, int width, int height) {
        try (Arena arena = Arena.ofConfined()) {
            return checked((MemorySegment) call(CREATE_WINDOW, arena.allocateFrom(title), width, height, 0L));
        }
    }

    static MemorySegment createRenderer(MemorySegment window) {
        return checked((MemorySegment) call(CREATE_RENDERER, window, MemorySegment.NULL));
    }

    static MemorySegment createTexture(MemorySegment renderer, int side, MemorySegment rgba) {
        MemorySegment texture = checked((MemorySegment) call(CREATE_TEXTURE, renderer, PIXELFORMAT_RGBA32, 0, side, side));
        check((boolean) call(UPDATE_TEXTURE, texture, MemorySegment.NULL, rgba, side * 4));
        return texture;
    }

    static void renderTriangles(MemorySegment renderer, MemorySegment texture, MemorySegment vertices, int count) {
        check((boolean) call(RENDER_GEOMETRY, renderer, texture, vertices, count, MemorySegment.NULL, 0));
    }

    static void present(MemorySegment renderer) {
        check((boolean) call(RENDER_PRESENT, renderer));
    }

    static void startTextInput(MemorySegment window) {
        check((boolean) call(START_TEXT_INPUT, window));
    }

    static void waitEvent(MemorySegment event) {
        check((boolean) call(WAIT_EVENT, event));
    }

    /** Returns false when nothing happened during these milliseconds. */
    static boolean waitEvent(MemorySegment event, int milliseconds) {
        return (boolean) call(WAIT_EVENT_TIMEOUT, event, milliseconds);
    }

    /** SDL allows this one from any thread, which makes it the way back to the thread of the window. */
    static void pushEvent(int type) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment event = arena.allocate(EVENT_BYTES, 8);
            event.set(JAVA_INT, 0, type);
            check((boolean) call(PUSH_EVENT, event));
        }
    }

    private static MemorySegment checked(MemorySegment pointer) {
        check(!pointer.equals(MemorySegment.NULL));
        return pointer;
    }

    private static void check(boolean worked) {
        if (!worked) {
            throw new IllegalStateException(((MemorySegment) call(GET_ERROR)).reinterpret(Long.MAX_VALUE).getString(0));
        }
    }

    private static Object call(MethodHandle function, Object... arguments) {
        try {
            return function.invokeWithArguments(arguments);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static MethodHandle function(String name, MemoryLayout result, MemoryLayout... parameters) {
        return LINKER.downcallHandle(LIBRARY.findOrThrow(name), FunctionDescriptor.of(result, parameters));
    }

    private static MethodHandle procedure(String name) {
        return LINKER.downcallHandle(LIBRARY.findOrThrow(name), FunctionDescriptor.ofVoid());
    }

    private static String libraryName() {
        String system = System.getProperty("os.name").toLowerCase();
        if (system.contains("win")) {
            return "SDL3.dll";
        }
        return system.contains("mac") ? "libSDL3.0.dylib" : "libSDL3.so.0";
    }
}
