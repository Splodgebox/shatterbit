package shatterbit.ui;

import bitgrid.render.TextSize;
import bitgrid.ui.Text;
import shatterbit.game.Cards;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CardViewTest {
    @Test
    void everyCardTextFitsOnACard() {
        int width = CardView.WIDTH - 4;
        for (var card : shatterbit.game.Cards.REWARD_POOL) {
            var lines = Text.wrap(card.text().toUpperCase(), width, TextSize.COMPACT);
            assertTrue(lines.size() <= 3, card.name() + " needs " + lines.size() + " lines");
            for (String l : lines) assertTrue(TextSize.COMPACT.cols(l) <= width + 1, l);
        }
    }
}
