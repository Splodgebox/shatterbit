package ascii.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import lombok.Getter;

public final class CodeFont implements Disposable {
    public static final int GLYPH_W = GlyphPatterns.W;
    public static final int GLYPH_H = GlyphPatterns.H;

    private final Texture texture;
    private final TextureRegion[] regions = new TextureRegion[128];
    @Getter private final TextureRegion solid;

    public CodeFont() {
        char[] chars = GlyphPatterns.chars();
        int slot = GLYPH_W + 1;
        Pixmap pm = new Pixmap(slot * (chars.length + 1), GLYPH_H, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        pm.setColor(1, 1, 1, 1);

        for (int i = 0; i < chars.length; i++) {
            for (int y = 0; y < GLYPH_H; y++) {
                for (int x = 0; x < GLYPH_W; x++) {
                    if (GlyphPatterns.lit(chars[i], x, y)) pm.drawPixel(i * slot + x, y);
                }
            }
        }
        int solidX = chars.length * slot;
        pm.fillRectangle(solidX, 0, GLYPH_W, GLYPH_H);

        texture = new Texture(pm);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();

        for (int i = 0; i < chars.length; i++) {
            regions[chars[i]] = new TextureRegion(texture, i * slot, 0, GLYPH_W, GLYPH_H);
        }
        solid = new TextureRegion(texture, solidX + 2, 3, 1, 1);
    }

    public TextureRegion glyph(char c) {
        if (c >= 'a' && c <= 'z') c = (char) (c - 32);
        return c < regions.length ? regions[c] : null;
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
