package shatterbit.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class Deck {
    static final int MAX_HAND = 10;

    private final List<Card> drawPile = new ArrayList<>();
    private final List<Card> hand = new ArrayList<>();
    private final List<Card> discardPile = new ArrayList<>();
    private final List<Card> exhausted = new ArrayList<>();
    private final Random rng;

    Deck(List<Card> cards, Random rng, boolean shuffle) {
        this.rng = rng;
        drawPile.addAll(cards);
        Collections.reverse(drawPile);
        if (shuffle) Collections.shuffle(drawPile, rng);
    }

    int draw(int n) {
        int drawn = 0;
        while (drawn < n && hand.size() < MAX_HAND) {
            if (drawPile.isEmpty()) {
                if (discardPile.isEmpty()) break;
                drawPile.addAll(discardPile);
                discardPile.clear();
                Collections.shuffle(drawPile, rng);
            }
            hand.add(drawPile.remove(drawPile.size() - 1));
            drawn++;
        }
        return drawn;
    }

    Card removeFromHand(int index) {
        return hand.remove(index);
    }

    void discard(Card card) {
        discardPile.add(card);
    }

    void exhaust(Card card) {
        exhausted.add(card);
    }

    int exhaustedSize() {
        return exhausted.size();
    }

    void discardHand() {
        discardPile.addAll(hand);
        hand.clear();
    }

    List<Card> hand() {
        return Collections.unmodifiableList(hand);
    }

    int drawPileSize() {
        return drawPile.size();
    }

    int discardPileSize() {
        return discardPile.size();
    }
}
