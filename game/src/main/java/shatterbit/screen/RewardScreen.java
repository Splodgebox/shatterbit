package shatterbit.screen;

import shatterbit.content.Materials;
import bitgrid.screen.Pointer;
import bitgrid.screen.Screen;
import bitgrid.screen.ScreenHost;
import shatterbit.audio.Sfx;
import bitgrid.render.TextSize;
import bitgrid.ui.Text;
import shatterbit.audio.Track;
import bitgrid.content.ContentGrid;
import bitgrid.content.Material;
import shatterbit.game.Card;
import shatterbit.game.Rarity;
import shatterbit.game.Run;
import bitgrid.render.GlyphFrame;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Region;
import bitgrid.ui.BigText;
import shatterbit.ui.CardView;
import bitgrid.ui.Ink;
import bitgrid.ui.Panel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import java.util.ArrayList;
import java.util.List;

public final class RewardScreen implements Screen {
    private static final int SEED = 9001;
    private static final int GAP = 14;
    private static final int RAISE = 2;

    private static final Ink COMMON = new Ink(0.70f, 0.76f, 0.86f, 0.75f, 0.6f);
    private static final Ink UNCOMMON = new Ink(0.40f, 0.85f, 1.00f, 1.00f, 0.8f);
    private static final Ink RARE = new Ink(1.00f, 0.80f, 0.30f, 1.00f, 0.8f);

    private final ScreenHost host;
    private final Run run;
    private final Region panel, arena, skipButton;
    private final List<Region> cards = new ArrayList<>();
    private final ContentGrid background;
    private final int clearedFloor;
    private final List<Card> offer;
    private final String nextLine;
    private boolean chosen;
    private int focus;
    private Pointer pointer = Pointer.NONE;

    public RewardScreen(ScreenHost host, Run run) {
        this.host = host;
        this.run = run;
        this.clearedFloor = run.getFloor();
        this.offer = run.getOffer();
        this.nextLine = nextFightLine(run);
        this.panel = new Region(0, 0, RunPanel.COLS, host.rows());
        this.arena = new Region(RunPanel.COLS, 0, host.cols() - RunPanel.COLS, host.rows());
        int n = offer.size();
        int width = n * CardView.WIDTH + (n - 1) * GAP;
        int left = arena.centreCol(width);
        for (int i = 0; i < n; i++) {
            cards.add(new Region(left + i * (CardView.WIDTH + GAP), 34, CardView.WIDTH, CardView.HEIGHT));
        }
        this.skipButton = new Region(arena.centreCol(34), 66, 34, 5);
        this.background = ContentGrid.filled(host.cols(), host.rows(), Materials.BACKGROUND);
    }

    @Override
    public void shown() {
        host.audio().music(Track.TITLE);
    }

    @Override
    public void update(Pointer p, float time) {
        pointer = p;
        int before = focus;
        int n = cards.size();
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            host.show(MenuScreen.title(host));
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) {
            focus = focus >= n ? n - 1 : Math.max(0, focus - 1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            focus = Math.min(n - 1, focus + 1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) focus = n;
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            if (focus >= n) focus = n / 2;
        }
        for (int k = 1; k <= n; k++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0 + k)) focus = k - 1;
        }

        int hovered = hoveredIndex(p);
        if (hovered >= 0 && p.moved()) focus = hovered;

        boolean enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (p.pressed() && hovered >= 0) choose(hovered);
        else if (enter) choose(focus);
        else if (focus != before) host.audio().play(Sfx.UI_MOVE);
    }

    private int hoveredIndex(Pointer p) {
        for (int i = 0; i < cards.size(); i++) {
            Region r = cards.get(i);
            if (new Region(r.col(), r.row() - RAISE, r.cols(), r.rows() + RAISE).contains(p.col(), p.row())) return i;
        }
        return skipButton.contains(p.col(), p.row()) ? cards.size() : -1;
    }

    private void choose(int index) {
        if (chosen) return;
        chosen = true;
        if (index < cards.size()) {
            run.pickReward(index);
            host.audio().play(Sfx.REWARD);
        } else {
            run.skipReward();
            host.audio().play(Sfx.UI_SELECT);
        }
        host.show(new RunPathScreen(host, run));
    }

    static String nextFightLine(Run run) {
        int next = run.getFloor() + 1;
        if (next >= run.getFights().size()) return null;
        return "NEXT  " + run.kindAt(next).name() + "  " + run.getFights().get(next).name().toUpperCase();
    }

    public RewardScreen focus(int index) {
        focus = Math.max(0, Math.min(cards.size(), index));
        return this;
    }

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, arena);
        RunPanel.draw(frame, panel, run, List.of("ARROWS OR 1-3 CHOOSE", "ENTER  TAKE    S  SKIP", "ESC    ABANDON RUN"));

        String title = "CHOOSE A CARD";
        BigText.draw(frame, arena.centreCol(BigText.width(title)), 10, title, Ink.TITLE, 3);
        String sub = "FIGHT " + (clearedFloor + 1) + " CLEARED";
        Text.centre(frame, arena.centreCol(1), 19, sub, TextSize.MEDIUM, Ink.TEXT);
        if (run.getLastHeal() > 0) {
            String heal = "YOU RECOVER " + run.getLastHeal() + " HP";
            Text.centre(frame, arena.centreCol(1), 23, heal, TextSize.MEDIUM, Ink.HEAL);
        }

        for (int i = 0; i < offer.size(); i++) {
            Region base = cards.get(i);
            boolean focused = i == focus;
            Region r = focused ? new Region(base.col(), base.row() - RAISE, base.cols(), base.rows()) : base;
            if (focused) Panel.fill(frame, new Region(r.col() - 1, r.row() - 1, r.cols() + 2, r.rows() + 2), Panel.HIGHLIGHT_BG);
            CardView.draw(frame, r, offer.get(i), true, focused);

            Rarity rarity = offer.get(i).rarity();
            Ink ink = rarity == Rarity.RARE ? RARE : rarity == Rarity.UNCOMMON ? UNCOMMON : COMMON;
            String label = rarity == null ? "" : rarity.name();
            Text.centre(frame, base.centreCol(1), base.lastRow() + 3, label, TextSize.MEDIUM, ink);
            String key = "[" + (i + 1) + "]";
            Text.centre(frame, base.centreCol(1), base.lastRow() + 6, key, TextSize.MEDIUM, focused ? Ink.SELECTED : Ink.HINT);
        }

        boolean skipFocus = focus == offer.size();
        Panel.clear(frame, skipButton, skipFocus ? Panel.HIGHLIGHT_BG : Panel.PANEL_BG);
        Panel.border(frame, skipButton, skipFocus ? Ink.SELECTED : Ink.IDLE);
        String skip = "SKIP  [S]";
        Text.centre(frame, skipButton.centreCol(1), skipButton.row() + 2, skip, TextSize.MEDIUM, skipFocus ? Ink.SELECTED : Ink.HINT);
        String why = "A THIN DECK DRAWS ITS BEST CARDS MORE OFTEN";
        Text.centre(frame, arena.centreCol(1), skipButton.lastRow() + 2, why, TextSize.SMALL, Ink.HINT);

        if (nextLine != null) Text.centre(frame, arena.centreCol(1), host.rows() - 7, nextLine, TextSize.MEDIUM, Ink.TEXT);
    }
}
