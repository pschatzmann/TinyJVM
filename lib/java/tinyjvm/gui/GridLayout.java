package tinyjvm.gui;

// Cells of equal size, as many columns as fit the width, wrapping to more rows (a grid of cards or tiles). Rows
// are not limited to the container's height: totalHeight() tells how much room the items need.
//
//   GridLayout grid = new GridLayout(new Bounds(8, 44, 224, 260), 70, 46, 8);
//   for (int i = 0; i < tiles.length; i++) tiles[i].setBounds(grid.cellRect(i));
public final class GridLayout {
    private final Bounds container;
    private final int cellWidth;
    private final int cellHeight;
    private final int spacing;
    private final int columns;

    public GridLayout(Bounds container, int cellWidth, int cellHeight, int spacing) {
        this.container = container;
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
        this.spacing = spacing;
        int step = cellWidth + spacing;
        int c = step > 0 ? (container.width + spacing) / step : 1;
        columns = c < 1 ? 1 : c;
    }

    public GridLayout(Bounds container, int cellWidth, int cellHeight) {
        this(container, cellWidth, cellHeight, 8);
    }

    // The `index`-th cell, row by row.
    public Bounds cellRect(int index) {
        int col = index % columns;
        int row = index / columns;
        return new Bounds(container.x + col * (cellWidth + spacing), container.y + row * (cellHeight + spacing),
                cellWidth, cellHeight);
    }

    public int columns() {
        return columns;
    }

    // The height that `count` items need.
    public int totalHeight(int count) {
        if (count <= 0) return 0;
        int rows = (count + columns - 1) / columns;
        return rows * cellHeight + (rows - 1) * spacing;
    }
}
