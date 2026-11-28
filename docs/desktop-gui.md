# Desktop GUI (tinyjvm.gui, host)

`tinyjvm.gui` is a small widget toolkit written in Java. The widgets, their layout, their state and their
events are Java (`lib/java/tinyjvm/gui`). The C++ side is a thin device layer, split into these parts:

| Part | Where | What it does |
|------|-------|--------------|
| Sketch | `examples/UiDemo/UiDemo.ino` | Chooses the board and the device (SDL on the desktop, TinyGPU on the ESP32-S3), and the class directory. Contains no GUI logic. |
| Natives | `src/tinyjvm/gui/CanvasNatives.h` | Binds the natives of `tinyjvm/gui/Canvas` to the device and runs the Java main class (`runCanvasMain`). |
| Device interface | `src/tinyjvm/gui/CanvasDevice.h` | The abstract drawing, text, clip, present, event and touch calls. |
| Devices | `src/tinyjvm/gui/SdlCanvas.h`, `src/tinyjvm/gui/TinyGpuCanvas.h` | The implementations. They use TinyGPU and TinyFonts, and convert colours to the display's format. |
| File access | `src/tinyjvm/HostFS.h` | Host compatibility layer for reading class files from a directory, with the Arduino file shape. |

The device draws with the values Java gives it and reports the touch and the raw input events. It has no
widget logic.

Build and run the demo (an SDL window; needs TinyGPU, which CMake fetches unless `TJVM_TGPU_DIR` names a local
checkout, and a local TinyFonts checkout):

```sh
cmake -S . -B build -DTJVM_UI_DESKTOP=ON -DTJVM_TGPU_DIR=/path/TinyGPU -DTJVM_TINYFONTS_DIR=/path/TinyFonts
cmake --build build --target tjvm_ui
javac --release 8 -cp build/test/classes -d build/test/classes examples/UiDemo/Showcase4.java
TJVM_CLASSES=build/test/classes TJVM_MAIN=Showcase4 build/examples/UiDemo/tjvm_ui
```

The demos are in `examples/UiDemo`: `Demo` (a label, a button and a switch), `Showcase` to
`Showcase3` (the widgets on one screen, with tabs, a dialog, a menu and a tooltip) and `Showcase4` (the text
inputs and the on-screen keyboard).

Widgets: Button, Label, Switch, Checkbox, RadioButton with RadioGroup, Slider, Divider, Card,
LinearProgressIndicator, CircularProgressIndicator, Badge, Chip, AppBar, FloatingActionButton, ListItem,
SegmentedButton, TabBar, Snackbar, Dialog, IconButton, NavigationBar, LineChart, Banner, Tooltip, Menu,
SliderRow, SwitchRow, RadioRow, Drawer, BottomSheet, MediaCard, Carousel, TextField, TextArea, SearchBar.

Wi-Fi login (`WifiDemo`): `WifiLoginPage` with a `WifiControl` interface and `SimulatedWifi` (the password of
secured networks is `demo`). It scans, lists the networks in a pop-up, connects and shows the state. On the
device, a `WifiControl` over the board's WiFi would replace `SimulatedWifi`.

Wi-Fi page gaps: the page does not scroll a field to the top when the keyboard opens, so the Connect button
may be under the keyboard (Enter on the keyboard connects); the status line has one colour, so a failed
connection is not red; the list button uses the menu icon, as there is no chevron icon.

Known gap: the ESP32 build of the sketch does not load classes yet. Its `setup()` reads the class directory
from `TJVM_CLASSES`, which does not exist on the device, so the program stops with an error. Loading the
classes on the device (for example from the embedded class library or from a file system) is still to do.
