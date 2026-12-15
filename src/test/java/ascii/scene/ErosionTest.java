package ascii.scene;

import ascii.content.ContentGrid;
import ascii.content.Material;
import ascii.content.MaskLoader;
import ascii.game.DamagePattern;
import ascii.scene.Erosion.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ErosionTest {
    private static ContentGrid filled(int cols, int rows, Material m) {
        return ContentGrid.filled(cols, rows, m);
    }

    private static int count(Erosion e, ContentGrid g, State state) {
        int n = 0;
        for (int r = 0; r < g.getRows(); r++) {
            for (int c = 0; c < g.getCols(); c++) if (e.state(c, r) == state) n++;
        }
        return n;
    }

    @Test
    void erodeWithinOnlyTouchesTheGivenCellsAndCountsTowardTheTotal() {
        ContentGrid g = filled(20, 20, Material.FRAME);
        Erosion e = new Erosion(g, 1);
        java.util.List<ascii.content.Cell> left = g.getCells().stream().filter(c -> c.col() < 5).toList();
        assertEquals(50, e.erodeWithin(left, 0.5f, DamagePattern.SLASH, 2, 10));
        for (ascii.content.Cell c : e.lastChanged()) assertTrue(c.col() < 5);
        assertEquals(50 / 400f, e.damagedFraction(), 1e-6);
        assertEquals(50, e.erodeWithin(left, 1f, DamagePattern.NONE, -1, -1), "the rest, from a random cell");
        assertEquals(0, e.erodeWithin(left, 1f, DamagePattern.NONE, 2, 10), "nothing left to take");
        assertEquals(0, e.erodeTo(0.25f, DamagePattern.NONE, 10, 10), "the part already took a quarter");
    }

    @Test
    void erodesTheRequestedShare() {
        ContentGrid g = filled(20, 20, Material.FRAME);
        Erosion e = new Erosion(g, 1);
        assertEquals(100, e.erodeTo(0.25f, DamagePattern.SLASH, 10, 10));
        assertEquals(100, count(e, g, State.DESTROYED));
        assertEquals(0.25f, e.damagedFraction(), 1e-6);

        assertEquals(0, e.erodeTo(0.2f, DamagePattern.SLASH, 10, 10), "never heals");
    }

    @Test
    void armourCracksBeforeItBreaks() {
        ContentGrid g = filled(10, 10, Material.SHELL);
        Erosion e = new Erosion(g, 1);
        e.erodeTo(0.25f, DamagePattern.NONE, 5, 5);

        assertEquals(50, count(e, g, State.CRACKED));
        assertEquals(0, count(e, g, State.DESTROYED), "one unit per cell per hit");
    }

    @Test
    void secondHitBreaksCrackedArmour() {
        ContentGrid g = filled(10, 10, Material.SHELL);
        Erosion e = new Erosion(g, 1);
        e.erodeTo(0.5f, DamagePattern.NONE, 5, 5);
        assertEquals(100, count(e, g, State.CRACKED));
        e.erodeTo(0.6f, DamagePattern.NONE, 5, 5);
        assertEquals(20, count(e, g, State.DESTROYED));
    }

    @Test
    void pierceCarvesANarrowColumn() {
        ContentGrid g = filled(40, 40, Material.FRAME);
        Erosion e = new Erosion(g, 3);
        e.erodeTo(80 / 1600f, DamagePattern.PIERCE, 20, 20);

        int maxColDistance = 0;
        for (int r = 0; r < 40; r++) {
            for (int c = 0; c < 40; c++) {
                if (e.state(c, r) == State.DESTROYED) maxColDistance = Math.max(maxColDistance, Math.abs(c - 20));
            }
        }
        assertTrue(maxColDistance <= 3, "pierce stayed within 3 columns, got " + maxColDistance);
    }

    @Test
    void slashFollowsTheDiagonal() {
        ContentGrid g = filled(40, 40, Material.FRAME);
        Erosion e = new Erosion(g, 3);
        e.erodeTo(60 / 1600f, DamagePattern.SLASH, 20, 20);

        int onBand = 0, offBand = 0;
        for (int r = 0; r < 40; r++) {
            for (int c = 0; c < 40; c++) {
                if (e.state(c, r) != State.DESTROYED) continue;
                int dc = c - 20, dr = r - 20;
                if (Math.abs(dc) < 3 && Math.abs(dr) < 3) continue;
                if (Integer.signum(dc) == -Integer.signum(dr)) onBand++; else offBand++;
            }
        }
        assertTrue(onBand > offBand * 3, "on band " + onBand + ", off band " + offBand);
    }

    @Test
    void fullErosionDestroysEverythingAndResetRestores() {
        ContentGrid g = filled(8, 8, Material.SHELL);
        Erosion e = new Erosion(g, 1);
        e.erodeTo(1f, DamagePattern.SLASH, 0, 0);
        assertEquals(64, count(e, g, State.DESTROYED));
        assertFalse(e.isLive(3, 3));

        e.reset();
        assertEquals(64, count(e, g, State.INTACT));
        assertEquals(0f, e.damagedFraction());
    }

    @Test
    void aimOffTheContentPicksALiveCell() {
        ContentGrid g = filled(10, 10, Material.FRAME);
        Erosion e = new Erosion(g, 1);
        assertEquals(10, e.erodeTo(0.1f, DamagePattern.SLASH, -1, -1));
    }

    @Test
    void weakPointSurvivesUntilDeath() {
        ContentGrid sentinel = MaskLoader.load("masks/sentinel.txt");
        Erosion e = new Erosion(sentinel, 1);
        int[] core = null;
        for (int r = 0; r < sentinel.getRows() && core == null; r++) {
            for (int c = 0; c < sentinel.getCols(); c++) {
                if (e.isLiveWeakPoint(c, r)) { core = new int[]{c, r}; break; }
            }
        }
        assertNotNull(core);

        e.erodeTo(0.9f, DamagePattern.SLASH, core[0], core[1]);
        assertTrue(e.isLiveWeakPoint(core[0], core[1]), "core still a target at 90% damage");

        e.erodeTo(1f, DamagePattern.SLASH, core[0], core[1]);
        assertFalse(e.isLive(core[0], core[1]), "everything goes when the enemy dies");
    }

    @Test
    void sentinelCoreIsTheWeakPoint() {
        ContentGrid sentinel = MaskLoader.load("masks/sentinel.txt");
        Erosion e = new Erosion(sentinel, 1);
        int weak = 0;
        for (int r = 0; r < sentinel.getRows(); r++) {
            for (int c = 0; c < sentinel.getCols(); c++) if (e.isLiveWeakPoint(c, r)) weak++;
        }
        assertTrue(weak > 20, "the core should be a decent target, got " + weak + " cells");
        assertFalse(e.isLiveWeakPoint(0, 0));
        assertEquals(State.EMPTY, e.state(0, 0));
    }
}
