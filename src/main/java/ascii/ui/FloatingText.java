package ascii.ui;

import ascii.render.GlyphFrame;
import ascii.render.Label.Align;
import ascii.render.TextSize;

public record FloatingText(String text, int col, int row, Ink ink, float start, float duration, TextSize size) {
    private static final int RISE_ROWS = 5;

    public boolean finished(float time) {
        return time >= start + duration;
    }

    public void draw(GlyphFrame frame, float time) {
        float t = (time - start) / duration;
        if (t < 0f || t >= 1f) return;
        int y = row - Math.round(t * RISE_ROWS);
        float fade = 1f - t * t;
        if (size == null) {
            Ink faded = new Ink(ink.red(), ink.green(), ink.blue(), ink.brightness() * fade, ink.onesBias());
            BigText.draw(frame, col - BigText.width(text) / 2, y, text, faded, 17);
        } else {
            Text.put(frame, col, y, text, size, ink, fade, Align.CENTRE, true);
        }
    }
}
