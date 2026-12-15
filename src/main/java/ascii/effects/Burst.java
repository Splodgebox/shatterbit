package ascii.effects;

import ascii.content.Cell;
import ascii.render.GlyphFrame;
import ascii.scene.Placement;

import java.util.Collection;
import java.util.List;

public final class Burst implements Effect {
    private static final float BITS_SHARE = 0.35f;

    private final List<Cell> cells;
    private final float start;
    private final float duration;
    private final float peak;

    public Burst(Collection<Cell> cells, float start, float duration, float peak) {
        this.cells = List.copyOf(cells);
        this.start = start;
        this.duration = duration;
        this.peak = peak;
    }

    @Override
    public void apply(GlyphFrame frame, EffectContext ctx) {
        Placement subject = ctx.subject();
        if (subject == null) return;
        float t = (ctx.time() - start) / duration;
        if (t < 0f || t >= 1f) return;
        float k = (1f - t) * (1f - t) * peak;
        for (Cell cell : cells) {
            int col = subject.col() + cell.col();
            int row = subject.row() + cell.row();
            if (!ctx.area().contains(col, row)) continue;
            frame.setBrightness(col, row, frame.brightness(col, row) + k);
            if (t < BITS_SHARE) frame.setGlyph(col, row, '1');
        }
    }

    @Override
    public boolean finished(float time) {
        return time >= start + duration;
    }
}
