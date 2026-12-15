package ascii.game;

import ascii.content.Cell;
import ascii.content.ContentGrid;
import ascii.content.MaskLoader;
import ascii.game.CombatEvent.PlayerHit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class EnemiesTest {
    private static Combat fight(EnemyDef enemy, Card... firstCards) {
        List<Card> deck = new ArrayList<>(List.of(firstCards));
        while (deck.size() < 10) deck.add(Cards.SLASH);
        return new Combat(deck, enemy, Rules.DEFAULT, new Random(1), false);
    }

    @Test
    void multiHitAttacksHitSeveralTimesAndBlockSoaksEachInTurn() {
        Combat c = fight(new EnemyDef("Flurry", 50, 0, List.of(Intent.attack(3, 4))), Cards.GUARD);
        c.play(0, Aim.NONE);
        c.drainEvents();
        c.endTurn();
        List<PlayerHit> hits = c.drainEvents().stream()
                .filter(e -> e instanceof PlayerHit).map(e -> (PlayerHit) e).toList();
        assertEquals(List.of(new PlayerHit(3, 3), new PlayerHit(3, 2), new PlayerHit(3, 0), new PlayerHit(3, 0)), hits);
        assertEquals(50 - 7, c.getPlayer().getHp());
        assertEquals(7, c.getDamageTaken());
        assertEquals(5, c.getDamageBlocked());
    }

    @Test
    void multiHitStopsWhenThePlayerDies() {
        Rules frail = new Rules(5, 3, 5);
        Combat c = new Combat(List.of(Cards.SLASH), new EnemyDef("Flurry", 50, 0, List.of(Intent.attack(3, 4))),
                frail, new Random(1), false);
        c.drainEvents();
        c.endTurn();
        assertEquals(2, c.drainEvents().stream().filter(e -> e instanceof PlayerHit).count());
        assertEquals(Combat.Phase.LOST, c.getPhase());
    }

    @Test
    void intentLabels() {
        assertEquals("ATTACK 3X2", Intent.attack(3, 2).label());
        assertEquals("ATTACK 7", Intent.attack(7).label());
        assertEquals("GUARD 6", Intent.guard(6).label());
        assertEquals("CHARGING", Intent.charge().label());
        assertEquals(8, Intent.attack(2, 4).totalDamage());
        assertThrows(IllegalArgumentException.class, () -> Intent.attack(3, 0));
    }

    @Test
    void wardenArmourBluntsSlashButNotPierce() {
        Combat c = fight(EnemyDef.WARDEN, Cards.SLASH, Cards.PIERCE);
        c.play(0, Aim.NONE);
        assertEquals(3, EnemyDef.WARDEN.maxHp() - c.getEnemy().getHp(), "6 - 3 armour");
        c.play(0, Aim.NONE);
        assertEquals(7, EnemyDef.WARDEN.maxHp() - c.getEnemy().getHp(), "Pierce adds its full 4");
    }

    @Test
    void everyEnemyMaskLoadsWithAWeakPoint() {
        for (String mask : List.of("sentinel.txt", "wisp.txt", "warden.txt", "knight.txt")) {
            ContentGrid grid = MaskLoader.load("masks/" + mask);
            long weak = grid.getCells().stream().filter(c -> c.material().isWeakPoint()).count();
            assertTrue(weak > 0, mask + " has no weak point");
            assertTrue(grid.getRows() <= 70, mask + " is too tall for the arena");
        }
    }

    @Test
    void theWispHasTheBiggestWeakPointAndTheWardenTheSmallest() {
        assertTrue(weakCells("wisp.txt") > weakCells("sentinel.txt"));
        assertTrue(weakCells("warden.txt") < weakCells("sentinel.txt"));
    }

    private static long weakCells(String mask) {
        return MaskLoader.load("masks/" + mask).getCells().stream().map(Cell::material).filter(m -> m.isWeakPoint()).count();
    }

    private static final EnemyDef TWO_PHASE = new EnemyDef("Boss", 20, 2,
            List.of(Intent.guard(5), Intent.attack(1)),
            new EnemyDef.PhaseTwo(0, List.of(Intent.attack(9), Intent.charge()), "It changes"));

    @Test
    void bossEntersPhaseTwoAtHalfHp() {
        Combat c = fight(TWO_PHASE, Cards.SLASH, Cards.SLASH);
        c.drainEvents();
        c.play(0, Aim.NONE);
        assertEquals(1, c.getEnemy().getPhase());
        c.play(0, Aim.NONE);
        assertEquals(1, c.getEnemy().getPhase());
        c.play(0, Aim.NONE);
        assertEquals(2, c.getEnemy().getPhase());
        assertEquals(0, c.getEnemy().getArmour());
        assertEquals(Intent.attack(9), c.getEnemy().getIntent(), "the new pattern starts from its first move");
        assertTrue(c.drainEvents().contains(new CombatEvent.EnemyPhaseChanged(2, "It changes")));
    }

    @Test
    void phaseTwoHappensOnlyOnceAndNotOnTheKillingBlow() {
        Combat c = fight(TWO_PHASE, Cards.CLEAVE);
        c.play(0, Aim.NONE);
        assertEquals(2, c.getEnemy().getPhase());
        c.drainEvents();
        c.endTurn();
        c.play(0, Aim.NONE);
        assertTrue(c.drainEvents().stream().noneMatch(e -> e instanceof CombatEvent.EnemyPhaseChanged));

        Combat oneShot = fight(TWO_PHASE, Cards.EXECUTE);
        oneShot.drainEvents();
        oneShot.play(0, Aim.NONE);
        assertTrue(oneShot.isOver());
        assertTrue(oneShot.drainEvents().stream().noneMatch(e -> e instanceof CombatEvent.EnemyPhaseChanged));
    }

    @Test
    void theKnightHasTwoSeparateWeakPoints() {
        ContentGrid grid = MaskLoader.load("masks/knight.txt");
        long heart = grid.getCells().stream().filter(c -> c.material() == ascii.content.Material.KNIGHT_HEART).count();
        long rift = grid.getCells().stream().filter(c -> c.material() == ascii.content.Material.KNIGHT_RIFT).count();
        assertTrue(heart > 10 && rift > 10, "heart " + heart + ", rift " + rift);
        assertNotNull(EnemyDef.KNIGHT.phaseTwo());
        assertEquals(List.of(EnemyDef.KNIGHT), Encounters.BOSS);
    }

    @Test
    void runsMeetEveryNormalEnemyOnceAndTheWarden() {
        for (long seed = 0; seed < 20; seed++) {
            List<EnemyDef> fights = Encounters.roll(new Random(seed));
            assertEquals(new HashSet<>(Encounters.NORMAL), new HashSet<>(fights.subList(0, 3)),
                    "the three normal fights are three different enemies");
            assertEquals(EnemyDef.WARDEN, fights.get(3));
        }
    }
}
