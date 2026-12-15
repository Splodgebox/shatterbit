package shatterbit.content;

import bitgrid.content.ContentGrid;
import bitgrid.scene.Erosion;
import bitgrid.scene.Erosion.State;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SentinelMaskTest {
    @Test
    void sentinelCoreIsTheWeakPoint() {
        ContentGrid sentinel = Masks.get("sentinel.txt");
        Erosion e = new Erosion(sentinel, 1);
        int weak = 0;
        for (int r = 0; r < sentinel.getRows(); r++) {
            for (int c = 0; c < sentinel.getCols(); c++) if (e.isLiveWeakPoint(c, r)) weak++;
        }
        assertTrue(weak > 20, "the core should be a decent target, got " + weak + " cells");
        assertFalse(e.isLiveWeakPoint(0, 0));
        assertEquals(State.EMPTY, e.state(0, 0));
    }

    @Test
    void everyMaterialHasAPaletteName() {
        assertTrue(Materials.PALETTE.containsKey("BACKGROUND"));
        assertSame(Materials.SHELL, Materials.PALETTE.get("SHELL"));
        assertEquals(50, Materials.PALETTE.size());
    }
}
