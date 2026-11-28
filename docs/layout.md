# Layout

## Library (`src/`)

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

## Other directories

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
examples/HelloJava         Blink, Sensors, PsramHeap, JavaSound: Arduino sketches
examples/NanoServer        NanoHTTPD example (host)
examples/UiDemo         tinyjvm.gui demo sketch (desktop SDL, ESP32-S3) and its Java demos
```
