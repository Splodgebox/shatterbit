package shatterbit.game;

public record Intent(Kind kind, int amount, int hits, String part, boolean weakened) {
    public enum Kind {
        ATTACK,
        GUARD,
        CHARGE,
        STAGGER
    }

    public Intent {
        if (amount < 0) throw new IllegalArgumentException("amount must be >= 0");
        if (hits < 1) throw new IllegalArgumentException("hits must be >= 1");
    }

    public Intent(Kind kind, int amount, int hits) {
        this(kind, amount, hits, null, false);
    }

    public Intent(Kind kind, int amount) {
        this(kind, amount, 1);
    }

    public static Intent attack(int amount) {
        return new Intent(Kind.ATTACK, amount);
    }

    public static Intent attack(int amount, int hits) {
        return new Intent(Kind.ATTACK, amount, hits);
    }

    public static Intent guard(int amount) {
        return new Intent(Kind.GUARD, amount);
    }

    public static Intent charge() {
        return new Intent(Kind.CHARGE, 0);
    }

    public Intent by(String partId) {
        return new Intent(kind, amount, hits, partId, weakened);
    }

    public Intent weakenedForm() {
        return switch (kind) {
            case ATTACK -> new Intent(Kind.ATTACK, Math.max(1, amount / 2), hits, part, true);
            case GUARD, CHARGE, STAGGER -> new Intent(Kind.STAGGER, 0, 1, part, true);
        };
    }

    public int totalDamage() {
        return kind == Kind.ATTACK ? amount * hits : 0;
    }

    public String label() {
        return switch (kind) {
            case ATTACK -> "ATTACK " + amount + (hits > 1 ? "X" + hits : "");
            case GUARD -> "GUARD " + amount;
            case CHARGE -> "CHARGING";
            case STAGGER -> "STAGGERED";
        };
    }
}
