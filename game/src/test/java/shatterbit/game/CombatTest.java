package shatterbit.game;

import shatterbit.game.Combat.Phase;
import shatterbit.game.Combat.PlayResult;
import shatterbit.game.CombatEvent.CombatEnded;
import shatterbit.game.CombatEvent.EnemyHit;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import static shatterbit.game.Cards.*;
import static org.junit.jupiter.api.Assertions.*;

class CombatTest {
    private static final EnemyDef DUMMY = new EnemyDef("Dummy", 100, 0, List.of(Intent.attack(7)));

    private static Combat fight(EnemyDef enemy, Card... firstCards) {
        List<Card> deck = new ArrayList<>(List.of(firstCards));
        while (deck.size() < 10) deck.add(GUARD);
        return new Combat(deck, enemy, Rules.DEFAULT, new Random(1), false);
    }

    private static int hpLost(Combat c) {
        return c.getEnemy().getMaxHp() - c.getEnemy().getHp();
    }

    @Test
    void startsWithFullHandAndEnergy() {
        Combat c = new Combat(Cards.starterDeck(), EnemyDef.SENTINEL, 7);
        assertEquals(5, c.getHand().size());
        assertEquals(5, c.getDrawPileSize());
        assertEquals(3, c.getPlayer().getEnergy());
        assertEquals(50, c.getPlayer().getHp());
        assertEquals(1, c.getTurn());
        assertEquals(Phase.PLAYER_TURN, c.getPhase());
    }

    @Test
    void slashCostsEnergyAndIsReducedByArmour() {
        Combat c = fight(EnemyDef.SENTINEL, SLASH);
        assertEquals(PlayResult.OK, c.play(0, Aim.NONE));
        assertEquals(5, hpLost(c), "6 damage minus 1 armour");
        assertEquals(2, c.getPlayer().getEnergy());
        assertEquals(4, c.getHand().size());
        assertEquals(1, c.getDiscardPileSize());
    }

    @Test
    void pierceIgnoresArmour() {
        Combat c = fight(EnemyDef.SENTINEL, PIERCE);
        c.play(0, Aim.NONE);
        assertEquals(4, hpLost(c));
    }

    @Test
    void cannotPlayWithoutEnoughEnergy() {
        Combat c = fight(DUMMY, SLASH, SLASH, SLASH, SLASH);
        for (int i = 0; i < 3; i++) assertEquals(PlayResult.OK, c.play(0, Aim.NONE));
        int hpBefore = c.getEnemy().getHp();

        assertEquals(PlayResult.NOT_ENOUGH_ENERGY, c.play(0, Aim.NONE));
        assertEquals(2, c.getHand().size(), "the rejected card stays in hand");
        assertEquals(hpBefore, c.getEnemy().getHp());
    }

    @Test
    void rejectsBadHandIndex() {
        Combat c = fight(DUMMY);
        assertEquals(PlayResult.NO_SUCH_CARD, c.play(5, Aim.NONE));
        assertEquals(PlayResult.NO_SUCH_CARD, c.play(-1, Aim.NONE));
    }

    @Test
    void weakPointHitDealsHalfAgain() {
        Combat c = fight(DUMMY, SLASH);
        c.play(0, Aim.at(3, 4, true));
        assertEquals(9, hpLost(c));
        EnemyHit hit = (EnemyHit) c.drainEvents().stream().filter(e -> e instanceof EnemyHit).findFirst().orElseThrow();
        assertTrue(hit.weakPoint());
        assertEquals(new Aim(3, 4, true), hit.aim(), "aim is passed through for the view");
    }

    @Test
    void scanDoublesOnlyTheNextWeakPointHit() {
        Combat c = fight(DUMMY, SCAN, SLASH, SLASH, SLASH, GUARD, SLASH);
        c.play(0, Aim.NONE);
        assertEquals(5, c.getHand().size());
        assertTrue(c.getPlayer().isExposed());

        c.play(0, Aim.NONE);
        assertTrue(c.getPlayer().isExposed());
        c.play(0, Aim.at(0, 0, true));
        assertFalse(c.getPlayer().isExposed());
        assertEquals(18, hpLost(c));
    }

    @Test
    void playerBlockAbsorbsEnemyAttackThenResets() {
        Combat c = fight(DUMMY, GUARD);
        c.play(0, Aim.NONE);
        assertEquals(5, c.getPlayer().getBlock());

        c.endTurn();
        assertEquals(48, c.getPlayer().getHp(), "7 damage minus 5 block");
        assertEquals(0, c.getPlayer().getBlock(), "block resets at the start of the turn");
    }

    @Test
    void enemyBlockAbsorbsHitsUntilItsNextTurn() {
        EnemyDef guarder = new EnemyDef("Guarder", 100, 0, List.of(Intent.guard(6), Intent.attack(1)));
        Combat c = fight(guarder, GUARD, GUARD, GUARD, GUARD, GUARD, SLASH);
        c.endTurn();
        assertEquals(6, c.getEnemy().getBlock());

        c.play(0, Aim.NONE);
        assertEquals(0, hpLost(c));
        assertEquals(0, c.getEnemy().getBlock());
    }

    @Test
    void endTurnDiscardsHandRefillsEnergyAndRedraws() {
        Combat c = fight(DUMMY, SLASH);
        c.play(0, Aim.NONE);
        c.endTurn();

        assertEquals(2, c.getTurn());
        assertEquals(3, c.getPlayer().getEnergy());
        assertEquals(5, c.getHand().size());
        assertEquals(0, c.getDrawPileSize());
        assertEquals(5, c.getDiscardPileSize());
    }

    @Test
    void discardIsReshuffledWhenDrawPileRunsOut() {
        Combat c = new Combat(Cards.starterDeck(), DUMMY, 3);
        for (int i = 0; i < 4; i++) {
            c.endTurn();
            assertEquals(5, c.getHand().size());
            assertEquals(10, c.getHand().size() + c.getDrawPileSize() + c.getDiscardPileSize(),
                    "no cards are lost or duplicated");
        }
    }

    @Test
    void sentinelChargesBeforeItsHeavyAttack() {
        Combat c = fight(EnemyDef.SENTINEL);
        c.endTurn();
        c.endTurn();
        c.endTurn();
        assertEquals(Intent.charge().by("right"), c.getEnemy().getIntent());

        int hpBefore = c.getPlayer().getHp();
        c.endTurn();
        assertEquals(hpBefore, c.getPlayer().getHp());
        assertEquals(Intent.attack(20).by("right"), c.getEnemy().getIntent());
    }

    @Test
    void killingTheEnemyWinsAndStopsPlay() {
        EnemyDef weak = new EnemyDef("Weak", 6, 0, List.of(Intent.attack(1)));
        Combat c = fight(weak, SLASH, SLASH);
        c.play(0, Aim.NONE);

        assertEquals(Phase.WON, c.getPhase());
        assertTrue(c.drainEvents().contains(new CombatEnded(true)));
        assertEquals(PlayResult.NOT_YOUR_TURN, c.play(0, Aim.NONE));
        assertFalse(c.endTurn());
    }

    @Test
    void dyingLosesTheFight() {
        EnemyDef brute = new EnemyDef("Brute", 10, 0, List.of(Intent.attack(100)));
        Combat c = fight(brute);
        c.endTurn();

        assertEquals(Phase.LOST, c.getPhase());
        assertEquals(0, c.getPlayer().getHp());
        assertTrue(c.drainEvents().contains(new CombatEnded(false)));
    }

    @Test
    void sameSeedGivesSameShuffle() {
        List<Card> a = new Combat(Cards.starterDeck(), DUMMY, 42).getHand();
        List<Card> b = new Combat(Cards.starterDeck(), DUMMY, 42).getHand();
        assertEquals(a, b);
    }

    @Test
    void drainEventsEmptiesTheQueue() {
        Combat c = fight(DUMMY, SLASH);
        assertFalse(c.drainEvents().isEmpty());
        assertTrue(c.drainEvents().isEmpty());
    }

    @Test
    void previewMatchesTheRealHit() {
        Combat c = fight(EnemyDef.SENTINEL, SCAN, SLASH, PIERCE, GUARD, SLASH);
        assertEquals(5, c.previewDamage(1, Aim.NONE), "6 minus 1 armour");
        assertEquals(8, c.previewDamage(1, Aim.at(0, 0, true)), "9 minus 1 armour");
        assertEquals(6, c.previewDamage(2, Aim.at(0, 0, true)), "pierce: 4 + 2, no armour");
        assertEquals(0, c.previewDamage(3, Aim.NONE), "guard is not an attack");
        assertEquals(0, c.previewDamage(9, Aim.NONE));

        c.play(0, Aim.NONE);
        int preview = c.previewDamage(0, Aim.at(0, 0, true));
        assertEquals(11, preview, "12 minus 1 armour while exposed");
        c.play(0, Aim.at(0, 0, true));
        assertEquals(preview, hpLost(c));
    }

    @Test
    void enemyTurnCanBeSteppedThrough() {
        Combat c = fight(DUMMY, SLASH);
        assertFalse(c.enemyAct(), "not before the player ends the turn");
        assertFalse(c.beginPlayerTurn());

        assertTrue(c.endPlayerTurn());
        assertEquals(Phase.ENEMY_TURN, c.getPhase());
        assertFalse(c.isOver());
        assertTrue(c.getHand().isEmpty());
        assertEquals(PlayResult.NOT_YOUR_TURN, c.canPlay(0));
        assertFalse(c.beginPlayerTurn(), "the enemy must act first");

        assertTrue(c.enemyAct());
        assertEquals(43, c.getPlayer().getHp());
        assertFalse(c.enemyAct(), "only once per turn");

        assertTrue(c.beginPlayerTurn());
        assertEquals(Phase.PLAYER_TURN, c.getPhase());
        assertEquals(2, c.getTurn());
        assertEquals(5, c.getHand().size());
    }

    @Test
    void dyingDuringTheEnemyTurnSkipsTheNextTurn() {
        Combat c = fight(new EnemyDef("Brute", 10, 0, List.of(Intent.attack(100))));
        c.endPlayerTurn();
        c.enemyAct();
        assertEquals(Phase.LOST, c.getPhase());
        assertFalse(c.beginPlayerTurn());
    }

    @Test
    void starterDeckHasTenCards() {
        List<Card> deck = Cards.starterDeck();
        assertEquals(10, deck.size());
        assertEquals(4, Collections.frequency(deck, SLASH));
        assertEquals(2, Collections.frequency(deck, PIERCE));
        assertEquals(3, Collections.frequency(deck, GUARD));
        assertEquals(1, Collections.frequency(deck, SCAN));
    }
}
