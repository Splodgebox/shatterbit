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
import bitgrid.effects.Effect;
import bitgrid.effects.EffectContext;
import bitgrid.effects.LightSweep;
import shatterbit.game.EnemyDef;
import bitgrid.render.GlyphFrame;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Placement;
import bitgrid.scene.Region;
import bitgrid.ui.BigText;
import bitgrid.ui.Ink;
import shatterbit.ui.Logo;
import bitgrid.ui.Menu;
import bitgrid.ui.Panel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import java.util.List;

public final class MenuScreen implements Screen {
    private static final int SEED = 1337;

    public record Item(String label, String mask, Runnable action) {}

    private final List<Item> items;
    private final ScreenHost host;
    private final Runnable onBack;
    private final Menu menu;
    private final Region full, panel, viewer;
    private final ContentGrid background;
    private final List<Effect> effects = List.of(BitFlicker.idle(), LightSweep.over(Materials.BLADE));
    private final boolean logo;
    private boolean asking;
    private int answer;
    private static final String[] ANSWERS = {"YES, SHOW ME HOW", "NO, START THE RUN"};

    private static final int LOGO_TOP = 4, LOGO_BAND = 26;
    private static final String TAGLINE = "BREAK THEM BIT BY BIT";

    private MenuScreen(ScreenHost host, String title, List<Item> items, Runnable onBack, List<String> hints) {
        this(host, title, items, onBack, hints, false);
    }

    private MenuScreen(ScreenHost host, String title, List<Item> items, Runnable onBack, List<String> hints, boolean logo) {
        this.host = host;
        this.logo = logo;
        this.items = items;
        this.onBack = onBack;
        this.menu = new Menu(title, items.stream().map(Item::label).toList(), hints);
        int panelCols = menu.preferredWidth() + 1;
        this.full = new Region(0, 0, host.cols(), host.rows());
        this.panel = new Region(0, 0, panelCols, host.rows());
        this.viewer = new Region(panelCols, 0, host.cols() - panelCols, host.rows());
        this.background = ContentGrid.filled(host.cols(), host.rows(), Materials.BACKGROUND);
    }

    public static MenuScreen title(ScreenHost host) {
        MenuScreen[] self = new MenuScreen[1];
        self[0] = new MenuScreen(host, "", List.of(
                new Item("NEW RUN", "sentinel.txt", () -> {
                    if (Tutorial.seen(host)) host.show(RunScreens.newRun(host));
                    else self[0].askAboutTutorial();
                }),
                new Item("TUTORIAL", "character.txt", () -> host.show(FightScreen.tutorial(host))),
                new Item("GALLERY", "scuttler.txt", () -> host.show(gallery(host))),
                new Item("SETTINGS", "wisp.txt", () -> host.show(new SettingsScreen(host, () -> host.show(title(host).select(3))))),
                new Item("QUIT", null, host::quit)),
                host::quit,
                List.of("UP/DOWN  MOVE", "ENTER    SELECT", "ESC      QUIT"),
                true);
        return self[0];
    }

    public MenuScreen askAboutTutorial() {
        asking = true;
        answer = 0;
        return this;
    }

    public static MenuScreen gallery(ScreenHost host) {
        Runnable back = () -> host.show(title(host));
        return new MenuScreen(host, "GALLERY", List.of(
                new Item("SWORD", "sword.txt", null),
                new Item("CHARACTER", "character.txt", null),
                new Item("SENTINEL", "sentinel.txt", () -> host.show(new FightScreen(host, FightScreen.newSeed(), EnemyDef.SENTINEL))),
                new Item("WISP", "wisp.txt", () -> host.show(new FightScreen(host, FightScreen.newSeed(), EnemyDef.WISP))),
                new Item("SCUTTLER", "scuttler.txt", () -> host.show(new FightScreen(host, FightScreen.newSeed(), EnemyDef.SCUTTLER))),
                new Item("WARDEN", "warden.txt", () -> host.show(new FightScreen(host, FightScreen.newSeed(), EnemyDef.WARDEN))),
                new Item("KNIGHT", "knight.txt", () -> host.show(new FightScreen(host, FightScreen.newSeed(), EnemyDef.KNIGHT))),
                new Item("BACK", null, back)),
                back,
                List.of("UP/DOWN  MOVE", "ENTER    PRACTICE FIGHT", "ESC      BACK"));
    }

    public MenuScreen select(int index) {
        menu.select(index);
        return this;
    }

    @Override
    public void shown() {
        host.audio().music(Track.TITLE);
    }

    @Override
    public void update(Pointer pointer, float time) {
        if (asking) {
            updateQuestion(pointer);
            return;
        }
        int before = menu.getCursor();
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            onBack.run();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) menu.up();
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) menu.down();

        int hovered = menu.entryAt(panel, pointer.col(), pointer.row());
        if (hovered >= 0 && pointer.moved()) menu.select(hovered);

        boolean enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        boolean click = pointer.pressed() && hovered >= 0;
        if (click) menu.select(hovered);
        if (enter || click) {
            Runnable action = items.get(menu.getCursor()).action();
            if (action != null) {
                host.audio().play(Sfx.UI_SELECT);
                action.run();
            }
            return;
        }
        if (menu.getCursor() != before) host.audio().play(Sfx.UI_MOVE);
    }

    private Region questionBox() {
        return new Region(viewer.centreCol(118), 26, 118, 40);
    }

    private Region answerButton(int i) {
        Region box = questionBox();
        int w = 50;
        int gap = 8;
        int left = box.centreCol(2 * w + gap);
        return new Region(left + i * (w + gap), box.row() + 28, w, 7);
    }

    private void updateQuestion(Pointer pointer) {
        int before = answer;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            asking = false;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)
                || Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) answer = 0;
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)
                || Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) answer = 1;
        int hovered = -1;
        for (int i = 0; i < ANSWERS.length; i++) if (answerButton(i).contains(pointer.col(), pointer.row())) hovered = i;
        if (hovered >= 0 && pointer.moved()) answer = hovered;
        boolean enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (enter || (pointer.pressed() && hovered >= 0)) {
            if (hovered >= 0) answer = hovered;
            host.audio().play(Sfx.UI_SELECT);
            if (answer == 0) {
                host.show(FightScreen.tutorial(host));
            } else {
                Tutorial.markSeen(host);
                host.show(RunScreens.newRun(host));
            }
            return;
        }
        if (answer != before) host.audio().play(Sfx.UI_MOVE);
    }

    private void drawQuestion(GlyphFrame frame) {
        Region box = questionBox();
        Panel.clear(frame, box, Panel.PANEL_BG);
        Panel.border(frame, box, Ink.TITLE);
        int mid = box.centreCol(1);
        Text.centre(frame, mid, box.row() + 4, "FIRST TIME PLAYING?", TextSize.LARGE, Ink.ACTIVE);
        String[] lines = {
                "THE TUTORIAL IS ONE PRACTICE FIGHT THAT SHOWS YOU",
                "HOW TO PLAY CARDS, BLOCK AND BREAK ENEMY PARTS.",
                "",
                "YOU CAN REPLAY IT ANY TIME FROM THE MENU.",
        };
        for (int i = 0; i < lines.length; i++) Text.centre(frame, mid, box.row() + 11 + i * 3, lines[i], TextSize.MEDIUM, Ink.TEXT);
        for (int i = 0; i < ANSWERS.length; i++) {
            Region b = answerButton(i);
            boolean on = i == answer;
            Panel.clear(frame, b, on ? Panel.HIGHLIGHT_BG : Panel.PANEL_BG);
            Panel.border(frame, b, on ? Ink.SELECTED : Ink.IDLE);
            Text.centre(frame, b.centreCol(1), b.row() + 3, ANSWERS[i], TextSize.MEDIUM, on ? Ink.SELECTED : Ink.IDLE);
        }
        Text.centre(frame, mid, box.lastRow() - 2, "ARROWS CHOOSE   ENTER CONFIRM   ESC CANCEL", TextSize.SMALL, Ink.HINT);
    }

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, viewer);
        menu.draw(frame, panel, SEED);

        Item item = items.get(menu.getCursor());
        ContentGrid grid = item.mask() == null ? null : Masks.get(item.mask());
        Placement subject = null;
        if (grid != null) {
            int top = logo ? LOGO_BAND + (viewer.rows() - LOGO_BAND - grid.getRows()) / 2 : viewer.centreRow(grid.getRows());
            subject = new Placement(grid, viewer.centreCol(grid.getCols()), Math.max(logo ? LOGO_BAND : 0, top));
            ContentPainter.paint(frame, grid, subject.col(), subject.row(), SEED, viewer);
        }

        EffectContext ctx = new EffectContext(full, subject, time);
        for (Effect effect : effects) effect.apply(frame, ctx);

        if (logo) {
            Logo.draw(frame, viewer.centreCol(Logo.width()), LOGO_TOP, time);
            Text.centre(frame, viewer.centreCol(1), LOGO_TOP + Logo.HEIGHT + 3, TAGLINE, TextSize.MEDIUM, Ink.HINT);
        }
        if (grid != null) {
            Text.draw(frame, viewer.col() + 3, viewer.lastRow() - 1,
                    item.mask().toUpperCase() + "  " + grid.getCols() + "X" + grid.getRows(), TextSize.SMALL, Ink.HINT);
        }
        if (asking) drawQuestion(frame);
    }
}
