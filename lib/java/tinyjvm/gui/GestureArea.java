package tinyjvm.gui;

// An area that reports taps, long presses and horizontal swipes (a picture viewer, the pages of a book, the months
// of a calendar). It draws nothing: put it over the widgets it belongs to. A swipe to the left is "next", a swipe
// to the right "previous".
//
//   GestureArea area = new GestureArea(0, 36, 240, 284);
//   area.setListener(new GestureArea.Listener() {
//       public void tapped(int x, int y) { ... }
//       public void swiped(boolean toNext) { ... }
//       public void longPressed(int x, int y) { ... }
//   });
public class GestureArea extends Widget {
    public interface Listener {
        void tapped(int x, int y);

        void swiped(boolean toNext);

        void longPressed(int x, int y);
    }

    private static final int TAP_MOVE = 10;        // pixels a tap may move
    private static final int SWIPE_DISTANCE = 40;  // pixels a swipe must cover horizontally
    private static final long LONG_PRESS_MILLIS = 500;

    private Listener listener;
    private int startX;
    private int startY;
    private int lastX;
    private int lastY;
    private long startTime;

    public GestureArea(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
    }

    @Override
    protected boolean wantsDrag() {
        return true;  // a swipe is a drag
    }

    @Override
    protected void press(int px, int py) {
        startX = lastX = px;
        startY = lastY = py;
        startTime = System.currentTimeMillis();
    }

    @Override
    protected void drag(int px, int py) {
        lastX = px;
        lastY = py;
    }

    @Override
    protected void release(int px, int py) {
        if (listener == null) return;
        int dx = lastX - startX;
        int dy = lastY - startY;
        if (Math.abs(dx) >= SWIPE_DISTANCE && Math.abs(dx) > 2 * Math.abs(dy)) {
            listener.swiped(dx < 0);
        } else if (Math.abs(dx) <= TAP_MOVE && Math.abs(dy) <= TAP_MOVE) {
            if (System.currentTimeMillis() - startTime >= LONG_PRESS_MILLIS) {
                listener.longPressed(startX, startY);
            } else {
                listener.tapped(startX, startY);
            }
        }
    }
}
