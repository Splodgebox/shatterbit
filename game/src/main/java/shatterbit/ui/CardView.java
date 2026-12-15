package shatterbit.ui;

import bitgrid.ui.Ink;
import bitgrid.ui.Panel;
import bitgrid.ui.Text;
import shatterbit.game.Card;
import bitgrid.render.GlyphFrame;
import bitgrid.render.TextSize;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Region;
import lombok.experimental.UtilityClass;
import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class CardView {
    public static final int WIDTH = 38;
    public static final int HEIGHT = 22;

    private static final Ink ATTACK = new Ink(1.00f, 0.45f, 0.40f, 0.95f, 0.80f);
    private static final Ink SKILL = new Ink(0.40f, 0.85f, 1.00f, 0.95f, 0.80f);
    private static final Ink ENERGY = Ink.ENERGY;
    private static final Ink TEXT = Ink.TEXT;
    private static final Ink DIM_TEXT = new Ink(0.55f, 0.60f, 0.68f, 0.70f, 0.5f);

    private static final float[] ATTACK_BG = {0.09f, 0.03f, 0.04f};
    private static final float[] ATTACK_BG_FOCUS = {0.18f, 0.05f, 0.07f};
    private static final float[] SKILL_BG = {0.02f, 0.06f, 0.09f};
    private static final float[] SKILL_BG_FOCUS = {0.04f, 0.12f, 0.17f};

    public static Ink accent(Card card) {
        return card.isAttack() ? ATTACK : SKILL;
    }

    public static void draw(GlyphFrame frame, Region r, Card card, boolean playable, boolean focused) {
        boolean attack = card.isAttack();
        Panel.clear(frame, r, attack ? (focused ? ATTACK_BG_FOCUS : ATTACK_BG) : (focused ? SKILL_BG_FOCUS : SKILL_BG));
        Ink accent = playable ? accent(card) : Ink.MUTED;
        Ink border = focused && playable ? brighter(accent) : accent;
        Panel.border(frame, r, border);

        if (!card.unplayable()) {
            Text.draw(frame, r.col() + 2, r.row() + 1, Integer.toString(card.cost()), TextSize.HUGE, playable ? ENERGY : Ink.MUTED);
        }
        int nameCol = r.col() + 9;
        String name = Text.fit(card.name().toUpperCase(), r.lastCol() - nameCol - 1, TextSize.MEDIUM);
        Text.draw(frame, nameCol, r.row() + 1, name, TextSize.MEDIUM, playable ? TEXT : DIM_TEXT);
        Text.draw(frame, nameCol, r.row() + 4, card.unplayable() ? "JUNK" : attack ? "ATTACK" : "SKILL", TextSize.SMALL, playable ? accent : DIM_TEXT);

        List<String> lines = Text.wrap(card.text().toUpperCase(), r.cols() - 4, TextSize.COMPACT);
        int shown = Math.min(3, lines.size());
        int textTop = r.lastRow() - shown * 2;

        List<String> art = CardArt.of(card);
        int artW = art.stream().mapToInt(String::length).max().orElse(0);
        int artCol = r.col() + (r.cols() - artW) / 2;
        int artRow = Math.max(r.row() + 5, r.row() + 5 + (textTop - (r.row() + 5) - art.size()) / 2);
        for (int y = 0; y < art.size(); y++) {
            String line = art.get(y);
            for (int x = 0; x < line.length(); x++) {
                if (line.charAt(x) != '#') continue;
                char bit = ContentPainter.hash01(x, y, card.name().hashCode()) < accent.onesBias() ? '1' : '0';
                frame.set(artCol + x, artRow + y, bit, accent.red(), accent.green(), accent.blue(), accent.brightness());
            }
        }

        for (int i = 0; i < shown; i++) {
            Text.centre(frame, r.col() + r.cols() / 2, textTop + i * 2, lines.get(i), TextSize.COMPACT, playable ? TEXT : DIM_TEXT);
        }
    }

    private static Ink brighter(Ink ink) {
        return new Ink(Math.min(1f, ink.red() + 0.15f), Math.min(1f, ink.green() + 0.15f),
                Math.min(1f, ink.blue() + 0.15f), 1f, ink.onesBias());
    }

    public static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) continue;
            if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }
}
