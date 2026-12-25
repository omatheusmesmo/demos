package dev.omatheusmesmo.demo.desktop;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Recursive, the font of the screen. Toolkits ask for a font in different ways: a stream, an array or a file. */
public enum Typeface {
    REGULAR("Recursive Demo"), BOLD("Recursive Demo Bold"), MONO("Recursive Demo Mono");

    private final String family;

    Typeface(String family) {
        this.family = family;
    }

    public String family() {
        return family;
    }

    public InputStream stream() {
        return Typeface.class.getResourceAsStream(resource());
    }

    public byte[] bytes() {
        try (InputStream in = stream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path file() {
        try (InputStream in = stream()) {
            Path file = Files.createTempFile("recursive", ".ttf");
            file.toFile().deleteOnExit();
            Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String resource() {
        return "/fonts/" + name().toLowerCase() + ".ttf";
    }
}
