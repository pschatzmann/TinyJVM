package tinyjvm.gui;

// The frame loop: reads the touch, routes the press and the release to the widgets, paints the
// tree and presents the frame. Runs until the window is closed.
public final class Gui {
    private static final int FRAME_MILLIS = 16;

    private Gui() {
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

    public static void run(Container root) throws InterruptedException {
        if (!Canvas.open()) throw new IllegalStateException("cannot open the display");
        Widget pressed = null;
        boolean wasTouched = false;
        // The last point of the touch: the release has no point of its own.
        int px = 0;
        int py = 0;
        while (Canvas.pump()) {
            boolean touched = Canvas.touched();
            if (touched) {
                px = Canvas.touchX();
                py = Canvas.touchY();
            }
            if (touched && !wasTouched) {
                pressed = root.hit(0, 0, px, py);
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

            Canvas.clear(0xFEF7FF);
            root.paint(0, 0);
            Canvas.present();
            Thread.sleep(FRAME_MILLIS);
        }
    }
}
