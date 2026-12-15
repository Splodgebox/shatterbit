package ascii.render;

public enum TextSize {
    SMALL(1, 1, 1),
    MEDIUM(2, 1, 2),
    LARGE(3, 1, 3),
    HUGE(4, 2, 4),
    COMPACT(2, 0, 1);

    public final int scale;
    public final int bold;
    private final int gap;

    TextSize(int scale, int bold, int gap) {
        this.scale = scale;
        this.bold = bold;
        this.gap = gap;
    }

    public int glyphW() {
        return CodeFont.GLYPH_W * scale + bold;
    }

    public int glyphH() {
        return CodeFont.GLYPH_H * scale;
    }

    public int gap() {
        return gap;
    }

    public int advance() {
        return glyphW() + gap();
    }

    public int outline() {
        return scale >= 3 ? 2 : 1;
    }

    public int width(String s) {
        return s.isEmpty() ? 0 : s.length() * advance() - gap();
    }

    public int cols(String s) {
        return (width(s) + 2 * outline() + Cells.W - 1) / Cells.W;
    }

    public int rows() {
        return (glyphH() + 2 * outline() + Cells.H - 1) / Cells.H;
    }

    public int fit(int cols) {
        return Math.max(0, (cols * Cells.W - 2 * outline() + gap()) / advance());
    }
}
