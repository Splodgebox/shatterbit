package shatterbit.audio;

import shatterbit.game.CombatEvent;
import shatterbit.game.CombatEvent.*;
import bitgrid.scene.DamagePattern;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SoundCues {
    public static Sfx cue(CombatEvent event) {
        return switch (event) {
            case CardPlayed p -> p.card().isAttack() ? null : Sfx.CARD_PLAY;
            case EnemyHit h -> h.weakPoint() ? Sfx.WEAK_POINT
                    : h.hpLost() == 0 ? Sfx.BLOCKED
                    : h.pattern() == DamagePattern.PIERCE ? Sfx.PIERCE
                    : Sfx.SLASH;
            case PlayerHit h -> h.hpLost() == 0 ? Sfx.BLOCKED : Sfx.PLAYER_HIT;
            case PlayerBlocked b -> Sfx.BLOCK_GAIN;
            case EnemyBlocked b -> Sfx.ENEMY_GUARD;
            case EnemyCharged c -> Sfx.CHARGE;
            case Exposed x -> Sfx.SCAN;
            case PlayerHealed h -> h.amount() > 0 ? Sfx.HEAL : null;
            case EnergyGained g -> Sfx.ENERGY;
            case EnemyPhaseChanged p -> Sfx.PHASE_TWO;
            case PartBroken b -> Sfx.PART_BREAK;
            case PartRegrown g -> Sfx.CHARGE;
            case CombatEnded e -> e.won() ? Sfx.DISSOLVE : null;
            default -> null;
        };
    }
}
