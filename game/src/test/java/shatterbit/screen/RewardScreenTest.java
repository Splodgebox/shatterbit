package shatterbit.screen;

import shatterbit.game.Autopilot;
import shatterbit.game.Run;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RewardScreenTest {
    private static Run afterElite() {
        for (long seed = 1; seed < 500; seed++) {
            Run run = Run.start(seed);
            Autopilot.playFights(run, 4);
            if (run.getPhase() == Run.Phase.REWARD && run.getFloor() == 3) return run;
        }
        throw new AssertionError("no seed reached the elite reward");
    }

    @Test
    void nextLineNamesTheBossAfterTheElite() {
        assertEquals("NEXT  BOSS  CORRUPTED KNIGHT", RewardScreen.nextFightLine(afterElite()));
    }

    @Test
    void noNextLineOnceTheRunHasMovedToTheLastFight() {
        Run run = afterElite();
        run.skipReward();
        assertNull(RewardScreen.nextFightLine(run));
    }
}
