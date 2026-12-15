package shatterbit.game;

public enum Rarity {
    COMMON(60),
    UNCOMMON(30),
    RARE(10);

    public final int weight;

    Rarity(int weight) {
        this.weight = weight;
    }
}
