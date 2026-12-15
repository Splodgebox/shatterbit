package shatterbit.game;

import bitgrid.scene.DamagePattern;

public record Rules(int playerHp, int energyPerTurn, int handSize) {
    public static final Rules DEFAULT = new Rules(50, 3, 5);

    static int partWear(int damage, DamagePattern pattern) {
        return pattern == DamagePattern.SLASH ? damage * 3 / 2 : damage;
    }

    static int weakPointDamage(int base, boolean exposed) {
        return exposed ? base * 2 : base + base / 2;
    }
}
