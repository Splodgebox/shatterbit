package ascii.effects;

import ascii.render.GlyphFrame;
import ascii.scene.ContentPainter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class BitFlicker implements Effect {
    private static final float POP_DURATION = 0.15f;

    private final float minPeriod;
    private final float maxPeriod;
    private final float flipChance;
    private final float popBrightness;

    public static BitFlicker idle() {
        return new BitFlicker(0.8f, 3.5f, 0.35f, 1.8f);
    }

    @Override
    public void apply(GlyphFrame frame, EffectContext ctx) {
        var area = ctx.area();
        for (int row = area.row(); row <= area.lastRow(); row++) {
            for (int col = area.col(); col <= area.lastCol(); col++) {
                char g = frame.glyph(col, row);
                if (g != '0' && g != '1') continue;

                float period = minPeriod + ContentPainter.hash01(col, row, 11) * (maxPeriod - minPeriod);
                float phase = ctx.time() / period + ContentPainter.hash01(col, row, 23);
                int slot = (int) Math.floor(phase);
                float frac = phase - slot;

                boolean flipped = flipped(col, row, slot);
                if (flipped) frame.setGlyph(col, row, g == '0' ? '1' : '0');

                if (frac < POP_DURATION && flipped != flipped(col, row, slot - 1)) {
                    float pop = popBrightness + (1f - popBrightness) * (frac / POP_DURATION);
                    frame.setBrightness(col, row, frame.brightness(col, row) * pop);
                }
            }
        }
    }

    private boolean flipped(int col, int row, int slot) {
        return ContentPainter.hash01(col, row, slot * 7919 + 3) < flipChance;
    }
}
