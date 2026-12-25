package dev.omatheusmesmo.demo.desktop.sdl;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** The letters drawn by {@code scripts/BakeFont.java}: one picture and the place of every letter in it. */
record Font(int side, Map<Integer, Face> faces, byte[] pixels) {

    private static final int LETTERS = '~' - ' ' + 1;

    record Letter(int x, int y, int width, float advance) {
    }

    record Face(int height, Letter[] letters) {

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

    static Font load() {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Font.class.getResourceAsStream("font.gz")))) {
            int side = in.readInt();
            int sizes = in.readInt();
            Map<Integer, Face> faces = new HashMap<>();
            for (int i = 0; i < sizes; i++) {
                int size = in.readInt();
                int height = in.readInt();
                Letter[] letters = new Letter[LETTERS];
                for (int letter = 0; letter < LETTERS; letter++) {
                    letters[letter] = new Letter(in.readShort(), in.readShort(), in.readShort(), in.readFloat());
                }
                faces.put(size, new Face(height, letters));
            }
            return new Font(side, faces, in.readNBytes(side * side));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
