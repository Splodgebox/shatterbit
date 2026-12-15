package ascii.effects;

import ascii.render.GlyphFrame;
import ascii.scene.Placement;
import ascii.scene.Region;
import lombok.Setter;

import java.util.List;

public final class IntentPulse implements Effect {
    @Setter private List<Region> zones = List.of();
    @Setter private float strength = 0.8f;
    @Setter private float speed = 5f;

    @Override
    public void apply(GlyphFrame frame, EffectContext ctx) {
        Placement subject = ctx.subject();
        if (subject == null) return;
        for (Region zone : zones) {
            for (int r = zone.row(); r <= zone.lastRow(); r++) {
                float k = 0.5f + 0.5f * (float) Math.sin(ctx.time() * speed - r * 0.45f);
                for (int c = zone.col(); c <= zone.lastCol(); c++) {
                    int col = subject.col() + c, row = subject.row() + r;
                    if (!ctx.area().contains(col, row)) continue;
                    char g = frame.glyph(col, row);
                    if (g != '0' && g != '1') continue;
                    frame.setBrightness(col, row, frame.brightness(col, row) * (1f + strength * k));
                }
            }
        }
    }
}
