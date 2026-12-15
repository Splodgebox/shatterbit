package shatterbit.screen;

import shatterbit.content.Masks;
import shatterbit.content.Materials;
import bitgrid.screen.Pointer;
import bitgrid.screen.Screen;
import bitgrid.screen.ScreenHost;
import shatterbit.audio.Sfx;
import shatterbit.audio.SoundCues;
import shatterbit.audio.Track;
import bitgrid.content.Cell;
import bitgrid.content.ContentGrid;
import bitgrid.content.Material;
import bitgrid.effects.BitFlicker;
import bitgrid.effects.Burst;
import bitgrid.effects.Effect;
import bitgrid.effects.EffectContext;
import bitgrid.effects.IntentPulse;
import bitgrid.scene.*;
import shatterbit.game.*;
import shatterbit.game.*;
import shatterbit.game.CombatEvent.*;
import bitgrid.render.GlyphFrame;
import bitgrid.render.TextSize;
import bitgrid.ui.Text;
import bitgrid.scene.ContentPainter;
import bitgrid.scene.Erosion;
import bitgrid.scene.Placement;
import bitgrid.scene.Region;
import bitgrid.ui.*;
import shatterbit.ui.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class FightScreen implements Screen {
    private static final int SEED = 1337;
    private static final int PANEL_COLS = 48;
    private static final int RAISE = 3;
    private static final int LOG_ROWS = 48;

    private static final float BEFORE_ENEMY_ACTS = 0.7f;
    private static final float AFTER_ENEMY_ACTS = 0.9f;
    private static final float DISSOLVE = 1.6f;
    private static final float VICTORY_PANEL_DELAY = DISSOLVE + 0.3f;
    private static final float DEFEAT_PANEL_DELAY = 1.0f;
    private static final float PLAYER_HIT_TINT = 0.35f;
    private static final float HIT_STAGGER = 0.2f;

    private static final Ink HP_FULL = new Ink(0.45f, 1.00f, 0.55f, 0.95f, 0.8f);
    private static final Ink HP_LOW = new Ink(1.00f, 0.40f, 0.35f, 1.00f, 0.8f);
    private static final Ink ENEMY_HP = new Ink(1.00f, 0.35f, 0.35f, 0.95f, 0.8f);
    private static final Ink ENERGY = Ink.ENERGY;
    private static final Ink BLOCK = Ink.BLOCK;
    private static final Ink WEAK = Ink.WEAK;
    private static final Ink NAME = new Ink(0.75f, 0.82f, 0.95f, 0.90f, 0.7f);
    private static final Ink CHARGE = new Ink(1.00f, 0.85f, 0.35f, 1.00f, 0.8f);
    private static final Ink CORRUPT = new Ink(0.55f, 1.00f, 0.35f, 1.00f, 0.8f);
    private static final Ink WHITE = new Ink(1f, 1f, 1f, 1f, 0.8f);

    private final ScreenHost host;
    private final long seed;
    private final Run run;
    private final EnemyLook look;
    private final EnemyDef practiceEnemy;
    private final Region panel, arena, endTurnButton;
    private final int handTop;
    private final ContentGrid background;
    private final ContentGrid enemyGrid;
    private final Placement enemyAt;
    private int[] coreCell;
    private final Map<String, List<Cell>> partCells = new java.util.LinkedHashMap<>();
    private final String[] partOf;
    private int keyTarget;
    private EnemyHit lastHit;
    private boolean partHintDone;
    private final Tutorial tutorial;
    private float stepChangedAt = -10f;
    private int enemyHudBottom = 20;
    private Region intentBox;

    private final BitFlicker flicker = BitFlicker.idle();
    private final IntentPulse intentPulse = new IntentPulse();
    private final List<Effect> bursts = new ArrayList<>();
    private final List<FloatingText> floats = new ArrayList<>();

    private Combat combat;
    private Erosion erosion;
    private CombatLog log;
    private int restarts;
    private int selected;
    private int dragging = -1;
    private Pointer pointer = Pointer.NONE;
    private float now;

    private float enemyStepAt;
    private boolean enemyActedShown;
    private float playerHitAt = -10f;
    private float phaseChangedAt = -10f;
    private float endedAt;
    private float dissolveFrom;

    private int pendingAutoplay = Integer.getInteger("ascii.autoplay", 0);
    private boolean pendingEndTurn = Boolean.getBoolean("ascii.endturn");
    private final int devDrag = Integer.getInteger("ascii.drag", -1);
    private final String devTarget = System.getProperty("ascii.target");

    public FightScreen(ScreenHost host, long seed) {
        this(host, seed, EnemyDef.SENTINEL);
    }

    public FightScreen(ScreenHost host, long seed, EnemyDef enemy) {
        this(host, seed, null, enemy, null);
    }

    public FightScreen(ScreenHost host, Run run) {
        this(host, run.getFloor() * 7919L + 17, run, run.nextEnemy(), null);
    }

    public static FightScreen tutorial(ScreenHost host) {
        Tutorial.markSeen(host);
        Tutorial tutorial = new Tutorial();
        for (int i = Integer.getInteger("ascii.tutorialskip", 0); i > 0; i--) tutorial.acknowledge();
        return new FightScreen(host, Tutorial.SEED, null, EnemyDef.SENTINEL, tutorial);
    }

    private FightScreen(ScreenHost host, long seed, Run run, EnemyDef enemy, Tutorial tutorial) {
        this.host = host;
        this.tutorial = tutorial;
        this.seed = seed;
        this.run = run;
        this.practiceEnemy = enemy;
        this.look = EnemyLook.of(enemy);
        this.panel = new Region(0, 0, PANEL_COLS, host.rows());
        this.arena = new Region(PANEL_COLS, 0, host.cols() - PANEL_COLS, host.rows());
        this.endTurnButton = new Region(3, host.rows() - 12, PANEL_COLS - 7, 5);
        this.handTop = host.rows() - CardView.HEIGHT - 1;
        this.background = ContentGrid.filled(host.cols(), host.rows(), Materials.BACKGROUND);
        this.enemyGrid = Masks.get(look.mask());
        this.enemyAt = new Placement(enemyGrid, arena.centreCol(enemyGrid.getCols()), 4);
        this.partOf = new String[enemyGrid.getCols() * enemyGrid.getRows()];
        for (Part part : enemy.parts()) {
            List<Cell> cells = new ArrayList<>();
            for (Cell cell : enemyGrid.getCells()) {
                if (cell.material().isWeakPoint()) continue;
                for (Region area : look.partAreas(part.id())) {
                    if (area.contains(cell.col(), cell.row())) {
                        cells.add(cell);
                        partOf[cell.row() * enemyGrid.getCols() + cell.col()] = part.id();
                        break;
                    }
                }
            }
            partCells.put(part.id(), cells);
        }
        this.coreCell = weakPointCentre(1);
        start();
    }

    public static long newSeed() {
        return Long.getLong("ascii.seed", System.nanoTime());
    }

    private void start() {
        long s = seed + restarts;
        combat = run != null ? run.startFight() : new Combat(Cards.starterDeck(), practiceEnemy, s);
        erosion = new Erosion(enemyGrid, s);
        log = new CombatLog();
        log.add("A " + combat.getEnemy().getName() + " blocks your path");
        selected = 0;
        dragging = -1;
        bursts.clear();
        floats.clear();
        playerHitAt = -10f;
        phaseChangedAt = -10f;
        keyTarget = 0;
        lastHit = null;
        partHintDone = tutorial != null || combat.getEnemy().getParts().isEmpty() || (run != null && run.getFloor() > 0);
        coreCell = weakPointCentre(1);
        processEvents();
    }

    @Override
    public void shown() {
        playFightMusic();
    }

    private void playFightMusic() {
        boolean boss = combat.getEnemy().getDef().phaseTwo() != null
                || (run != null && run.kindAt(run.getFloor()) == Encounters.Kind.BOSS);
        host.audio().music(boss ? Track.BOSS : Track.BATTLE);
    }

    @Override
    public void update(Pointer p, float time) {
        pointer = p;
        now = time;
        bursts.removeIf(e -> e.finished(now));
        floats.removeIf(f -> f.finished(now));
        runDevAids();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            host.show(MenuScreen.title(host));
            return;
        }
        if (tutorial != null && tutorial.waitingForEnter() && combat.getPhase() == Combat.Phase.PLAYER_TURN) {
            if (keyEnter() || pointer.pressed()) {
                tutorial.acknowledge();
                stepChangedAt = now;
                host.audio().play(Sfx.UI_SELECT);
            }
            return;
        }
        switch (combat.getPhase()) {
            case WON, LOST -> updateEnded();
            case ENEMY_TURN -> updateEnemyTurn();
            case PLAYER_TURN -> updatePlayerTurn();
        }
    }

    private void updateEnded() {
        if (combat.getPhase() == Combat.Phase.WON) {
            float t = Math.min(1f, (now - endedAt) / DISSOLVE);
            erosion.erodeTo(t >= 1f ? 1f : Math.max(erosion.damagedFraction(), dissolveFrom + (1f - dissolveFrom) * t),
                    DamagePattern.NONE, coreCell[0], coreCell[1]);
            if (!erosion.lastChanged().isEmpty()) bursts.add(new Burst(erosion.lastChanged(), now, 0.3f, 1.2f));
        }
        if (endPanelVisible() && (keyEnter() || pointer.pressed())) {
            if (tutorial != null && tutorial.isWon()) {
                host.show(RunScreens.newRun(host));
            } else if (run == null) {
                restarts++;
                start();
                playFightMusic();
            } else {
                run.finishFight(combat);
                host.show(RunScreens.after(host, run));
            }
        }
    }

    private void updateEnemyTurn() {
        if (now < enemyStepAt) return;
        if (!enemyActedShown) {
            combat.enemyAct();
            enemyActedShown = true;
            enemyStepAt = now + AFTER_ENEMY_ACTS;
        } else if (combat.beginPlayerTurn()) {
            floats.add(new FloatingText("YOUR TURN", arena.centreCol(1), handTop + 7, Ink.TITLE, now, 0.9f, null));
            selected = 0;
        }
        processEvents();
    }

    private void updatePlayerTurn() {
        if (devDrag >= 0 && devDrag < hand().size()) {
            simulateDrag(devDrag);
            return;
        }
        List<Region> rects = handRects();
        int hovered = cardAt(rects, pointer.col(), pointer.row());
        if (dragging < 0) {
            if (hovered >= 0 && pointer.moved()) selected = hovered;
            handleKeys();
            if (pointer.pressed() && combat.getPhase() == Combat.Phase.PLAYER_TURN) {
                if (endTurnButton.contains(pointer.col(), pointer.row())) {
                    endTurn();
                } else if (hovered >= 0) {
                    selected = hovered;
                    if (combat.canPlay(hovered) == Combat.PlayResult.OK) {
                        dragging = hovered;
                        host.audio().play(Sfx.CARD_PICK);
                    }
                    else log.add(combat.canPlay(hovered) == Combat.PlayResult.UNPLAYABLE ? "That card can't be played" : "Not enough energy");
                }
            }
        } else if (pointer.released() || !pointer.down()) {
            release();
            dragging = -1;
        }
        selected = Math.max(0, Math.min(selected, hand().size() - 1));
    }

    private boolean keyEnter() {
        return Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
    }

    private void handleKeys() {
        int n = hand().size();
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) {
            selected = Math.max(0, selected - 1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            selected = Math.min(n - 1, selected + 1);
        }
        for (int k = 1; k <= 9; k++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0 + k) && k - 1 < n) selected = k - 1;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            keyTarget = (keyTarget + 1) % (targets().size());
            host.audio().play(Sfx.UI_MOVE);
        }
        if (keyEnter() && selected >= 0 && selected < n) {
            play(selected, hand().get(selected).targeting() == Targeting.ENEMY ? keyAim() : Aim.NONE);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) endTurn();
    }

    private void release() {
        if (dragging >= hand().size()) return;
        Card card = hand().get(dragging);
        if (card.targeting() == Targeting.ENEMY) {
            int ec = pointer.col() - enemyAt.col(), er = pointer.row() - enemyAt.row();
            if (erosion.isLive(ec, er)) play(dragging, aimAt(ec, er));
        } else if (pointer.row() < handTop - 1) {
            play(dragging, Aim.NONE);
        }
    }

    private Aim aimAt(int ec, int er) {
        if (isActiveWeakPoint(ec, er)) return Aim.at(ec, er, true);
        String part = partAt(ec, er);
        return part != null ? Aim.atPart(ec, er, part) : Aim.at(ec, er, false);
    }

    private String partAt(int col, int row) {
        if (col < 0 || row < 0 || col >= enemyGrid.getCols() || row >= enemyGrid.getRows()) return null;
        return partOf[row * enemyGrid.getCols() + col];
    }

    private List<String> targets() {
        List<String> out = new ArrayList<>();
        out.add(null);
        for (Part p : combat.getEnemy().getParts()) if (!combat.getEnemy().isBroken(p.id())) out.add(p.id());
        return out;
    }

    private String keyTargetPart() {
        List<String> t = targets();
        return t.get(Math.min(keyTarget, t.size() - 1));
    }

    private Aim keyAim() {
        String part = keyTargetPart();
        if (part == null) return weakPointAim();
        int[] c = livePartCentre(part);
        return Aim.atPart(c[0], c[1], part);
    }

    private int[] livePartCentre(String part) {
        List<Cell> cells = partCells.getOrDefault(part, List.of());
        List<Cell> live = cells.stream().filter(c -> erosion.isLive(c.col(), c.row())).toList();
        List<Cell> pool = live.isEmpty() ? cells : live;
        int[] mid = centroid(pool);
        Cell best = null;
        int bestD = Integer.MAX_VALUE;
        for (Cell c : pool) {
            int dc = c.col() - mid[0], dr = (c.row() - mid[1]) * 3 / 2, d = dc * dc + dr * dr;
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best == null ? mid : new int[]{best.col(), best.row()};
    }

    private void play(int index, Aim aim) {
        Combat.PlayResult result = combat.play(index, aim);
        if (result == Combat.PlayResult.NOT_ENOUGH_ENERGY) log.add("Not enough energy");
        if (result == Combat.PlayResult.UNPLAYABLE) log.add("That card can't be played");
        processEvents();
    }

    private void endTurn() {
        if (combat.endPlayerTurn()) {
            host.audio().play(Sfx.UI_SELECT);
            dragging = -1;
            enemyActedShown = false;
            enemyStepAt = now + BEFORE_ENEMY_ACTS;
            processEvents();
        }
    }

    private void processEvents() {
        List<CombatEvent> events = combat.drainEvents();
        Enemy enemy = combat.getEnemy();
        int enemyHits = 0, playerHits = 0;
        for (CombatEvent e : events) {
            if (tutorial != null && tutorial.on(e)) stepChangedAt = now;
            Sfx cue = SoundCues.cue(e);
            if (cue != null) {
                int index = e instanceof EnemyHit ? enemyHits : e instanceof PlayerHit ? playerHits : 0;
                host.audio().play(cue, index * HIT_STAGGER);
            }
            switch (e) {
                case EnemyHit hit -> {
                    lastHit = hit;
                    onEnemyHit(hit, enemy, enemyHits++);
                }
                case PartDamaged d -> {
                    partHintDone = true;
                    onPartDamaged(d, Math.max(0, enemyHits - 1));
                }
                case PartBroken b -> onPartBroken(b, Math.max(0, enemyHits - 1));
                case PartRegrown g -> onPartRegrown(g);
                case EnemyStaggered s -> {
                    int[] at = livePartCentre(s.partId());
                    floats.add(new FloatingText("STAGGERED", frameCol(at[0]), frameRow(at[1]), Ink.ACTIVE, now, 1.1f, TextSize.LARGE));
                }
                case PlayerHit hit -> onPlayerHit(hit, playerHits++);
                case PlayerBlocked b -> floats.add(new FloatingText("+" + b.amount() + " BLOCK", arena.col() + 26, handTop - 22, BLOCK, now, 0.9f, TextSize.LARGE));
                case EnemyBlocked b -> {
                    bursts.add(new Burst(zoneCells(Intent.Kind.GUARD), now, 0.5f, 1.0f));
                    List<Cell> guard = zoneCells(Intent.Kind.GUARD);
                    int[] at = guard.isEmpty() ? new int[]{enemyGrid.getCols() / 2, enemyGrid.getRows() / 3} : centroid(guard);
                    floats.add(new FloatingText("+" + b.amount() + " BLOCK", frameCol(at[0]), frameRow(at[1]), BLOCK, now, 1.0f, TextSize.LARGE));
                }
                case EnemyCharged c -> {
                    bursts.add(new Burst(zoneCells(Intent.Kind.CHARGE), now, 0.6f, 1.4f));
                    floats.add(new FloatingText("CHARGING", frameCol(coreCell[0]), frameRow(coreCell[1]) - 4, CHARGE, now, 1.0f, TextSize.MEDIUM));
                }
                case EnemyPhaseChanged pc -> onPhaseChanged(pc);
                case Exposed x -> floats.add(new FloatingText("EXPOSED", frameCol(coreCell[0]), frameRow(coreCell[1]) - 4, WEAK, now, 1.0f, TextSize.MEDIUM));
                case CombatEnded end -> {
                    endedAt = now;
                    host.audio().music(end.won() ? Track.VICTORY : Track.DEFEAT);
                    dissolveFrom = erosion.damagedFraction();
                }
                default -> { }
            }
        }
        log.addAll(events, enemy.getName());
    }

    private void onEnemyHit(EnemyHit hit, Enemy enemy, int index) {
        float at = now + index * HIT_STAGGER;
        float lost = 1f - enemy.getHp() / (float) enemy.getMaxHp();
        if (enemy.isDead()) lost = Math.min(lost, 0.92f);
        erosion.erodeTo(lost, hit.pattern(), hit.aim().col(), hit.aim().row());
        List<Cell> changed = erosion.lastChanged();
        bursts.add(new Burst(changed, at, 0.45f, 1.6f));

        int col, row;
        if (hit.aim().hasCell()) {
            col = frameCol(hit.aim().col());
            row = frameRow(hit.aim().row());
        } else {
            int[] c = centroid(changed);
            col = frameCol(c[0]);
            row = frameRow(c[1]);
        }
        row -= index * 11;
        String text = hit.hpLost() > 0 ? "-" + hit.hpLost() : "BLOCKED";
        floats.add(new FloatingText(text, col, row - 9, hit.weakPoint() ? WEAK : hit.hpLost() > 0 ? Ink.DAMAGE : BLOCK, at, 0.9f, TextSize.HUGE));
        if (hit.weakPoint() && index == 0) floats.add(new FloatingText("WEAK POINT", col, row - 1, WEAK, at, 0.9f, TextSize.MEDIUM));
        if (hit.blocked() > 0 && hit.hpLost() > 0) {
            floats.add(new FloatingText(hit.blocked() + " BLOCKED", col, row + 1, BLOCK, at, 0.9f, TextSize.MEDIUM));
        }
    }

    private void onPartDamaged(PartDamaged d, int index) {
        Part part = combat.getEnemy().getDef().part(d.partId());
        if (part == null) return;
        float worn = 1f - d.remaining() / (float) part.durability();
        DamagePattern pattern = lastHit != null ? lastHit.pattern() : DamagePattern.NONE;
        int col = lastHit != null ? lastHit.aim().col() : -1, row = lastHit != null ? lastHit.aim().row() : -1;
        erosion.erodeWithin(partCells.getOrDefault(d.partId(), List.of()), worn, pattern, col, row);
        float at = now + index * HIT_STAGGER;
        if (!erosion.lastChanged().isEmpty()) bursts.add(new Burst(erosion.lastChanged(), at, 0.4f, 1.4f));
    }

    private void onPartRegrown(PartRegrown g) {
        List<Cell> cells = partCells.getOrDefault(g.partId(), List.of());
        erosion.restoreWithin(cells);
        if (!erosion.lastChanged().isEmpty()) bursts.add(new Burst(erosion.lastChanged(), now, 0.8f, 1.6f));
        int[] centre = centroid(cells);
        floats.add(new FloatingText(g.name().toUpperCase() + " RE-FORMS", frameCol(centre[0]), frameRow(centre[1]),
                CORRUPT, now, 1.8f, TextSize.LARGE));
    }

    private void onPartBroken(PartBroken b, int index) {
        int[] centre = centroid(partCells.getOrDefault(b.partId(), List.of()));
        erosion.erodeWithin(partCells.getOrDefault(b.partId(), List.of()), 1f, DamagePattern.NONE, centre[0], centre[1]);
        float at = now + index * HIT_STAGGER;
        bursts.add(new Burst(erosion.lastChanged(), at, 1.1f, 2.2f));
        floats.add(new FloatingText(b.name().toUpperCase() + " BROKEN", frameCol(centre[0]), frameRow(centre[1]),
                Ink.ACTIVE, at, 1.8f, TextSize.LARGE));
        if (keyTarget >= targets().size()) keyTarget = 0;
    }

    private void onPlayerHit(PlayerHit hit, int index) {
        float at = now + index * HIT_STAGGER;
        playerHitAt = at;
        bursts.add(new Burst(zoneCells(Intent.Kind.ATTACK), at, 0.4f, 1.4f));
        int col = arena.col() + 26, row = handTop - 30 - index * 11;
        String text = hit.hpLost() > 0 ? "-" + hit.hpLost() + " HP" : "BLOCKED";
        floats.add(new FloatingText(text, col, row, hit.hpLost() > 0 ? Ink.HURT : BLOCK, at, 1.1f, TextSize.HUGE));
        if (hit.blocked() > 0 && hit.hpLost() > 0) {
            floats.add(new FloatingText(hit.blocked() + " BLOCKED", col, row + 9, BLOCK, at, 1.1f, TextSize.MEDIUM));
        }
    }

    private List<Cell> zoneCells(Intent.Kind kind) {
        List<Cell> cells = new ArrayList<>();
        for (Cell cell : enemyGrid.getCells()) {
            for (Region zone : look.zonesFor(kind)) {
                if (zone.contains(cell.col(), cell.row())) {
                    cells.add(cell);
                    break;
                }
            }
        }
        return cells;
    }

    private int frameCol(int maskCol) {
        return enemyAt.col() + maskCol;
    }

    private int frameRow(int maskRow) {
        return enemyAt.row() + maskRow;
    }

    private static int[] centroid(List<Cell> cells) {
        if (cells.isEmpty()) return new int[]{0, 0};
        long c = 0, r = 0;
        for (Cell cell : cells) {
            c += cell.col();
            r += cell.row();
        }
        return new int[]{(int) (c / cells.size()), (int) (r / cells.size())};
    }

    private int[] weakPointCentre(int phase) {
        List<Cell> weak = weakCells(phase, true);
        return weak.isEmpty() ? new int[]{enemyGrid.getCols() / 2, enemyGrid.getRows() / 2} : centroid(weak);
    }

    private List<Cell> weakCells(int phase, boolean active) {
        return enemyGrid.getCells().stream()
                .filter(c -> c.material().isWeakPoint() && look.isActiveWeakPoint(c.material(), phase) == active)
                .toList();
    }

    private boolean isActiveWeakPoint(int col, int row) {
        if (!erosion.isLiveWeakPoint(col, row)) return false;
        return look.isActiveWeakPoint(enemyGrid.at(col, row), combat.getEnemy().getPhase());
    }

    private void onPhaseChanged(EnemyPhaseChanged pc) {
        phaseChangedAt = now;
        coreCell = weakPointCentre(pc.phase());
        bursts.add(new Burst(weakCells(pc.phase(), true), now, 1.4f, 2.2f));
        bursts.add(new Burst(zoneCells(Intent.Kind.CHARGE), now, 0.8f, 1.2f));
        floats.add(new FloatingText("PHASE TWO", arena.centreCol(1), handTop - 18, CORRUPT, now, 1.8f, null));
        floats.add(new FloatingText("THE WEAK POINT HAS MOVED", arena.centreCol(1), handTop - 9, WEAK, now, 1.8f, TextSize.MEDIUM));
    }

    private boolean endPanelVisible() {
        if (!combat.isOver()) return false;
        float delay = combat.getPhase() == Combat.Phase.WON ? VICTORY_PANEL_DELAY : DEFEAT_PANEL_DELAY;
        return now - endedAt >= delay;
    }

    private List<Card> hand() {
        return combat.getHand();
    }

    private List<Region> handRects() {
        int n = hand().size();
        List<Region> rects = new ArrayList<>(n);
        if (n == 0) return rects;
        int spacing = n == 1 ? 0 : Math.min(CardView.WIDTH + 2, (arena.cols() - 6 - CardView.WIDTH) / (n - 1));
        int start = arena.centreCol(CardView.WIDTH + spacing * (n - 1));
        for (int i = 0; i < n; i++) rects.add(new Region(start + i * spacing, handTop, CardView.WIDTH, CardView.HEIGHT));
        return rects;
    }

    private static int cardAt(List<Region> rects, int col, int row) {
        for (int i = rects.size() - 1; i >= 0; i--) {
            Region r = rects.get(i);
            if (new Region(r.col(), r.row() - RAISE, r.cols(), r.rows() + RAISE).contains(col, row)) return i;
        }
        return -1;
    }

    @Override
    public void compose(GlyphFrame frame, float time) {
        ContentPainter.paint(frame, background, 0, 0, SEED, arena);
        ContentPainter.paint(frame, enemyGrid, enemyAt.col(), enemyAt.row(), SEED, arena, erosion);
        dimDormantWeakPoint(frame);
        drawArenaTint(frame, time);

        EffectContext ctx = new EffectContext(arena, enemyAt, time);
        flicker.apply(frame, ctx);
        if (!combat.isOver()) {
            Intent upcoming = combat.getEnemy().getIntent();
            Intent.Kind next = upcoming.kind();
            intentPulse.setZones(upcoming.part() != null && next != Intent.Kind.STAGGER
                    ? look.partAreas(upcoming.part()) : look.zonesFor(next));
            intentPulse.setSpeed(next == Intent.Kind.CHARGE ? 9f : 5f);
            intentPulse.apply(frame, ctx);
        }
        for (Effect burst : bursts) burst.apply(frame, ctx);

        // Drawn after the effects, so these digits never flicker.
        drawPanel(frame);
        drawEnemyHud(frame);
        switch (combat.getPhase()) {
            case PLAYER_TURN -> {
                drawPartHint(frame, time);
                if (tutorial != null) drawTutorial(frame, time);
                drawHand(frame, time);
            }
            case ENEMY_TURN -> drawBanner(frame, "ENEMY TURN", ENEMY_HP);
            case WON, LOST -> {
                if (endPanelVisible()) drawEndPanel(frame);
            }
        }
        for (FloatingText f : floats) f.draw(frame, time);
    }

    private void drawPartHint(GlyphFrame frame, float time) {
        if (partHintDone || dragging >= 0 || combat.getTurn() > 3) return;
        for (Part p : combat.getEnemy().getParts()) {
            if (!combat.getEnemy().isBroken(p.id())) highlightPart(frame, p.id(), time);
        }
        int mid = arena.col() + arena.cols() / 2;
        Text.put(frame, mid, handTop - 14, "TIP: DROP ATTACKS ON A GLOWING PART TO WEAR IT DOWN",
                TextSize.MEDIUM, Ink.ACTIVE, 1f, bitgrid.render.Label.Align.CENTRE, true);
        Text.put(frame, mid, handTop - 11, "A BROKEN PART WEAKENS EVERY MOVE IT MAKES",
                TextSize.MEDIUM, Ink.TEXT, 1f, bitgrid.render.Label.Align.CENTRE, true);
    }

    private void drawTutorial(GlyphFrame frame, float time) {
        Tutorial.Step step = tutorial.current();
        if (step == null) return;
        Ink pulse = ((int) (time * 3)) % 2 == 0 ? Ink.ACTIVE : Ink.ENERGY;
        boolean stuck = !step.waitsForEnter && !canDo(step);

        switch (step) {
            case WELCOME -> {
                Panel.border(frame, new Region(1, 1, PANEL_COLS - 4, 11), pulse);
                Panel.border(frame, new Region(arena.col() + 2, 4, 44, enemyHudBottom - 4), pulse);
            }
            case INTENT -> {
                if (intentBox != null) Panel.border(frame, intentBox, pulse);
            }
            case WEAK_POINT -> {
                float k = 0.16f + 0.10f * (float) Math.sin(time * 8);
                for (Cell cell : weakCells(combat.getEnemy().getPhase(), true)) {
                    if (erosion.isLive(cell.col(), cell.row())) frame.setBackground(frameCol(cell.col()), frameRow(cell.row()), k * 1.4f, k * 0.4f, k * 1.2f);
                }
            }
            case BREAK -> {
                for (Part p : combat.getEnemy().getParts()) {
                    if (!combat.getEnemy().isBroken(p.id())) highlightPart(frame, p.id(), time);
                }
            }
            default -> { }
        }
        if (step == Tutorial.Step.END_TURN || stuck) {
            Panel.border(frame, new Region(endTurnButton.col() - 1, endTurnButton.row() - 1,
                    endTurnButton.cols() + 2, endTurnButton.rows() + 2), pulse);
        }

        if (dragging >= 0) return;
        int left = enemyAt.col() + enemyGrid.getCols() + 3;
        int width = host.cols() - left - 3;
        int textCols = width - 6;
        List<String> body = Text.wrap(step.text, textCols, TextSize.MEDIUM);
        List<String> nudge = stuck
                ? Text.wrap("NO CARD FOR THIS IN YOUR HAND. PRESS END TURN TO DRAW NEW ONES.", textCols, TextSize.MEDIUM)
                : List.of();
        int height = 9 + body.size() * 3 + (nudge.isEmpty() ? 0 : 1 + nudge.size() * 3) + (step.waitsForEnter ? 4 : 0);
        int bottom = handTop - 4;
        int top = Math.min(intentBox == null ? 4 : intentBox.lastRow() + 3, bottom - height);
        Region box = new Region(left, top, width, height);
        Panel.clear(frame, box, Panel.PANEL_BG);
        Panel.border(frame, box, now - stepChangedAt < 0.8f ? Ink.HEAL : Ink.TITLE);

        int x = left + 3, y = top + 2;
        Text.draw(frame, x, y, "TUTORIAL   " + tutorial.number(step) + "/" + tutorial.total(), TextSize.SMALL, Ink.HINT);
        Text.draw(frame, x, y + 2, step.title, TextSize.LARGE, Ink.ACTIVE);
        y += 7;
        for (String line : body) {
            Text.draw(frame, x, y, line, TextSize.MEDIUM, Ink.TEXT);
            y += 3;
        }
        if (!nudge.isEmpty()) {
            y += 1;
            for (String line : nudge) {
                Text.draw(frame, x, y, line, TextSize.MEDIUM, Ink.ENERGY);
                y += 3;
            }
        }
        if (step.waitsForEnter) {
            Text.draw(frame, x, y + 1, "ENTER OR CLICK TO CONTINUE", TextSize.MEDIUM, pulse);
        }
    }

    private boolean canDo(Tutorial.Step step) {
        for (int i = 0; i < hand().size(); i++) {
            if (combat.canPlay(i) != Combat.PlayResult.OK) continue;
            Card card = hand().get(i);
            boolean fits = switch (step) {
                case GUARD -> card.block() > 0;
                case ATTACK, WEAK_POINT, BREAK -> card.isAttack();
                default -> true;
            };
            if (fits) return true;
        }
        return step == Tutorial.Step.END_TURN;
    }

    private void dimDormantWeakPoint(GlyphFrame frame) {
        if (look.phaseOneWeak() == null) return;
        for (Cell cell : weakCells(combat.getEnemy().getPhase(), false)) {
            if (!erosion.isLive(cell.col(), cell.row())) continue;
            int col = frameCol(cell.col()), row = frameRow(cell.row());
            frame.set(col, row, frame.glyph(col, row), 0.42f, 0.36f, 0.48f, 0.30f);
        }
    }

    private void drawArenaTint(GlyphFrame frame, float time) {
        float k = 0f;
        float since = time - playerHitAt;
        if (since >= 0f && since < PLAYER_HIT_TINT) k = 0.16f * (1f - since / PLAYER_HIT_TINT);
        if (combat.getPhase() == Combat.Phase.LOST) k = Math.max(k, 0.06f);
        if (k > 0f) Panel.fill(frame, arena, new float[]{k, k * 0.12f, k * 0.12f});
        float sincePhase = time - phaseChangedAt;
        if (sincePhase >= 0f && sincePhase < 0.8f) {
            float g = 0.14f * (1f - sincePhase / 0.8f);
            Panel.fill(frame, arena, new float[]{g * 0.3f, g, g * 0.2f});
        }
    }

    private void drawBanner(GlyphFrame frame, String text, Ink ink) {
        BigText.draw(frame, arena.centreCol(BigText.width(text)), handTop + 7, text, ink, 23);
    }

    private void drawPanel(GlyphFrame frame) {
        Panel.fill(frame, panel, Panel.PANEL_BG);
        Panel.divider(frame, panel, panel.lastCol());
        Player p = combat.getPlayer();
        int left = 3;

        Text.draw(frame, left, 2, "YOU", TextSize.MEDIUM, Ink.TITLE);
        if (run != null) {
            String floor = "FIGHT " + (run.getFloor() + 1) + "/" + run.getFights().size()
                    + "  " + run.kindAt(run.getFloor()).name();
            Text.right(frame, panel.lastCol() - 2, 3, floor, TextSize.SMALL, Ink.HINT);
        }
        float hpShare = p.getHp() / (float) p.getMaxHp();
        boolean justHit = now - playerHitAt >= 0f && now - playerHitAt < 0.5f;
        Ink hpInk = justHit ? (((int) ((now - playerHitAt) * 16)) % 2 == 0 ? WHITE : HP_LOW)
                : hpShare < 0.3f ? HP_LOW : HP_FULL;
        Panel.bar(frame, left, 6, 40, hpShare, hpInk, Ink.MUTED);
        Text.draw(frame, left, 8, "HP " + p.getHp() + "/" + p.getMaxHp(), TextSize.MEDIUM, hpInk);
        if (p.getBlock() > 0) Text.draw(frame, left + 23, 8, "BLOCK " + p.getBlock(), TextSize.MEDIUM, BLOCK);
        if (p.isExposed()) Text.draw(frame, left, 11, "WEAK POINT EXPOSED", TextSize.SMALL, WEAK);

        String energy = p.getEnergy() + "/" + p.getEnergyPerTurn();
        Text.draw(frame, left, 13, energy, TextSize.HUGE, p.getEnergy() > 0 ? ENERGY : Ink.MUTED);
        Text.draw(frame, left + Text.cols(energy, TextSize.HUGE) + 2, 15, "ENERGY", TextSize.MEDIUM, Ink.HINT);
        Text.draw(frame, left, 19, "DRAW " + combat.getDrawPileSize() + "   DISCARD "
                + combat.getDiscardPileSize() + "   TURN " + combat.getTurn(), TextSize.SMALL, Ink.HINT);

        Text.draw(frame, left, 23, "LOG", TextSize.MEDIUM, Ink.TITLE);
        drawLog(frame, left, 26, endTurnButton.row() - 2);

        if (combat.getPhase() == Combat.Phase.PLAYER_TURN) {
            boolean hover = endTurnButton.contains(pointer.col(), pointer.row());
            Panel.clear(frame, endTurnButton, hover ? Panel.HIGHLIGHT_BG : Panel.PANEL_BG);
            Panel.border(frame, endTurnButton, hover ? Ink.SELECTED : Ink.IDLE);
            Text.centre(frame, endTurnButton.centreCol(1), endTurnButton.row() + 2, "END TURN  [E]",
                    TextSize.MEDIUM, hover ? Ink.SELECTED : Ink.TEXT);
        }
        Text.draw(frame, left, panel.lastRow() - 4, "DRAG A CARD TO PLAY IT", TextSize.SMALL, Ink.HINT);
        Text.draw(frame, left, panel.lastRow() - 3, "ARROWS OR 1-9 PICK, ENTER PLAYS", TextSize.SMALL, Ink.HINT);
        Text.draw(frame, left, panel.lastRow() - 2, "ESC MENU", TextSize.SMALL, Ink.HINT);
    }

    private void drawLog(GlyphFrame frame, int left, int top, int bottom) {
        int width = panel.cols() - left - 2;
        List<String> wrapped = new java.util.ArrayList<>();
        List<Boolean> newest = new java.util.ArrayList<>();
        List<String> lines = log.last(LOG_ROWS);
        for (int i = 0; i < lines.size(); i++) {
            String entry = lines.get(i).replaceAll("\\((\\d+) ", "($1\u00a0");
            List<String> parts = Text.wrap(entry, width, TextSize.SMALL);
            for (int k = 0; k < parts.size(); k++) {
                wrapped.add(k == 0 ? parts.get(k) : "  " + parts.get(k));
                newest.add(i == lines.size() - 1);
            }
        }
        int room = bottom - top;
        int from = Math.max(0, wrapped.size() - room);
        for (int i = from; i < wrapped.size(); i++) {
            String line = wrapped.get(i);
            Ink ink = newest.get(i) ? Ink.SELECTED : line.startsWith("--") ? Ink.TITLE : Ink.HINT;
            Text.draw(frame, left, top + i - from, line, TextSize.SMALL, ink);
        }
    }

    private void drawEnemyHud(GlyphFrame frame) {
        Enemy e = combat.getEnemy();
        int left = arena.col() + 4;
        String name = e.getName().toUpperCase();
        int y = 6;
        int room = enemyAt.col() - left - 3;
        List<String> nameLines = BigText.width(name) <= room || !name.contains(" ")
                ? List.of(name) : List.of(name.split(" ", 2));
        for (String line : nameLines) {
            BigText.draw(frame, left, y, line, NAME, 5);
            y += BigText.HEIGHT + 1;
        }
        y += 1;
        Panel.bar(frame, left, y, 40, e.getHp() / (float) e.getMaxHp(), ENEMY_HP, Ink.MUTED);
        Text.draw(frame, left, y + 2, "HP " + e.getHp() + "/" + e.getMaxHp(), TextSize.MEDIUM, ENEMY_HP);
        Text.draw(frame, left, y + 5, "ARMOUR " + e.getArmour(), TextSize.MEDIUM, e.getArmour() > 0 ? BLOCK : Ink.HINT);
        if (e.getBlock() > 0) Text.draw(frame, left + 22, y + 5, "BLOCK " + e.getBlock(), TextSize.MEDIUM, BLOCK);
        if (e.getDef().phaseTwo() != null) {
            String phase = e.getPhase() == 2 ? "PHASE TWO" : "PHASE ONE - CHANGES AT HALF HP";
            Text.draw(frame, left, y + 8, phase, TextSize.SMALL, e.getPhase() == 2 ? CORRUPT : Ink.HINT);
        }
        int partRow = y + (e.getDef().phaseTwo() != null ? 11 : 9);
        for (Part part : e.getParts()) {
            boolean broken = e.isBroken(part.id());
            int left2 = e.getDurability(part.id());
            Text.draw(frame, left, partRow, part.name().toUpperCase(), TextSize.MEDIUM, broken ? Ink.HINT : Ink.ACTIVE);
            Text.right(frame, left + 39, partRow, broken ? "BROKEN" : left2 + "/" + part.durability(), TextSize.MEDIUM,
                    broken ? Ink.HINT : Ink.TEXT);
            int back = e.turnsUntilRegrow(part.id());
            if (back > 0) {
                Text.draw(frame, left, partRow + 2, "RE-FORMS IN " + back + (back == 1 ? " TURN" : " TURNS"), TextSize.SMALL, CORRUPT);
            } else {
                Panel.bar(frame, left, partRow + 2, 40, left2 / (float) part.durability(), Ink.ACTIVE, Ink.MUTED);
            }
            partRow += 4;
        }
        enemyHudBottom = partRow;

        if (combat.isOver()) return;
        int right = enemyAt.col() + enemyGrid.getCols() + 6;
        Intent intent = e.getIntent();
        Text.draw(frame, right, 5, "NEXT MOVE", TextSize.MEDIUM, Ink.HINT);
        Ink ink = switch (intent.kind()) {
            case ATTACK -> Ink.HURT;
            case GUARD -> BLOCK;
            case CHARGE -> CHARGE;
            case STAGGER -> Ink.HINT;
        };
        String explain = switch (intent.kind()) {
            case ATTACK -> intent.hits() > 1
                    ? "WILL HIT YOU " + intent.hits() + " TIMES FOR " + intent.amount()
                    : "WILL HIT YOU FOR " + intent.amount();
            case GUARD -> "WILL GAIN " + intent.amount() + " BLOCK";
            case CHARGE -> "WINDING UP A HEAVY BLOW";
            case STAGGER -> "IT WASTES ITS TURN";
        };
        Text.draw(frame, right, 8, intent.label(), TextSize.HUGE, ink);
        if (intent.weakened() && intent.kind() == Intent.Kind.ATTACK) explain += " - HALVED";
        List<String> lines = new ArrayList<>(Text.wrap(explain, host.cols() - right - 2, TextSize.MEDIUM));
        for (int i = 0; i < lines.size(); i++) Text.draw(frame, right, 13 + i * 2, lines.get(i), TextSize.MEDIUM, Ink.TEXT);
        Part acting = intent.part() == null ? null : e.getDef().part(intent.part());
        intentBox = new Region(right - 3, 3, host.cols() - right + 1, 15 + lines.size() * 2 + (acting != null ? 3 : 0));
        if (acting != null) {
            String who = intent.weakened() ? acting.name().toUpperCase() + " IS BROKEN" : "WITH ITS " + acting.name().toUpperCase();
            Text.draw(frame, right, 14 + lines.size() * 2, who, TextSize.MEDIUM, intent.weakened() ? Ink.HEAL : Ink.ACTIVE);
        }
    }

    private void drawHand(GlyphFrame frame, float time) {
        List<Card> hand = hand();
        List<Region> rects = handRects();
        int focus = dragging >= 0 ? dragging : (selected < hand.size() ? selected : -1);

        for (int i = 0; i < hand.size(); i++) {
            if (i == focus) continue;
            CardView.draw(frame, rects.get(i), hand.get(i), combat.canPlay(i) == Combat.PlayResult.OK, false);
        }
        if (focus < 0) return;

        Card card = hand.get(focus);
        boolean playable = combat.canPlay(focus) == Combat.PlayResult.OK;
        Region base = rects.get(focus);
        if (dragging >= 0 && card.targeting() == Targeting.SELF) {
            Region held = new Region(pointer.col() - CardView.WIDTH / 2, pointer.row() - CardView.HEIGHT / 2,
                    CardView.WIDTH, CardView.HEIGHT);
            CardView.draw(frame, held, card, playable, true);
            if (pointer.row() < handTop - 1) {
                Text.plated(frame, held.centreCol(1), held.row() - 3, "RELEASE TO PLAY", TextSize.MEDIUM, WHITE, 1f);
            }
            return;
        }
        Region raised = new Region(base.col(), base.row() - RAISE, base.cols(), base.rows());
        CardView.draw(frame, raised, card, playable, true);
        if (dragging >= 0) drawAim(frame, raised, card, time);
        else if (card.targeting() == Targeting.ENEMY && !combat.getEnemy().getParts().isEmpty()) drawKeyTarget(frame, time);
    }

    private void drawKeyTarget(GlyphFrame frame, float time) {
        String part = keyTargetPart();
        Aim aim = keyAim();
        int c = frameCol(part == null ? coreCell[0] : aim.col()), r = frameRow(part == null ? coreCell[1] : aim.row());
        Ink ink = part == null ? WEAK : Ink.ACTIVE;
        set(frame, c - 2, r, '-', ink);
        set(frame, c + 2, r, '-', ink);
        set(frame, c, r, '+', ink);
        if (part != null) highlightPart(frame, part, time);
        String name = part == null ? "WEAK POINT" : combat.getEnemy().getDef().part(part).name().toUpperCase();
        Text.put(frame, arena.col() + 3, handTop - 7, "TARGET  " + name + "   [TAB] CHANGE", TextSize.SMALL,
                Ink.TEXT, 1f, bitgrid.render.Label.Align.LEFT, true);
    }

    private void drawAim(GlyphFrame frame, Region from, Card card, float time) {
        int ec = pointer.col() - enemyAt.col(), er = pointer.row() - enemyAt.row();
        boolean live = erosion.isLive(ec, er);
        boolean weak = live && isActiveWeakPoint(ec, er);
        Ink ink = weak ? WEAK : live ? WHITE : Ink.MUTED;
        Ink line = CardView.accent(card);

        int x0 = from.centreCol(1), y0 = from.row() - 1, x1 = pointer.col(), y1 = pointer.row();
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        int phase = (int) (time * 24);
        for (int k = 0; k <= steps - 3; k++) {
            int x = x0 + Math.round((x1 - x0) * (k / (float) Math.max(1, steps)));
            int y = y0 + Math.round((y1 - y0) * (k / (float) Math.max(1, steps)));
            char c = Math.floorMod(k - phase, 4) == 0 ? '1' : '.';
            frame.set(x, y, c, line.red(), line.green(), line.blue(), line.brightness());
        }

        int c = pointer.col(), r = pointer.row();
        for (int d = 2; d <= 3; d++) {
            set(frame, c - d, r, '-', ink);
            set(frame, c + d, r, '-', ink);
        }
        set(frame, c, r - 2, '|', ink);
        set(frame, c, r + 2, '|', ink);
        set(frame, c, r, '+', ink);

        if (live) {
            Aim aim = aimAt(ec, er);
            String dmg = combat.previewDamage(dragging, aim) + " DMG";
            Text.put(frame, c + 6, r - 2, dmg, TextSize.LARGE, weak ? WEAK : Ink.DAMAGE, 1f, bitgrid.render.Label.Align.LEFT, true);
            if (weak) Text.put(frame, c + 6, r + 2, "WEAK POINT", TextSize.MEDIUM, WEAK, 1f, bitgrid.render.Label.Align.LEFT, true);
            else if (aim.part() != null) drawPartReadout(frame, aim, c + 6, r + 2, time);
        } else {
            Text.put(frame, c + 6, r - 1, "DROP ON THE ENEMY", TextSize.MEDIUM, ink, 1f, bitgrid.render.Label.Align.LEFT, true);
        }
    }

    private void drawPartReadout(GlyphFrame frame, Aim aim, int col, int row, float time) {
        Enemy e = combat.getEnemy();
        Part part = e.getDef().part(aim.part());
        highlightPart(frame, part.id(), time);
        String name = part.name().toUpperCase();
        if (e.isBroken(part.id())) {
            Text.put(frame, col, row, name + " - BROKEN", TextSize.MEDIUM, Ink.HINT, 1f, bitgrid.render.Label.Align.LEFT, true);
            return;
        }
        int left = e.getDurability(part.id());
        int wear = Math.min(left, combat.previewPartWear(dragging >= 0 ? dragging : selected, aim));
        Text.put(frame, col, row, name + "  " + left + "/" + part.durability() + "  -" + wear,
                TextSize.MEDIUM, Ink.ACTIVE, 1f, bitgrid.render.Label.Align.LEFT, true);
        if (wear >= left) {
            Text.put(frame, col, row + 3, "BREAKS IT", TextSize.MEDIUM, Ink.HEAL, 1f, bitgrid.render.Label.Align.LEFT, true);
        }
    }

    private void highlightPart(GlyphFrame frame, String partId, float time) {
        float k = 0.10f + 0.06f * (float) Math.sin(time * 8);
        for (Cell cell : partCells.getOrDefault(partId, List.of())) {
            if (!erosion.isLive(cell.col(), cell.row())) continue;
            frame.setBackground(frameCol(cell.col()), frameRow(cell.row()), k * 1.6f, k * 1.1f, k * 0.3f);
        }
    }

    private static void set(GlyphFrame frame, int col, int row, char c, Ink ink) {
        frame.set(col, row, c, ink.red(), ink.green(), ink.blue(), ink.brightness());
    }

    private void drawEndPanel(GlyphFrame frame) {
        boolean won = combat.getPhase() == Combat.Phase.WON;
        Region box = new Region(arena.centreCol(120), handTop - 4, 120, host.rows() - handTop + 2);
        Panel.clear(frame, box, Panel.PANEL_BG);
        Panel.border(frame, box, won ? HP_FULL : HP_LOW);

        String headline = won ? "VICTORY" : "DEFEAT";
        BigText.draw(frame, box.centreCol(BigText.width(headline)), box.row() + 2, headline, won ? HP_FULL : HP_LOW, 11);

        Player p = combat.getPlayer();
        String[] lines = {
                "TURNS " + combat.getTurn() + "     CARDS PLAYED " + combat.getCardsPlayed()
                        + "     WEAK POINT HITS " + combat.getWeakPointHits(),
                "DAMAGE DEALT " + combat.getDamageDealt() + "     TAKEN " + combat.getDamageTaken()
                        + "     BLOCKED " + combat.getDamageBlocked(),
                "HP LEFT " + p.getHp() + "/" + p.getMaxHp(),
        };
        for (int i = 0; i < lines.length; i++) {
            Text.centre(frame, box.centreCol(1), box.row() + 11 + i * 3, lines[i], TextSize.MEDIUM, i == 2 ? HP_FULL : Ink.TEXT);
        }
        String hint = tutorial != null && won ? "ENTER  START YOUR FIRST RUN       ESC  MENU"
                : run == null ? "ENTER  FIGHT AGAIN       ESC  MENU"
                : won ? (run.isLastFight() ? "ENTER  FINISH THE RUN" : "ENTER  CHOOSE A REWARD")
                : "ENTER  SEE HOW THE RUN WENT";
        Text.centre(frame, box.centreCol(1), box.lastRow() - 3, hint, TextSize.MEDIUM, Ink.SELECTED);
    }

    private void runDevAids() {
        for (; pendingAutoplay > 0 && !combat.isOver(); pendingAutoplay--) {
            int idx = -1;
            for (int k = 0; k < hand().size(); k++) {
                if (combat.canPlay(k) == Combat.PlayResult.OK) { idx = k; break; }
            }
            if (idx < 0) {
                combat.endTurn();
                processEvents();
                continue;
            }
            boolean attack = hand().get(idx).targeting() == Targeting.ENEMY;
            play(idx, attack ? devAim(idx) : Aim.NONE);
        }
        pendingAutoplay = 0;
        if (pendingEndTurn) {
            pendingEndTurn = false;
            endTurn();
        }
    }

    private Aim devAim(int idx) {
        String part = devTarget != null && partCells.containsKey(devTarget) ? devTarget
                : Autopilot.bestAim(combat, idx).part();
        if (part == null || combat.getEnemy().isBroken(part)) return weakPointAim();
        int[] c = livePartCentre(part);
        return Aim.atPart(c[0], c[1], part);
    }

    private Aim weakPointAim() {
        return isActiveWeakPoint(coreCell[0], coreCell[1]) ? Aim.at(coreCell[0], coreCell[1], true) : Aim.NONE;
    }

    private void simulateDrag(int index) {
        dragging = index;
        selected = index;
        boolean self = hand().get(index).targeting() == Targeting.SELF;
        int[] at = devTarget != null && partCells.containsKey(devTarget) ? livePartCentre(devTarget) : coreCell;
        int col = frameCol(at[0]) + 1, row = frameRow(at[1]);
        if (self) row = handTop - 12;
        pointer = new Pointer(col, row, true, false, false, false);
    }
}
