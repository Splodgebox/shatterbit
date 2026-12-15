package shatterbit.screen;

import shatterbit.game.CombatEvent;
import shatterbit.game.CombatEvent.*;
import java.util.ArrayList;
import java.util.List;

public final class CombatLog {
    private static final int MAX_LINES = 200;
    private final List<String> lines = new ArrayList<>();

    public void add(String line) {
        lines.add(line.toUpperCase());
        if (lines.size() > MAX_LINES) lines.remove(0);
    }

    public void addAll(List<CombatEvent> events, String enemyName) {
        for (CombatEvent e : events) {
            String line = describe(e, enemyName);
            if (line != null) add(line);
        }
    }

    public List<String> last(int n) {
        return List.copyOf(lines.subList(Math.max(0, lines.size() - n), lines.size()));
    }

    static String describe(CombatEvent e, String enemy) {
        return switch (e) {
            case TurnStarted t -> "-- TURN " + t.turn() + " --";
            case EnemyTurnStarted t -> null;
            case CardPlayed p -> "YOU PLAY " + p.card().name();
            case EnemyHit h -> "HIT FOR " + h.damage()
                    + (h.blocked() > 0 ? " (" + h.blocked() + " BLOCKED)" : "")
                    + (h.weakPoint() ? " WEAK POINT" : "");
            case PlayerHit h -> enemy + " HITS YOU FOR " + h.damage()
                    + (h.blocked() > 0 ? " (" + h.blocked() + " BLOCKED)" : "");
            case PlayerBlocked b -> "YOU GAIN " + b.amount() + " BLOCK";
            case EnemyBlocked b -> enemy + " GAINS " + b.amount() + " BLOCK";
            case EnemyCharged c -> enemy + " IS CHARGING";
            case PartDamaged d -> d.partId().toUpperCase() + " WORN BY " + d.wear() + ", " + d.remaining() + " LEFT";
            case PartBroken b -> b.name().toUpperCase() + " BREAKS";
            case EnemyStaggered s -> enemy + " STAGGERS";
            case PartRegrown g -> g.name().toUpperCase() + " RE-FORMS";
            case EnemyPhaseChanged p -> p.announcement().toUpperCase();
            case Exposed x -> "WEAK POINT EXPOSED";
            case EnergyGained g -> "YOU GAIN " + g.amount() + " ENERGY";
            case PlayerHealed h -> "YOU HEAL " + h.amount();
            case CardExhausted x -> x.card().name() + " IS EXHAUSTED";
            case JunkAdded j -> j.count() + " " + j.card().name() + " ADDED TO DISCARD";
            case CardsDrawn d -> null;
            case CombatEnded end -> end.won() ? enemy + " DESTROYED" : "YOU FALL";
        };
    }
}
