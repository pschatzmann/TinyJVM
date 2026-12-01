package tinyjvm.gui;

// Places a rectangle on top of another one: centered in it (an icon in a button), or as one of a series of
// overlapping rectangles, each `overlapStep` pixels right of the previous one (a row of avatars).
//
//   Bounds icon = new StackLayout(button.getBounds()).centered(20, 20);
//   StackLayout avatars = new StackLayout(new Bounds(16, 60, 0, 0), 20);
//   for (int i = 0; i < 3; i++) avatar[i].setBounds(avatars.offset(i, 32, 32));
public final class StackLayout {
    private final Bounds container;
    private final int overlapStep;

    public StackLayout(Bounds container, int overlapStep) {
        this.container = container;
        this.overlapStep = overlapStep;
    }

    public StackLayout(Bounds container) {
        this(container, 0);
    }

    // A rectangle of the size, centered in the container.
    public Bounds centered(int width, int height) {
        return new Bounds(container.centerX() - width / 2, container.centerY() - height / 2, width, height);
    }

    // The `index`-th of a row of overlapping rectangles, from the container's top left corner.
    public Bounds offset(int index, int width, int height) {
        return new Bounds(container.x + index * overlapStep, container.y, width, height);
    }
}
