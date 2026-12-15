package shatterbit.screen;

import shatterbit.content.Materials;
import bitgrid.content.Material;
import shatterbit.game.EnemyDef;
import shatterbit.game.Intent;
import bitgrid.scene.Region;
import java.util.List;
import java.util.Map;

public record EnemyLook(String mask, Map<Intent.Kind, List<Region>> zones, Material phaseOneWeak, Material phaseTwoWeak,
                        Map<String, List<Region>> parts) {
    public EnemyLook(String mask, Map<Intent.Kind, List<Region>> zones) {
        this(mask, zones, null, null, Map.of());
    }

    public EnemyLook(String mask, Map<Intent.Kind, List<Region>> zones, Material phaseOneWeak, Material phaseTwoWeak) {
        this(mask, zones, phaseOneWeak, phaseTwoWeak, Map.of());
    }

    public List<Region> partAreas(String partId) {
        return parts.getOrDefault(partId, List.of());
    }

    public boolean isActiveWeakPoint(Material m, int phase) {
        if (!m.isWeakPoint()) return false;
        if (phaseOneWeak == null) return true;
        return m == (phase == 2 ? phaseTwoWeak : phaseOneWeak);
    }

    public List<Region> zonesFor(Intent.Kind kind) {
        return zones.getOrDefault(kind, List.of());
    }

    public static EnemyLook of(EnemyDef def) {
        return switch (def.name()) {
            case "Wisp" -> WISP;
            case "Warden" -> WARDEN;
            case "Scuttler" -> SCUTTLER;
            case "Corrupted Knight" -> KNIGHT;
            default -> SENTINEL;
        };
    }

    private static final Region SENTINEL_VISOR = new Region(22, 4, 13, 3);
    private static final Region WISP_EYES = new Region(18, 20, 24, 5);
    private static final Region WARDEN_VISOR = new Region(33, 6, 14, 7);
    private static final Region KNIGHT_VISOR = new Region(28, 6, 13, 3);

    private static final Region KNIGHT_SWORD = new Region(54, 22, 17, 47);
    private static final Region KNIGHT_PAULDRONS = new Region(2, 11, 65, 11);
    private static final Region KNIGHT_HORNS = new Region(20, 0, 30, 6);

    public static final EnemyLook KNIGHT = new EnemyLook("knight.txt", Map.of(
            Intent.Kind.ATTACK, List.of(KNIGHT_SWORD, KNIGHT_VISOR),
            Intent.Kind.GUARD, List.of(KNIGHT_PAULDRONS),
            Intent.Kind.CHARGE, List.of(KNIGHT_HORNS, KNIGHT_VISOR)),
            Materials.KNIGHT_HEART, Materials.KNIGHT_RIFT,
            Map.of("sword", List.of(KNIGHT_SWORD), "horns", List.of(KNIGHT_HORNS),
                    "pauldrons", List.of(KNIGHT_PAULDRONS)));

    private static final Region WISP_LEFT = new Region(0, 14, 14, 32);
    private static final Region WISP_RIGHT = new Region(46, 14, 14, 32);

    public static final EnemyLook WISP = new EnemyLook("wisp.txt", Map.of(
            Intent.Kind.ATTACK, List.of(WISP_LEFT, WISP_RIGHT, WISP_EYES)),
            null, null,
            Map.of("left", List.of(WISP_LEFT), "right", List.of(WISP_RIGHT)));

    private static final Region WARDEN_SHIELD = new Region(0, 17, 33, 49);
    private static final Region WARDEN_HAMMER = new Region(61, 24, 15, 46);

    public static final EnemyLook WARDEN = new EnemyLook("warden.txt", Map.of(
            Intent.Kind.ATTACK, List.of(WARDEN_HAMMER, WARDEN_VISOR),
            Intent.Kind.GUARD, List.of(WARDEN_SHIELD),
            Intent.Kind.CHARGE, List.of(new Region(36, 22, 14, 10), WARDEN_VISOR)),
            null, null,
            Map.of("shield", List.of(WARDEN_SHIELD), "hammer", List.of(WARDEN_HAMMER)));

    private static final Region SENTINEL_LEFT_ARM = new Region(0, 18, 11, 35);
    private static final Region SENTINEL_RIGHT_ARM = new Region(46, 18, 11, 35);

    private static final Region SCUTTLER_PINCER = new Region(62, 14, 18, 17);
    private static final Region SCUTTLER_CARAPACE = new Region(19, 22, 43, 12);
    private static final Region SCUTTLER_EYES = new Region(30, 34, 21, 2);

    public static final EnemyLook SCUTTLER = new EnemyLook("scuttler.txt", Map.of(
            Intent.Kind.ATTACK, List.of(SCUTTLER_PINCER, SCUTTLER_EYES),
            Intent.Kind.GUARD, List.of(SCUTTLER_CARAPACE)),
            null, null,
            Map.of("pincer", List.of(SCUTTLER_PINCER), "carapace", List.of(SCUTTLER_CARAPACE)));

    public static final EnemyLook SENTINEL = new EnemyLook("sentinel.txt", Map.of(
            Intent.Kind.ATTACK, List.of(SENTINEL_LEFT_ARM, SENTINEL_RIGHT_ARM, SENTINEL_VISOR),
            Intent.Kind.GUARD, List.of(new Region(3, 10, 51, 8)),
            Intent.Kind.CHARGE, List.of(new Region(21, 18, 15, 10), SENTINEL_VISOR)),
            null, null,
            Map.of("left", List.of(SENTINEL_LEFT_ARM), "right", List.of(SENTINEL_RIGHT_ARM)));
}
