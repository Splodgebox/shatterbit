package shatterbit.ui;

import shatterbit.content.Materials;
import bitgrid.render.GlyphPatterns;
import bitgrid.content.Material;
import bitgrid.scene.ContentPainter;
import lombok.experimental.UtilityClass;

@UtilityClass
public class AppIcon {
    public static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    private static final int GRID = 32;
    private static final int SEED = 1987;
    private static final Material[][] DESIGN = design();

    private static final float[] TILE = {0.035f, 0.055f, 0.085f};
    private static final float[] RIM = {0.22f, 0.34f, 0.50f};

    private static final Material RIM_CELL = Materials.SEAM;

    private static Material[][] design() {
        Material[][] d = new Material[GRID][GRID];
        float cx = 12.5f, cy = 12.5f;
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) {
                if (!inTile(x, y, 0)) continue;
                d[y][x] = inTile(x, y, 1) ? Materials.BACKGROUND : RIM_CELL;

                float dist = (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy);
                boolean chipped = x + y > 27 && ContentPainter.hash01(x, y, SEED) < 0.5f;
                if (dist <= 4.0f) d[y][x] = Materials.CORE;
                else if (dist <= 6.4f && !chipped) d[y][x] = Materials.CORE_RIM;

                if (x + y >= 35 && x + y <= 47 && Math.abs(x - y) <= 9
                        && ContentPainter.hash01(x, y, SEED + 1) < 0.15f) {
                    d[y][x] = ContentPainter.hash01(x, y, SEED + 5) < 0.4f ? Materials.CORE : Materials.CORE_RIM;
                }
            }
        }
        float px = 7.0f, py = 25.0f, tx = 27.0f, ty = 5.0f;
        float len = (float) Math.hypot(tx - px, ty - py);
        float ux = (tx - px) / len, uy = (ty - py) / len;
        float nx = -uy, ny = ux;
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) {
                if (d[y][x] == null || d[y][x] == RIM_CELL) continue;
                float ox = x + 0.5f - px, oy = y + 0.5f - py;
                float t = ox * ux + oy * uy, s = ox * nx + oy * ny, as = Math.abs(s);
                Material m = null;
                if (t < 0 || t > len) continue;
                if (t <= 1.8f && as <= 1.3f) m = Materials.POMMEL;
                else if (t <= 6.6f && as <= 0.8f) m = Materials.GRIP;
                else if (t > 6.6f && t <= 7.6f && as <= 4.0f) m = as > 3.0f ? Materials.GUARD_SHADE : Materials.GUARD;
                else if (t > 7.7f && t <= len - 3.5f && as <= 1.6f) m = s > 0.2f ? Materials.BLADE_EDGE : Materials.BLADE_BEVEL;
                else if (t > len - 3.5f && as <= 1.6f * (len - t) / 3.5f + 0.25f) m = Materials.BLADE_EDGE;
                if (m != null) d[y][x] = m;
            }
        }
        return d;
    }

    private static boolean inTile(int x, int y, int inset) {
        float r = 6.5f - inset, lo = inset + r, hi = GRID - 1 - inset - r;
        float cx = Math.max(lo, Math.min(hi, x)), cy = Math.max(lo, Math.min(hi, y));
        return Math.hypot(x - cx, y - cy) <= r + 0.01f;
    }

    public static int[] pixels(int size) {
        if (size <= 0) throw new IllegalArgumentException("size must be > 0");
        return size >= 192 ? glyphPixels(size) : solidPixels(size);
    }

    private static int[] glyphPixels(int size) {
        int[] out = new int[size * size];
        float cell = size / (float) GRID;
        for (int gy = 0; gy < GRID; gy++) {
            for (int gx = 0; gx < GRID; gx++) {
                Material m = DESIGN[gy][gx];
                if (m == null) continue;
                int x0 = Math.round(gx * cell), y0 = Math.round(gy * cell);
                int x1 = Math.round((gx + 1) * cell), y1 = Math.round((gy + 1) * cell);
                float[] bg = m == RIM_CELL ? RIM : m == Materials.BACKGROUND ? TILE : scale(colour(m), 0.80f);
                for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) out[y * size + x] = rgba(bg, 1f);
                if (m == RIM_CELL) continue;

                float[] ink;
                if (m == Materials.BACKGROUND) {
                    if (ContentPainter.hash01(gx, gy, SEED + 2) > 0.35f) continue;
                    ink = new float[]{0.09f, 0.14f, 0.21f};
                } else {
                    ink = scale(colour(m), 1.3f);
                }
                char bit = ContentPainter.hash01(gx, gy, SEED + 3) < m.getOnesBias() ? '1' : '0';
                int gw = GlyphPatterns.W, gh = GlyphPatterns.H;
                int ox = x0 + (x1 - x0 - gw) / 2, oy = y0 + (y1 - y0 - gh) / 2;
                for (int y = 0; y < gh; y++) {
                    for (int x = 0; x < gw; x++) {
                        if (!GlyphPatterns.lit(bit, x, y)) continue;
                        int px = ox + x, py = oy + y;
                        if (px >= x0 && px < x1 && py >= y0 && py < y1) out[py * size + px] = rgba(ink, 1f);
                    }
                }
            }
        }
        return out;
    }

    private static int[] solidPixels(int size) {
        int[] out = new int[size * size];
        float cell = GRID / (float) size;
        int samples = 4;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float r = 0, g = 0, b = 0, a = 0;
                for (int sy = 0; sy < samples; sy++) {
                    for (int sx = 0; sx < samples; sx++) {
                        int gx = (int) ((x + (sx + 0.5f) / samples) * cell);
                        int gy = (int) ((y + (sy + 0.5f) / samples) * cell);
                        Material m = DESIGN[gy][gx];
                        if (m == null) continue;
                        float[] c = m == RIM_CELL ? RIM : m == Materials.BACKGROUND ? TILE : colour(m);
                        float k = m == RIM_CELL || m == Materials.BACKGROUND || size < 48 ? 1f
                                : 0.82f + 0.3f * ContentPainter.hash01(gx, gy, SEED + 4);
                        r += c[0] * k;
                        g += c[1] * k;
                        b += c[2] * k;
                        a += 1;
                    }
                }
                if (a == 0) continue;
                float n = samples * samples;
                out[y * size + x] = rgba(new float[]{r / a, g / a, b / a}, a / n);
            }
        }
        return out;
    }

    private static float[] colour(Material m) {
        float k = 0.35f + 0.75f * m.getBrightness();
        return new float[]{m.getRed() * k, m.getGreen() * k, m.getBlue() * k};
    }

    private static float[] scale(float[] c, float k) {
        return new float[]{c[0] * k, c[1] * k, c[2] * k};
    }

    private static int rgba(float[] c, float alpha) {
        return (byte8(c[0]) << 24) | (byte8(c[1]) << 16) | (byte8(c[2]) << 8) | byte8(alpha);
    }

    private static int byte8(float v) {
        return Math.round(Math.max(0f, Math.min(1f, v)) * 255f);
    }
}
