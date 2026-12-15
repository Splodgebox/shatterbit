package ascii.content;

import lombok.Getter;

@Getter
public enum Material {
    //          red    green  blue   bright onesBias [toughness weakPoint]
    BACKGROUND  (0.25f, 0.35f, 0.45f, 0.10f, 0.50f),

    BLADE_EDGE  (0.88f, 0.96f, 1.00f, 1.00f, 0.85f),
    BLADE_BEVEL (0.70f, 0.80f, 0.90f, 0.75f, 0.65f),
    BLADE_CORE  (0.50f, 0.60f, 0.72f, 0.60f, 0.45f),
    FULLER      (0.35f, 0.45f, 0.58f, 0.45f, 0.30f),

    GUARD       (1.00f, 0.80f, 0.35f, 0.95f, 0.70f),
    GUARD_SHADE (0.80f, 0.55f, 0.20f, 0.65f, 0.50f),
    GEM         (1.00f, 0.22f, 0.28f, 1.00f, 0.80f),

    GRIP        (0.70f, 0.43f, 0.20f, 1.00f, 0.55f),
    GRIP_WRAP   (0.45f, 0.25f, 0.11f, 0.85f, 0.35f),

    POMMEL      (1.00f, 0.80f, 0.35f, 0.90f, 0.70f),
    POMMEL_SHADE(0.75f, 0.50f, 0.18f, 0.60f, 0.50f),

    HAIR        (0.80f, 0.36f, 0.16f, 0.62f, 0.50f),
    SKIN        (1.00f, 0.80f, 0.64f, 0.90f, 0.55f),
    SKIN_SHADE  (0.88f, 0.60f, 0.46f, 0.62f, 0.45f),
    EYE         (0.50f, 0.95f, 1.00f, 1.00f, 0.90f),
    TUNIC       (0.28f, 0.62f, 0.82f, 0.85f, 0.60f),
    TUNIC_SHADE (0.20f, 0.45f, 0.65f, 0.60f, 0.45f),
    TRIM        (1.00f, 0.82f, 0.40f, 0.90f, 0.70f),
    LEATHER     (0.70f, 0.43f, 0.20f, 0.85f, 0.55f),
    LEATHER_SHADE(0.50f, 0.30f, 0.14f, 0.70f, 0.40f),
    BUCKLE      (1.00f, 0.85f, 0.45f, 1.00f, 0.80f),
    TROUSERS    (0.62f, 0.60f, 0.72f, 0.75f, 0.50f),
    TROUSERS_SHADE(0.48f, 0.46f, 0.58f, 0.58f, 0.40f),
    BOOT        (0.60f, 0.36f, 0.17f, 0.80f, 0.50f),

    SHELL       (0.72f, 0.80f, 0.92f, 0.85f, 0.70f, 2, false),
    SHELL_SHADE (0.50f, 0.57f, 0.70f, 0.62f, 0.55f, 2, false),
    FRAME       (0.48f, 0.42f, 0.66f, 0.50f, 0.40f, 1, false),
    SEAM        (0.30f, 0.27f, 0.45f, 0.38f, 0.30f, 1, false),
    VISOR       (1.00f, 0.25f, 0.20f, 1.00f, 0.85f, 1, false),
    CORE        (1.00f, 0.35f, 0.85f, 1.00f, 0.90f, 1, true),
    CORE_RIM    (0.85f, 0.55f, 1.00f, 0.75f, 0.65f, 1, false),

    WISP_EDGE      (0.70f, 1.00f, 0.92f, 1.00f, 0.85f, 1, false),
    WISP_FLAME     (0.35f, 0.85f, 0.80f, 0.80f, 0.65f, 1, false),
    WISP_FLAME_DIM (0.22f, 0.55f, 0.62f, 0.55f, 0.45f, 1, false),

    SCUTTLER_SHELL     (1.00f, 0.70f, 0.42f, 1.00f, 0.70f, 2, false),
    SCUTTLER_SHADE     (0.85f, 0.52f, 0.30f, 0.78f, 0.55f, 2, false),
    SCUTTLER_CLAW      (1.00f, 0.86f, 0.55f, 1.00f, 0.80f, 2, false),
    WARDEN_PLATE       (0.86f, 0.70f, 0.42f, 0.85f, 0.70f, 3, false),
    WARDEN_PLATE_SHADE (0.62f, 0.50f, 0.32f, 0.62f, 0.55f, 3, false),
    SHIELD             (0.42f, 0.55f, 0.78f, 0.72f, 0.60f, 3, false),
    SHIELD_SHADE       (0.28f, 0.37f, 0.56f, 0.52f, 0.45f, 3, false),
    SHIELD_RIM         (0.95f, 0.80f, 0.45f, 0.95f, 0.75f, 3, false),
    SHIELD_RUNE        (0.40f, 0.95f, 1.00f, 1.00f, 0.85f, 1, false),

    KNIGHT_PLATE       (0.58f, 0.62f, 0.72f, 0.78f, 0.62f, 2, false),
    KNIGHT_PLATE_SHADE (0.38f, 0.41f, 0.50f, 0.56f, 0.48f, 2, false),
    KNIGHT_TRIM        (0.78f, 0.20f, 0.24f, 0.80f, 0.60f, 1, false),
    CORRUPTION         (0.55f, 1.00f, 0.35f, 1.00f, 0.80f, 1, false),
    KNIGHT_HEART       (1.00f, 0.35f, 0.85f, 1.00f, 0.90f, 1, true),
    KNIGHT_RIFT        (1.00f, 0.30f, 0.80f, 1.00f, 0.90f, 1, true);

    private final float red;
    private final float green;
    private final float blue;
    private final float brightness;
    private final float onesBias;
    private final int toughness;
    private final boolean weakPoint;

    Material(float red, float green, float blue, float brightness, float onesBias) {
        this(red, green, blue, brightness, onesBias, 1, false);
    }

    Material(float red, float green, float blue, float brightness, float onesBias, int toughness, boolean weakPoint) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.brightness = brightness;
        this.onesBias = onesBias;
        this.toughness = toughness;
        this.weakPoint = weakPoint;
    }
}
