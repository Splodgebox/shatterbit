package shatterbit.audio;

import shatterbit.game.Aim;
import shatterbit.game.Cards;
import shatterbit.game.CombatEvent.*;
import bitgrid.scene.DamagePattern;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class SoundCuesTest {
    @Test
    void hitsSoundByHowTheyLanded() {
        assertEquals(Sfx.WEAK_POINT, SoundCues.cue(new EnemyHit(DamagePattern.SLASH, Aim.NONE, 9, 0, true)));
        assertEquals(Sfx.BLOCKED, SoundCues.cue(new EnemyHit(DamagePattern.SLASH, Aim.NONE, 5, 5, false)));
        assertEquals(Sfx.PIERCE, SoundCues.cue(new EnemyHit(DamagePattern.PIERCE, Aim.NONE, 4, 0, false)));
        assertEquals(Sfx.SLASH, SoundCues.cue(new EnemyHit(DamagePattern.NONE, Aim.NONE, 3, 0, false)));
        assertEquals(Sfx.PLAYER_HIT, SoundCues.cue(new PlayerHit(7, 2)));
        assertEquals(Sfx.BLOCKED, SoundCues.cue(new PlayerHit(7, 7)));
    }

    @Test
    void aBreakingPartHasItsOwnSound() {
        assertEquals(Sfx.PART_BREAK, SoundCues.cue(new PartBroken("shield", "Tower shield")));
        assertNull(SoundCues.cue(new PartDamaged("shield", 4, 12)), "wear is heard as the hit itself");
    }

    @Test
    void attacksAreHeardAsHitsNotAsCardPlays() {
        assertNull(SoundCues.cue(new CardPlayed(Cards.SLASH, Aim.NONE)));
        assertEquals(Sfx.CARD_PLAY, SoundCues.cue(new CardPlayed(Cards.GUARD, Aim.NONE)));
    }

    @Test
    void otherEvents() {
        assertEquals(Sfx.BLOCK_GAIN, SoundCues.cue(new PlayerBlocked(5)));
        assertEquals(Sfx.ENEMY_GUARD, SoundCues.cue(new EnemyBlocked(6)));
        assertEquals(Sfx.CHARGE, SoundCues.cue(new EnemyCharged()));
        assertEquals(Sfx.SCAN, SoundCues.cue(new Exposed()));
        assertEquals(Sfx.HEAL, SoundCues.cue(new PlayerHealed(4)));
        assertNull(SoundCues.cue(new PlayerHealed(0)), "healing at full HP is silent");
        assertEquals(Sfx.ENERGY, SoundCues.cue(new EnergyGained(2)));
        assertEquals(Sfx.PHASE_TWO, SoundCues.cue(new EnemyPhaseChanged(2, "x")));
        assertEquals(Sfx.DISSOLVE, SoundCues.cue(new CombatEnded(true)));
        assertNull(SoundCues.cue(new CombatEnded(false)));
        assertNull(SoundCues.cue(new TurnStarted(2)));
        assertNull(SoundCues.cue(new CardsDrawn(5)));
    }

    @Test
    void everyFileNameIsUnique() {
        var names = Stream.concat(Arrays.stream(Sfx.values()).map(s -> s.file),
                Arrays.stream(Track.values()).map(t -> t.file)).toList();
        assertEquals(names.size(), new HashSet<>(names).size());
    }
}
