package ascii.ui;

public record Ink(float red, float green, float blue, float brightness, float onesBias) {
    public static final Ink SELECTED = new Ink(0.85f, 0.97f, 1.00f, 1.00f, 0.85f);
    public static final Ink ACTIVE   = new Ink(1.00f, 0.80f, 0.35f, 0.85f, 0.70f);
    public static final Ink IDLE     = new Ink(0.50f, 0.60f, 0.72f, 0.65f, 0.55f);
    public static final Ink TITLE    = new Ink(0.45f, 0.85f, 1.00f, 0.90f, 0.70f);
    public static final Ink HINT     = new Ink(0.50f, 0.60f, 0.72f, 0.65f, 0.50f);
    public static final Ink MUTED    = new Ink(0.50f, 0.60f, 0.72f, 0.30f, 0.50f);

    public static final Ink DAMAGE   = new Ink(1.00f, 0.58f, 0.28f, 1.00f, 0.80f);
    public static final Ink HURT     = new Ink(1.00f, 0.32f, 0.30f, 1.00f, 0.80f);
    public static final Ink BLOCK    = new Ink(0.55f, 0.78f, 1.00f, 1.00f, 0.80f);
    public static final Ink HEAL     = new Ink(0.45f, 1.00f, 0.55f, 1.00f, 0.80f);
    public static final Ink ENERGY   = new Ink(1.00f, 0.86f, 0.30f, 1.00f, 0.85f);
    public static final Ink WEAK     = new Ink(1.00f, 0.40f, 0.90f, 1.00f, 0.80f);
    public static final Ink TEXT     = new Ink(0.88f, 0.92f, 0.97f, 1.00f, 0.50f);
}
