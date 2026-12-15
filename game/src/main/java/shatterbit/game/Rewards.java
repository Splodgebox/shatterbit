package shatterbit.game;

import lombok.experimental.UtilityClass;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@UtilityClass
public class Rewards {
    public static final int CHOICES = 3;

    public static List<Card> draft(List<Card> pool, int count, Random rng) {
        List<Card> left = new ArrayList<>(pool.stream().filter(c -> c.rarity() != null).toList());
        List<Card> offer = new ArrayList<>();
        while (offer.size() < count && !left.isEmpty()) {
            Rarity rarity = rollRarity(rng);
            List<Card> ofRarity = left.stream().filter(c -> c.rarity() == rarity).toList();
            List<Card> from = ofRarity.isEmpty() ? left : ofRarity;
            Card pick = from.get(rng.nextInt(from.size()));
            offer.add(pick);
            left.remove(pick);
        }
        return offer;
    }

    static Rarity rollRarity(Random rng) {
        int total = 0;
        for (Rarity r : Rarity.values()) total += r.weight;
        int roll = rng.nextInt(total);
        for (Rarity r : Rarity.values()) {
            roll -= r.weight;
            if (roll < 0) return r;
        }
        return Rarity.COMMON;
    }
}
