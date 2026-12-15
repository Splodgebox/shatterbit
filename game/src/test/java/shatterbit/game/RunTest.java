package shatterbit.game;

import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class RunTest {
    private static final EnemyDef FRAIL = new EnemyDef("Frail", 5, 0, List.of(Intent.attack(1)));
    private static final EnemyDef HITTER = new EnemyDef("Hitter", 13, 0, List.of(Intent.attack(20)));
    private static final EnemyDef KILLER = new EnemyDef("Killer", 100, 0, List.of(Intent.attack(100)));

    private static final int HEAL = Math.round(50 * Run.HEAL_SHARE);

    private static final List<Card> SLASHES = Collections.nCopies(10, Cards.SLASH);

    private static Run run(EnemyDef... fights) {
        return new Run(SLASHES, List.of(fights), Rules.DEFAULT, new Random(3), 3);
    }

    private static Combat playOut(Run run) {
        Combat c = run.startFight();
        while (!c.isOver()) {
            if (c.canPlay(0) == Combat.PlayResult.OK) c.play(0, Aim.NONE);
            else c.endTurn();
        }
        run.finishFight(c);
        return c;
    }

    @Test
    void winningAFightOffersARewardAndHeals() {
        Run r = run(HITTER, FRAIL);
        Combat c = r.startFight();
        c.endTurn();
        for (int i = 0; i < 3; i++) c.play(0, Aim.NONE);
        assertTrue(c.isOver());
        r.finishFight(c);

        assertEquals(Run.Phase.REWARD, r.getPhase());
        assertEquals(30 + HEAL, r.getHp(), "heals a share of max HP");
        assertEquals(HEAL, r.getHpHealed());
        assertEquals(3, r.getOffer().size());
        assertEquals(1, r.getFightsWon());
    }

    @Test
    void hpCarriesIntoTheNextFight() {
        Run r = run(HITTER, FRAIL);
        Combat c = r.startFight();
        c.endTurn();
        for (int i = 0; i < 3; i++) c.play(0, Aim.NONE);
        r.finishFight(c);
        r.skipReward();

        assertEquals(1, r.getFloor());
        assertEquals(30 + HEAL, r.startFight().getPlayer().getHp());
        assertEquals(50, r.startFight().getPlayer().getMaxHp());
    }

    @Test
    void healingStopsAtMaxHp() {
        Run r = run(FRAIL, FRAIL);
        playOut(r);
        assertEquals(50, r.getHp());
        assertEquals(0, r.getHpHealed());
    }

    @Test
    void pickingARewardAddsItToTheDeck() {
        Run r = run(FRAIL, FRAIL);
        playOut(r);
        Card picked = r.getOffer().get(1);
        r.pickReward(1);
        assertEquals(11, r.getDeck().size());
        assertTrue(r.getDeck().contains(picked));
        assertEquals(Run.Phase.FIGHT, r.getPhase());
        assertTrue(r.getOffer().isEmpty());
    }

    @Test
    void skippingKeepsTheDeck() {
        Run r = run(FRAIL, FRAIL);
        playOut(r);
        r.skipReward();
        assertEquals(10, r.getDeck().size());
    }

    @Test
    void winningTheLastFightWinsTheRun() {
        Run r = run(FRAIL, FRAIL);
        playOut(r);
        r.skipReward();
        assertTrue(r.isLastFight());
        playOut(r);
        assertEquals(Run.Phase.WON, r.getPhase());
        assertTrue(r.isOver());
        assertEquals(2, r.getFightsWon());
        assertTrue(r.getOffer().isEmpty(), "no reward after the boss");
    }

    @Test
    void losingAFightEndsTheRun() {
        Run r = run(KILLER, FRAIL);
        playOut(r);
        assertEquals(Run.Phase.LOST, r.getPhase());
        assertEquals(0, r.getHp());
        assertEquals(0, r.getFightsWon());
        assertThrows(IllegalStateException.class, r::startFight);
    }

    @Test
    void stepsMustComeInOrder() {
        Run r = run(FRAIL, FRAIL);
        assertThrows(IllegalStateException.class, r::skipReward);
        Combat c = r.startFight();
        assertSame(c, r.startFight(), "asking again returns the same fight");
        assertThrows(IllegalStateException.class, () -> r.finishFight(c), "not over yet");
        c.play(0, Aim.NONE);
        r.finishFight(c);
        assertThrows(IllegalStateException.class, r::startFight, "reward first");
        assertThrows(IndexOutOfBoundsException.class, () -> r.pickReward(3));
    }

    @Test
    void statsAddUpAcrossFights() {
        Run r = run(FRAIL, FRAIL);
        playOut(r);
        r.skipReward();
        playOut(r);
        assertEquals(10, r.getDamageDealt());
        assertEquals(2, r.getCardsPlayed());
        assertEquals(2, r.getTurns());
    }

    @Test
    void aSeededRunHasTheStandardShape() {
        Run a = Run.start(5), b = Run.start(5);
        assertEquals(Encounters.SHAPE.size(), a.getFights().size());
        assertEquals(a.getFights(), b.getFights());
        assertEquals(10, a.getDeck().size());
        assertEquals(Encounters.Kind.BOSS, a.kindAt(4));
    }

    @Test
    void rewardsAreThreeDifferentRewardCards() {
        Random rng = new Random(9);
        for (int i = 0; i < 200; i++) {
            List<Card> offer = Rewards.draft(Cards.REWARD_POOL, 3, rng);
            assertEquals(3, offer.size());
            assertEquals(3, new HashSet<>(offer).size());
            assertTrue(offer.stream().allMatch(c -> c.rarity() != null));
        }
        assertTrue(Rewards.draft(List.of(Cards.STATIC, Cards.SLASH), 3, rng).isEmpty(), "no rarity, never offered");
    }

    @Test
    void commonsAreOfferedMostOften() {
        Random rng = new Random(1);
        int[] counts = new int[Rarity.values().length];
        for (int i = 0; i < 10_000; i++) counts[Rewards.rollRarity(rng).ordinal()]++;
        assertTrue(counts[0] > counts[1] && counts[1] > counts[2]);
        assertEquals(0.10, counts[2] / 10_000.0, 0.02);
    }

    @Test
    void autopilotStopsAfterTheAskedFights() {
        Run r = run(FRAIL, FRAIL, FRAIL);
        Autopilot.playFights(r, 1);
        assertEquals(Run.Phase.REWARD, r.getPhase(), "leaves the reward for the screen");
        assertEquals(0, r.getFloor());
        Autopilot.playFights(r, 5);
        assertEquals(Run.Phase.WON, r.getPhase());
        assertEquals(10 + 2, r.getDeck().size(), "took the first reward twice");
    }

    @Test
    void wholeRunsAlwaysFinish() {
        for (long seed = 0; seed < 40; seed++) {
            Run r = Run.start(seed);
            int steps = 0;
            while (!r.isOver()) {
                if (r.getPhase() == Run.Phase.REWARD) {
                    r.pickReward(0);
                    continue;
                }
                Combat c = r.startFight();
                while (!c.isOver()) {
                    assertTrue(++steps < 100_000, "seed " + seed + " never finished");
                    int playable = -1;
                    for (int i = 0; i < c.getHand().size() && playable < 0; i++) {
                        if (c.canPlay(i) == Combat.PlayResult.OK) playable = i;
                    }
                    if (playable >= 0) c.play(playable, Aim.at(0, 0, true));
                    else c.endTurn();
                }
                r.finishFight(c);
            }
            assertEquals(r.getPhase() == Run.Phase.WON ? 5 : r.getFightsWon(), r.getFightsWon());
        }
    }
}
