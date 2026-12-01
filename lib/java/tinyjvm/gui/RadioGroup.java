package tinyjvm.gui;

import java.util.ArrayList;

// Selecting one radio button (or RadioRow) deselects the others. The listener gets the index of the new selection.
public class RadioGroup {
    public interface Listener {
        void changed(int index);
    }

    private final ArrayList<RadioButton> buttons = new ArrayList<RadioButton>();
    private Listener listener;

    public void add(final RadioButton button) {
        final int index = buttons.size();
        buttons.add(button);
        button.setOnSelected(new Runnable() {
            public void run() {
                select(index);
            }
        });
    }

    // A row of a settings page, as one of the choices.
    public void add(RadioRow row) {
        add(row.button());
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public int selected() {
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).isSelected()) return i;
        }
        return -1;
    }

    private void select(int index) {
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setSelected(i == index);
        }
        if (listener != null) listener.changed(index);
    }
}
