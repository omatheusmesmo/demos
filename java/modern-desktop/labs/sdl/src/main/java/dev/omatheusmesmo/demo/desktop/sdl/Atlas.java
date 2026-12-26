package dev.omatheusmesmo.demo.desktop.sdl;

import dev.omatheusmesmo.demo.desktop.Typeface;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The picture made by {@code scripts/BakeFont.java}: a line of white discs, one for each diameter, and below them the
 * letters of every font.
 */
record Atlas(int side, Map<String, Face> faces, byte[] pixels) {

    static final int LARGEST_DISC = 24;

    private static final int LETTERS = '~' - ' ' + 1;

    record Letter(int x, int y, int width, float advance) {
    }

    record Face(int ascent, int height, Letter[] letters) {

        Letter letter(char character) {
            return character < ' ' || character > '~' ? letters['?' - ' '] : letters[character - ' '];
        }

        float width(String text) {
            float width = 0;
            for (char character : text.toCharArray()) {
                width += letter(character).advance();
            }
            return width;
        }
    }

    static Atlas load() {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Atlas.class.getResourceAsStream("atlas.gz")))) {
            int side = in.readInt();
            Map<String, Face> faces = new HashMap<>();
            for (String name = in.readUTF(); !name.isEmpty(); name = in.readUTF()) {
                int ascent = in.readInt();
                int height = in.readInt();
                Letter[] letters = new Letter[LETTERS];
                for (int letter = 0; letter < LETTERS; letter++) {
                    letters[letter] = new Letter(in.readShort(), in.readShort(), in.readShort(), in.readFloat());
                }
                faces.put(name, new Face(ascent, height, letters));
            }
            return new Atlas(side, faces, in.readNBytes(side * side));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    Face face(Typeface typeface, double size) {
        return faces.get(typeface + " " + size);
    }

    /** Where the disc with this diameter starts in the first line of the picture. */
    static int discX(int diameter) {
        return (diameter - 1) * (diameter + 2) / 2;
    }
}
