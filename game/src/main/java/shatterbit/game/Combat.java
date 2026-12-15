package shatterbit.game;

import shatterbit.game.CombatEvent.*;
import lombok.Getter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Combat {
    public enum Phase { PLAYER_TURN, ENEMY_TURN, WON, LOST }

    public enum PlayResult { OK, NOT_YOUR_TURN, NO_SUCH_CARD, UNPLAYABLE, NOT_ENOUGH_ENERGY }

    @Getter private final Player player;
    @Getter private final Enemy enemy;
    private final Deck deck;
    private final Rules rules;
    @Getter private Phase phase = Phase.PLAYER_TURN;
    @Getter private int turn;
    private boolean enemyActed;
    private final List<CombatEvent> events = new ArrayList<>();

    @Getter private int damageDealt;
    @Getter private int damageTaken;
    @Getter private int damageBlocked;
    @Getter private int weakPointHits;
    @Getter private int partsBroken;
    @Getter private int cardsPlayed;

    public Combat(List<Card> deckCards, EnemyDef enemyDef, long seed) {
        this(deckCards, enemyDef, Rules.DEFAULT, new Random(seed), true);
    }

    public Combat(List<Card> deckCards, EnemyDef enemyDef, Rules rules, Random rng, boolean shuffle) {
        this(deckCards, enemyDef, rules, rules.playerHp(), rng, shuffle);
    }

    public Combat(List<Card> deckCards, EnemyDef enemyDef, Rules rules, int startHp, Random rng, boolean shuffle) {
        this.rules = rules;
        this.player = new Player(rules.playerHp(), startHp, rules.energyPerTurn());
        this.enemy = new Enemy(enemyDef);
        this.deck = new Deck(deckCards, rng, shuffle);
        startPlayerTurn();
    }

    public List<Card> getHand() {
        return deck.hand();
    }

    public int getDrawPileSize() {
        return deck.drawPileSize();
    }

    public int getDiscardPileSize() {
        return deck.discardPileSize();
    }

    public int getExhaustedSize() {
        return deck.exhaustedSize();
    }

    public boolean isOver() {
        return phase == Phase.WON || phase == Phase.LOST;
    }

    public PlayResult canPlay(int handIndex) {
        if (phase != Phase.PLAYER_TURN) return PlayResult.NOT_YOUR_TURN;
        if (handIndex < 0 || handIndex >= deck.hand().size()) return PlayResult.NO_SUCH_CARD;
        Card card = deck.hand().get(handIndex);
        if (card.unplayable()) return PlayResult.UNPLAYABLE;
        if (card.cost() > player.getEnergy()) return PlayResult.NOT_ENOUGH_ENERGY;
        return PlayResult.OK;
    }

    public PlayResult play(int handIndex, Aim aim) {
        PlayResult check = canPlay(handIndex);
        if (check != PlayResult.OK) return check;
        if (aim == null) aim = Aim.NONE;

        Card card = deck.removeFromHand(handIndex);
        player.spend(card.cost());
        events.add(new CardPlayed(card, aim));
        cardsPlayed++;

        if (card.isAttack()) {
            for (int i = 0; i < card.hits() && !enemy.isDead(); i++) hitEnemy(card, aim);
        }
        if (card.block() > 0) {
            player.gainBlock(card.block());
            events.add(new PlayerBlocked(card.block()));
        }
        if (card.energy() > 0) {
            player.gainEnergy(card.energy());
            events.add(new EnergyGained(card.energy()));
        }
        if (card.heal() > 0) {
            int healed = player.heal(card.heal());
            events.add(new PlayerHealed(healed));
        }
        if (card.draw() > 0) {
            int drawn = deck.draw(card.draw());
            if (drawn > 0) events.add(new CardsDrawn(drawn));
        }
        if (card.exposes()) {
            player.setExposed(true);
            events.add(new Exposed());
        }
        for (int i = 0; i < card.junk(); i++) deck.discard(Cards.STATIC);
        if (card.junk() > 0) events.add(new JunkAdded(Cards.STATIC, card.junk()));
        if (card.exhaust()) {
            deck.exhaust(card);
            events.add(new CardExhausted(card));
        } else {
            deck.discard(card);
        }

        if (enemy.isDead()) end(true);
        return PlayResult.OK;
    }

    public int previewDamage(int handIndex, Aim aim) {
        if (handIndex < 0 || handIndex >= deck.hand().size()) return 0;
        Card card = deck.hand().get(handIndex);
        if (!card.isAttack()) return 0;
        boolean weak = isWeakHit(card, aim == null ? Aim.NONE : aim);
        boolean exposed = player.isExposed();
        int total = 0;
        for (int i = 0; i < card.hits(); i++) {
            total += attackDamage(card, weak, exposed);
            if (weak) exposed = false;
        }
        return total;
    }

    public int previewPartWear(int handIndex, Aim aim) {
        if (handIndex < 0 || handIndex >= deck.hand().size() || aim == null || aim.part() == null) return 0;
        Card card = deck.hand().get(handIndex);
        if (!card.isAttack() || isWeakHit(card, aim) || enemy.isBroken(aim.part())) return 0;
        return card.hits() * Rules.partWear(attackDamage(card, false, false), card.pattern()) * (card.sunder() ? 3 : 1);
    }

    private static boolean isWeakHit(Card card, Aim aim) {
        return card.targeting() == Targeting.ENEMY && aim.weakPoint();
    }

    private int attackDamage(Card card, boolean weak, boolean exposed) {
        int damage = card.damage();
        if (weak) damage = Rules.weakPointDamage(damage, exposed);
        if (!card.pierce()) damage = Math.max(0, damage - enemy.getArmour());
        return damage;
    }

    private void hitEnemy(Card card, Aim aim) {
        boolean weak = isWeakHit(card, aim);
        int damage = attackDamage(card, weak, player.isExposed());
        if (weak) {
            player.setExposed(false);
            weakPointHits++;
        }
        int hpBefore = enemy.getHp();
        int blocked = enemy.takeDamage(damage);
        damageDealt += hpBefore - enemy.getHp();
        events.add(new EnemyHit(card.pattern(), aim, damage, blocked, weak));
        int wear = Rules.partWear(damage, card.pattern()) * (card.sunder() ? 3 : 1);
        if (!weak) wearPart(aim.part(), wear);
        if (card.sweep()) {
            for (Part p : enemy.getParts()) if (!p.id().equals(weak ? null : aim.part())) wearPart(p.id(), wear);
        }
        if (enemy.dueForPhaseTwo()) {
            enemy.enterPhaseTwo();
            events.add(new EnemyPhaseChanged(2, enemy.getDef().phaseTwo().announcement()));
            for (Part p : enemy.restoreAllParts()) events.add(new PartRegrown(p.id(), p.name()));
        }
    }

    private void wearPart(String partId, int wear) {
        if (partId == null || enemy.getDef().part(partId) == null || enemy.isBroken(partId)) return;
        int lost = enemy.wearPart(partId, wear);
        if (lost <= 0) return;
        int left = enemy.getDurability(partId);
        events.add(new PartDamaged(partId, lost, left));
        if (left == 0) {
            partsBroken++;
            events.add(new PartBroken(partId, enemy.getDef().part(partId).name()));
        }
    }

    public boolean endTurn() {
        if (!endPlayerTurn()) return false;
        enemyAct();
        beginPlayerTurn();
        return true;
    }

    public boolean endPlayerTurn() {
        if (phase != Phase.PLAYER_TURN) return false;
        deck.discardHand();
        phase = Phase.ENEMY_TURN;
        enemyActed = false;
        events.add(new EnemyTurnStarted());
        return true;
    }

    public boolean enemyAct() {
        if (phase != Phase.ENEMY_TURN || enemyActed) return false;
        enemyActed = true;
        enemy.clearBlock();
        Intent intent = enemy.getIntent();
        switch (intent.kind()) {
            case ATTACK -> {
                for (int i = 0; i < intent.hits() && !player.isDead(); i++) {
                    int hpBefore = player.getHp();
                    int blocked = player.takeDamage(intent.amount());
                    damageTaken += hpBefore - player.getHp();
                    damageBlocked += blocked;
                    events.add(new PlayerHit(intent.amount(), blocked));
                }
            }
            case GUARD -> {
                enemy.gainBlock(intent.amount());
                events.add(new EnemyBlocked(intent.amount()));
            }
            case CHARGE -> events.add(new EnemyCharged());
            case STAGGER -> events.add(new EnemyStaggered(intent.part()));
        }
        for (Part p : enemy.tickRegrowth()) events.add(new PartRegrown(p.id(), p.name()));
        enemy.advanceIntent();
        if (player.isDead()) end(false);

        return true;
    }

    public boolean beginPlayerTurn() {
        if (phase != Phase.ENEMY_TURN || !enemyActed) return false;
        phase = Phase.PLAYER_TURN;
        startPlayerTurn();
        return true;
    }

    public List<CombatEvent> drainEvents() {
        List<CombatEvent> out = List.copyOf(events);
        events.clear();
        return out;
    }

    private void startPlayerTurn() {
        turn++;
        player.startTurn();
        events.add(new TurnStarted(turn));
        int drawn = deck.draw(rules.handSize());
        if (drawn > 0) events.add(new CardsDrawn(drawn));
    }

    private void end(boolean won) {
        phase = won ? Phase.WON : Phase.LOST;
        events.add(new CombatEnded(won));
    }
}
