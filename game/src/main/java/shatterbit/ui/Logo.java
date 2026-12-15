package shatterbit.ui;

import bitgrid.render.GlyphFrame;
import bitgrid.render.GlyphPatterns;
import bitgrid.scene.ContentPainter;
import lombok.experimental.UtilityClass;

@UtilityClass
public class Logo {
    public static final String WORD = "SHATTERBIT";
    // A font pixel is 3 x 2 cells; with 6 x 9 px cells that is an 18 px square.
    private static final int PX_W = 3, PX_H = 2;
    private static final int ADVANCE = (GlyphPatterns.W + 1) * PX_W;
    public static final int HEIGHT = GlyphPatterns.H * PX_H;
    private static final int SEED = 4711;

    private static final float[] STEEL = {0.62f, 0.86f, 1.00f};
    private static final float[] CORE = {1.00f, 0.35f, 0.85f};

    public static int width() {
        return WORD.length() * ADVANCE - PX_W;
    }

    public static void draw(GlyphFrame frame, int col, int row, float time) {
        int w = width();
        for (int i = 0; i < WORD.length(); i++) {
            char c = WORD.charAt(i);
            for (int py = 0; py < GlyphPatterns.H; py++) {
                for (int px = 0; px < GlyphPatterns.W; px++) {
                    if (!GlyphPatterns.lit(c, px, py)) continue;
                    for (int sy = 0; sy < PX_H; sy++) {
                        for (int sx = 0; sx < PX_W; sx++) {
                            int x = i * ADVANCE + px * PX_W + sx, y = py * PX_H + sy;
                            drawCell(frame, col, row, x, y, w, time);
                        }
                    }
                }
            }
        }
    }

    private static void drawCell(GlyphFrame frame, int col, int row, int x, int y, int w, float time) {
        float along = x / (float) w;
        float[] ink = mix(STEEL, CORE, smooth(0.35f, 1f, along));

        float shatter = smooth(0.62f, 1f, along);
        float roll = ContentPainter.hash01(x, y, SEED);
        boolean broken = roll < shatter * 0.38f;

        int cx = col + x, cy = row + y;
        float bright = 1f;
        if (broken) {
            float dir = ContentPainter.hash01(x, y, SEED + 1) * 2f - 1f;
            float reach = 2f + 8f * shatter * ContentPainter.hash01(x, y, SEED + 2);
            float phase = ContentPainter.hash01(x, y, SEED + 3) * 6.283f;
            float bob = 0.85f + 0.15f * (float) Math.sin(time * 1.2f + phase);
            float midline = (y - HEIGHT / 2f) / (HEIGHT / 2f);
            cx += Math.round(reach * bob * (0.8f + 0.4f * dir));
            cy += Math.round(reach * bob * 0.35f * (midline + dir * 0.6f));
            if (cy < row) cy = row + (row - cy);
            bright = 0.55f + 0.3f * (float) Math.sin(time * 2.1f + phase * 2f);
            ink = mix(ink, CORE, 0.6f);
        }
        if (!frame.inBounds(cx, cy)) return;

        char bit = ContentPainter.hash01(x, y, SEED + 4) < 0.6f ? '1' : '0';
        frame.set(cx, cy, bit, ink[0], ink[1], ink[2], bright);
        if (!broken) {
            float k = 0.30f;
            frame.setBackground(cx, cy, ink[0] * k, ink[1] * k, ink[2] * k);
        }
    }

    private static float smooth(float edge0, float edge1, float v) {
        float t = Math.max(0f, Math.min(1f, (v - edge0) / (edge1 - edge0)));
        return t * t * (3f - 2f * t);
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }
}
