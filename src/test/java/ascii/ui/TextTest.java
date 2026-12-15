package ascii.ui;

import ascii.render.TextSize;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextTest {
    @Test
    void smallTextFitsOneLinePerGridRow() {
        assertEquals(1, TextSize.SMALL.rows());
        assertEquals(2, TextSize.MEDIUM.rows());
        assertEquals(2, TextSize.COMPACT.rows());
    }

    @Test
    void everyCardTextFitsOnACard() {
        int width = CardView.WIDTH - 4;
        for (var card : ascii.game.Cards.REWARD_POOL) {
            var lines = Text.wrap(card.text().toUpperCase(), width, TextSize.COMPACT);
            assertTrue(lines.size() <= 3, card.name() + " needs " + lines.size() + " lines");
            for (String l : lines) assertTrue(TextSize.COMPACT.cols(l) <= width + 1, l);
        }
    }

    @Test
    void wrapBreaksBetweenWordsAndFitKeepsWidth() {
        assertEquals(java.util.List.of("DEAL 4", "DAMAGE."), Text.wrap("DEAL 4 DAMAGE.", 16, TextSize.MEDIUM));
        String cut = Text.fit("RECOMPILE EVERYTHING", 10, TextSize.MEDIUM);
        assertTrue(cut.endsWith("..") && TextSize.MEDIUM.cols(cut) <= 10, cut);
        assertEquals("SLASH", Text.fit("SLASH", 30, TextSize.MEDIUM));
    }
}
