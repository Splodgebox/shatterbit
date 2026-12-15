package ascii.ui;

import ascii.render.GlyphFrame;
import ascii.render.TextSize;
import ascii.scene.Region;
import lombok.Getter;

import java.util.List;

public final class Menu {
    private static final int FIRST_ITEM_ROW = 16;
    private static final int MAX_SPACING = 13;
    private static final int MIN_SPACING = BigText.HEIGHT + 4;
    private static final int ARROW_COL = 3;
    private static final int LABEL_COL = 10;

    private final String title;
    private final List<String> labels;
    private final List<String> hints;
    @Getter private int cursor;

    public Menu(String title, List<String> labels, List<String> hints) {
        if (labels.isEmpty()) throw new IllegalArgumentException("menu needs at least one entry");
        this.title = title;
        this.labels = List.copyOf(labels);
        this.hints = List.copyOf(hints);
    }

    public void up() {
        cursor = Math.floorMod(cursor - 1, labels.size());
    }

    public void down() {
        cursor = Math.floorMod(cursor + 1, labels.size());
    }

    public void select(int index) {
        cursor = Math.floorMod(index, labels.size());
    }

    private int spacing(Region panel) {
        int room = panel.rows() - FIRST_ITEM_ROW - hints.size() - 3 - BigText.HEIGHT;
        int fit = labels.size() > 1 ? room / (labels.size() - 1) : MAX_SPACING;
        return Math.max(MIN_SPACING, Math.min(MAX_SPACING, fit));
    }

    public int entryAt(Region panel, int col, int row) {
        for (int i = 0; i < labels.size(); i++) {
            int top = panel.row() + FIRST_ITEM_ROW + i * spacing(panel) - 2;
            if (row >= top && row < top + Math.min(BigText.HEIGHT + 4, spacing(panel)) && col >= panel.col() && col < panel.lastCol()) return i;
        }
        return -1;
    }

    public int preferredWidth() {
        int widest = labels.stream().mapToInt(BigText::width).max().orElse(0);
        return LABEL_COL + widest + 4;
    }

    public void draw(GlyphFrame frame, Region panel, int seed) {
        Panel.fill(frame, panel, Panel.PANEL_BG);
        Panel.divider(frame, panel, panel.lastCol());

        int left = panel.col();
        Text.draw(frame, left + ARROW_COL, panel.row() + 3, title, TextSize.MEDIUM, Ink.TITLE);

        for (int i = 0; i < labels.size(); i++) {
            int row = panel.row() + FIRST_ITEM_ROW + i * spacing(panel);
            boolean isCursor = i == cursor;
            Ink ink = isCursor ? Ink.SELECTED : Ink.IDLE;
            if (isCursor) {
                Panel.fill(frame, new Region(left, row - 2, panel.cols() - 1, BigText.HEIGHT + 4), Panel.HIGHLIGHT_BG);
                BigText.draw(frame, left + ARROW_COL, row, ">", ink, seed + i);
            }
            BigText.draw(frame, left + LABEL_COL, row, labels.get(i), ink, seed + i);
        }

        for (int i = 0; i < hints.size(); i++) {
            Text.draw(frame, left + ARROW_COL, panel.lastRow() - hints.size() + i, hints.get(i), TextSize.SMALL, Ink.HINT);
        }
    }
}
