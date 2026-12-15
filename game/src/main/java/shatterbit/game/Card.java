package shatterbit.game;

import bitgrid.scene.DamagePattern;
import lombok.Builder;

@Builder
public record Card(
        String name,
        int cost,
        Targeting targeting,
        int damage,
        int hits,
        int block,
        int draw,
        DamagePattern pattern,
        boolean pierce,
        boolean exposes,
        boolean sunder,
        boolean sweep,
        int energy,
        int heal,
        int junk,
        boolean exhaust,
        boolean unplayable,
        Rarity rarity,
        String text) {
    public Card {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("card needs a name");
        if (cost < 0) throw new IllegalArgumentException("cost must be >= 0");
        if (hits < 0 || damage < 0 || block < 0 || draw < 0 || energy < 0 || heal < 0 || junk < 0) {
            throw new IllegalArgumentException("card amounts must be >= 0");
        }
        if (hits == 0) hits = 1;
        if (targeting == null) targeting = Targeting.SELF;
        if (pattern == null) pattern = DamagePattern.NONE;
        if (text == null) text = "";
    }

    public boolean isAttack() {
        return damage > 0;
    }
}
