package shatterbit.game;

import lombok.Getter;

@Getter
public final class Player {
    private final int maxHp;
    private final int energyPerTurn;
    private int hp;
    private int block;
    private int energy;
    private boolean exposed;

    Player(int maxHp, int energyPerTurn) {
        this(maxHp, maxHp, energyPerTurn);
    }

    Player(int maxHp, int hp, int energyPerTurn) {
        if (hp <= 0 || hp > maxHp) throw new IllegalArgumentException("hp must be in 1..maxHp");
        this.maxHp = maxHp;
        this.energyPerTurn = energyPerTurn;
        this.hp = hp;
    }

    void gainEnergy(int amount) {
        energy += amount;
    }

    int heal(int amount) {
        int healed = Math.min(amount, maxHp - hp);
        hp += healed;
        return healed;
    }

    void startTurn() {
        block = 0;
        energy = energyPerTurn;
    }

    void spend(int cost) {
        energy -= cost;
    }

    void gainBlock(int amount) {
        block += amount;
    }

    void setExposed(boolean exposed) {
        this.exposed = exposed;
    }

    int takeDamage(int amount) {
        int absorbed = Math.min(block, amount);
        block -= absorbed;
        hp = Math.max(0, hp - (amount - absorbed));
        return absorbed;
    }

    public boolean isDead() {
        return hp <= 0;
    }
}
