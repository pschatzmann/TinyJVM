package tinyjvm.gui;

// The icons of the widgets, drawn with lines, circles and rectangles (as in TinyMaterialDesign): by name with
// draw(), and the indicators that show a value (signal bars, WiFi strength, battery) with their own methods.
// An icon fills the rectangle it is given; `thickness` is the width of its strokes in pixels.
public final class Icons {
    public static final String CHECK = "check";
    public static final String DOT = "dot";
    public static final String CLOSE = "close";
    public static final String PLUS = "plus";
    public static final String MINUS = "minus";
    public static final String CHEVRON_DOWN = "chevron-down";
    public static final String CHEVRON_RIGHT = "chevron-right";
    public static final String MENU = "menu";
    public static final String SEARCH = "search";
    public static final String WIFI = "wifi";
    public static final String BLUETOOTH = "bluetooth";
    public static final String BELL = "bell";
    public static final String LOCK = "lock";
    public static final String BOLT = "bolt";

    // Every name that draw() knows.
    public static final String[] NAMES = {CHECK, DOT, CLOSE, PLUS, MINUS, CHEVRON_DOWN, CHEVRON_RIGHT, MENU, SEARCH,
        WIFI, BLUETOOTH, BELL, LOCK, BOLT};

    private Icons() {
    }

    // Draws the icon of that name in the rectangle. Returns false for a name it does not know.
    public static boolean draw(String name, int x, int y, int w, int h, int color, int thickness) {
        if (CHECK.equals(name)) {
            check(x, y, w, h, color, thickness);
        } else if (DOT.equals(name)) {
            Canvas.fillCircle(x + w / 2, y + h / 2, Math.min(w, h) / 4, color);
        } else if (CLOSE.equals(name)) {
            int d = (int) (w * 0.25f);
            lineThick(x + d, y + d, x + w - d, y + h - d, color, thickness);
            lineThick(x + d, y + h - d, x + w - d, y + d, color, thickness);
        } else if (PLUS.equals(name)) {
            int d = (int) (w * 0.22f);
            lineThick(x + w / 2, y + d, x + w / 2, y + h - d, color, thickness);
            lineThick(x + d, y + h / 2, x + w - d, y + h / 2, color, thickness);
        } else if (MINUS.equals(name)) {
            int d = (int) (w * 0.22f);
            lineThick(x + d, y + h / 2, x + w - d, y + h / 2, color, thickness);
        } else if (CHEVRON_DOWN.equals(name)) {
            int x0 = x + (int) (w * 0.22f), y0 = y + (int) (h * 0.35f), xm = x + w / 2, ym = y + (int) (h * 0.65f);
            lineThick(x0, y0, xm, ym, color, thickness);
            lineThick(xm, ym, x + (int) (w * 0.78f), y0, color, thickness);
        } else if (CHEVRON_RIGHT.equals(name)) {
            int x0 = x + (int) (w * 0.35f), y0 = y + (int) (h * 0.22f), xm = x + w / 2, ym = y + h / 2;
            lineThick(x0, y0, xm, ym, color, thickness);
            lineThick(xm, ym, x0, y + (int) (h * 0.78f), color, thickness);
        } else if (MENU.equals(name)) {
            int d = (int) (w * 0.15f);
            for (int i = 0; i < 3; i++) {
                int ly = y + d + (h - 2 * d) * i / 2;
                lineThick(x + d, ly, x + w - d, ly, color, thickness);
            }
        } else if (SEARCH.equals(name)) {
            int lens = (int) (w * 0.55f);
            int cx = x + (int) (w * 0.40f), cy = y + (int) (h * 0.40f);
            for (int t = 0; t < thickness; t++) Canvas.circle(cx, cy, lens / 2 - t, color);
            lineThick(cx + (int) (lens * 0.42f), cy + (int) (lens * 0.42f), x + w - 1, y + h - 1, color, thickness);
        } else if (WIFI.equals(name)) {
            int cx = x + w / 2, cy = y + h - h / 5;
            Canvas.fillCircle(cx, cy, 2, color);
            for (int i = 1; i <= 3; i++) Canvas.arc(cx, cy, w * i / 8 + 1, 225, 315, thickness, color);
        } else if (BLUETOOTH.equals(name)) {
            bluetooth(x, y, w, h, color, thickness, false);
        } else if (BELL.equals(name)) {
            bell(x, y, w, h, color);
        } else if (LOCK.equals(name)) {
            int body = h / 2;
            Canvas.fillRect(x, y + h - body, w, body, color);
            Canvas.arc(x + w / 2, y + h - body, w / 2 - 1, 180, 360, thickness + 1, color);
        } else if (BOLT.equals(name)) {
            bolt(x, y, w, h, color, color, Integer.MAX_VALUE);
        } else {
            return false;
        }
        return true;
    }

    // A line `thickness` pixels wide (drawn several times, one pixel apart).
    public static void lineThick(int x0, int y0, int x1, int y1, int color, int thickness) {
        if (thickness < 1) thickness = 1;
        int half = thickness / 2;
        boolean horizontal = y0 == y1;
        boolean vertical = x0 == x1;
        for (int o = -half; o < thickness - half; o++) {
            if (!horizontal) Canvas.line(x0 + o, y0, x1 + o, y1, color);
            if (!vertical) Canvas.line(x0, y0 + o, x1, y1 + o, color);
        }
    }

    // A filled triangle. The rows at or below `splitY` are drawn in `colorBelow`.
    public static void fillTriangle(int x0, int y0, int x1, int y1, int x2, int y2, int color, int colorBelow,
                                    int splitY) {
        int[] xs = {x0, x1, x2};
        int[] ys = {y0, y1, y2};
        int minY = Math.min(y0, Math.min(y1, y2));
        int maxY = Math.max(y0, Math.max(y1, y2));
        for (int row = minY; row <= maxY; row++) {
            float fy = row + 0.5f;
            float lo = 1e9f, hi = -1e9f;
            for (int i = 0; i < 3; i++) {
                int j = (i + 1) % 3;
                float ya = ys[i], yb = ys[j];
                if ((fy < ya && fy < yb) || (fy > ya && fy > yb) || ya == yb) continue;
                float px = xs[i] + (fy - ya) * (xs[j] - xs[i]) / (yb - ya);
                if (px < lo) lo = px;
                if (px > hi) hi = px;
            }
            if (hi < lo) continue;
            int a = (int) (lo + 0.5f), b = (int) (hi + 0.5f);
            Canvas.fillRect(a, row, b - a + 1, 1, row >= splitY ? colorBelow : color);
        }
    }

    public static void fillTriangle(int x0, int y0, int x1, int y1, int x2, int y2, int color) {
        fillTriangle(x0, y0, x1, y1, x2, y2, color, color, Integer.MAX_VALUE);
    }

    // Four bars of growing height: the first `bars` (0-4) in `on`, the others in `off`.
    public static void signalBars(int x, int y, int w, int h, int bars, int on, int off) {
        int bw = w / 5;
        for (int i = 0; i < 4; i++) {
            int bh = h * (i + 1) / 4;
            Canvas.fillRect(x + i * (bw + bw / 3), y + h - bh, bw, bh, i < bars ? on : off);
        }
    }

    // The filled WiFi fan (as in a phone's status bar): the inner `level` of 4 rings in `on`, the rest in `off`.
    public static void wifiStrength(int x, int y, int w, int h, int level, int on, int off) {
        if (level < 0) level = 0;
        if (level > 4) level = 4;
        int byWidth = (int) (w * 0.70f);
        int radius = byWidth < h ? byWidth : h;
        if (radius <= 0) return;
        int onRadius = radius * level / 4;
        int cx = x + w / 2;
        int tipY = y + radius;
        for (int dy = 1; dy <= radius; dy++) {
            int row = tipY - dy;
            int arcHalf = (int) Math.sqrt(radius * radius - dy * dy);
            int half = dy < arcHalf ? dy : arcHalf;
            if (half <= 0 && dy > 1) continue;
            int onHalf = -1;
            if (dy <= onRadius) {
                int onArc = (int) Math.sqrt(onRadius * onRadius - dy * dy);
                onHalf = dy < onArc ? dy : onArc;
            }
            if (onHalf >= half) {
                Canvas.fillRect(cx - half, row, 2 * half + 1, 1, on);
            } else if (onHalf < 0) {
                Canvas.fillRect(cx - half, row, 2 * half + 1, 1, off);
            } else {
                Canvas.fillRect(cx - half, row, half - onHalf, 1, off);
                Canvas.fillRect(cx - onHalf, row, 2 * onHalf + 1, 1, on);
                Canvas.fillRect(cx + onHalf + 1, row, half - onHalf, 1, off);
            }
        }
    }

    // The Bluetooth rune; `connected` adds a dot at each side.
    public static void bluetooth(int x, int y, int w, int h, int color, int thickness, boolean connected) {
        int rw = h * 6 / 10;
        int left = x + w / 2 - rw / 2;
        int cx = x + w / 2;
        int top = y, bottom = y + h - 1, right = left + rw;
        int upper = y + h * 3 / 10, lower = y + h * 7 / 10;
        lineThick(cx, top, cx, bottom, color, thickness);
        lineThick(cx, top, right, upper, color, thickness);
        lineThick(right, upper, left, lower, color, thickness);
        lineThick(cx, bottom, right, lower, color, thickness);
        lineThick(right, lower, left, upper, color, thickness);
        if (connected) {
            int dot = h / 10 > 0 ? h / 10 : 1;
            Canvas.fillCircle(left - dot * 2, y + h / 2, dot, color);
            Canvas.fillCircle(right + dot * 2, y + h / 2, dot, color);
        }
    }

    // A lightning bolt; the rows at or below `splitY` in `colorBelow`.
    public static void bolt(int x, int y, int w, int h, int color, int colorBelow, int splitY) {
        fillTriangle(px(x, w, 0.75f), py(y, h, 0f), px(x, w, 0f), py(y, h, 0.58f), px(x, w, 0.62f), py(y, h, 0.58f),
                color, colorBelow, splitY);
        fillTriangle(px(x, w, 0.25f), py(y, h, 1f), px(x, w, 1f), py(y, h, 0.42f), px(x, w, 0.38f), py(y, h, 0.42f),
                color, colorBelow, splitY);
    }

    // An upright battery filled to `percent` (0-100); `charging` adds a bolt.
    public static void battery(int x, int y, int w, int h, int percent, int outline, int fill, int empty,
                               boolean charging) {
        if (percent < 0) percent = 0;
        if (percent > 100) percent = 100;
        int bw = h * 55 / 100;
        if (bw > w) bw = w;
        if (bw < 5) bw = 5;
        int bx = x + w / 2 - bw / 2;
        int nubH = h / 10 > 1 ? h / 10 : 1;
        int nubW = bw / 2;
        int bodyY = y + nubH;
        int bodyH = h - nubH;
        Canvas.fillRect(bx + (bw - nubW) / 2, y, nubW, nubH, outline);
        Canvas.fillRoundRect(bx, bodyY, bw, bodyH, 2, outline);
        int ix = bx + 1, iy = bodyY + 1, iw = bw - 2, ih = bodyH - 2;
        Canvas.fillRect(ix, iy, iw, ih, empty);
        int level = ih * percent / 100;
        if (level > 0) Canvas.fillRect(ix, iy + ih - level, iw, level, fill);
        if (charging) bolt(ix, iy + 1, iw - 1, ih - 3, fill, empty, iy + ih - level);
    }

    private static void check(int x, int y, int w, int h, int color, int thickness) {
        int x0 = x + (int) (w * 0.20f), y0 = y + (int) (h * 0.55f);
        int x1 = x + (int) (w * 0.42f), y1 = y + (int) (h * 0.78f);
        int x2 = x + (int) (w * 0.82f), y2 = y + (int) (h * 0.24f);
        lineThick(x0, y0, x1, y1, color, thickness);
        lineThick(x1, y1, x2, y2, color, thickness);
    }

    private static void bell(int x, int y, int w, int h, int color) {
        int s = w < h ? w : h;
        int cx = x + w / 2;
        int top = y + h / 2 - s / 2;
        int half = s * 28 / 100;
        int rim = s * 42 / 100;
        int knob = s / 10 > 1 ? s / 10 : 1;
        Canvas.fillRect(cx - knob / 2, top + s * 2 / 100, knob, s * 12 / 100, color);
        Canvas.fillCircle(cx, top + s * 40 / 100, half, color);
        Canvas.fillRect(cx - half, top + s * 40 / 100, 2 * half + 1, s * 34 / 100, color);
        fillTriangle(cx - half, top + s * 52 / 100, cx - half, top + s * 74 / 100, cx - rim, top + s * 74 / 100, color);
        fillTriangle(cx + half, top + s * 52 / 100, cx + half, top + s * 74 / 100, cx + rim, top + s * 74 / 100, color);
        Canvas.fillRect(cx - rim, top + s * 74 / 100, 2 * rim + 1, s * 8 / 100, color);
        Canvas.fillCircle(cx, top + s * 88 / 100, knob, color);
    }

    private static int px(int x, int w, float f) {
        return x + (int) (w * f + 0.5f);
    }

    private static int py(int y, int h, float f) {
        return y + (int) (h * f + 0.5f);
    }
}
