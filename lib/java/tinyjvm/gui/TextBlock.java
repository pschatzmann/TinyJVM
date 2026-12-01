package tinyjvm.gui;

import java.util.ArrayList;

// Text over several lines, wrapped at word boundaries to the width ('\n' starts a new line) - for notes,
// explanations and messages. heightFor() tells how much room the text needs, so the widget can be sized to it:
//
//   TextBlock note = new TextBlock(8, 44, 224, 0, "A long explanation ...");
//   note.setBounds(8, 44, 224, note.heightFor(224));
public class TextBlock extends Widget {
    private String text;
    private int font = Canvas.BODY;
    private int color = Colors.ON_SURFACE_VARIANT;
    private int lineSpacing = 3;

    public TextBlock(int x, int y, int width, int height, String text) {
        super(x, y, width, height);
        this.text = text == null ? "" : text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
    }

    public String text() {
        return text;
    }

    // Canvas.BODY (default), TITLE or HEADLINE.
    public void setFont(int font) {
        this.font = font;
    }

    public void setColor(int rgb) {
        color = rgb;
    }

    // Extra pixels between the lines.
    public void setLineSpacing(int pixels) {
        lineSpacing = pixels;
    }

    // The height of the text wrapped to `width`.
    public int heightFor(int width) {
        return lines(text, width, font).size() * (Canvas.textHeight(font) + lineSpacing);
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int lineHeight = Canvas.textHeight(font) + lineSpacing;
        int ly = absY;
        for (String line : lines(text, width, font)) {
            Canvas.text(font, line, absX, ly, color);
            ly += lineHeight;
        }
    }

    // `text` wrapped to `width`: at the spaces, and at every '\n'.
    public static ArrayList<String> lines(String text, int width, int font) {
        ArrayList<String> out = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i <= text.length(); i++) {
            char c = i < text.length() ? text.charAt(i) : ' ';
            if (c != ' ' && c != '\n') {
                word.append(c);
                continue;
            }
            if (word.length() > 0) {
                String candidate = line.length() == 0 ? word.toString() : line + " " + word;
                if (line.length() > 0 && Canvas.textWidth(font, candidate) > width) {
                    out.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                } else {
                    line.setLength(0);
                    line.append(candidate);
                }
                word.setLength(0);
            }
            if (c == '\n') {
                out.add(line.toString());  // also an empty line
                line.setLength(0);
            }
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
