package shatterbit.game;

public record Aim(int col, int row, boolean weakPoint, String part) {
    public static final Aim NONE = new Aim(-1, -1, false, null);

    public Aim(int col, int row, boolean weakPoint) {
        this(col, row, weakPoint, null);
    }

    public static Aim at(int col, int row, boolean weakPoint) {
        return new Aim(col, row, weakPoint, null);
    }

    public static Aim atPart(int col, int row, String partId) {
        return new Aim(col, row, false, partId);
    }

    public static Aim onPart(String partId) {
        return atPart(-1, -1, partId);
    }

    public boolean hasCell() {
        return col >= 0 && row >= 0;
    }
}
