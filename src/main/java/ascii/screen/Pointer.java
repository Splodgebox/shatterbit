package ascii.screen;

public record Pointer(int col, int row, boolean down, boolean pressed, boolean released, boolean moved) {
    public static final Pointer NONE = new Pointer(-1, -1, false, false, false, false);
}
