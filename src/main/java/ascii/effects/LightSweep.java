package ascii.effects;

import ascii.content.Cell;
import ascii.content.ContentGrid;
import ascii.content.Material;
import ascii.render.GlyphFrame;
import ascii.scene.Placement;
import lombok.RequiredArgsConstructor;

import java.util.Set;

@RequiredArgsConstructor
public final class LightSweep implements Effect {
    private final Set<Material> targets;
    private final float period;
    private final float travel;
    private final float halfWidth;
    private final float slant;
    private final float boost;

    public static LightSweep blade() {
        return new LightSweep(
                Set.of(Material.BLADE_EDGE, Material.BLADE_BEVEL, Material.BLADE_CORE, Material.FULLER),
                4.0f, 1.6f, 3.5f, 0.6f, 1.2f);
    }

    @Override
    public void apply(GlyphFrame frame, EffectContext ctx) {
        Placement subject = ctx.subject();
        if (subject == null) return;
        float t = ctx.time() % period;
        if (t > travel) return;

        ContentGrid grid = subject.grid();
        int minRow = Integer.MAX_VALUE, maxRow = Integer.MIN_VALUE;
        for (Cell cell : grid.getCells()) {
            if (!targets.contains(cell.material())) continue;
            minRow = Math.min(minRow, cell.row());
            maxRow = Math.max(maxRow, cell.row());
        }
        if (minRow > maxRow) return;

        float margin = halfWidth * 3f + Math.abs(slant) * grid.getCols() / 2f;
        float y = (minRow - margin) + (t / travel) * (maxRow - minRow + 2f * margin);
        float centreCol = (grid.getCols() - 1) / 2f;
        float twoSigmaSq = 2f * halfWidth * halfWidth;

        for (Cell cell : grid.getCells()) {
            if (!targets.contains(cell.material())) continue;
            float d = (cell.row() - y) + (cell.col() - centreCol) * slant;
            float k = (float) Math.exp(-(d * d) / twoSigmaSq);
            if (k < 0.02f) continue;

            int col = subject.col() + cell.col();
            int row = subject.row() + cell.row();
            if (!ctx.area().contains(col, row)) continue;
            frame.setBrightness(col, row, frame.brightness(col, row) + k * boost);
            if (k > 0.55f) frame.setGlyph(col, row, '1');
        }
    }
}
