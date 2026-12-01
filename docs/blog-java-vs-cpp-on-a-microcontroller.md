# Java on a microcontroller: what you gain over C++

Microcontroller firmware is written in C or C++, and for good reasons: it is fast, small and close to the hardware.
But a lot of what runs on a board today is not driver code. It is application logic: parsing JSON, talking HTTP,
logging, keeping settings, drawing a user interface. For that part, C++ is often the slow way to get to working
software.

[TinyJVM](https://github.com/pschatzmann/TinyJVM) is a small, header-only Java bytecode interpreter for Arduino-class
boards. I recently put it through its paces on an ESP32-S3 with a 2.8" touch display, 16 MB flash and 8 MB PSRAM.
Here is what the Java side gives you that C++ does not, and what it costs.

## Why this works now

Java on microcontrollers is not a new idea. About ten years ago it was a hot topic: Oracle shipped Java ME Embedded for
Cortex-M boards, and small VMs such as NanoVM and HaikuVM ran Java on 8-bit AVR chips. None of it went mainstream, and
the main reason was the hardware. A typical board had a few hundred kilobytes of RAM and a megabyte of flash. That
was enough for a VM and a small program, but not for the thing that makes Java worth having: its libraries. A JSON
mapper or a logging framework alone needs more than such a board had.

The hardware has caught up. An ESP32-S3 module with a dual-core 240 MHz CPU, 8 MB of PSRAM and 16 MB of flash costs a
few dollars, and boards with a touch display and an SD card slot are cheap and common. 8 MB is enough for the 791
classes of Jackson databind; 16 MB of flash holds the VM, the Java class library and the application, and the SD card
holds whatever else you want to load. So the question is no longer whether a JVM fits on a microcontroller, but which
parts of your firmware you would rather write in Java.

## 1. The libraries you already know just run

This is the biggest difference. On an Arduino you use the handful of libraries someone ported to the platform. With
TinyJVM you use ordinary Java libraries, unmodified, as the `.jar` files from Maven Central.

On the ESP32-S3, with every class loaded from the SD card, these ran and produced the same output as the JDK:
Jackson (including databind), Gson, Guava, Log4j (API and Core), Logback, JUnit 4, jsoup, commons-io, commons-csv,
commons-codec, commons-lang and NanoHTTPD. That is 28 of the 29 library test programs that need no network connection, checked against
the same expected output files the desktop test suite uses. The one that did not fit, Log4j Core reading a properties file, needs about
8.5 MB, and it ends with a Java `OutOfMemoryError` rather than a crash.

A JSON mapper with annotations and generics, or a real logging framework, is not something you write in a weekend in
C++.

## 2. Develop and test on your PC, run the same code on the board

A Java program is compiled once with plain `javac` and runs unchanged on the board. The GUI demo shows how far this
goes: the same Arduino sketch runs in a desktop window and on the ESP32-S3, and the only line that differs is the
board declaration:

```cpp
#if defined(ESP32)
tinygpu::LCDBoardESP32S3_2_8Display board;   // the touch display
#else
tinygpu::LCDBoardDesktopSDL board(240, 320);  // an SDL window of the same size
#endif
```

So you write and debug the application on your PC, with your IDE, your debugger and JUnit, and flash only when it
works. The library comes with a host test suite of 327 tests, and the same test programs ran on the board.

## 3. Mistakes become exceptions, not memory corruption

In C++, an array index one past the end silently overwrites something else, and the board crashes somewhere
unrelated, much later. In Java the same mistake throws `ArrayIndexOutOfBoundsException` at the line that made it,
with a stack trace. There is no pointer arithmetic, no use-after-free and no double free; the garbage collector
frees objects.

The VM extends this to running out of memory: when a large library needs more memory than the board has, the
program gets an `OutOfMemoryError` it can catch, and the board keeps running. A failed `new` in C++ firmware usually
means a reboot.

## 4. Load code without reflashing

Classes do not have to be in the firmware. TinyJVM loads them on first use from flash, from an SD card, from a JAR
file or over the network. On the ESP32-S3 the whole Java class library (1,253 classes) and 15 MB of library jars came
from the SD card. A new version of the application can be a file you copy to the card, not a firmware update.

## 5. Threads without an RTOS

`Thread`, `synchronized`, `wait` and `notify` work as in desktop Java, as green threads inside the interpreter. No RTOS
is needed, and code like NanoHTTPD's server, which starts a thread per connection, runs as it is. On the board it
answered HTTP requests over WiFi in about 50 ms.

## 6. Keep the hardware in C++

You do not give up C++. Native methods bind Java to C++ functions, so drivers and time-critical code stay where they
are fastest. The GUI toolkit is a good example of the split: the widgets, the layouts and the event handling are
Java; the C++ side is a thin layer that draws rectangles, text and lines and reports the touch. That layer is about 600
lines; the toolkit on top, with more than 40 widgets in the style of Material Design 3, is all Java.

## 7. A Material Design 3 user interface, written in Java

A touch display usually means a GUI library in C++ and a lot of code for each screen. TinyJVM comes with `tinyjvm.gui`,
a widget toolkit built after Google's [Material Design 3](https://m3.material.io/) components: the same shapes, the
Material 3 baseline colors, and the same names as in
[TinyMaterialDesign](https://github.com/pschatzmann/TinyMaterialDesign), its C++ counterpart for TinyGPU. It covers the
usual categories of a Material app:

- **Actions:** buttons, icon buttons, the floating action button, chips and segmented buttons
- **Selection:** checkboxes, radio buttons, switches and sliders, also as ready-made settings rows
- **Text input:** text fields, text areas, a search bar, a time field with its keypad, and an on-screen keyboard
  with letters, digits and symbols
- **Containment:** cards, lists, dialogs, bottom sheets, drawers, menus, snackbars, tooltips and a scrolling container
- **Navigation:** the top app bar, tabs, the bottom navigation bar, the navigation rail and an Android-style status bar
  with the time, WiFi strength and battery
- **Data:** line charts, progress indicators and stat tiles for dashboards

![The navigation bar](https://raw.githubusercontent.com/wiki/pschatzmann/TinyJVM/images/gui/navigation-bar.png)
![The status bar](https://raw.githubusercontent.com/wiki/pschatzmann/TinyJVM/images/gui/status-bar.png)

On top of the widgets there are layout helpers (linear, grid, flow, split, table, anchor, stack and radial), a set of
icons, and complete pages: a WiFi login that lists the networks as it discovers them, with signal bars, and a file
dialog for the SD card.

Why this is easier than in C++: a screen is a few lines of Java, an event handler is a lambda, and objects you no
longer need are collected by the garbage collector. Because the same sketch runs in a desktop window, you design and
click through the UI on your PC and flash it when it is done. The toolkit even takes its own screenshots
(`Canvas.screenshot()`): the [gallery in the wiki](https://github.com/pschatzmann/TinyJVM/wiki/GUI-elements), with a
picture of each of the 56 elements, was produced by a 30-line Java program.

Two limits: the colors are the Material 3 light scheme only (no themes or dark mode yet), and the fonts come in three
sizes.

## What it costs

To be fair about the trade-offs:

- **Speed.** It is an interpreter. Use it for application logic, not for audio processing or tight control loops.
- **Memory.** Java code is compact, but a loaded class carries metadata. Large libraries want PSRAM: Jackson databind
  with its 791 classes needed 6.5 MB, after recent work cut it down from 11 MB. Small programs run in internal RAM.
- **Not the full JDK.** The class library is Java 8 based and covers what common libraries need, not everything.

## Try it

The library is on GitHub: [pschatzmann/TinyJVM](https://github.com/pschatzmann/TinyJVM). The
[wiki](https://github.com/pschatzmann/TinyJVM/wiki) has a quick start for Arduino, the build instructions, and a
[gallery of the GUI elements](https://github.com/pschatzmann/TinyJVM/wiki/GUI-elements) with a picture of each one.

If your firmware is mostly logic and you miss the Java ecosystem, give it a try: keep the drivers in C++, and write
the rest in Java.
