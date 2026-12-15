package shatterbit.screen;

import shatterbit.content.Masks;
import bitgrid.content.ContentGrid;
import shatterbit.game.EnemyDef;
import shatterbit.game.Part;
import bitgrid.scene.Region;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnemyPartsLookTest {
    private static final List<EnemyDef> ALL = List.of(EnemyDef.SENTINEL, EnemyDef.WISP, EnemyDef.SCUTTLER, EnemyDef.WARDEN, EnemyDef.KNIGHT);

    @Test
    void everyPartCoversSomeOfTheEnemyAndNoWeakPoint() {
        for (EnemyDef def : ALL) {
            EnemyLook look = EnemyLook.of(def);
            ContentGrid grid = Masks.get(look.mask());
            for (Part part : def.parts()) {
                List<Region> areas = look.partAreas(part.id());
                assertFalse(areas.isEmpty(), def.name() + " has no areas for " + part.id());
                long cells = grid.getCells().stream()
                        .filter(c -> !c.material().isWeakPoint())
                        .filter(c -> areas.stream().anyMatch(a -> a.contains(c.col(), c.row())))
                        .count();
                assertTrue(cells > 50, def.name() + " " + part.id() + " covers only " + cells + " cells");
            }
        }
    }

    @Test
    void theWardenHasAShieldAndAHammerArm() {
        assertNotNull(EnemyDef.WARDEN.part("shield"));
        assertNotNull(EnemyDef.WARDEN.part("hammer"));
    }
}
