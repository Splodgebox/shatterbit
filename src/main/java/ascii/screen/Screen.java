package ascii.screen;

import ascii.render.GlyphFrame;

public interface Screen {
    default void shown() {
    }

    void update(Pointer pointer, float time);

    void compose(GlyphFrame frame, float time);
}
