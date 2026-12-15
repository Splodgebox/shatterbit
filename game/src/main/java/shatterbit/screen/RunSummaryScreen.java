package shatterbit.screen;

import shatterbit.content.Materials;
import bitgrid.screen.Pointer;
import bitgrid.screen.Screen;
import bitgrid.screen.ScreenHost;
import shatterbit.audio.Sfx;
import bitgrid.render.TextSize;
import bitgrid.ui.Text;
import bitgrid.content.ContentGrid;
import bitgrid.content.Material;
import shatterbit.game.Encounters;
import shatterbit.game.Run;
import bitgrid.render.GlyphFrame;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Region;
import bitgrid.ui.BigText;
import bitgrid.ui.Ink;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import java.util.List;

public final class RunSummaryScreen implements Screen {
    private static final int SEED = 777;
    private static final Ink WON = new Ink(0.45f, 1.00f, 0.55f, 1.00f, 0.8f);
    private static final Ink LOST = new Ink(1.00f, 0.40f, 0.35f, 1.00f, 0.8f);

    private final ScreenHost host;
    private final Run run;
    private final Region panel, arena;
    private final ContentGrid background;

    public RunSummaryScreen(ScreenHost host, Run run) {
        this.host = host;
        this.run = run;
        this.panel = new Region(0, 0, RunPanel.COLS, host.rows());
        this.arena = new Region(RunPanel.COLS, 0, host.cols() - RunPanel.COLS, host.rows());
        this.background = ContentGrid.filled(host.cols(), host.rows(), Materials.BACKGROUND);
    }

    @Override
    public void update(Pointer p, float time) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            host.show(MenuScreen.title(host));
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || p.pressed()) {
            host.audio().play(Sfx.UI_SELECT);
            host.show(RunScreens.newRun(host));
        }
    }

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, arena);
        RunPanel.draw(frame, panel, run, List.of("ENTER  NEW RUN", "ESC    MENU"));

        boolean won = run.getPhase() == Run.Phase.WON;
        Ink headInk = won ? WON : LOST;
        String head = won ? "RUN COMPLETE" : "RUN OVER";
        BigText.draw(frame, arena.centreCol(BigText.width(head)), 12, head, headInk, 3);
        String sub = won
                ? "ALL " + run.getFights().size() + " FIGHTS CLEARED"
                : "DESTROYED BY THE " + run.nextEnemy().name().toUpperCase() + " IN FIGHT " + (run.getFloor() + 1);
        Text.centre(frame, arena.centreCol(1), 22, sub, TextSize.MEDIUM, Ink.TEXT);

        drawProgressBits(frame, 30);

        String[] lines = {
                "FIGHTS WON       " + run.getFightsWon(),
                "TURNS            " + run.getTurns(),
                "CARDS PLAYED     " + run.getCardsPlayed(),
                "DAMAGE DEALT     " + run.getDamageDealt(),
                "WEAK POINT HITS  " + run.getWeakPointHits(),
                "DAMAGE TAKEN     " + run.getDamageTaken(),
                "HP RECOVERED     " + run.getHpHealed(),
                "DECK SIZE        " + run.getDeck().size(),
        };
        int width = 0;
        for (String l : lines) width = Math.max(width, Text.cols(l, TextSize.MEDIUM));
        int col = arena.centreCol(width);
        for (int i = 0; i < lines.length; i++) Text.draw(frame, col, 48 + i * 3, lines[i], TextSize.MEDIUM, Ink.TEXT);

        String hint = "ENTER  NEW RUN       ESC  MENU";
        Text.centre(frame, arena.centreCol(1), 82, hint, TextSize.MEDIUM, Ink.SELECTED);
    }

    private void drawProgressBits(GlyphFrame frame, int row) {
        int n = run.getFights().size();
        int step = 14;
        int left = arena.centreCol((n - 1) * step + 5);
        for (int i = 0; i < n; i++) {
            boolean cleared = i < run.getFightsWon();
            boolean fatal = !cleared && i == run.getFloor() && run.getPhase() == Run.Phase.LOST;
            Ink ink = cleared ? WON : fatal ? LOST : Ink.MUTED;
            int col = left + i * step;
            BigText.draw(frame, col, row, cleared ? "1" : "0", ink, 50 + i);
            String label = run.kindAt(i) == Encounters.Kind.NORMAL ? "F" + (i + 1) : run.kindAt(i).name();
            Text.centre(frame, col + 2, row + 9, label, TextSize.SMALL, ink);
        }
    }
}
