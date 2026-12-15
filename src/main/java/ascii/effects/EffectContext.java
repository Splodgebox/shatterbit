package ascii.effects;

import ascii.scene.Placement;
import ascii.scene.Region;

public record EffectContext(Region area, Placement subject, float time) {
}
