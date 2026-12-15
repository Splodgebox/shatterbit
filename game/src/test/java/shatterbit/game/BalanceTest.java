package shatterbit.game;

import org.junit.jupiter.api.Test;
import shatterbit.game.Encounters;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class BalanceTest {
    private static final int RUNS = 400;

    private static final class EnemyStats {
        int fights, wins, hpLost, turns, partsBroken;
    }

    @Test
    void autopilotRunsAreWinnableButNotTrivial() throws IOException {
        int won = 0;
        int[] endedAt = new int[Encounters.SHAPE.size()];
        int hpLeftOnWins = 0;
        Map<String, EnemyStats> byEnemy = new LinkedHashMap<>();

        for (long seed = 0; seed < RUNS; seed++) {
            Run run = Run.start(seed * 7919 + 1);
            while (!run.isOver()) {
                if (run.getPhase() == Run.Phase.REWARD) {
                    run.pickReward(Autopilot.chooseReward(run.getOffer()));
                    continue;
                }
                int hpBefore = run.getHp();
                Combat combat = run.startFight();
                Autopilot.finish(combat);
                EnemyStats s = byEnemy.computeIfAbsent(combat.getEnemy().getName(), k -> new EnemyStats());
                s.fights++;
                s.turns += combat.getTurn();
                s.hpLost += hpBefore - combat.getPlayer().getHp();
                s.partsBroken += combat.getPartsBroken();
                if (combat.getPhase() == Combat.Phase.WON) s.wins++;
                run.finishFight(combat);
            }
            if (run.getPhase() == Run.Phase.WON) {
                won++;
                hpLeftOnWins += run.getHp();
            } else {
                endedAt[run.getFloor()]++;
            }
        }

        double winRate = won / (double) RUNS;
        StringBuilder r = new StringBuilder();
        r.append(String.format("Autopilot balance report: %d runs%n%n", RUNS));
        r.append(String.format("Runs won: %d (%.0f%%)%n", won, winRate * 100));
        if (won > 0) r.append(String.format("Average HP left after a won run: %.1f / %d%n", hpLeftOnWins / (double) won, Rules.DEFAULT.playerHp()));
        r.append(String.format("%nRuns lost, by fight:%n"));
        for (int i = 0; i < endedAt.length; i++) {
            r.append(String.format("  fight %d (%s): %d%n", i + 1, Encounters.SHAPE.get(i), endedAt[i]));
        }
        r.append(String.format("%n%-18s %7s %7s %10s %10s %8s%n", "Enemy", "fights", "won", "HP lost", "turns", "breaks"));
        for (Map.Entry<String, EnemyStats> e : byEnemy.entrySet()) {
            EnemyStats s = e.getValue();
            r.append(String.format("%-18s %7d %6.0f%% %10.1f %10.1f %8.1f%n", e.getKey(), s.fights,
                    100.0 * s.wins / s.fights, s.hpLost / (double) s.fights, s.turns / (double) s.fights,
                    s.partsBroken / (double) s.fights));
        }
        Path out = Path.of("build", "reports", "balance.txt");
        Files.createDirectories(out.getParent());
        Files.writeString(out, r.toString());

        assertTrue(winRate > 0.15, "runs are nearly unwinnable:\n" + r);
        assertTrue(winRate < 0.90, "runs are too easy:\n" + r);
    }
}
