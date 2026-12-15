package shatterbit.screen;

import shatterbit.content.Masks;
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
import bitgrid.effects.BitFlicker;
import bitgrid.effects.EffectContext;
import shatterbit.game.EnemyDef;
import shatterbit.game.Encounters;
import shatterbit.game.Run;
import bitgrid.render.GlyphFrame;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Placement;
import bitgrid.scene.Region;
import bitgrid.ui.BigText;
import bitgrid.ui.Ink;
import bitgrid.ui.Panel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import java.util.ArrayList;
import java.util.List;

public final class RunPathScreen implements Screen {
    private static final int SEED = 4242;
    private static final int NODE_COLS = 52;
    private static final int NODE_ROWS = 11;
    private static final int NODE_GAP = 7;

    private static final Ink DONE = new Ink(0.40f, 0.70f, 0.50f, 0.55f, 0.8f);
    private static final Ink CURRENT = new Ink(1.00f, 1.00f, 1.00f, 1.00f, 0.8f);
    private static final Ink AHEAD = new Ink(0.55f, 0.62f, 0.75f, 0.55f, 0.6f);
    private static final Ink ELITE = new Ink(1.00f, 0.75f, 0.35f, 0.95f, 0.8f);
    private static final Ink BOSS = new Ink(1.00f, 0.35f, 0.35f, 1.00f, 0.8f);
    private static final Ink NAME = new Ink(0.75f, 0.82f, 0.95f, 0.90f, 0.7f);

    private final ScreenHost host;
    private final Run run;
    private final Region panel, arena, preview, fightButton;
    private final List<Region> nodes = new ArrayList<>();
    private final ContentGrid background;
    private final ContentGrid enemyGrid;
    private final Placement enemyAt;
    private final BitFlicker flicker = BitFlicker.idle();
    private Pointer pointer = Pointer.NONE;

    public RunPathScreen(ScreenHost host, Run run) {
        this.host = host;
        this.run = run;
        this.panel = new Region(0, 0, RunPanel.COLS, host.rows());
        this.arena = new Region(RunPanel.COLS, 0, host.cols() - RunPanel.COLS, host.rows());

        int n = run.getFights().size();
        int pathCol = arena.col() + 6;
        int pathHeight = n * NODE_ROWS + (n - 1) * NODE_GAP;
        int top = (host.rows() - pathHeight) / 2;
        for (int i = 0; i < n; i++) {
            int row = top + (n - 1 - i) * (NODE_ROWS + NODE_GAP);
            nodes.add(new Region(pathCol, row, NODE_COLS, NODE_ROWS));
        }

        int previewCol = pathCol + NODE_COLS + 8;
        this.preview = new Region(previewCol, 0, host.cols() - previewCol, host.rows());
        this.background = ContentGrid.filled(host.cols(), host.rows(), Materials.BACKGROUND);
        this.enemyGrid = Masks.get(EnemyLook.of(run.nextEnemy()).mask());
        this.enemyAt = new Placement(enemyGrid, preview.centreCol(enemyGrid.getCols()), 14);
        this.fightButton = new Region(preview.centreCol(40), enemyAt.row() + enemyGrid.getRows() + 3, 40, 9);
    }

    @Override
    public void shown() {
        host.audio().music(Track.TITLE);
    }

    @Override
    public void update(Pointer p, float time) {
        pointer = p;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            host.show(MenuScreen.title(host));
            return;
        }
        boolean enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        boolean click = p.pressed() && (fightButton.contains(p.col(), p.row()) || currentNode().contains(p.col(), p.row()));
        if (enter || click) {
            host.audio().play(Sfx.UI_SELECT);
            host.show(new FightScreen(host, run));
        }
    }

    private Region currentNode() {
        return nodes.get(run.getFloor());
    }

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, arena);
        ContentPainter.paint(frame, enemyGrid, enemyAt.col(), enemyAt.row(), SEED, preview);
        flicker.apply(frame, new EffectContext(preview, enemyAt, time));

        RunPanel.draw(frame, panel, run, List.of("ENTER  FIGHT", "ESC    ABANDON RUN"));
        drawPath(frame, time);
        drawPreview(frame, time);
    }

    private void drawPath(GlyphFrame frame, float time) {
        for (int i = 0; i + 1 < nodes.size(); i++) {
            Region below = nodes.get(i), above = nodes.get(i + 1);
            Ink ink = i < run.getFloor() ? DONE : AHEAD;
            int col = below.centreCol(1);
            for (int r = above.lastRow() + 1; r < below.row(); r++) {
                char c = i == run.getFloor() && Math.floorMod(r + (int) (time * 8), 3) == 0 ? '1' : '|';
                frame.set(col, r, i < run.getFloor() ? '1' : c, ink.red(), ink.green(), ink.blue(), ink.brightness());
            }
        }
        for (int i = 0; i < nodes.size(); i++) drawNode(frame, i, time);
    }

    private void drawNode(GlyphFrame frame, int i, float time) {
        Region r = nodes.get(i);
        boolean done = i < run.getFloor();
        boolean current = i == run.getFloor();
        Encounters.Kind kind = run.kindAt(i);
        Ink kindInk = switch (kind) {
            case NORMAL -> NAME;
            case ELITE -> ELITE;
            case BOSS -> BOSS;
        };
        Ink ink = done ? DONE : current ? kindInk : dim(kindInk);

        boolean hover = current && r.contains(pointer.col(), pointer.row());
        Panel.clear(frame, r, current ? (hover ? Panel.HIGHLIGHT_BG : new float[]{0.035f, 0.055f, 0.08f}) : Panel.PANEL_BG);
        float pulse = current ? 0.75f + 0.25f * (float) Math.sin(time * 4) : 1f;
        Panel.border(frame, r, current ? new Ink(CURRENT.red(), CURRENT.green(), CURRENT.blue(), pulse, 0.8f) : ink);

        String label = switch (kind) {
            case NORMAL -> "FIGHT " + (i + 1);
            case ELITE -> "ELITE";
            case BOSS -> "BOSS";
        };
        BigText.draw(frame, r.col() + 3, r.row() + 2, label, ink, 31 + i);
        String status = done ? "CLEARED" : current ? "NEXT" : "";
        if (!status.isEmpty()) Text.right(frame, r.lastCol() - 2, r.lastRow() - 1, status, TextSize.SMALL, ink);
        if (done || current) {
            String name = run.getFights().get(i).name().toUpperCase();
            Text.draw(frame, r.col() + 3, r.lastRow() - 1, name, TextSize.SMALL, done ? DONE : Ink.TEXT);
        }
    }

    private void drawPreview(GlyphFrame frame, float time) {
        EnemyDef enemy = run.nextEnemy();
        String name = enemy.name().toUpperCase();
        BigText.draw(frame, preview.centreCol(BigText.width(name)), 4, name, NAME, 5);

        Encounters.Kind kind = run.kindAt(run.getFloor());
        String sub = (kind == Encounters.Kind.NORMAL ? "" : kind.name() + "   ")
                + "HP " + enemy.maxHp() + "   ARMOUR " + enemy.armour();
        Text.centre(frame, preview.centreCol(1), 12, sub, TextSize.MEDIUM, Ink.TEXT);
        if (!enemy.parts().isEmpty()) {
            String parts = "BREAKABLE: " + String.join("  ", enemy.parts().stream().map(p -> p.name().toUpperCase()).toList());
            Text.centre(frame, preview.centreCol(1), 14, parts, TextSize.SMALL, Ink.ACTIVE);
        }

        boolean hover = fightButton.contains(pointer.col(), pointer.row());
        Panel.clear(frame, fightButton, hover ? Panel.HIGHLIGHT_BG : Panel.PANEL_BG);
        Panel.border(frame, fightButton, hover ? Ink.SELECTED : Ink.IDLE);
        String label = "FIGHT";
        BigText.draw(frame, fightButton.centreCol(BigText.width(label)), fightButton.row() + 1, label,
                hover ? Ink.SELECTED : Ink.TITLE, 77);
        String hint = "ENTER";
        Text.centre(frame, fightButton.centreCol(1), fightButton.lastRow() + 2, hint, TextSize.MEDIUM, Ink.HINT);
    }

    private static Ink dim(Ink ink) {
        return new Ink(ink.red(), ink.green(), ink.blue(), ink.brightness() * 0.5f, ink.onesBias());
    }
}
