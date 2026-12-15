package shatterbit.content;

import bitgrid.content.Material;
import lombok.experimental.UtilityClass;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@UtilityClass
public class Materials {
    public static final Material BACKGROUND = Material.BACKGROUND;

    //                                                             red    green  blue   bright onesBias [toughness weakPoint]
    public static final Material BLADE_EDGE         = new Material(0.88f, 0.96f, 1.00f, 1.00f, 0.85f);
    public static final Material BLADE_BEVEL        = new Material(0.70f, 0.80f, 0.90f, 0.75f, 0.65f);
    public static final Material BLADE_CORE         = new Material(0.50f, 0.60f, 0.72f, 0.60f, 0.45f);
    public static final Material FULLER             = new Material(0.35f, 0.45f, 0.58f, 0.45f, 0.30f);
    public static final Material GUARD              = new Material(1.00f, 0.80f, 0.35f, 0.95f, 0.70f);
    public static final Material GUARD_SHADE        = new Material(0.80f, 0.55f, 0.20f, 0.65f, 0.50f);
    public static final Material GEM                = new Material(1.00f, 0.22f, 0.28f, 1.00f, 0.80f);
    public static final Material GRIP               = new Material(0.70f, 0.43f, 0.20f, 1.00f, 0.55f);
    public static final Material GRIP_WRAP          = new Material(0.45f, 0.25f, 0.11f, 0.85f, 0.35f);
    public static final Material POMMEL             = new Material(1.00f, 0.80f, 0.35f, 0.90f, 0.70f);
    public static final Material POMMEL_SHADE       = new Material(0.75f, 0.50f, 0.18f, 0.60f, 0.50f);
    public static final Material HAIR               = new Material(0.80f, 0.36f, 0.16f, 0.62f, 0.50f);
    public static final Material SKIN               = new Material(1.00f, 0.80f, 0.64f, 0.90f, 0.55f);
    public static final Material SKIN_SHADE         = new Material(0.88f, 0.60f, 0.46f, 0.62f, 0.45f);
    public static final Material EYE                = new Material(0.50f, 0.95f, 1.00f, 1.00f, 0.90f);
    public static final Material TUNIC              = new Material(0.28f, 0.62f, 0.82f, 0.85f, 0.60f);
    public static final Material TUNIC_SHADE        = new Material(0.20f, 0.45f, 0.65f, 0.60f, 0.45f);
    public static final Material TRIM               = new Material(1.00f, 0.82f, 0.40f, 0.90f, 0.70f);
    public static final Material LEATHER            = new Material(0.70f, 0.43f, 0.20f, 0.85f, 0.55f);
    public static final Material LEATHER_SHADE      = new Material(0.50f, 0.30f, 0.14f, 0.70f, 0.40f);
    public static final Material BUCKLE             = new Material(1.00f, 0.85f, 0.45f, 1.00f, 0.80f);
    public static final Material TROUSERS           = new Material(0.62f, 0.60f, 0.72f, 0.75f, 0.50f);
    public static final Material TROUSERS_SHADE     = new Material(0.48f, 0.46f, 0.58f, 0.58f, 0.40f);
    public static final Material BOOT               = new Material(0.60f, 0.36f, 0.17f, 0.80f, 0.50f);
    public static final Material SHELL              = new Material(0.72f, 0.80f, 0.92f, 0.85f, 0.70f, 2, false);
    public static final Material SHELL_SHADE        = new Material(0.50f, 0.57f, 0.70f, 0.62f, 0.55f, 2, false);
    public static final Material FRAME              = new Material(0.48f, 0.42f, 0.66f, 0.50f, 0.40f, 1, false);
    public static final Material SEAM               = new Material(0.30f, 0.27f, 0.45f, 0.38f, 0.30f, 1, false);
    public static final Material VISOR              = new Material(1.00f, 0.25f, 0.20f, 1.00f, 0.85f, 1, false);
    public static final Material CORE               = new Material(1.00f, 0.35f, 0.85f, 1.00f, 0.90f, 1, true);
    public static final Material CORE_RIM           = new Material(0.85f, 0.55f, 1.00f, 0.75f, 0.65f, 1, false);
    public static final Material WISP_EDGE          = new Material(0.70f, 1.00f, 0.92f, 1.00f, 0.85f, 1, false);
    public static final Material WISP_FLAME         = new Material(0.35f, 0.85f, 0.80f, 0.80f, 0.65f, 1, false);
    public static final Material WISP_FLAME_DIM     = new Material(0.22f, 0.55f, 0.62f, 0.55f, 0.45f, 1, false);
    public static final Material SCUTTLER_SHELL     = new Material(1.00f, 0.70f, 0.42f, 1.00f, 0.70f, 2, false);
    public static final Material SCUTTLER_SHADE     = new Material(0.85f, 0.52f, 0.30f, 0.78f, 0.55f, 2, false);
    public static final Material SCUTTLER_CLAW      = new Material(1.00f, 0.86f, 0.55f, 1.00f, 0.80f, 2, false);
    public static final Material WARDEN_PLATE       = new Material(0.86f, 0.70f, 0.42f, 0.85f, 0.70f, 3, false);
    public static final Material WARDEN_PLATE_SHADE = new Material(0.62f, 0.50f, 0.32f, 0.62f, 0.55f, 3, false);
    public static final Material SHIELD             = new Material(0.42f, 0.55f, 0.78f, 0.72f, 0.60f, 3, false);
    public static final Material SHIELD_SHADE       = new Material(0.28f, 0.37f, 0.56f, 0.52f, 0.45f, 3, false);
    public static final Material SHIELD_RIM         = new Material(0.95f, 0.80f, 0.45f, 0.95f, 0.75f, 3, false);
    public static final Material SHIELD_RUNE        = new Material(0.40f, 0.95f, 1.00f, 1.00f, 0.85f, 1, false);
    public static final Material KNIGHT_PLATE       = new Material(0.58f, 0.62f, 0.72f, 0.78f, 0.62f, 2, false);
    public static final Material KNIGHT_PLATE_SHADE = new Material(0.38f, 0.41f, 0.50f, 0.56f, 0.48f, 2, false);
    public static final Material KNIGHT_TRIM        = new Material(0.78f, 0.20f, 0.24f, 0.80f, 0.60f, 1, false);
    public static final Material CORRUPTION         = new Material(0.55f, 1.00f, 0.35f, 1.00f, 0.80f, 1, false);
    public static final Material KNIGHT_HEART       = new Material(1.00f, 0.35f, 0.85f, 1.00f, 0.90f, 1, true);
    public static final Material KNIGHT_RIFT        = new Material(1.00f, 0.30f, 0.80f, 1.00f, 0.90f, 1, true);

    public static final Set<Material> BLADE = Set.of(BLADE_EDGE, BLADE_BEVEL, BLADE_CORE, FULLER);

    public static final Map<String, Material> PALETTE = palette();

    private static Map<String, Material> palette() {
        Map<String, Material> out = new LinkedHashMap<>();
        for (Field f : Materials.class.getFields()) {
            if (f.getType() != Material.class || !Modifier.isStatic(f.getModifiers())) continue;
            try {
                out.put(f.getName(), (Material) f.get(null));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return Map.copyOf(out);
    }
}
