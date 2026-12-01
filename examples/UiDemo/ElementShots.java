import java.io.File;

import tinyjvm.gui.Canvas;
import tinyjvm.gui.Container;
import tinyjvm.gui.Gui;

// Saves a picture of each page of Elements: elements/<name>.bmp in the working directory (on the device, the card),
// and prints a line per page (name|group|about|file) for the documentation. Start it with TJVM_MAIN=ElementShots.
public class ElementShots {
    public static void main(String[] args) {
        File dir = new File("elements");
        dir.mkdirs();
        int saved = 0;
        for (Elements.Page page : Elements.pages()) {
            Container root = new Container(0, 0, 240, 320);
            Container area = new Container(0, 0, 240, page.height);
            page.builder.build(area);
            root.add(area);
            Gui.render(root);
            String file = "elements/" + page.slug() + ".bmp";
            boolean ok = Canvas.screenshot(file, 0, 0, 240, page.height);
            if (ok) saved++;
            System.out.println(page.name + "|" + page.group + "|" + page.about + "|" + (ok ? file : "FAILED"));
        }
        System.out.println(saved + " pictures saved");
    }
}
