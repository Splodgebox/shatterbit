package ascii.content;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ContentGrid {
    @Getter private final int cols;
    @Getter private final int rows;
    private final Material[] materials;
    @Getter private final List<Cell> cells;

    public ContentGrid(int cols, int rows, Material[] materials) {
        if (materials.length != cols * rows) throw new IllegalArgumentException("materials length != cols * rows");
        this.cols = cols;
        this.rows = rows;
        this.materials = materials.clone();

        List<Cell> list = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Material m = this.materials[row * cols + col];
                if (m != null) list.add(new Cell(col, row, m));
            }
        }
        this.cells = List.copyOf(list);
    }

    public static ContentGrid filled(int cols, int rows, Material material) {
        Material[] materials = new Material[cols * rows];
        Arrays.fill(materials, material);
        return new ContentGrid(cols, rows, materials);
    }

    public Material at(int col, int row) {
        if (col < 0 || row < 0 || col >= cols || row >= rows) return null;
        return materials[row * cols + col];
    }
}
