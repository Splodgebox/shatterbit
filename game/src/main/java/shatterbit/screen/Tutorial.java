package shatterbit.screen;

import bitgrid.screen.ScreenHost;
import shatterbit.game.CombatEvent;
import shatterbit.game.CombatEvent.*;
import java.util.EnumSet;
import java.util.Set;

public final class Tutorial {
    public static final long SEED = 4;
    private static final String SEEN_KEY = "tutorial.seen";

    public static boolean seen(ScreenHost host) {
        return host.prefs().getBoolean(SEEN_KEY, false);
    }

    public static void markSeen(ScreenHost host) {
        host.prefs().putBoolean(SEEN_KEY, true);
    }

    public enum Step {
        WELCOME(true, "THIS IS A FIGHT",
                "WIN BY BRINGING THE ENEMY HP TO 0 BEFORE IT DOES THE SAME TO YOU. YOUR HP IS TOP LEFT. ITS HP IS BESIDE IT."),
        INTENT(true, "READ ITS NEXT MOVE",
                "THE ENEMY ALWAYS SHOWS WHAT IT WILL DO ON ITS TURN, JUST ABOVE THIS BOX. BLOCK WHEN IT IS ABOUT TO ATTACK. HIT HARD WHEN IT IS NOT."),
        ATTACK(false, "PLAY AN ATTACK",
                "DRAG A RED CARD ONTO THE ENEMY. EACH CARD COSTS ENERGY, THE BIG NUMBER IN ITS CORNER. YOU GET 3 ENERGY EVERY TURN."),
        WEAK_POINT(false, "HIT THE WEAK POINT",
                "THE GLOWING PINK BITS IN ITS CHEST ARE ITS WEAK POINT. ATTACKS DROPPED THERE DEAL 50% MORE DAMAGE."),
        GUARD(false, "BLOCK",
                "DRAG A BLUE GUARD CARD UP OUT OF YOUR HAND. BLOCK SOAKS UP DAMAGE UNTIL YOUR NEXT TURN."),
        END_TURN(false, "END YOUR TURN",
                "PRESS END TURN WHEN YOU ARE DONE. THE ENEMY MAKES ITS MOVE, THEN YOU DRAW A NEW HAND WITH FULL ENERGY."),
        BREAK(false, "BREAK A PART",
                "ITS ARMS ARE PARTS. ATTACKS ON A GLOWING ARM WEAR IT DOWN. ONCE BROKEN, THAT ARM HITS FOR HALF AND ITS SPECIAL MOVES FAIL. THE LEFT ARM IS WEAKER."),
        FINISH(false, "FINISH IT",
                "THAT IS EVERYTHING. NOW DEFEAT THE SENTINEL. A REAL RUN IS FIVE FIGHTS, AND AFTER EACH WIN YOU ADD A NEW CARD TO YOUR DECK.");

        public final boolean waitsForEnter;
        public final String title;
        public final String text;

        Step(boolean waitsForEnter, String title, String text) {
            this.waitsForEnter = waitsForEnter;
            this.title = title;
            this.text = text;
        }
    }

    private final Set<Step> done = EnumSet.noneOf(Step.class);
    private boolean won;

    public Step current() {
        for (Step s : Step.values()) if (!done.contains(s)) return s;
        return null;
    }

    public int number(Step step) {
        return step.ordinal() + 1;
    }

    public int total() {
        return Step.values().length;
    }

    public boolean waitingForEnter() {
        Step s = current();
        return s != null && s.waitsForEnter;
    }

    public void acknowledge() {
        if (waitingForEnter()) done.add(current());
    }

    public boolean isWon() {
        return won;
    }

    public boolean on(CombatEvent event) {
        Step before = current();
        switch (event) {
            case EnemyHit hit -> {
                done.add(Step.ATTACK);
                if (hit.weakPoint()) done.add(Step.WEAK_POINT);
            }
            case PlayerBlocked b -> done.add(Step.GUARD);
            case TurnStarted t -> {
                if (t.turn() >= 2) done.add(Step.END_TURN);
            }
            case PartBroken b -> done.add(Step.BREAK);
            case CombatEnded end -> {
                if (end.won()) {
                    won = true;
                    done.addAll(EnumSet.allOf(Step.class));
                }
            }
            default -> { }
        }
        return current() != before;
    }
}
