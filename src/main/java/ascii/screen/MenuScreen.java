package ascii.screen;

import ascii.audio.Sfx;
import ascii.render.TextSize;
import ascii.ui.Text;
import ascii.audio.Track;
import ascii.content.ContentGrid;
import ascii.content.MaskLibrary;
import ascii.content.Material;
import ascii.effects.BitFlicker;
import ascii.effects.Effect;
import ascii.effects.EffectContext;
import ascii.effects.LightSweep;
import ascii.game.EnemyDef;
import ascii.render.GlyphFrame;
import ascii.scene.ContentPainter;
import ascii.scene.Placement;
import ascii.scene.Region;
import ascii.ui.BigText;
import ascii.ui.Ink;
import ascii.ui.Logo;
import ascii.ui.Menu;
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
    private final List<Effect> effects = List.of(BitFlicker.idle(), LightSweep.blade());
    private final boolean logo;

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
        this.background = ContentGrid.filled(host.cols(), host.rows(), Material.BACKGROUND);
    }

    public static MenuScreen title(ScreenHost host) {
        return new MenuScreen(host, "", List.of(
                new Item("NEW RUN", "sentinel.txt", () -> host.show(RunScreens.newRun(host))),
                new Item("GALLERY", "scuttler.txt", () -> host.show(gallery(host))),
                new Item("SETTINGS", "wisp.txt", () -> host.show(new SettingsScreen(host, () -> host.show(title(host).select(2))))),
                new Item("QUIT", null, host::quit)),
                host::quit,
                List.of("UP/DOWN  MOVE", "ENTER    SELECT", "ESC      QUIT"),
                true);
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

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, viewer);
        menu.draw(frame, panel, SEED);

        Item item = items.get(menu.getCursor());
        ContentGrid grid = item.mask() == null ? null : MaskLibrary.get(item.mask());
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
    }
}
