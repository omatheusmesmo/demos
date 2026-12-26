import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/**
 * Draws the letters and the round corners that labs/sdl needs into one picture, because SDL3 alone reads no font file
 * and draws no curve.
 *
 * <p>Usage: java scripts/BakeFont.java shared/monitor/src/main/resources/fonts
 * labs/sdl/src/main/resources/dev/omatheusmesmo/demo/desktop/sdl/atlas.gz
 */
public class BakeFont {

    private static final int SIDE = 1024;
    private static final int LARGEST_DISC = 24;
    private static final char FIRST = ' ';
    private static final char LAST = '~';
    private static final Map<String, float[]> SIZES = new LinkedHashMap<>();

    static {
        SIZES.put("REGULAR", new float[] {11.5f, 12, 13, 14});
        SIZES.put("BOLD", new float[] {14, 15, 20, 28, 46});
        SIZES.put("MONO", new float[] {11, 12, 13, 17});
    }

    public static void main(String[] args) throws Exception {
        BufferedImage picture = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = picture.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE);

        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(args[1])))) {
            out.writeInt(SIDE);
            int x = 0;
            for (int diameter = 1; diameter <= LARGEST_DISC; diameter++) {
                g.fill(new Ellipse2D.Double(x, 0, diameter, diameter));
                x += diameter + 1;
            }
            x = 0;
            int y = LARGEST_DISC + 1;
            for (Map.Entry<String, float[]> typeface : SIZES.entrySet()) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, new File(args[0], typeface.getKey().toLowerCase() + ".ttf"));
                for (float size : typeface.getValue()) {
                    g.setFont(font.deriveFont(size));
                    FontMetrics metrics = g.getFontMetrics();
                    int height = metrics.getAscent() + metrics.getDescent();
                    out.writeUTF(typeface.getKey() + " " + size);
                    out.writeInt(metrics.getAscent());
                    out.writeInt(height);
                    for (char letter = FIRST; letter <= LAST; letter++) {
                        String text = String.valueOf(letter);
                        float advance = (float) g.getFont().getStringBounds(text, g.getFontRenderContext()).getWidth();
                        int width = (int) Math.ceil(advance) + 2;
                        if (x + width > SIDE) {
                            x = 0;
                            y += height + 1;
                        }
                        g.drawString(text, x + 1, y + metrics.getAscent());
                        out.writeShort(x);
                        out.writeShort(y);
                        out.writeShort(width);
                        out.writeFloat(advance);
                        x += width + 1;
                    }
                    x = 0;
                    y += height + 1;
                }
            }
            if (y > SIDE) {
                throw new IllegalStateException("The letters need a picture with " + y + " lines");
            }
            out.writeUTF("");
            out.write((byte[]) picture.getRaster().getDataElements(0, 0, SIDE, SIDE, null));
        }
    }
}
