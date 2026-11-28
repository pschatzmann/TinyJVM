# TinyJVM

A small, header-only Java bytecode interpreter for microcontrollers.

- Standard `.class` files, Java 8 bytecode (compile with `javac --release 8`)
- Ordinary `javac` on Linux/macOS/Windows, nothing special on the device
- Object heap in PSRAM (ESP32 PSRAM, RP2350 PSRAM, or any memory region you provide)
- Mark-and-sweep garbage collector
- Native bindings to hardware (`native` methods bound to C++ functions)
- Arduino API for Java: digital pins, analog input, PWM, SPI, I2C (Wire), `delay()` and `millis()`
- Green threads: `Thread`, `synchronized`, `wait`/`notify`, all inside the interpreter (no RTOS needed)
- Dynamic class loading from SD card (any Arduino filesystem) or the network

It is implemented entirely in headers under `src/`, so it is an Arduino library
with no separate compilation step, and a CMake target for host builds and tests.

## Why TinyJVM

Microcontroller projects are usually written in C or C++, which is fast and close to the hardware but
hard to keep safe and hard to share. TinyJVM aims at a middle ground:

- **Java as a language for devices.** Java has a large developer base, strong tooling (`javac`, IDEs,
  unit tests, libraries) and memory safety: bounds-checked arrays and no pointer arithmetic. A program is
  compiled once on a PC and runs unchanged on the device.
- **A standard target, not a new one.** Programs are ordinary `.class` files and JAR archives in Java 8
  bytecode. Nothing is translated or special-cased, so the same program runs on a host JVM and on the
  device, which makes it testable on a PC before it is flashed.
- **Fits the boards people already have.** The VM is a header-only C++ library for Arduino-class
  hardware (ESP32, RP2040, nRF52, SAMD). It needs no RTOS: threads are green threads inside the
  interpreter, and the object heap can use external PSRAM.
- **Reuses existing code.** Libraries such as commons-codec, jsoup and NanoHTTPD run unmodified (see
  [Tests](docs/tests.md)), so device code is not limited to the handful of libraries written for
  microcontrollers.
- **Hardware stays in C++, logic can move to Java.** Native methods bind the hardware to C++ functions
  ([Native methods](docs/native-methods.md)), so drivers stay where they are fastest, while application
  logic such as the desktop GUI toolkit is written in Java.

It is not a replacement for C++ in performance-critical code: it is an interpreter, and it does not
provide the full JDK (see [Supported Java](docs/supported-java.md)). Use it where developer productivity,
safety and reuse matter more than raw speed.

## Getting started

1. [Installation](docs/installation.md) - JDK 11+, CMake, a C++ compiler, arduino-cli and the board cores
2. [Build and flash](docs/build-and-flash.md) - Run the tests, build the sketches, the desktop programs, and flash a board
3. [Quick start (Arduino)](docs/quick-start.md) - Write your first Java program for a board

## Documentation

Each chapter is in [docs/](docs/):

- [Potential improvements](docs/improvements.md) - Known limits and the changes that would address them
- [Loading classes](docs/loading-classes.md) - Embedding classes, class sources, SD card and JAR archives
- [Native methods](docs/native-methods.md) - Binding C++ functions to Java `native` methods
- [Memory](docs/memory.md) - Where classes, bytecode and objects live
- [Networking](docs/networking.md) - java.net on the BSD sockets or the Arduino network classes (compile option)
- [Object heap and PSRAM](docs/heap-and-psram.md) - The object heap and PSRAM placement
- [Desktop GUI (tinyjvm.gui, host)](docs/desktop-gui.md) - Widgets written in Java on a small C++ device layer
- [HTTP server (NanoHTTPD, host)](docs/http-server.md) - NanoHTTPD server on the host
- [Threads](docs/threads.md) - Green threads, `synchronized`, `wait`/`notify`
- [Arduino API](docs/arduino-api.md) - Arduino API for Java: pins, PWM, SPI, I2C, `delay()`
- [Code swapping (RAM to disk)](docs/code-swapping.md) - Swapping class code and arrays to files
- [Garbage collector](docs/garbage-collector.md) - The mark-and-sweep collector
- [Supported Java](docs/supported-java.md) - Supported Java packages and language features
- [Tested libraries](docs/tested-libraries.md) - Third-party libraries (commons, Guava, Gson, jsoup, NanoHTTPD, Jackson) that run on TinyJVM
- [Tests](docs/tests.md) - The host test suite (CTest)
- [Java class library](docs/java-class-library.md) - The embedded Java class library
- [Javadoc API reference](https://pschatzmann.github.io/TinyJVM/api/) - Generated reference for the Java class library
- [TLS](docs/tls.md) - TLS with TinyTLS
- [Audio](docs/audio.md) - `javax.sound.sampled` output
- [Layout](docs/layout.md) - Source layout of the repository

## Sponsor Me

This software is totally free, but you can make me happy by rewarding me with a treat

- [Buy me a coffee](https://www.buymeacoffee.com/philschatzh)
- [Paypal me](https://paypal.me/pschatzmann?country.x=CH&locale.x=en_US)

## License

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE) (third-party attribution) and [THIRD_PARTY.md](THIRD_PARTY.md).
