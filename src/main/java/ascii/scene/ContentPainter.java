package ascii.scene;

import ascii.content.Cell;
import ascii.content.ContentGrid;
import ascii.content.Material;
import ascii.render.GlyphFrame;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ContentPainter {
    private static final float BRIGHTNESS_JITTER = 0.15f;

    public static void paint(GlyphFrame frame, ContentGrid grid, int originCol, int originRow, int seed, Region clip) {
        paint(frame, grid, originCol, originRow, seed, clip, null);
    }

    public static void paint(GlyphFrame frame, ContentGrid grid, int originCol, int originRow, int seed,
                             Region clip, Erosion erosion) {
        for (Cell cell : grid.getCells()) {
            int col = originCol + cell.col();
            int row = originRow + cell.row();
            if (!clip.contains(col, row)) continue;
            Material m = cell.material();
            Erosion.State state = erosion == null ? Erosion.State.INTACT : erosion.state(cell.col(), cell.row());
            float jitter = 1f + (hash01(col, row, seed ^ 0x5bd1e995) - 0.5f) * 2f * BRIGHTNESS_JITTER;
            float bright = m.getBrightness() * jitter;
            float ones = m.getOnesBias();
            switch (state) {
                case DESTROYED -> {
                    frame.set(col, row, '.', m.getRed(), m.getGreen(), m.getBlue(), DUST_BRIGHTNESS);
                    continue;
                }
                case CRACKED -> {
                    bright *= CRACKED_DIM;
                    ones *= CRACKED_DIM;
                }
                default -> { }
            }
            char bit = hash01(col, row, seed) < ones ? '1' : '0';
            frame.set(col, row, bit, m.getRed(), m.getGreen(), m.getBlue(), bright);
        }
    }

    private static final float DUST_BRIGHTNESS = 0.22f;
    private static final float CRACKED_DIM = 0.55f;

    public static float hash01(int x, int y, int seed) {
        int h = seed;
        h ^= x * 0x27d4eb2d;
        h = Integer.rotateLeft(h, 13) * 0x165667b1;
        h ^= y * 0x9e3779b9;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        return (h >>> 8) / (float) (1 << 24);
    }
}
