package ascii.scene;

import ascii.content.Cell;
import ascii.content.ContentGrid;
import ascii.content.Material;
import ascii.game.DamagePattern;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class Erosion {
    public enum State { EMPTY, INTACT, CRACKED, DESTROYED }

    private static final float ROW_SCALE = 1.5f;
    private static final float NOISE = 1.6f;

    private final ContentGrid grid;
    private final int[] remaining;
    private final int totalUnits;
    private int removedUnits;
    private final Random rng;
    private final List<Cell> lastChanged = new ArrayList<>();

    public List<Cell> lastChanged() {
        return List.copyOf(lastChanged);
    }

    public Erosion(ContentGrid grid, long seed) {
        this.grid = grid;
        this.remaining = new int[grid.getCols() * grid.getRows()];
        this.rng = new Random(seed);
        int total = 0;
        for (Cell cell : grid.getCells()) {
            if (!cell.material().isWeakPoint()) total += cell.material().getToughness();
        }
        this.totalUnits = total;
        reset();
    }

    public void reset() {
        java.util.Arrays.fill(remaining, 0);
        for (Cell cell : grid.getCells()) {
            remaining[idx(cell.col(), cell.row())] = cell.material().getToughness();
        }
        removedUnits = 0;
        lastChanged.clear();
    }

    public State state(int col, int row) {
        Material m = grid.at(col, row);
        if (m == null) return State.EMPTY;
        int left = remaining[idx(col, row)];
        if (left == 0) return State.DESTROYED;
        return left < m.getToughness() ? State.CRACKED : State.INTACT;
    }

    public boolean isLiveWeakPoint(int col, int row) {
        Material m = grid.at(col, row);
        return m != null && m.isWeakPoint() && remaining[idx(col, row)] > 0;
    }

    public boolean isLive(int col, int row) {
        Material m = grid.at(col, row);
        return m != null && remaining[idx(col, row)] > 0;
    }

    public float damagedFraction() {
        return totalUnits == 0 ? 0f : removedUnits / (float) totalUnits;
    }

    public int erodeTo(float target, DamagePattern pattern, int aimCol, int aimRow) {
        lastChanged.clear();
        if (target >= 1f) {
            for (Cell cell : grid.getCells()) {
                int i = idx(cell.col(), cell.row());
                if (cell.material().isWeakPoint() && remaining[i] > 0) {
                    remaining[i] = 0;
                    lastChanged.add(cell);
                }
            }
        }
        int want = (int) Math.ceil((double) Math.min(1f, target) * totalUnits - 1e-4) - removedUnits;
        if (want <= 0) return 0;
        if (!isLive(aimCol, aimRow)) {
            int[] aim = randomLiveCell();
            if (aim == null) return 0;
            aimCol = aim[0];
            aimRow = aim[1];
        }

        int removed = 0;
        while (removed < want) {
            List<Scored> candidates = new ArrayList<>();
            for (Cell cell : grid.getCells()) {
                if (remaining[idx(cell.col(), cell.row())] == 0 || cell.material().isWeakPoint()) continue;
                float s = score(pattern, cell.col() - aimCol, cell.row() - aimRow) + rng.nextFloat() * NOISE;
                candidates.add(new Scored(cell.col(), cell.row(), s));
            }
            if (candidates.isEmpty()) break;
            candidates.sort(Comparator.comparingDouble(Scored::score));
            for (Scored c : candidates) {
                if (removed >= want) break;
                remaining[idx(c.col, c.row)]--;
                lastChanged.add(new Cell(c.col, c.row, grid.at(c.col, c.row)));
                removed++;
            }
        }
        removedUnits += removed;
        return removed;
    }

    public int erodeWithin(List<Cell> cells, float target, DamagePattern pattern, int aimCol, int aimRow) {
        lastChanged.clear();
        List<Cell> pool = cells.stream().filter(c -> !c.material().isWeakPoint()).toList();
        int total = 0, left = 0;
        for (Cell c : pool) {
            total += c.material().getToughness();
            left += remaining[idx(c.col(), c.row())];
        }
        int want = (int) Math.ceil((double) Math.min(1f, target) * total - 1e-4) - (total - left);
        if (want <= 0) return 0;
        boolean aimInside = pool.stream().anyMatch(c -> c.col() == aimCol && c.row() == aimRow) && isLive(aimCol, aimRow);
        int ac = aimCol, ar = aimRow;
        if (!aimInside) {
            List<Cell> live = pool.stream().filter(c -> remaining[idx(c.col(), c.row())] > 0).toList();
            if (live.isEmpty()) return 0;
            Cell pick = live.get(rng.nextInt(live.size()));
            ac = pick.col();
            ar = pick.row();
        }
        int removed = 0;
        while (removed < want) {
            List<Scored> candidates = new ArrayList<>();
            for (Cell c : pool) {
                if (remaining[idx(c.col(), c.row())] == 0) continue;
                float s = score(pattern, c.col() - ac, c.row() - ar) + rng.nextFloat() * NOISE;
                candidates.add(new Scored(c.col(), c.row(), s));
            }
            if (candidates.isEmpty()) break;
            candidates.sort(Comparator.comparingDouble(Scored::score));
            for (Scored c : candidates) {
                if (removed >= want) break;
                remaining[idx(c.col, c.row)]--;
                lastChanged.add(new Cell(c.col, c.row, grid.at(c.col, c.row)));
                removed++;
            }
        }
        removedUnits += removed;
        return removed;
    }

    public int restoreWithin(List<Cell> cells) {
        lastChanged.clear();
        int restored = 0;
        for (Cell c : cells) {
            if (c.material().isWeakPoint()) continue;
            int i = idx(c.col(), c.row());
            int lost = c.material().getToughness() - remaining[i];
            if (lost <= 0) continue;
            remaining[i] += lost;
            restored += lost;
            lastChanged.add(c);
        }
        removedUnits -= restored;
        return restored;
    }

    static float score(DamagePattern pattern, int dCol, int dRow) {
        float x = dCol, y = dRow * ROW_SCALE;
        return switch (pattern) {
            case SLASH -> {
                float across = Math.abs(x + y) / 1.4142f;
                float along = Math.abs(x - y) / 1.4142f;
                yield across + along * 0.12f;
            }
            case PIERCE -> Math.abs(x) * 1.2f + Math.abs(y) * 0.06f;
            case NONE -> (float) Math.sqrt(x * x + y * y);
        };
    }

    private int[] randomLiveCell() {
        List<Cell> live = new ArrayList<>();
        for (Cell cell : grid.getCells()) {
            if (remaining[idx(cell.col(), cell.row())] > 0) live.add(cell);
        }
        if (live.isEmpty()) return null;
        Cell c = live.get(rng.nextInt(live.size()));
        return new int[]{c.col(), c.row()};
    }

    private int idx(int col, int row) {
        return row * grid.getCols() + col;
    }

    private record Scored(int col, int row, float score) {}
}
