package ascii.effects;

import ascii.render.GlyphFrame;

public interface Effect {
    void apply(GlyphFrame frame, EffectContext ctx);

    default boolean finished(float time) {
        return false;
    }
}
