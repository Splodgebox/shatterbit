package shatterbit.game;

import lombok.experimental.UtilityClass;
import java.util.List;

@UtilityClass
public class Autopilot {
    private static final Aim WEAK_POINT = new Aim(-1, -1, true);

    public static void step(Combat combat) {
        if (combat.isOver()) return;
        if (combat.getPhase() == Combat.Phase.ENEMY_TURN) {
            combat.enemyAct();
            combat.beginPlayerTurn();
            return;
        }
        int pick = choose(combat);
        if (pick < 0) {
            combat.endTurn();
            return;
        }
        Card card = combat.getHand().get(pick);
        combat.play(pick, card.targeting() == Targeting.ENEMY ? bestAim(combat, pick) : Aim.NONE);
    }

    static int choose(Combat combat) {
        List<Card> hand = combat.getHand();
        Player player = combat.getPlayer();
        int incoming = combat.getEnemy().getIntent().totalDamage();

        int best = -1;
        int bestScore = 0;
        for (int i = 0; i < hand.size(); i++) {
            if (combat.canPlay(i) != Combat.PlayResult.OK) continue;
            Card c = hand.get(i);
            int score;
            if (c.cost() == 0 && !c.isAttack() && c.block() == 0 && (c.exposes() || c.energy() > 0 || c.draw() > 0)) {
                score = 1000;
            } else if (c.block() > 0 && !c.isAttack() && player.getBlock() < incoming) {
                score = 800 + c.block();
            } else if (c.draw() > 0 && !c.isAttack()) {
                score = 700;
            } else if (c.isAttack()) {
                score = 300 + (int) (aimValue(combat, i, bestAim(combat, i)) * 10) / Math.max(1, c.cost());
            } else if (c.heal() > 0) {
                score = player.getMaxHp() - player.getHp() >= c.heal() ? 200 : 0;
            } else if (c.block() > 0) {
                score = 100 + c.block();
            } else {
                score = 50;
            }
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    public static Aim bestAim(Combat combat, int handIndex) {
        Aim best = WEAK_POINT;
        double bestValue = aimValue(combat, handIndex, WEAK_POINT);
        for (Part p : combat.getEnemy().getParts()) {
            Aim aim = Aim.onPart(p.id());
            double value = aimValue(combat, handIndex, aim);
            if (value > bestValue) {
                bestValue = value;
                best = aim;
            }
        }
        return best;
    }

    private static double aimValue(Combat combat, int handIndex, Aim aim) {
        double damage = combat.previewDamage(handIndex, aim);
        if (aim.part() == null) return damage;
        Enemy enemy = combat.getEnemy();
        int left = enemy.getDurability(aim.part());
        if (left <= 0) return damage;
        int wear = combat.previewPartWear(handIndex, aim);
        double worth = enemy.breakValue(aim.part());
        return damage + (wear >= left ? worth : 0.5 * worth * wear / left);
    }

    public static void finish(Combat combat) {
        for (int guard = 0; !combat.isOver(); guard++) {
            if (guard > 100_000) throw new IllegalStateException("fight never ended");
            step(combat);
        }
    }

    public static int chooseReward(List<Card> offer) {
        int best = 0;
        for (int i = 1; i < offer.size(); i++) {
            if (offer.get(i).rarity().ordinal() > offer.get(best).rarity().ordinal()) best = i;
        }
        return best;
    }

    public static void playFights(Run run, int fights) {
        for (int played = 0; played < fights && !run.isOver(); ) {
            if (run.getPhase() == Run.Phase.REWARD) {
                run.pickReward(chooseReward(run.getOffer()));
                continue;
            }
            Combat combat = run.startFight();
            finish(combat);
            run.finishFight(combat);
            played++;
        }
    }
}
