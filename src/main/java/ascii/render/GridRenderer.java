package ascii.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import lombok.Getter;

public final class GridRenderer {
    private final CodeFont font;
    @Getter private final int cellW;
    @Getter private final int cellH;
    private final int glyphW, glyphH;
    private final int padX, padY;

    public GridRenderer(CodeFont font, int cellW, int cellH, int glyphScale) {
        this.font = font;
        this.cellW = cellW;
        this.cellH = cellH;
        this.glyphW = CodeFont.GLYPH_W * glyphScale;
        this.glyphH = CodeFont.GLYPH_H * glyphScale;
        this.padX = (cellW - glyphW) / 2;
        this.padY = (cellH - glyphH) / 2;
    }

    public void draw(SpriteBatch batch, GlyphFrame frame, float left, float top) {
        TextureRegion solid = font.getSolid();

        for (int row = 0; row < frame.getRows(); row++) {
            float y = top - (row + 1) * cellH;
            for (int col = 0; col < frame.getCols(); col++) {
                float x = left + col * cellW;

                float br = frame.bgRed(col, row), bg = frame.bgGreen(col, row), bb = frame.bgBlue(col, row);
                if (br + bg + bb > 0f) {
                    batch.setPackedColor(Color.toFloatBits(br, bg, bb, 1f));
                    batch.draw(solid, x, y, cellW, cellH);
                }

                float k = frame.brightness(col, row);
                if (k <= 0f) continue;
                TextureRegion region = font.glyph(frame.glyph(col, row));
                if (region == null) continue;
                batch.setPackedColor(Color.toFloatBits(
                        clamp(frame.red(col, row) * k),
                        clamp(frame.green(col, row) * k),
                        clamp(frame.blue(col, row) * k),
                        1f));
                batch.draw(region, x + padX, y + padY, glyphW, glyphH);
            }
        }
        for (Label label : frame.labels()) drawLabel(batch, label, left, top);
        batch.setPackedColor(Color.WHITE_FLOAT_BITS);
    }

    private void drawLabel(SpriteBatch batch, Label label, float left, float top) {
        TextSize size = label.size();
        int w = size.width(label.text());
        int gw = CodeFont.GLYPH_W * size.scale, gh = size.glyphH();
        float x = left + label.col() * cellW;
        if (label.align() == Label.Align.CENTRE) x -= w / 2f;
        else if (label.align() == Label.Align.RIGHT) x -= w;
        x = Math.round(x);
        int o = size.outline();
        float yTop = Math.round(top - label.row() * cellH - (size == TextSize.SMALL ? (cellH - gh) / 2 : o));
        float y = yTop - gh;
        float a = label.alpha();

        if (label.plate()) {
            int pad = 2 * o + size.scale;
            batch.setPackedColor(Color.toFloatBits(0.008f, 0.012f, 0.02f, 0.82f * a));
            batch.draw(font.getSolid(), x - pad, y - pad, w + 2 * pad, gh + 2 * pad);
        }
        String s = label.text();
        int adv = size.advance();
        batch.setPackedColor(Color.toFloatBits(0f, 0f, 0f, 0.92f * a));
        for (int i = 0; i < s.length(); i++) {
            TextureRegion g = font.glyph(s.charAt(i));
            if (g == null) continue;
            float gx = x + i * adv;
            for (int dx = -o; dx <= o + size.bold; dx++) {
                for (int dy = -o; dy <= o; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    batch.draw(g, gx + dx, y + dy, gw, gh);
                }
            }
        }
        batch.setPackedColor(Color.toFloatBits(clamp(label.red()), clamp(label.green()), clamp(label.blue()), a));
        for (int i = 0; i < s.length(); i++) {
            TextureRegion g = font.glyph(s.charAt(i));
            if (g == null) continue;
            float gx = x + i * adv;
            for (int b = 0; b <= size.bold; b++) batch.draw(g, gx + b, y, gw, gh);
        }
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }
}
