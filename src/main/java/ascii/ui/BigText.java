package ascii.ui;

import ascii.render.GlyphFrame;
import ascii.render.GlyphPatterns;
import ascii.render.TextSize;
import ascii.scene.ContentPainter;
import lombok.experimental.UtilityClass;

@UtilityClass
public class BigText {
    public static final int HEIGHT = GlyphPatterns.H;
    private static final int ADVANCE = GlyphPatterns.W + 1;
    private static final float BACKING = 0.28f;

    public static int width(String s) {
        return s.isEmpty() ? 0 : s.length() * ADVANCE - 1;
    }

    public static void draw(GlyphFrame frame, int col, int row, String s, Ink ink, int seed) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int x0 = col + i * ADVANCE;
            for (int y = 0; y < GlyphPatterns.H; y++) {
                for (int x = 0; x < GlyphPatterns.W; x++) {
                    if (!GlyphPatterns.lit(c, x, y)) continue;
                    int cx = x0 + x, cy = row + y;
                    char bit = ContentPainter.hash01(cx, cy, seed) < ink.onesBias() ? '1' : '0';
                    frame.set(cx, cy, bit, ink.red(), ink.green(), ink.blue(), ink.brightness());
                    float k = ink.brightness() * BACKING;
                    frame.setBackground(cx, cy, ink.red() * k, ink.green() * k, ink.blue() * k);
                }
            }
        }
    }

    public static void small(GlyphFrame frame, int col, int row, String s, Ink ink) {
        Text.draw(frame, col, row, s, TextSize.SMALL, ink);
    }
}
