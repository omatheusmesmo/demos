import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPOutputStream;

/**
 * Draws the letters that labs/sdl needs into one picture, because SDL3 alone cannot read a font file.
 *
 * <p>Usage: java scripts/BakeFont.java Regular.ttf Bold.ttf labs/sdl/src/main/resources/dev/omatheusmesmo/demo/desktop/sdl/font.gz
 */
public class BakeFont {

    private static final int SIDE = 512;
    private static final int[] SIZES = {14, 18, 26, 40};
    private static final char FIRST = ' ';
    private static final char LAST = '~';

    public static void main(String[] args) throws Exception {
        BufferedImage picture = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = picture.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 4, 4);

        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(args[2])))) {
            out.writeInt(SIDE);
            out.writeInt(SIZES.length);
            int x = 6;
            int y = 0;
            for (int size : SIZES) {
                g.setFont(Font.createFont(Font.TRUETYPE_FONT, new File(size == 14 ? args[0] : args[1])).deriveFont((float) size));
                FontMetrics metrics = g.getFontMetrics();
                int height = metrics.getAscent() + metrics.getDescent();
                out.writeInt(size);
                out.writeInt(height);
                for (char letter = FIRST; letter <= LAST; letter++) {
                    float advance = (float) g.getFont().getStringBounds(String.valueOf(letter), g.getFontRenderContext()).getWidth();
                    int width = (int) Math.ceil(advance) + 2;
                    if (x + width > SIDE) {
                        x = 0;
                        y += height + 1;
                    }
                    g.drawString(String.valueOf(letter), x, y + metrics.getAscent());
                    out.writeShort(x);
                    out.writeShort(y);
                    out.writeShort(width);
                    out.writeFloat(advance);
                    x += width + 1;
                }
                x = 0;
                y += height + 1;
            }
            writePixels(picture, out);
        }
    }

    private static void writePixels(BufferedImage picture, DataOutputStream out) throws IOException {
        out.write((byte[]) picture.getRaster().getDataElements(0, 0, SIDE, SIDE, null));
    }
}
