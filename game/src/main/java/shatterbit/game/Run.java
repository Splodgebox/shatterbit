package shatterbit.game;

import lombok.Getter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class Run {
    public enum Phase { FIGHT, REWARD, WON, LOST }

    public static final float HEAL_SHARE = 0.15f;

    @Getter private final List<EnemyDef> fights;
    private final List<Card> deck;
    private final Rules rules;
    private final Random rng;
    private final long seed;

    @Getter private Phase phase = Phase.FIGHT;
    @Getter private int floor;
    @Getter private int hp;
    private List<Card> offer = List.of();
    private Combat active;

    @Getter private int fightsWon;
    @Getter private int damageDealt;
    @Getter private int damageTaken;
    @Getter private int weakPointHits;
    @Getter private int cardsPlayed;
    @Getter private int turns;
    @Getter private int hpHealed;
    @Getter private int lastHeal;

    public static Run start(long seed) {
        Random rng = new Random(seed);
        return new Run(Cards.starterDeck(), Encounters.roll(rng), Rules.DEFAULT, rng, seed);
    }

    public Run(List<Card> deck, List<EnemyDef> fights, Rules rules, Random rng, long seed) {
        if (fights.isEmpty()) throw new IllegalArgumentException("a run needs at least one fight");
        this.deck = new ArrayList<>(deck);
        this.fights = List.copyOf(fights);
        this.rules = rules;
        this.rng = rng;
        this.seed = seed;
        this.hp = rules.playerHp();
    }

    public int getMaxHp() {
        return rules.playerHp();
    }

    public List<Card> getDeck() {
        return Collections.unmodifiableList(deck);
    }

    public List<Card> getOffer() {
        return offer;
    }

    public boolean isOver() {
        return phase == Phase.WON || phase == Phase.LOST;
    }

    public boolean isLastFight() {
        return floor == fights.size() - 1;
    }

    public EnemyDef nextEnemy() {
        return fights.get(Math.min(floor, fights.size() - 1));
    }

    public Encounters.Kind kindAt(int index) {
        return index < Encounters.SHAPE.size() ? Encounters.SHAPE.get(index) : Encounters.Kind.NORMAL;
    }

    public Combat startFight() {
        if (phase != Phase.FIGHT) throw new IllegalStateException("not ready for a fight: " + phase);
        if (active == null) {
            Random fightRng = new Random(seed * 31 + floor);
            active = new Combat(deck, fights.get(floor), rules, hp, fightRng, true);
        }
        return active;
    }

    public void finishFight(Combat combat) {
        if (combat != active) throw new IllegalArgumentException("not this run's current fight");
        if (!combat.isOver()) throw new IllegalStateException("the fight is not over");
        active = null;

        damageDealt += combat.getDamageDealt();
        damageTaken += combat.getDamageTaken();
        weakPointHits += combat.getWeakPointHits();
        cardsPlayed += combat.getCardsPlayed();
        turns += combat.getTurn();
        hp = combat.getPlayer().getHp();

        if (combat.getPhase() == Combat.Phase.LOST) {
            phase = Phase.LOST;
            return;
        }
        fightsWon++;
        if (isLastFight()) {
            phase = Phase.WON;
            return;
        }
        int healed = Math.min(getMaxHp() - hp, Math.round(getMaxHp() * HEAL_SHARE));
        hp += healed;
        hpHealed += healed;
        lastHeal = healed;
        offer = Rewards.draft(Cards.REWARD_POOL, Rewards.CHOICES, rng);
        phase = Phase.REWARD;
    }

    public void pickReward(int index) {
        if (phase != Phase.REWARD) throw new IllegalStateException("no reward on offer");
        if (index < 0 || index >= offer.size()) throw new IndexOutOfBoundsException(index);
        deck.add(offer.get(index));
        nextFloor();
    }

    public void skipReward() {
        if (phase != Phase.REWARD) throw new IllegalStateException("no reward on offer");
        nextFloor();
    }

    private void nextFloor() {
        offer = List.of();
        floor++;
        phase = Phase.FIGHT;
    }
}
