package shatterbit.screen;

import shatterbit.game.Aim;
import shatterbit.game.CombatEvent.*;
import bitgrid.scene.DamagePattern;
import shatterbit.ui.CardView;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CombatLogTest {
    @Test
    void describesHitsWithBlockAndWeakPoint() {
        assertEquals("HIT FOR 8 (3 BLOCKED) WEAK POINT",
                CombatLog.describe(new EnemyHit(DamagePattern.SLASH, Aim.NONE, 8, 3, true), "SENTINEL"));
        assertEquals("SENTINEL HITS YOU FOR 7",
                CombatLog.describe(new PlayerHit(7, 0), "SENTINEL"));
        assertNull(CombatLog.describe(new CardsDrawn(5), "SENTINEL"), "draws are not logged");
    }

    @Test
    void keepsTheMostRecentLines() {
        CombatLog log = new CombatLog();
        for (int i = 0; i < 5; i++) log.add("line " + i);
        assertEquals(List.of("LINE 3", "LINE 4"), log.last(2));
        assertEquals(5, log.last(50).size());
    }

    @Test
    void cardTextWrapsOnWords() {
        assertEquals(List.of("DRAW 1. YOUR NEXT WEAK POINT", "HIT DEALS DOUBLE."),
                CardView.wrap("DRAW 1. YOUR NEXT WEAK POINT HIT DEALS DOUBLE.", 28));
        assertEquals(List.of("GAIN 5 BLOCK."), CardView.wrap("GAIN 5 BLOCK.", 28));
    }
}
