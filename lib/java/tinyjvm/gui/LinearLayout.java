package tinyjvm.gui;

// Splits a rectangle into items along one axis, equally or by weight. Not a widget: it computes the bounds that
// the widgets are given.
//
//   LinearLayout row = new LinearLayout(new Bounds(16, 56, 208, 40), LinearLayout.HORIZONTAL, 8);
//   ok.setBounds(row.itemRect(0, 2));
//   cancel.setBounds(row.itemRect(1, 2));
public final class LinearLayout {
    public static final int HORIZONTAL = 0;
    public static final int VERTICAL = 1;

    private final Bounds container;
    private final int axis;
    private final int spacing;

    public LinearLayout(Bounds container, int axis, int spacing) {
        this.container = container;
        this.axis = axis;
        this.spacing = spacing;
    }

    public LinearLayout(Bounds container, int axis) {
        this(container, axis, 8);
    }

    // The `index`-th of `count` equal items.
    public Bounds itemRect(int index, int count) {
        if (count <= 0) count = 1;
        int total = axis == HORIZONTAL ? container.width : container.height;
        int extent = (total - (count - 1) * spacing) / count;
        return rectAt(index * (extent + spacing), extent);
    }

    // The `index`-th item, sized by its share of the weights.
    public Bounds itemRect(int index, float[] weights) {
        float sum = 0;
        for (float w : weights) sum += w;
        if (sum <= 0) return itemRect(index, weights.length);
        int total = axis == HORIZONTAL ? container.width : container.height;
        int available = total - (weights.length - 1) * spacing;
        int offset = 0;
        for (int i = 0; i < index; i++) offset += (int) (available * (weights[i] / sum)) + spacing;
        return rectAt(offset, (int) (available * (weights[index] / sum)));
    }

    private Bounds rectAt(int offset, int extent) {
        if (axis == HORIZONTAL) return new Bounds(container.x + offset, container.y, extent, container.height);
        return new Bounds(container.x, container.y + offset, container.width, extent);
    }
}
