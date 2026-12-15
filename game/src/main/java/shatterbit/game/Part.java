package shatterbit.game;

public record Part(String id, String name, int durability, int regrowTurns) {
    public Part(String id, String name, int durability) {
        this(id, name, durability, 0);
    }

    public Part {
        if (regrowTurns < 0) throw new IllegalArgumentException("regrowTurns must be >= 0");
        if (id == null || id.isBlank()) throw new IllegalArgumentException("part needs an id");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("part needs a name");
        if (durability <= 0) throw new IllegalArgumentException("durability must be > 0");
    }
}
