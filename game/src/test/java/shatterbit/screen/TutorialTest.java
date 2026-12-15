package shatterbit.screen;

import bitgrid.scene.*;
import shatterbit.game.*;
import shatterbit.game.CombatEvent.*;
import shatterbit.screen.Tutorial.Step;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TutorialTest {
    private static EnemyHit hit(boolean weak) {
        return new EnemyHit(DamagePattern.SLASH, Aim.NONE, 6, 0, weak);
    }

    @Test
    void openingHandCanDoEveryFirstTurnStep() {
        Combat c = new Combat(Cards.starterDeck(), EnemyDef.SENTINEL, Tutorial.SEED);
        assertTrue(c.getHand().stream().filter(Card::isAttack).count() >= 2);
        assertTrue(c.getHand().stream().anyMatch(k -> k.block() > 0));
    }

    @Test
    void infoStepsWaitForEnterAndActionStepsDoNot() {
        Tutorial t = new Tutorial();
        assertEquals(Step.WELCOME, t.current());
        assertTrue(t.waitingForEnter());
        t.acknowledge();
        assertEquals(Step.INTENT, t.current());
        t.acknowledge();
        assertEquals(Step.ATTACK, t.current());
        t.acknowledge();
        assertEquals(Step.ATTACK, t.current());
    }

    @Test
    void stepsAdvanceWhenThePlayerDoesTheThing() {
        Tutorial t = new Tutorial();
        t.acknowledge();
        t.acknowledge();
        assertTrue(t.on(hit(false)));
        assertEquals(Step.WEAK_POINT, t.current());
        assertFalse(t.on(hit(false)));
        t.on(hit(true));
        assertEquals(Step.GUARD, t.current());
        t.on(new PlayerBlocked(5));
        assertEquals(Step.END_TURN, t.current());
        t.on(new TurnStarted(1));
        assertEquals(Step.END_TURN, t.current());
        t.on(new TurnStarted(2));
        assertEquals(Step.BREAK, t.current());
        t.on(new PartBroken("left", "Left arm"));
        assertEquals(Step.FINISH, t.current());
        t.on(new CombatEnded(true));
        assertNull(t.current());
        assertTrue(t.isWon());
    }

    @Test
    void doingALaterStepEarlyStillCounts() {
        Tutorial t = new Tutorial();
        t.acknowledge();
        t.acknowledge();
        t.on(new PlayerBlocked(5));
        t.on(new PartBroken("left", "Left arm"));
        t.on(hit(true));
        assertEquals(Step.END_TURN, t.current());
    }

    @Test
    void losingDoesNotFinishIt() {
        Tutorial t = new Tutorial();
        t.on(new CombatEnded(false));
        assertFalse(t.isWon());
        assertEquals(Step.WELCOME, t.current());
    }
}
