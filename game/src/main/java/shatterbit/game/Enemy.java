package shatterbit.game;

import lombok.Getter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Enemy {
    @Getter private final EnemyDef def;
    @Getter private int hp;
    @Getter private int block;
    @Getter private int phase = 1;
    private int patternIndex;
    private final Map<String, Integer> durability = new HashMap<>();
    private final Map<String, Integer> brokenTurns = new HashMap<>();

    Enemy(EnemyDef def) {
        this.def = def;
        this.hp = def.maxHp();
        for (Part p : def.parts()) durability.put(p.id(), p.durability());
    }

    public int getMaxHp() {
        return def.maxHp();
    }

    public int getArmour() {
        return phase == 2 ? def.phaseTwo().armour() : def.armour();
    }

    public String getName() {
        return def.name();
    }

    private List<Intent> pattern() {
        return phase == 2 ? def.phaseTwo().pattern() : def.pattern();
    }

    public Intent getIntent() {
        return effective(pattern().get(patternIndex));
    }

    public Intent getPlannedIntent() {
        return pattern().get(patternIndex);
    }

    private Intent effective(Intent planned) {
        return planned.part() != null && isBroken(planned.part()) ? planned.weakenedForm() : planned;
    }

    public List<Part> getParts() {
        return def.parts();
    }

    public int getDurability(String partId) {
        return durability.getOrDefault(partId, 0);
    }

    public boolean isBroken(String partId) {
        return getDurability(partId) <= 0;
    }

    int wearPart(String partId, int amount) {
        int left = getDurability(partId);
        int lost = Math.min(left, Math.max(0, amount));
        durability.put(partId, left - lost);
        if (left - lost == 0) brokenTurns.put(partId, 0);
        return lost;
    }

    public int breakValue(String partId) {
        if (isBroken(partId)) return 0;
        int value = 0;
        Part part = def.part(partId);
        List<Intent> moves = pattern();
        int span = part != null && part.regrowTurns() > 0 ? Math.min(part.regrowTurns(), moves.size()) : moves.size();
        for (int i = 0; i < span; i++) {
            Intent planned = moves.get((patternIndex + i) % moves.size());
            if (!partId.equals(planned.part())) continue;
            value += switch (planned.kind()) {
                case ATTACK -> planned.totalDamage() - planned.weakenedForm().totalDamage();
                case GUARD -> planned.amount();
                case CHARGE, STAGGER -> 0;
            };
        }
        return value;
    }

    List<Part> tickRegrowth() {
        List<Part> regrown = new java.util.ArrayList<>();
        for (Part p : def.parts()) {
            if (p.regrowTurns() == 0 || !isBroken(p.id())) continue;
            int waited = brokenTurns.merge(p.id(), 1, Integer::sum);
            if (waited >= p.regrowTurns()) {
                durability.put(p.id(), p.durability());
                brokenTurns.remove(p.id());
                regrown.add(p);
            }
        }
        return regrown;
    }

    public int turnsUntilRegrow(String partId) {
        Part p = def.part(partId);
        if (p == null || p.regrowTurns() == 0 || !isBroken(partId)) return 0;
        return p.regrowTurns() - brokenTurns.getOrDefault(partId, 0);
    }

    List<Part> restoreAllParts() {
        List<Part> restored = new java.util.ArrayList<>();
        for (Part p : def.parts()) {
            if (getDurability(p.id()) < p.durability()) restored.add(p);
            durability.put(p.id(), p.durability());
        }
        brokenTurns.clear();
        return restored;
    }

    void advanceIntent() {
        patternIndex = (patternIndex + 1) % pattern().size();
    }

    boolean dueForPhaseTwo() {
        return phase == 1 && def.phaseTwo() != null && !isDead() && hp * 2 <= def.maxHp();
    }

    void enterPhaseTwo() {
        phase = 2;
        patternIndex = 0;
    }

    void clearBlock() {
        block = 0;
    }

    void gainBlock(int amount) {
        block += amount;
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
