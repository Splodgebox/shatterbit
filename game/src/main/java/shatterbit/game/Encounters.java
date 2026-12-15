package shatterbit.game;

import lombok.experimental.UtilityClass;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@UtilityClass
public class Encounters {
    public enum Kind { NORMAL, ELITE, BOSS }

    public static final List<Kind> SHAPE = List.of(Kind.NORMAL, Kind.NORMAL, Kind.NORMAL, Kind.ELITE, Kind.BOSS);

    public static final List<EnemyDef> NORMAL = List.of(EnemyDef.SENTINEL, EnemyDef.WISP, EnemyDef.SCUTTLER);
    public static final List<EnemyDef> ELITE = List.of(EnemyDef.WARDEN);
    public static final List<EnemyDef> BOSS = List.of(EnemyDef.KNIGHT);

    public static List<EnemyDef> pool(Kind kind) {
        return switch (kind) {
            case NORMAL -> NORMAL;
            case ELITE -> ELITE;
            case BOSS -> BOSS;
        };
    }

    public static List<EnemyDef> roll(Random rng) {
        List<EnemyDef> fights = new ArrayList<>();
        for (Kind kind : SHAPE) {
            List<EnemyDef> pool = pool(kind);
            List<EnemyDef> unused = new ArrayList<>(pool);
            unused.removeAll(fights);
            List<EnemyDef> from = unused.isEmpty() ? pool : unused;
            fights.add(from.get(rng.nextInt(from.size())));
        }
        return fights;
    }
}
