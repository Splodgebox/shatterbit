package ascii.ui;

import ascii.render.GlyphFrame;
import ascii.scene.Region;
import lombok.experimental.UtilityClass;

@UtilityClass
public class Panel {
    public static final float[] PANEL_BG = {0.020f, 0.028f, 0.040f};
    public static final float[] HIGHLIGHT_BG = {0.050f, 0.090f, 0.130f};

    public static void fill(GlyphFrame frame, Region r, float[] rgb) {
        for (int row = r.row(); row <= r.lastRow(); row++) {
            for (int col = r.col(); col <= r.lastCol(); col++) frame.setBackground(col, row, rgb[0], rgb[1], rgb[2]);
        }
    }

    public static void clear(GlyphFrame frame, Region r, float[] rgb) {
        for (int row = r.row(); row <= r.lastRow(); row++) {
            for (int col = r.col(); col <= r.lastCol(); col++) {
                frame.set(col, row, ' ', 0f, 0f, 0f, 0f);
                frame.setBackground(col, row, rgb[0], rgb[1], rgb[2]);
            }
        }
    }

    public static void divider(GlyphFrame frame, Region r, int col) {
        for (int row = r.row(); row <= r.lastRow(); row++) {
            frame.set(col, row, '|', Ink.MUTED.red(), Ink.MUTED.green(), Ink.MUTED.blue(), 0.55f);
        }
    }

    public static void border(GlyphFrame frame, Region r, Ink ink) {
        for (int col = r.col(); col <= r.lastCol(); col++) {
            frame.set(col, r.row(), '-', ink.red(), ink.green(), ink.blue(), ink.brightness());
            frame.set(col, r.lastRow(), '-', ink.red(), ink.green(), ink.blue(), ink.brightness());
        }
        for (int row = r.row(); row <= r.lastRow(); row++) {
            frame.set(r.col(), row, '|', ink.red(), ink.green(), ink.blue(), ink.brightness());
            frame.set(r.lastCol(), row, '|', ink.red(), ink.green(), ink.blue(), ink.brightness());
        }
        for (int[] c : new int[][]{{r.col(), r.row()}, {r.lastCol(), r.row()}, {r.col(), r.lastRow()}, {r.lastCol(), r.lastRow()}}) {
            frame.set(c[0], c[1], '+', ink.red(), ink.green(), ink.blue(), ink.brightness());
        }
    }

    public static void bar(GlyphFrame frame, int col, int row, int width, float share, Ink full, Ink empty) {
        int filled = Math.round(Math.max(0f, Math.min(1f, share)) * width);
        for (int i = 0; i < width; i++) {
            Ink ink = i < filled ? full : empty;
            frame.set(col + i, row, i < filled ? '1' : '0', ink.red(), ink.green(), ink.blue(), ink.brightness());
        }
    }
}
