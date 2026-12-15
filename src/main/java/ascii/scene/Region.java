package ascii.scene;

public record Region(int col, int row, int cols, int rows) {
    public boolean contains(int c, int r) {
        return c >= col && r >= row && c < col + cols && r < row + rows;
    }

    public int centreCol(int w) {
        return col + (cols - w) / 2;
    }

    public int centreRow(int h) {
        return row + (rows - h) / 2;
    }

    public int lastRow() {
        return row + rows - 1;
    }

    public int lastCol() {
        return col + cols - 1;
    }
}
