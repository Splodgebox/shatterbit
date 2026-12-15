package shatterbit.screen;

import shatterbit.content.Materials;
import bitgrid.screen.Pointer;
import bitgrid.screen.Screen;
import bitgrid.screen.ScreenHost;
import bitgrid.audio.Audio;
import bitgrid.render.TextSize;
import bitgrid.ui.Text;
import bitgrid.audio.Channel;
import shatterbit.audio.Sfx;
import bitgrid.audio.VolumeLevels;
import bitgrid.content.ContentGrid;
import bitgrid.content.Material;
import bitgrid.effects.BitFlicker;
import bitgrid.effects.Effect;
import bitgrid.effects.EffectContext;
import bitgrid.render.GlyphFrame;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Region;
import bitgrid.ui.BigText;
import bitgrid.ui.Ink;
import bitgrid.ui.Panel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import java.util.List;

public final class SettingsScreen implements Screen {
    private static final int SEED = 4242;

    private static final int CONTENT_W = 186;
    private static final int FIRST_ROW = 13;
    private static final int ROW_SPACING = 10;
    private static final int ARROW_DX = 4;
    private static final int LABEL_DX = 12;
    private static final int BAR_DX = 66;
    private static final int SEGMENT_W = 7;
    private static final int SEGMENT_STEP = SEGMENT_W + 2;
    private static final int BAR_W = VolumeLevels.STEPS * SEGMENT_STEP - 2;
    private static final int VALUE_DX = BAR_DX + BAR_W + 8;

    private static final Ink BAR_ON = new Ink(0.45f, 0.85f, 1.00f, 0.95f, 0.75f);
    private static final Ink BAR_ON_IDLE = new Ink(0.40f, 0.62f, 0.80f, 0.70f, 0.70f);
    private static final Ink BAR_OFF = new Ink(0.40f, 0.50f, 0.62f, 0.22f, 0.40f);

    private record Row(String label, Channel channel) {
        boolean isSlider() {
            return channel != null;
        }
    }

    private static final List<Row> ROWS = List.of(
            new Row(Channel.MASTER.label, Channel.MASTER),
            new Row(Channel.MUSIC.label, Channel.MUSIC),
            new Row(Channel.EFFECTS.label, Channel.EFFECTS),
            new Row("MUTE", null),
            new Row("SCREEN", null),
            new Row("BACK", null));
    private static final int MUTE = 3, SCREEN = 4, BACK = 5;

    private final ScreenHost host;
    private final Runnable onBack;
    private final Region full, box;
    private final int left;
    private final ContentGrid background;
    private final List<Effect> effects = List.of(BitFlicker.idle());
    private int cursor;
    private boolean dragging;

    public SettingsScreen(ScreenHost host, Runnable onBack) {
        this.host = host;
        this.onBack = onBack;
        this.full = new Region(0, 0, host.cols(), host.rows());
        this.left = (host.cols() - CONTENT_W) / 2;
        int boxRows = FIRST_ROW + (ROWS.size() - 1) * ROW_SPACING + BigText.HEIGHT + 12;
        this.box = new Region(left - 4, 8, CONTENT_W + 8, Math.min(host.rows() - 12, boxRows));
        this.background = ContentGrid.filled(host.cols(), host.rows(), Materials.BACKGROUND);
    }

    public SettingsScreen select(int index) {
        cursor = Math.floorMod(index, ROWS.size());
        return this;
    }

    private Audio audio() {
        return host.audio();
    }

    private int rowTop(int i) {
        return box.row() + FIRST_ROW + i * ROW_SPACING;
    }

    private int rowAt(int col, int r) {
        if (col < box.col() || col > box.lastCol()) return -1;
        for (int i = 0; i < ROWS.size(); i++) {
            int top = rowTop(i) - 2;
            if (r >= top && r < top + BigText.HEIGHT + 4) return i;
        }
        return -1;
    }

    private int stepsAt(int col) {
        int x = col - (left + BAR_DX);
        if (x < 0) return 0;
        return Math.min(VolumeLevels.STEPS, x / SEGMENT_STEP + 1);
    }

    @Override
    public void update(Pointer p, float time) {
        int before = cursor;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            back();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) cursor = Math.floorMod(cursor - 1, ROWS.size());
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) cursor = Math.floorMod(cursor + 1, ROWS.size());

        Row row = ROWS.get(cursor);
        if (row.isSlider()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) nudge(row.channel(), -1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) nudge(row.channel(), 1);
        }

        int hovered = rowAt(p.col(), p.row());
        if (!dragging && hovered >= 0 && p.moved()) cursor = hovered;

        if (p.pressed() && hovered >= 0) {
            cursor = hovered;
            if (ROWS.get(hovered).isSlider()) dragging = true;
            else {
                activate(hovered);
                return;
            }
        }
        if (dragging) {
            if (!p.down()) dragging = false;
            else setSteps(ROWS.get(cursor).channel(), stepsAt(p.col()));
        }

        boolean enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (enter && !row.isSlider()) {
            activate(cursor);
            return;
        }
        if (cursor != before) audio().play(Sfx.UI_MOVE);
    }

    private void activate(int index) {
        if (index == MUTE) {
            audio().setMuted(!audio().isMuted());
            audio().play(Sfx.UI_SELECT);
        } else if (index == SCREEN) {
            audio().play(Sfx.UI_SELECT);
            host.setFullscreen(!host.isFullscreen());
        } else if (index == BACK) {
            back();
        }
    }

    private void back() {
        audio().play(Sfx.UI_SELECT);
        onBack.run();
    }

    private int steps(Channel c) {
        return Math.round(audio().volume(c) * VolumeLevels.STEPS);
    }

    private void nudge(Channel c, int delta) {
        setSteps(c, steps(c) + delta);
    }

    private void setSteps(Channel c, int n) {
        int clamped = Math.max(0, Math.min(VolumeLevels.STEPS, n));
        if (clamped == steps(c)) return;
        audio().setVolume(c, clamped / (float) VolumeLevels.STEPS);
        if (c != Channel.MUSIC) audio().play(Sfx.UI_SELECT);
    }

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, full);
        EffectContext ctx = new EffectContext(full, null, time);
        for (Effect effect : effects) effect.apply(frame, ctx);

        Panel.clear(frame, box, Panel.PANEL_BG);
        Panel.border(frame, box, Ink.MUTED);
        Text.draw(frame, left + ARROW_DX, box.row() + 3, "SETTINGS", TextSize.MEDIUM, Ink.TITLE);

        for (int i = 0; i < ROWS.size(); i++) drawRow(frame, i);

        String status = audio().isMuted() ? "ALL SOUND IS MUTED" : "SETTINGS ARE SAVED AUTOMATICALLY";
        Text.draw(frame, left + ARROW_DX, box.lastRow() - 4, status, TextSize.MEDIUM, audio().isMuted() ? Ink.ACTIVE : Ink.HINT);
        String hints = "UP/DOWN  MOVE     LEFT/RIGHT  CHANGE     CLICK OR DRAG A BAR     M  MUTE     F11  FULLSCREEN     ESC  BACK";
        Text.draw(frame, left + ARROW_DX, box.lastRow() + 2, hints, TextSize.SMALL, Ink.HINT);
    }

    private void drawRow(GlyphFrame frame, int i) {
        Row row = ROWS.get(i);
        int top = rowTop(i);
        boolean selected = i == cursor;
        Ink ink = selected ? Ink.SELECTED : Ink.IDLE;
        if (selected) {
            Panel.fill(frame, new Region(box.col() + 1, top - 2, box.cols() - 2, BigText.HEIGHT + 4), Panel.HIGHLIGHT_BG);
            BigText.draw(frame, left + ARROW_DX, top, ">", ink, SEED + i);
        }
        BigText.draw(frame, left + LABEL_DX, top, row.label(), ink, SEED + i);

        if (row.isSlider()) {
            int n = steps(row.channel());
            Ink on = selected ? BAR_ON : BAR_ON_IDLE;
            if (audio().isMuted()) on = BAR_OFF;
            for (int s = 0; s < VolumeLevels.STEPS; s++) drawSegment(frame, left + BAR_DX + s * SEGMENT_STEP, top, s < n ? on : BAR_OFF, s < n);
            String value = String.valueOf(n * 100 / VolumeLevels.STEPS);
            Text.draw(frame, left + VALUE_DX, top, value, TextSize.HUGE, audio().isMuted() ? Ink.MUTED : selected ? Ink.SELECTED : Ink.TEXT);
        } else if (i == MUTE) {
            String state = audio().isMuted() ? "ON" : "OFF";
            Text.draw(frame, left + BAR_DX, top, state, TextSize.HUGE, audio().isMuted() ? Ink.ACTIVE : ink);
        } else if (i == SCREEN) {
            String state = host.isFullscreen() ? "FULLSCREEN" : "WINDOW";
            Text.draw(frame, left + BAR_DX, top, state, TextSize.HUGE, ink);
        }
    }

    private static void drawSegment(GlyphFrame frame, int col, int row, Ink ink, boolean filled) {
        for (int y = 0; y < BigText.HEIGHT; y++) {
            for (int x = 0; x < SEGMENT_W; x++) {
                int cx = col + x, cy = row + y;
                if (!frame.inBounds(cx, cy)) continue;
                if (filled) {
                    char bit = ContentPainter.hash01(cx, cy, SEED) < ink.onesBias() ? '1' : '0';
                    frame.set(cx, cy, bit, ink.red(), ink.green(), ink.blue(), ink.brightness());
                    float k = ink.brightness() * 0.3f;
                    frame.setBackground(cx, cy, ink.red() * k, ink.green() * k, ink.blue() * k);
                } else if (y == 0 || y == BigText.HEIGHT - 1 || x == 0 || x == SEGMENT_W - 1) {
                    frame.set(cx, cy, '.', ink.red(), ink.green(), ink.blue(), ink.brightness());
                }
            }
        }
    }
}
