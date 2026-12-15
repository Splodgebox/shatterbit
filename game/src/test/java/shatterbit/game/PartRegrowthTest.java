package shatterbit.game;

import shatterbit.game.CombatEvent.PartDamaged;
import shatterbit.game.CombatEvent.PartRegrown;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static shatterbit.game.Cards.*;
import static org.junit.jupiter.api.Assertions.*;

class PartRegrowthTest {
    private static Combat fight(EnemyDef enemy, Card... firstCards) {
        List<Card> deck = new ArrayList<>(List.of(firstCards));
        while (deck.size() < 10) deck.add(GUARD);
        return new Combat(deck, enemy, Rules.DEFAULT, new Random(1), false);
    }

    private static <T> List<T> eventsOf(Combat c, Class<T> type) {
        return c.drainEvents().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private static final EnemyDef REGROWER = new EnemyDef("Regrower", 200, 0,
            List.of(Intent.attack(4).by("tendril"), Intent.guard(1), Intent.guard(1)), null,
            List.of(new Part("tendril", "Tendril", 6, 2)));

    @Test
    void aRegrowingPartReformsAfterTwoEnemyTurns() {
        Combat c = fight(REGROWER, SLASH);
        c.play(0, Aim.onPart("tendril"));
        assertTrue(c.getEnemy().isBroken("tendril"));
        assertTrue(c.getEnemy().getIntent().weakened(), "the swing it was about to make is halved");
        c.drainEvents();
        c.endTurn();
        assertTrue(c.getEnemy().isBroken("tendril"), "one enemy turn is not enough");
        assertEquals(1, c.getEnemy().turnsUntilRegrow("tendril"));
        assertTrue(eventsOf(c, PartRegrown.class).isEmpty());
        c.endTurn();
        assertEquals(6, c.getEnemy().getDurability("tendril"));
        assertEquals(List.of(new PartRegrown("tendril", "Tendril")), eventsOf(c, PartRegrown.class));
    }

    @Test
    void partsThatDoNotRegrowStayBroken() {
        Combat c = fight(EnemyDef.WARDEN, LANCE);
        for (int i = 0; i < 6; i++) c.endTurn();
        assertFalse(c.getEnemy().isBroken("shield"));
        Enemy e = c.getEnemy();
        e.wearPart("shield", 99);
        for (int i = 0; i < 6; i++) c.endTurn();
        assertTrue(e.isBroken("shield"));
    }

    @Test
    void theKnightMendsEveryPartWhenItsSecondPhaseBegins() {
        Combat c = fight(EnemyDef.KNIGHT, EXECUTE, EXECUTE, EXECUTE, EXECUTE, EXECUTE,
                EXECUTE, EXECUTE, EXECUTE, EXECUTE, EXECUTE);
        Enemy e = c.getEnemy();
        e.wearPart("horns", 99);
        e.wearPart("sword", 5);
        c.play(0, Aim.onPart("pauldrons"));
        c.endTurn();
        c.play(0, Aim.onPart("pauldrons"));
        c.endTurn();
        c.drainEvents();
        c.play(0, Aim.onPart("pauldrons"));
        assertEquals(2, e.getPhase());
        assertFalse(e.isBroken("horns"));
        assertEquals(30, e.getDurability("sword"));
        assertEquals(20, e.getDurability("pauldrons"));
        List<String> mended = eventsOf(c, PartRegrown.class).stream().map(PartRegrown::partId).toList();
        assertTrue(mended.containsAll(List.of("horns", "sword", "pauldrons")), mended.toString());
    }

    @Test
    void sunderWearsAPartThreeTimesAsFast() {
        Combat c = fight(EnemyDef.WARDEN, SUNDER);
        assertEquals(6, c.previewPartWear(0, Aim.onPart("shield")), "(5 - 3 armour) x 3");
        c.play(0, Aim.onPart("shield"));
        assertEquals(18 - 6, c.getEnemy().getDurability("shield"));
    }

    @Test
    void sweepWearsEveryStandingPart() {
        Combat c = fight(EnemyDef.WARDEN, SWEEP);
        c.play(0, Aim.onPart("shield"));
        List<String> worn = eventsOf(c, PartDamaged.class).stream().map(PartDamaged::partId).toList();
        assertEquals(List.of("shield", "hammer"), worn);
        assertEquals(18 - 3, c.getEnemy().getDurability("shield"), "(5 - 3) x 1.5");
        assertEquals(24 - 3, c.getEnemy().getDurability("hammer"));
    }

    @Test
    void aRegrowingPartIsOnlyWorthTheMovesItWouldMiss() {
        Combat c = fight(EnemyDef.WISP);
        Enemy e = c.getEnemy();
        assertEquals(6, e.breakValue("left"), "its double hit is next: 5 x2 halved to 2 x2");
        assertEquals(0, e.breakValue("right"), "the right tendril's move is 3 turns away; it would re-form first");
    }
}
