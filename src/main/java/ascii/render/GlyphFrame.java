package ascii.render;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class GlyphFrame {
    @Getter private final int cols;
    @Getter private final int rows;

    private final char[] glyph;
    private final float[] r, g, b;
    private final float[] brightness;
    private final float[] bgR, bgG, bgB;
    private final List<Label> labels = new ArrayList<>();

    public GlyphFrame(int cols, int rows) {
        this.cols = cols;
        this.rows = rows;
        int n = cols * rows;
        glyph = new char[n];
        r = new float[n];
        g = new float[n];
        b = new float[n];
        brightness = new float[n];
        bgR = new float[n];
        bgG = new float[n];
        bgB = new float[n];
        clear();
    }

    public void clear() {
        Arrays.fill(glyph, ' ');
        Arrays.fill(brightness, 0f);
        Arrays.fill(bgR, 0f);
        Arrays.fill(bgG, 0f);
        Arrays.fill(bgB, 0f);
        labels.clear();
    }

    public void label(Label label) {
        labels.add(label);
    }

    public List<Label> labels() {
        return Collections.unmodifiableList(labels);
    }

    public boolean inBounds(int col, int row) {
        return col >= 0 && row >= 0 && col < cols && row < rows;
    }

    private int idx(int col, int row) {
        return row * cols + col;
    }

    public void set(int col, int row, char c, float red, float green, float blue, float bright) {
        if (!inBounds(col, row)) return;
        int i = idx(col, row);
        glyph[i] = c;
        r[i] = red;
        g[i] = green;
        b[i] = blue;
        brightness[i] = bright;
    }

    public void setGlyph(int col, int row, char c) {
        if (inBounds(col, row)) glyph[idx(col, row)] = c;
    }

    public void setBrightness(int col, int row, float bright) {
        if (inBounds(col, row)) brightness[idx(col, row)] = bright;
    }

    public void setBackground(int col, int row, float red, float green, float blue) {
        if (!inBounds(col, row)) return;
        int i = idx(col, row);
        bgR[i] = red;
        bgG[i] = green;
        bgB[i] = blue;
    }

    public void text(int col, int row, String s, float red, float green, float blue, float bright) {
        for (int k = 0; k < s.length(); k++) set(col + k, row, s.charAt(k), red, green, blue, bright);
    }

    public char glyph(int col, int row) { return glyph[idx(col, row)]; }
    public float brightness(int col, int row) { return brightness[idx(col, row)]; }
    public float red(int col, int row) { return r[idx(col, row)]; }
    public float green(int col, int row) { return g[idx(col, row)]; }
    public float blue(int col, int row) { return b[idx(col, row)]; }
    public float bgRed(int col, int row) { return bgR[idx(col, row)]; }
    public float bgGreen(int col, int row) { return bgG[idx(col, row)]; }
    public float bgBlue(int col, int row) { return bgB[idx(col, row)]; }
}
