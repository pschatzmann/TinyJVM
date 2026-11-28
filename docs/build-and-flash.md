# Build and flash

Prerequisites are in [Installation](installation.md). Everything below runs from the repository root.

## 1. The host tests

```sh
cmake -S . -B build
cmake --build build -j8
ctest --test-dir build -j4 --output-on-failure
```

The first configure downloads the third-party jars (SHA-1 checked) into `build/test/jars`. The compiled
library classes are in `build/test/classes`.

## 2. The library classes

`java tools/Tools.java sketches` compiles every class of `lib/java` into `bin/classes`, once per run. The sketch
builds use these classes.

## 3. Sketches

Each sketch is a folder under `examples/` with its `.ino` (named like the folder) and its `.java` sources, next to the `.ino`. The
`.ino` includes `JavaClasses.h`, which the tool generates. Build one sketch, or all of them:

```sh
java tools/Tools.java sketches HelloJava                 # the class data and the sketch folder only
java tools/Tools.java sketches HelloJava --compile arduino:samd:mkrzero   # plus arduino-cli compile
java tools/Tools.java sketches                           # every sketch, no compile
```

What the tool creates, per sketch, under `examples/<Sketch>/build/`:

| Path | Content |
|------|---------|
| `classes/` | the classes the program can load, and their assembler data (`JavaClasses.S` includes it) |
| `<Sketch>/` | the Arduino sketch folder: symlinks to the `.ino` and the other sketch files, `JavaClasses.h`, `JavaClasses.S` |
| `objects/` | the object files and the firmware (`<Sketch>.ino.bin`, `.hex`, `.elf`), with `--compile` |
| `deps/` | downloaded dependency jars (`dependencies.txt`), kept between builds |
| `desktop/` | the host program (`--desktop`) |

Delete `examples/<Sketch>/build` to start a sketch from scratch; the tool recreates it.

## 4. Desktop programs

A sketch with `--desktop` is also built as a host program with `g++`. `TJVM_DESKTOP` makes `TinyJVM.h`
supply `main()`, which runs `setup()` once and then `loop()` forever:

```sh
java tools/Tools.java sketches NanoServer --desktop
examples/NanoServer/build/desktop/NanoServer
```

Not every sketch builds for the desktop: a sketch that calls board APIs (`pinMode`, `Wire`) does not.

## 5. Flashing a board

Connect the board, find its port (`arduino-cli board list`), then build and upload in one step:

```sh
java tools/Tools.java sketches HelloJava --compile arduino:samd:mkrzero --upload /dev/ttyACM0
```

For an ESP32, use its FQBN and the port of its USB serial device:

```sh
java tools/Tools.java sketches HelloJava --compile esp32:esp32:esp32s3 --upload /dev/ttyUSB0
```

`--upload` needs `--compile FQBN`: it flashes the objects that the compile produced (`build/objects`). Without
`--upload` the tool stops after the compile, and the firmware stays in the build folder.

Open the serial monitor to see the program's output (`arduino-cli monitor -p PORT -c baudrate=115200`).

Board support differs per sketch. `NanoServer` needs sockets, so it compiles for the ESP32 and the desktop, not for
the SAMD core. `PsramHeap` compiles for every core; its heap is in PSRAM only on the boards that have it. The tool
reports the failing sketches at the end of a run.

Sockets on a board without BSD sockets use the Arduino network classes instead: build with
`-DTJVM_NET_ARDUINO` and register the backend in the sketch (see [Networking](networking.md)).

The NanoServer sketch joins a WiFi network on the ESP32. Set `WIFI_SSID` and `WIFI_PASSWORD` in
`examples/NanoServer/NanoServer.ino`, or pass them as defines.

## Size limits

The compiled sketch must fit in the board's application partition. The ESP32-S3 partition of the default
scheme is 1.3 MB. NanoServer's class data is about 0.9 MB (558 classes), so it fits that partition, with the
program and the firmware on top (see [HTTP server](networking.md) and [Potential improvements](improvements.md)).

## Troubleshooting

- The tool fails before it starts (a "Could not find or load main class" error, or an error about the source file):
  the JDK is older than 11, and the tool runs as a source file. Install JDK 11 or newer.
- `TinyJVM.h: No such file or directory` on a board: the sketch is not built by the tool. Build it with
  `java tools/Tools.java sketches` and compile the folder under `examples/<Sketch>/build/`.
- `class not found` at run time: a library class is reached only by name from the VM's code and is not
  embedded (see [Potential improvements](improvements.md)).
- Upload fails with a permission error on Linux: add your user to the `dialout` group and log in again.

## Layout

### Library (`src/`)

```
src/TinyJVM.h              umbrella header: include this in a sketch or host program
src/tinyjvm/Config.h       configuration macros (TJVM_*) and platform detection
src/tinyjvm/Types.h        slots, objects, classes, methods, fields
src/tinyjvm/VM.h           VM class and ClassBuilder
src/tinyjvm/Heap.h         object heap and mark-and-sweep GC
src/tinyjvm/Psram.h        PSRAM arena and hardware backends
src/tinyjvm/ClassParser.h  .class parser
src/tinyjvm/Sources.h      class sources (arrays, callbacks, file systems)
src/tinyjvm/JarLoader.h    JarLoader: JAR archives as class sources, resources, Main-Class
src/tinyjvm/Jar.h          ZIP reader and inflate (JAR archives)
src/tinyjvm/Maven.h        MavenClassSource: classes loaded from a Maven repository
src/tinyjvm/FileSystem.h   file storage for java.io (installed by the sketch or the host)
src/tinyjvm/PosixFileSystem.h  FileSystem over the POSIX API (host builds and tests)
src/tinyjvm/HostFS.h      host file layer for FileClassSource, with the Arduino file shape
src/tinyjvm/Hal.h          Arduino hardware for Java (pins, analog, SPI, I2C): core or simulation
src/tinyjvm/Builtins.h     built-in java.lang, java.io, java.net, reflection and sound natives
src/tinyjvm/Audio.h        AudioSink interface for javax.sound.sampled output
src/tinyjvm/Tls.h          TLS connections (TinyTLS, host builds with TJVM_WITH_TLS)
src/tinyjvm/tls/           vendored TinyTLS 0.2.0 (see THIRD_PARTY.md)
src/tinyjvm/detail/        runtime (loading, linking), interpreter, green threads and monitors
src/tinyjvm/net/          network backends of java.net: BSD sockets (default) or the Arduino classes (TJVM_NET_ARDUINO)
src/tinyjvm/gui/          desktop and ESP32-S3 device layer for tinyjvm.gui:
                           CanvasNatives.h (natives and run loop), CanvasDevice.h (interface),
                           SdlCanvas.h and TinyGpuCanvas.h (implementations)
```

### Other directories

```
lib/java/                  Java class library (java.lang, java.util, java.io, java.net, java.time,
                           java.lang.reflect, javax.net.ssl, javax.sound.sampled, tinyjvm.gui, ...)
tools/Tools.java           the build and embedding tools, one program (run as: java tools/Tools.java <command>):
  class2header              embeds .class files into a header (C arrays, or --asm assembler)
  sketches                  builds the sketches: bin/classes, and each sketch's build in examples/<Sketch>/build
  classes                   compiles lib/java into bin/classes
  embed-app                 embeds only the classes a program reaches (per-program header)
  closure                   computes the classes reachable from entry classes
  check-closure             runs a program on its own closure (CTest checks every test this way)
  vendor-closure            computes the dependency closure of Harmony sources to vendor
  tzdb                      generates the time-zone data table (src/tinyjvm/TzdbData.h)
  ui-click                  clicks inside the desktop GUI window (X11, for manual checks)
test/                      host tests (CMake + CTest)
examples/HelloJava, JavaSound, PsramHeap, Sensors   Arduino sketches (each folder has its .ino and Java sources)
examples/NanoServer        NanoHTTPD example (host)
examples/UiDemo            tinyjvm.gui demo sketch (desktop SDL, ESP32-S3) and its Java demos
```
