package tinyjvm.gui;

// A grid with its own width for each column and height for each row (a dashboard of wide and narrow tiles).
//
//   TableLayout table = new TableLayout(new Bounds(8, 44, 224, 200), new int[] {120, 96}, new int[] {48, 96}, 8);
//   tile.setBounds(table.cellRect(row, column));
public final class TableLayout {
    private final Bounds container;
    private final int[] columnWidths;
    private final int[] rowHeights;
    private final int spacing;

    public TableLayout(Bounds container, int[] columnWidths, int[] rowHeights, int spacing) {
        this.container = container;
        this.columnWidths = columnWidths;
        this.rowHeights = rowHeights;
        this.spacing = spacing;
    }

    public TableLayout(Bounds container, int[] columnWidths, int[] rowHeights) {
        this(container, columnWidths, rowHeights, 8);
    }

    // The cell in `row` and `column`, counted from 0.
    public Bounds cellRect(int row, int column) {
        int x = container.x;
        for (int c = 0; c < column && c < columnWidths.length; c++) x += columnWidths[c] + spacing;
        int y = container.y;
        for (int r = 0; r < row && r < rowHeights.length; r++) y += rowHeights[r] + spacing;
        int w = column < columnWidths.length ? columnWidths[column] : 0;
        int h = row < rowHeights.length ? rowHeights[row] : 0;
        return new Bounds(x, y, w, h);
    }

    public int columns() {
        return columnWidths.length;
    }

    public int rows() {
        return rowHeights.length;
    }

    public int totalWidth() {
        int total = 0;
        for (int c = 0; c < columnWidths.length; c++) total += columnWidths[c] + (c > 0 ? spacing : 0);
        return total;
    }

    public int totalHeight() {
        int total = 0;
        for (int r = 0; r < rowHeights.length; r++) total += rowHeights[r] + (r > 0 ? spacing : 0);
        return total;
    }
}
