# TinyJVM

[![Arduino Library](https://img.shields.io/badge/Arduino-Library-blue.svg)](https://www.arduino.cc/reference/en/libraries/)
[![CMake](https://img.shields.io/badge/CMake-Supported-blue.svg)](https://github.com/pschatzmann/TinyJVM/blob/main/CMakeLists.txt)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-green.svg)](LICENSE)
[![Javadoc](https://github.com/pschatzmann/TinyJVM/actions/workflows/javadoc.yml/badge.svg)](https://github.com/pschatzmann/TinyJVM/actions/workflows/javadoc.yml)
[![Java](https://img.shields.io/badge/Java-8%20bytecode-orange.svg)](https://docs.oracle.com/javase/8/docs/technotes/guides/language/index.html)
[![Wiki](https://img.shields.io/badge/docs-wiki-informational.svg)](https://github.com/pschatzmann/TinyJVM/wiki)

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
  [Tests](https://github.com/pschatzmann/TinyJVM/wiki/Tests)), so device code is not limited to the handful of libraries written for
  microcontrollers.
- **Hardware stays in C++, logic can move to Java.** Native methods bind the hardware to C++ functions
  ([Hardware](https://github.com/pschatzmann/TinyJVM/wiki/Hardware)), so drivers stay where they are fastest, while application
  logic such as the desktop GUI toolkit is written in Java.

It is not a replacement for C++ in performance-critical code: it is an interpreter, and it does not
provide the full JDK (see [Supported Java](https://github.com/pschatzmann/TinyJVM/wiki/Supported-Java)). Use it where developer productivity,
safety and reuse matter more than raw speed.

## Getting started

1. [Installation](https://github.com/pschatzmann/TinyJVM/wiki/Installation) - JDK 11+, CMake, a C++ compiler, arduino-cli and the board cores
2. [Build and flash](https://github.com/pschatzmann/TinyJVM/wiki/Build-and-flash) - Run the tests, build the sketches, the desktop programs, and flash a board
3. [Quick start (Arduino)](https://github.com/pschatzmann/TinyJVM/wiki/Quick-start) - Write your first Java program for a board

## Documentation

Each chapter is in the [wiki](https://github.com/pschatzmann/TinyJVM/wiki):

- [Loading classes](https://github.com/pschatzmann/TinyJVM/wiki/Loading-classes) - Embedding classes, class sources, SD card and JAR archives
- [Memory](https://github.com/pschatzmann/TinyJVM/wiki/Memory) - Where classes, bytecode and objects live, the object heap and PSRAM, class metadata, out of memory, the C stack and call depth, the garbage collector and code swapping
- [Hardware](https://github.com/pschatzmann/TinyJVM/wiki/Hardware) - Binding C++ functions to Java `native` methods, the Arduino API (pins, PWM, SPI, I2C, `delay()`) and audio output
- [Networking](https://github.com/pschatzmann/TinyJVM/wiki/Networking) - java.net on the BSD sockets or the Arduino network classes, the NanoHTTPD server on the host and TLS
- [Supported Java](https://github.com/pschatzmann/TinyJVM/wiki/Supported-Java) - Supported Java packages and language features, green threads and the third-party libraries that run on TinyJVM
- [GUI (tinyjvm.gui, desktop and ESP32-S3)](https://github.com/pschatzmann/TinyJVM/wiki/Desktop-GUI) - Widgets written in Java on a small C++ device layer, the launcher, the file dialog and WiFi
- [GUI elements](https://github.com/pschatzmann/TinyJVM/wiki/GUI-elements) - Every widget, icon and layout of tinyjvm.gui, with a picture
- [Tests](https://github.com/pschatzmann/TinyJVM/wiki/Tests) - The host test suite (CTest), and the test runs on an ESP32-S3
- [Java class library](https://github.com/pschatzmann/TinyJVM/wiki/Java-class-library) - The embedded Java class library
- [Javadoc API reference](https://pschatzmann.github.io/TinyJVM/api/) - Generated reference for the Java class library
- [Potential improvements](https://github.com/pschatzmann/TinyJVM/wiki/Potential-improvements) - Known limits and the changes that would address them

## Sponsor Me

This software is totally free, but you can make me happy by rewarding me with a treat

- [Buy me a coffee](https://www.buymeacoffee.com/philschatzh)
- [Paypal me](https://paypal.me/pschatzmann?country.x=CH&locale.x=en_US)

## License

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE) (third-party attribution) and [THIRD_PARTY.md](THIRD_PARTY.md).
