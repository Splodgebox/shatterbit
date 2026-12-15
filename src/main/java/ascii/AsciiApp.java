package ascii;

import ascii.audio.Audio;
import ascii.audio.GdxAudio;
import ascii.render.CodeFont;
import ascii.render.GlyphFrame;
import ascii.render.GridRenderer;
import ascii.game.EnemyDef;
import ascii.screen.FightScreen;
import ascii.screen.MenuScreen;
import ascii.screen.Pointer;
import ascii.screen.RunScreens;
import ascii.screen.Screen;
import ascii.screen.ScreenHost;
import ascii.screen.SettingsScreen;
import ascii.ui.BigText;
import ascii.ui.Ink;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;

import java.util.zip.Deflater;

public final class AsciiApp extends ApplicationAdapter implements ScreenHost, WindowChrome.Actions {
    public static final int CELL_W = ascii.render.Cells.W;
    public static final int CELL_H = ascii.render.Cells.H;
    public static final int LOGICAL_W = 1600, LOGICAL_H = 900;
    // The old working title, kept so saved settings survive the rename to Shatterbit.
    private static final String PREFS = "bit-armory", FULLSCREEN_KEY = "display.fullscreen", TUTORIAL_KEY = "tutorial.seen";

    private SpriteBatch batch;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private final Vector2 mouse = new Vector2();
    private WindowChrome chrome;
    private boolean fullscreen;
    private int windowedX, windowedY, windowedW, windowedH;
    private CodeFont font;
    private GridRenderer renderer;
    private GlyphFrame frame;

    private Screen screen;
    private Screen pending;
    private Audio audio = Audio.SILENT;

    private float time = Float.parseFloat(System.getProperty("ascii.time", "0"));
    private float gridLeft, gridTopOffset;
    private int lastCol = -1, lastRow = -1;
    private boolean wasDown;

    private final String screenshotPath = System.getProperty("ascii.screenshot");
    private final int screenshotFrame = Integer.getInteger("ascii.frames", 10);
    private int frameCount;

    @Override
    public void create() {
        batch = new SpriteBatch(8000);
        camera = new OrthographicCamera();
        font = new CodeFont();
        renderer = new GridRenderer(font, CELL_W, CELL_H, 1);

        viewport = new FitViewport(LOGICAL_W, LOGICAL_H, camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        frame = new GlyphFrame(LOGICAL_W / CELL_W, LOGICAL_H / CELL_H);
        gridLeft = (LOGICAL_W - frame.getCols() * CELL_W) / 2f;
        gridTopOffset = (LOGICAL_H - frame.getRows() * CELL_H) / 2f;
        chrome = new WindowChrome(this);
        setWindowIcon();

        // Screenshot runs never go fullscreen: they need the exact 1600 x 900 window.
        boolean wantFullscreen = screenshotPath == null
                ? prefs().getBoolean(FULLSCREEN_KEY, false) : Boolean.getBoolean("ascii.fullscreen");
        if (wantFullscreen) setFullscreen(true);

        if (screenshotPath == null || Boolean.getBoolean("ascii.sound")) {
            audio = new GdxAudio();
            audio.setMuted(Boolean.getBoolean("ascii.mute"));
        }

        int select = Integer.getInteger("ascii.select", 0);
        screen = switch (System.getProperty("ascii.screen", "title")) {
            case "fight" -> new FightScreen(this, FightScreen.newSeed(), switch (System.getProperty("ascii.enemy", "sentinel")) {
                case "wisp" -> EnemyDef.WISP;
                case "scuttler" -> EnemyDef.SCUTTLER;
                case "warden" -> EnemyDef.WARDEN;
                case "knight" -> EnemyDef.KNIGHT;
                default -> EnemyDef.SENTINEL;
            });
            case "tutorial" -> FightScreen.tutorial(this);
            case "newrun" -> MenuScreen.title(this).askAboutTutorial();
            case "run" -> RunScreens.devRun(this, Integer.getInteger("ascii.runfights", 0));
            case "settings" -> new SettingsScreen(this, () -> show(MenuScreen.title(this).select(3))).select(select);
            case "gallery" -> MenuScreen.gallery(this).select(select);
            default -> MenuScreen.title(this).select(select);
        };
        screen.shown();
    }

    @Override
    public void show(Screen next) {
        pending = next;
    }

    @Override
    public void quit() {
        Gdx.app.exit();
    }

    @Override
    public Audio audio() {
        return audio;
    }

    private static void setWindowIcon() {
        if (!(Gdx.graphics instanceof Lwjgl3Graphics g)) return;
        Pixmap[] icons = new Pixmap[ascii.render.AppIcon.SIZES.length];
        for (int i = 0; i < icons.length; i++) {
            int size = ascii.render.AppIcon.SIZES[i];
            int[] px = ascii.render.AppIcon.pixels(size);
            icons[i] = new Pixmap(size, size, Pixmap.Format.RGBA8888);
            icons[i].setBlending(Pixmap.Blending.None);
            for (int p = 0; p < px.length; p++) icons[i].drawPixel(p % size, p / size, px[p]);
        }
        g.getWindow().setIcon(icons);
        for (Pixmap pm : icons) pm.dispose();
    }

    private boolean tutorialSeenThisSession;

    @Override
    public boolean tutorialSeen() {
        if (screenshotPath != null) return tutorialSeenThisSession;
        return tutorialSeenThisSession || prefs().getBoolean(TUTORIAL_KEY, false);
    }

    @Override
    public void markTutorialSeen() {
        tutorialSeenThisSession = true;
        if (screenshotPath == null) prefs().putBoolean(TUTORIAL_KEY, true).flush();
    }

    private static Preferences prefs() {
        return Gdx.app.getPreferences(PREFS);
    }

    @Override
    public boolean isFullscreen() {
        return fullscreen;
    }

    @Override
    public void setFullscreen(boolean on) {
        if (on == fullscreen || !(Gdx.graphics instanceof Lwjgl3Graphics g)) return;
        Lwjgl3Window window = g.getWindow();
        if (on) {
            windowedX = window.getPositionX();
            windowedY = window.getPositionY();
            windowedW = Gdx.graphics.getWidth();
            windowedH = Gdx.graphics.getHeight();
            Graphics.Monitor monitor = Gdx.graphics.getMonitor();
            Graphics.DisplayMode mode = Gdx.graphics.getDisplayMode(monitor);
            Gdx.graphics.setWindowedMode(mode.width, mode.height);
            window.setPosition(monitor.virtualX, monitor.virtualY);
        } else {
            Gdx.graphics.setWindowedMode(windowedW, windowedH);
            window.setPosition(windowedX, windowedY);
        }
        fullscreen = on;
        if (screenshotPath == null) {
            prefs().putBoolean(FULLSCREEN_KEY, on).flush();
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) viewport.update(width, height, true);
    }

    @Override
    public int cols() {
        return frame.getCols();
    }

    @Override
    public int rows() {
        return frame.getRows();
    }

    private Pointer readPointer() {
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        int col = (int) Math.floor((mouse.x - gridLeft) / CELL_W);
        int row = (int) Math.floor((LOGICAL_H - mouse.y - gridTopOffset) / CELL_H);
        boolean down = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        boolean pressed = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean released = wasDown && !down;
        boolean moved = col != lastCol || row != lastRow;
        wasDown = down;
        lastCol = col;
        lastRow = row;
        return new Pointer(col, row, down, pressed, released, moved);
    }

    @Override
    public void render() {
        if (pending != null) {
            screen = pending;
            pending = null;
            screen.shown();
        }
        float delta = screenshotPath == null ? Gdx.graphics.getDeltaTime() : 1f / 60f;
        time += delta;
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) audio.setMuted(!audio.isMuted());
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            setFullscreen(!fullscreen);
        }
        audio.update(delta);

        Pointer pointer = screenshotPath == null ? readPointer() : Pointer.NONE;
        screen.update(chrome.update(pointer, frame.getCols()), time);
        frame.clear();
        screen.compose(frame, time);
        if (audio.isMuted() && audio != Audio.SILENT) {
            ascii.ui.Text.right(frame, frame.getCols() - WindowChrome.width() - 3, 1, "MUTED  [M]", ascii.render.TextSize.SMALL, Ink.HINT);
        }
        chrome.draw(frame, frame.getCols());

        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        renderer.draw(batch, frame, gridLeft, LOGICAL_H - gridTopOffset);
        batch.end();

        if (screenshotPath != null && ++frameCount == screenshotFrame) saveScreenshot();
    }

    private void saveScreenshot() {
        int bw = Gdx.graphics.getBackBufferWidth();
        int bh = Gdx.graphics.getBackBufferHeight();
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, bw, bh);
        PixmapIO.writePNG(Gdx.files.absolute(screenshotPath), pm, Deflater.DEFAULT_COMPRESSION, true);
        pm.dispose();
        Gdx.app.exit();
    }

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
        audio.dispose();
    }
}
