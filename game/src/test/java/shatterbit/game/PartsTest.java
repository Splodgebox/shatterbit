package shatterbit.game;

import shatterbit.game.CombatEvent.EnemyStaggered;
import shatterbit.game.CombatEvent.PartBroken;
import shatterbit.game.CombatEvent.PartDamaged;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static shatterbit.game.Cards.*;
import static org.junit.jupiter.api.Assertions.*;

class PartsTest {
    private static final List<Part> PARTS = List.of(
            new Part("shield", "Shield", 10),
            new Part("arm", "Arm", 12),
            new Part("horns", "Horns", 8));

    private static EnemyDef brute(int armour, Intent... pattern) {
        return new EnemyDef("Brute", 200, armour, List.of(pattern), null, PARTS);
    }

    private static final EnemyDef GUARDS_FIRST = brute(1,
            Intent.guard(10).by("shield"),
            Intent.attack(12).by("arm"),
            Intent.charge().by("horns"),
            Intent.attack(30).by("horns"));

    private static Combat fight(EnemyDef enemy, Card... firstCards) {
        List<Card> deck = new ArrayList<>(List.of(firstCards));
        while (deck.size() < 10) deck.add(GUARD);
        return new Combat(deck, enemy, Rules.DEFAULT, new Random(1), false);
    }

    private static <T> List<T> eventsOf(Combat c, Class<T> type) {
        return c.drainEvents().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private static int hpLost(Combat c) {
        return c.getEnemy().getMaxHp() - c.getEnemy().getHp();
    }

    @Test
    void hittingAPartWearsItAndStillDealsFullDamage() {
        Combat c = fight(GUARDS_FIRST, PIERCE);
        c.play(0, Aim.onPart("arm"));
        assertEquals(4, hpLost(c), "pierce ignores armour");
        assertEquals(8, c.getEnemy().getDurability("arm"));
        assertEquals(List.of(new PartDamaged("arm", 4, 8)), eventsOf(c, PartDamaged.class));
    }

    @Test
    void slashesWearPartsHalfAgainFaster() {
        Combat c = fight(GUARDS_FIRST, SLASH);
        c.play(0, Aim.onPart("arm"));
        assertEquals(5, hpLost(c), "6 damage minus 1 armour");
        assertEquals(12 - 7, c.getEnemy().getDurability("arm"), "5 damage x1.5, rounded down");
    }

    @Test
    void weakPointHitsNeverWearAPart() {
        Combat c = fight(GUARDS_FIRST, SLASH);
        c.play(0, new Aim(-1, -1, true, "arm"));
        assertEquals(12, c.getEnemy().getDurability("arm"));
        assertTrue(eventsOf(c, PartDamaged.class).isEmpty());
    }

    @Test
    void aPartBreaksOnceAndThenTakesNoMoreWear() {
        Combat c = fight(GUARDS_FIRST, SLASH, PIERCE, PIERCE);
        c.play(0, Aim.onPart("shield"));
        c.drainEvents();
        c.play(0, Aim.onPart("shield"));
        List<CombatEvent> events = c.drainEvents();
        assertTrue(events.contains(new PartDamaged("shield", 3, 0)));
        assertTrue(events.contains(new PartBroken("shield", "Shield")));
        assertTrue(c.getEnemy().isBroken("shield"));

        int hpBefore = c.getEnemy().getHp();
        c.play(0, Aim.onPart("shield"));
        assertEquals(4, hpBefore - c.getEnemy().getHp(), "a broken part still takes HP damage");
        List<CombatEvent> after = c.drainEvents();
        assertTrue(after.stream().noneMatch(e -> e instanceof PartDamaged || e instanceof PartBroken));
    }

    @Test
    void aBrokenShieldTurnsGuardsIntoStaggers() {
        Combat c = fight(GUARDS_FIRST, SLASH, PIERCE);
        c.play(0, Aim.onPart("shield"));
        c.play(0, Aim.onPart("shield"));
        assertEquals(Intent.Kind.GUARD, c.getEnemy().getPlannedIntent().kind());
        Intent now = c.getEnemy().getIntent();
        assertEquals(Intent.Kind.STAGGER, now.kind());
        assertTrue(now.weakened());
        assertEquals("STAGGERED", now.label());

        c.drainEvents();
        c.endTurn();
        assertTrue(c.drainEvents().contains(new EnemyStaggered("shield")));
        assertEquals(0, c.getEnemy().getBlock());
    }

    @Test
    void aBrokenArmHalvesTheAttacksItMakes() {
        EnemyDef def = brute(0, Intent.attack(12).by("arm"), Intent.attack(7));
        Combat c = fight(def, SLASH, PIERCE);
        c.play(0, Aim.onPart("arm"));
        c.play(0, Aim.onPart("arm"));
        assertTrue(c.getEnemy().isBroken("arm"));
        assertEquals(6, c.getEnemy().getIntent().amount());

        c.endTurn();
        assertEquals(50 - 6, c.getPlayer().getHp());
        assertEquals(Intent.attack(7), c.getEnemy().getIntent(), "untagged moves are untouched");
    }

    @Test
    void breakingTheChargingPartCancelsTheChargeAndHalvesTheBlow() {
        EnemyDef def = brute(0, Intent.charge().by("horns"), Intent.attack(30).by("horns"));
        Combat c = fight(def, SLASH);
        c.play(0, Aim.onPart("horns"));
        assertEquals(Intent.Kind.STAGGER, c.getEnemy().getIntent().kind());

        c.drainEvents();
        c.endTurn();
        assertTrue(c.drainEvents().contains(new EnemyStaggered("horns")));
        Intent blow = c.getEnemy().getIntent();
        assertEquals(Intent.Kind.ATTACK, blow.kind());
        assertEquals(15, blow.amount());
        assertTrue(blow.weakened());
    }

    @Test
    void multiHitAttacksWearOnEveryHit() {
        Combat c = fight(brute(0, Intent.guard(1)), BARRAGE);
        c.play(0, Aim.onPart("arm"));
        assertEquals(12 - 9, c.getEnemy().getDurability("arm"), "3 hits of 3");
        assertEquals(3, eventsOf(c, PartDamaged.class).size());
    }

    @Test
    void previewWearMatchesWhatAPlayWouldDo() {
        Combat c = fight(brute(0, Intent.guard(1)), SLASH, BARRAGE);
        assertEquals(9, c.previewPartWear(0, Aim.onPart("arm")));
        assertEquals(0, c.previewPartWear(0, new Aim(-1, -1, true, "arm")), "weak point hits don't wear");
        assertEquals(0, c.previewPartWear(0, Aim.NONE));
        assertEquals(9, c.previewPartWear(1, Aim.onPart("arm")));
        assertEquals(0, c.previewPartWear(2, Aim.onPart("arm")), "a Guard is not an attack");
        c.play(0, Aim.onPart("horns"));
        assertEquals(0, c.previewPartWear(0, Aim.onPart("horns")), "already broken");
    }

    @Test
    void weakenedForms() {
        assertEquals(new Intent(Intent.Kind.ATTACK, 2, 3, "arm", true), Intent.attack(5, 3).by("arm").weakenedForm());
        assertEquals(1, Intent.attack(1).weakenedForm().amount(), "never below 1");
        assertEquals(Intent.Kind.STAGGER, Intent.guard(9).weakenedForm().kind());
        assertEquals(0, Intent.charge().weakenedForm().totalDamage());
    }

    @Test
    void breakValueCountsWhatBreakingAPartTakesAway() {
        Enemy e = fight(GUARDS_FIRST).getEnemy();
        assertEquals(10, e.breakValue("shield"), "the block it would stop");
        assertEquals(6, e.breakValue("arm"), "12 down to 6");
        assertEquals(15, e.breakValue("horns"), "the charged blow, 30 down to 15");
    }

    @Test
    void enemyDefsRejectBadParts() {
        assertThrows(IllegalArgumentException.class,
                () -> new EnemyDef("X", 10, 0, List.of(Intent.attack(1).by("tail")), null, PARTS));
        assertThrows(IllegalArgumentException.class, () -> new EnemyDef("X", 10, 0, List.of(Intent.attack(1)), null,
                List.of(new Part("a", "A", 5), new Part("a", "B", 5))));
        assertThrows(IllegalArgumentException.class, () -> new Part("a", "A", 0));
        assertThrows(IllegalArgumentException.class, () -> new Part("a", "A", 5, -1));
    }

    @Test
    void theAutopilotBreaksAPartWhenThatIsWorthMore() {
        Combat breakable = fight(brute(0, Intent.charge().by("horns"), Intent.attack(30).by("horns")), SLASH);
        assertEquals(Aim.onPart("horns"), Autopilot.bestAim(breakable, 0));

        EnemyDef tough = new EnemyDef("Brute", 200, 0,
                List.of(Intent.charge().by("horns"), Intent.attack(30).by("horns")), null,
                List.of(new Part("horns", "Horns", 100)));
        assertTrue(Autopilot.bestAim(fight(tough, SLASH), 0).weakPoint());
    }
}
