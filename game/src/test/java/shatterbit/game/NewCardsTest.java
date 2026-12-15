package shatterbit.game;

import shatterbit.game.Combat.PlayResult;
import shatterbit.game.CombatEvent.CardExhausted;
import shatterbit.game.CombatEvent.EnemyHit;
import shatterbit.game.CombatEvent.PlayerHealed;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static shatterbit.game.Cards.*;
import static org.junit.jupiter.api.Assertions.*;

class NewCardsTest {
    private static final EnemyDef DUMMY = new EnemyDef("Dummy", 100, 0, List.of(Intent.attack(7)));
    private static final EnemyDef ARMOURED = new EnemyDef("Armoured", 100, 1, List.of(Intent.attack(7)));
    private static final Aim WEAK = Aim.at(0, 0, true);

    private static Combat fight(EnemyDef enemy, int startHp, Card... firstCards) {
        List<Card> deck = new ArrayList<>(List.of(firstCards));
        while (deck.size() < 10) deck.add(GUARD);
        return new Combat(deck, enemy, Rules.DEFAULT, startHp, new Random(1), false);
    }

    private static Combat fight(EnemyDef enemy, Card... firstCards) {
        return fight(enemy, Rules.DEFAULT.playerHp(), firstCards);
    }

    private static int hpLost(Combat c) {
        return c.getEnemy().getMaxHp() - c.getEnemy().getHp();
    }

    private static long hits(List<CombatEvent> events) {
        return events.stream().filter(e -> e instanceof EnemyHit).count();
    }

    @Test
    void barrageHitsThreeTimes() {
        Combat c = fight(DUMMY, BARRAGE);
        c.drainEvents();
        assertEquals(PlayResult.OK, c.play(0, Aim.NONE));
        assertEquals(9, hpLost(c));
        assertEquals(3, hits(c.drainEvents()));
    }

    @Test
    void armourCountsAgainstEveryHit() {
        Combat c = fight(ARMOURED, BARRAGE);
        c.play(0, Aim.NONE);
        assertEquals(6, hpLost(c), "3 hits of 3 - 1 armour");
    }

    @Test
    void multiHitStopsWhenTheEnemyDies() {
        Combat c = fight(new EnemyDef("Frail", 5, 0, List.of(Intent.attack(1))), BARRAGE);
        c.drainEvents();
        c.play(0, Aim.NONE);
        assertTrue(c.getEnemy().isDead());
        assertEquals(2, hits(c.drainEvents()));
        assertEquals(Combat.Phase.WON, c.getPhase());
    }

    @Test
    void exposureDoublesOnlyTheFirstWeakPointHit() {
        Combat c = fight(DUMMY, SCAN, BARRAGE);
        c.play(0, Aim.NONE);
        int barrage = c.getHand().indexOf(BARRAGE);
        int preview = c.previewDamage(barrage, WEAK);
        c.play(barrage, WEAK);
        assertEquals(6 + 4 + 4, hpLost(c), "3 doubled, then 3 + 50% twice");
        assertEquals(hpLost(c), preview);
        assertFalse(c.getPlayer().isExposed());
        assertEquals(3, c.getWeakPointHits());
    }

    @Test
    void riposteDealsDamageAndBlocks() {
        Combat c = fight(DUMMY, RIPOSTE);
        c.play(0, Aim.NONE);
        assertEquals(4, hpLost(c));
        assertEquals(4, c.getPlayer().getBlock());
    }

    @Test
    void overclockGivesEnergyAndAddsStatic() {
        Combat c = fight(DUMMY, OVERCLOCK);
        c.play(0, Aim.NONE);
        assertEquals(5, c.getPlayer().getEnergy());
        assertEquals(2, c.getDiscardPileSize(), "Overclock and the Static");
    }

    @Test
    void staticCannotBePlayed() {
        Combat c = fight(DUMMY, STATIC);
        assertEquals(PlayResult.UNPLAYABLE, c.canPlay(0));
        assertEquals(PlayResult.UNPLAYABLE, c.play(0, Aim.NONE));
        assertEquals(5, c.getHand().size());
    }

    @Test
    void patchHealsAndIsExhausted() {
        Combat c = fight(DUMMY, 40, PATCH);
        assertEquals(40, c.getPlayer().getHp());
        c.drainEvents();
        c.play(0, Aim.NONE);
        assertEquals(46, c.getPlayer().getHp());
        assertEquals(1, c.getExhaustedSize());
        assertEquals(0, c.getDiscardPileSize());
        assertTrue(c.drainEvents().stream().anyMatch(e -> e instanceof CardExhausted));
    }

    @Test
    void healingStopsAtMaxHp() {
        Combat c = fight(DUMMY, 48, PATCH);
        c.drainEvents();
        c.play(0, Aim.NONE);
        assertEquals(50, c.getPlayer().getHp());
        assertTrue(c.drainEvents().contains(new PlayerHealed(2)));
    }

    @Test
    void startHpMustBeValid() {
        assertThrows(IllegalArgumentException.class, () -> fight(DUMMY, 0));
        assertThrows(IllegalArgumentException.class, () -> fight(DUMMY, 51));
    }

    @Test
    void statsAddUp() {
        Combat c = fight(DUMMY, SLASH, GUARD);
        c.play(0, Aim.NONE);
        c.play(0, Aim.NONE);
        c.endTurn();
        assertEquals(6, c.getDamageDealt());
        assertEquals(2, c.getDamageTaken());
        assertEquals(5, c.getDamageBlocked());
        assertEquals(2, c.getCardsPlayed());
    }

    @Test
    void cardsRejectBadAmounts() {
        assertThrows(IllegalArgumentException.class, () -> Card.builder().name("X").heal(-1).build());
        assertEquals(1, Card.builder().name("X").damage(3).build().hits(), "0 hits means 1");
    }
}
