package shatterbit.screen;

import shatterbit.game.Card;
import bitgrid.render.TextSize;
import bitgrid.ui.Text;
import shatterbit.game.Run;
import bitgrid.render.GlyphFrame;
import bitgrid.scene.Region;
import bitgrid.ui.BigText;
import bitgrid.ui.Ink;
import bitgrid.ui.Panel;
import lombok.experimental.UtilityClass;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@UtilityClass
public class RunPanel {
    public static final int COLS = 48;

    static final Ink HP_FULL = new Ink(0.45f, 1.00f, 0.55f, 0.95f, 0.8f);
    static final Ink HP_LOW = new Ink(1.00f, 0.40f, 0.35f, 1.00f, 0.8f);
    static final Ink HEAL = new Ink(0.55f, 1.00f, 0.65f, 1.00f, 0.8f);

    public static void draw(GlyphFrame frame, Region panel, Run run, List<String> hints) {
        Panel.fill(frame, panel, Panel.PANEL_BG);
        Panel.divider(frame, panel, panel.lastCol());
        int left = 3;

        Text.draw(frame, left, 2, "RUN", TextSize.MEDIUM, Ink.TITLE);
        String progress = "FIGHT " + Math.min(run.getFloor() + 1, run.getFights().size()) + "/" + run.getFights().size();
        Text.right(frame, panel.lastCol() - 2, 3, progress, TextSize.SMALL, Ink.HINT);

        float share = run.getHp() / (float) run.getMaxHp();
        Panel.bar(frame, left, 6, 40, share, share < 0.3f ? HP_LOW : HP_FULL, Ink.MUTED);
        Text.draw(frame, left, 8, "HP " + run.getHp() + "/" + run.getMaxHp(), TextSize.MEDIUM, share < 0.3f ? HP_LOW : HP_FULL);

        Text.draw(frame, left, 12, "DECK  " + run.getDeck().size() + " CARDS", TextSize.MEDIUM, Ink.TITLE);
        int row = 15;
        for (Map.Entry<Card, Integer> e : grouped(run.getDeck()).entrySet()) {
            Text.draw(frame, left, row, e.getValue() + "X", TextSize.MEDIUM, Ink.HINT);
            Text.draw(frame, left + 7, row, e.getKey().name().toUpperCase(), TextSize.MEDIUM, Ink.TEXT);
            row += 3;
        }

        for (int i = 0; i < hints.size(); i++) {
            BigText.small(frame, left, panel.lastRow() - hints.size() - 1 + i, hints.get(i), Ink.HINT);
        }
    }

    static Map<Card, Integer> grouped(List<Card> deck) {
        Map<Card, Integer> counts = new LinkedHashMap<>();
        for (Card c : deck) counts.merge(c, 1, Integer::sum);
        return counts;
    }
}
