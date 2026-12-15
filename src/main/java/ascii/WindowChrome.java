package ascii;

import ascii.render.GlyphFrame;
import ascii.scene.Region;
import ascii.screen.Pointer;
import ascii.ui.Ink;
import ascii.ui.Panel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window;

import java.util.List;

final class WindowChrome {
    interface Actions {
        boolean isFullscreen();

        void setFullscreen(boolean on);

        void quit();
    }

    private enum Button { MINIMISE, FULLSCREEN, CLOSE }

    private static final int BUTTON_W = 7, BUTTON_H = 3, STRIP_ROWS = 2;

    private static final List<String> MINIMISE = List.of(".....", ".....", "11111");
    private static final List<String> EXPAND = List.of("11111", "1...1", "11111");
    private static final List<String> SHRINK = List.of("11.11", "1...1", "11.11");
    private static final List<String> CLOSE = List.of("11.11", "..1..", "11.11");

    private static final Ink ICON = new Ink(0.70f, 0.82f, 0.95f, 0.95f, 1f);
    private static final Ink ICON_HOVER = new Ink(1f, 1f, 1f, 1f, 1f);
    private static final float[] CLOSE_BG = {0.62f, 0.10f, 0.10f};

    private final Actions actions;
    private Button hovered, pressed;
    private boolean overStrip, draggingWindow;
    private int grabX, grabY;

    WindowChrome(Actions actions) {
        this.actions = actions;
    }

    private static Region area(Button b, int cols) {
        return new Region(cols - (Button.values().length - b.ordinal()) * BUTTON_W, 0, BUTTON_W, BUTTON_H);
    }

    private static Button buttonAt(int col, int row, int cols) {
        for (Button b : Button.values()) if (area(b, cols).contains(col, row)) return b;
        return null;
    }

    Pointer update(Pointer p, int cols) {
        hovered = buttonAt(p.col(), p.row(), cols);
        overStrip = hovered == null && p.row() >= 0 && p.row() < STRIP_ROWS && p.col() >= 0 && p.col() < cols
                && !actions.isFullscreen();

        if (p.pressed()) {
            if (hovered != null) pressed = hovered;
            else if (overStrip) {
                draggingWindow = true;
                grabX = Gdx.input.getX();
                grabY = Gdx.input.getY();
            }
        }
        boolean owned = pressed != null || draggingWindow;

        if (draggingWindow) {
            if (!p.down()) draggingWindow = false;
            else moveWindow();
        }
        if (pressed != null && !p.down()) {
            if (pressed == hovered) press(pressed);
            pressed = null;
        }
        return owned ? Pointer.NONE : p;
    }

    private void moveWindow() {
        if (!(Gdx.graphics instanceof Lwjgl3Graphics g)) return;
        int dx = Gdx.input.getX() - grabX, dy = Gdx.input.getY() - grabY;
        if (dx == 0 && dy == 0) return;
        Lwjgl3Window w = g.getWindow();
        w.setPosition(w.getPositionX() + dx, w.getPositionY() + dy);
    }

    private void press(Button b) {
        switch (b) {
            case MINIMISE -> {
                if (Gdx.graphics instanceof Lwjgl3Graphics g) g.getWindow().iconifyWindow();
            }
            case FULLSCREEN -> actions.setFullscreen(!actions.isFullscreen());
            case CLOSE -> actions.quit();
        }
    }

    void draw(GlyphFrame frame, int cols) {
        if (overStrip || draggingWindow) {
            Panel.fill(frame, new Region(0, 0, cols, STRIP_ROWS), Panel.HIGHLIGHT_BG);
        }
        for (Button b : Button.values()) {
            Region r = area(b, cols);
            boolean hot = b == hovered || b == pressed;
            Panel.clear(frame, r, Panel.PANEL_BG);
            if (hot) {
                if (b == Button.CLOSE) {
                    for (int y = r.row(); y <= r.lastRow(); y++) {
                        for (int x = r.col(); x <= r.lastCol(); x++) frame.setBackground(x, y, CLOSE_BG[0], CLOSE_BG[1], CLOSE_BG[2]);
                    }
                } else {
                    Panel.fill(frame, r, Panel.HIGHLIGHT_BG);
                }
            }
            List<String> icon = switch (b) {
                case MINIMISE -> MINIMISE;
                case FULLSCREEN -> actions.isFullscreen() ? SHRINK : EXPAND;
                case CLOSE -> CLOSE;
            };
            Ink ink = hot ? ICON_HOVER : ICON;
            for (int y = 0; y < icon.size(); y++) {
                String line = icon.get(y);
                for (int x = 0; x < line.length(); x++) {
                    if (line.charAt(x) != '1') continue;
                    frame.set(r.col() + 1 + x, r.row() + y, '1', ink.red(), ink.green(), ink.blue(), ink.brightness());
                }
            }
        }
    }

    static int width() {
        return Button.values().length * BUTTON_W;
    }
}
