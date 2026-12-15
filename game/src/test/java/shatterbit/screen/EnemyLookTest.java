package shatterbit.screen;

import shatterbit.content.Materials;
import bitgrid.content.Material;
import shatterbit.game.EnemyDef;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnemyLookTest {
    @Test
    void theKnightsWeakPointMovesWithItsPhase() {
        EnemyLook knight = EnemyLook.of(EnemyDef.KNIGHT);
        assertTrue(knight.isActiveWeakPoint(Materials.KNIGHT_HEART, 1));
        assertFalse(knight.isActiveWeakPoint(Materials.KNIGHT_RIFT, 1));
        assertFalse(knight.isActiveWeakPoint(Materials.KNIGHT_HEART, 2));
        assertTrue(knight.isActiveWeakPoint(Materials.KNIGHT_RIFT, 2));
        assertFalse(knight.isActiveWeakPoint(Materials.KNIGHT_PLATE, 1));
    }

    @Test
    void singlePhaseEnemiesAlwaysUseEveryWeakPoint() {
        EnemyLook sentinel = EnemyLook.of(EnemyDef.SENTINEL);
        assertTrue(sentinel.isActiveWeakPoint(Materials.CORE, 1));
        assertTrue(sentinel.isActiveWeakPoint(Materials.CORE, 2));
        assertEquals("wisp.txt", EnemyLook.of(EnemyDef.WISP).mask());
        assertEquals("knight.txt", EnemyLook.of(EnemyDef.KNIGHT).mask());
    }
}
