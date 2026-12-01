package tinyjvm.gui;

// The frame loop: reads the touch, routes the press and the release to the widgets, paints the
// tree and presents the frame. Runs until the window is closed.
//
// The loop shows one screen (a root container) at a time. run() called while the loop is already running
// (from a click handler, for example a launcher that starts another program's main()) does not start a
// second loop: it replaces the screen and returns. show() does the same without the check.
public final class Gui {
    private static final int FRAME_MILLIS = 16;

    private static Container screen;
    private static Widget overlay;
    private static boolean running;
    private static boolean opened;

    private Gui() {
    }

    // Shows `root` from the next frame on.
    public static void show(Container root) {
        screen = root;
        TextInput.unfocus();
    }

    // A widget drawn over every screen, which gets the touches on it first (e.g. a home button that a launcher
    // keeps while a program changes its screens); null removes it. Its position is in screen coordinates.
    public static void setOverlay(Widget widget) {
        overlay = widget;
    }

    // The screen the loop shows, or null before the first run().
    public static Container screen() {
        return screen;
    }

    // True while the frame loop runs.
    public static boolean isRunning() {
        return running;
    }

    // The key a raw input event means: a typed character, 8 for backspace, 10 for enter; or -1.
    private static int keyOf(int event) {
        int type = event >>> 24;
        int code = event & 0xFFFFFF;
        if (type == 1) return code;
        if (type == 2 && code == 8) return 8;     // SDLK_BACKSPACE
        if (type == 2 && code == 13) return 10;   // SDLK_RETURN
        return -1;
    }

    // Shows `root` and runs the frame loop until the window is closed; returns at once when the loop is
    // already running (see the class comment).
    public static void run(Container root) throws InterruptedException {
        show(root);
        if (running) return;
        open();
        running = true;
        try {
            loop();
        } finally {
            running = false;
        }
    }

    // Draws one frame of `root` without the loop (for screenshots and tests); opens the display first.
    public static void render(Container root) {
        open();
        Canvas.pump();
        Canvas.clear(0xFEF7FF);
        root.paint(0, 0);
        Canvas.present();
    }

    private static void open() {
        if (opened) return;
        if (!Canvas.open()) throw new IllegalStateException("cannot open the display");
        opened = true;
    }

    private static void loop() throws InterruptedException {
        Container root = screen;
        Widget pressed = null;
        boolean wasTouched = false;
        // The last point of the touch: the release has no point of its own.
        int px = 0;
        int py = 0;
        while (Canvas.pump()) {
            if (screen != root) {
                // A new screen: a press that began on the old one is not routed to it.
                root = screen;
                pressed = null;
            }
            boolean touched = Canvas.touched();
            if (touched) {
                px = Canvas.touchX();
                py = Canvas.touchY();
            }
            if (touched && !wasTouched) {
                pressed = overlay != null ? overlay.hit(0, 0, px, py) : null;
                if (pressed == null) pressed = root.hit(0, 0, px, py);
                // A touch outside the text inputs and the keyboard takes the focus away from them.
                if (!(pressed instanceof TextInput) && !(pressed instanceof Keyboard)) TextInput.unfocus();
                if (pressed != null) pressed.press(px, py);
            } else if (!touched && wasTouched) {
                if (pressed != null) pressed.release(px, py);
                pressed = null;
            }
            if (touched && wasTouched && pressed != null) pressed.drag(px, py);
            wasTouched = touched;

            for (int e = Canvas.event(); e >= 0; e = Canvas.event()) {
                int key = keyOf(e);
                if (key >= 0) TextInput.typed(key);
            }

            // A click handler may have changed the screen: paint the new one already.
            if (screen != root) {
                root = screen;
                pressed = null;
            }
            Canvas.clear(0xFEF7FF);
            root.paint(0, 0);
            if (overlay != null && overlay.isVisible()) overlay.paint(0, 0);
            Canvas.present();
            Thread.sleep(FRAME_MILLIS);
        }
    }
}
