# Installation

This chapter lists everything needed to build TinyJVM, its tests, the Arduino sketches and the desktop
programs, and where each item is used. The commands are for Ubuntu/Debian; other systems need the same
packages under their own names. Each step says which part of the project needs it.

## Required for everything

| Tool | Version | Used by | Install |
|------|---------|---------|---------|
| **JDK** (`javac`, `java`) | 11 or newer (the tools run as Java source files, and the library is compiled with `--release 8`) | the tools (`java tools/Tools.java`), Java sources, the class library, the tests | `sudo apt install openjdk-21-jdk-headless` |
| **CMake** | 3.16 or newer | host build, unit and jar tests (`ctest`) | `sudo apt install cmake` |
| **C++ compiler** | C++11 for the library; C++17 for the desktop programs | host build, desktop sketches | `sudo apt install g++` |
| **curl** | any | downloads of the test jars at configure time (through CMake) and the examples' manual checks | `sudo apt install curl` |
| **Git** | any | getting the repository (optional for the release archive) | `sudo apt install git` |

Check them:

```sh
javac -version          # 11 or newer
java -version
cmake --version         # 3.16 or newer
g++ --version
```

## Network access

The test build downloads the third-party jars listed in `test/CMakeLists.txt` from Maven Central at configure
time, and checks each against its SHA-1. The sketch build downloads the jars listed in a sketch's
`dependencies.txt` (for example NanoServer's NanoHTTPD). Without network access these tests are not registered
(CMake prints a warning), and the sketch build of such a sketch fails. Downloads are cached in the build folders.

## Arduino builds and uploads

Needed to compile and flash a sketch for a board (`--compile` and `--upload` of `java tools/Tools.java sketches`).

| Tool | Version | Install |
|------|---------|---------|
| **arduino-cli** | 1.x (tested with 1.4.1) | see below |
| **Board core** | per board, see the table below | `arduino-cli core install <core>` |
| **Serial driver / USB access** | per board | Linux: add your user to the `dialout` group (`sudo usermod -aG dialout $USER`, then log in again) |

Install arduino-cli from the [Arduino CLI releases](https://arduino.github.io/arduino-cli/latest/installation/),
then the board core for your board:

| Board family | Core | FQBN example | Tested here |
|--------------|------|--------------|-------------|
| SAMD (MKR Zero) | `arduino:samd` | `arduino:samd:mkrzero` | compiles |
| ESP32 / ESP32-S3 | `esp32:esp32` (arduino-esp32) | `esp32:esp32:esp32s3` | not in this environment |
| RP2040 / RP2350 | `rp2040:rp2040` | `rp2040:rp2040:adafruit_feather` | not in this environment |
| nRF52 | `adafruit:nrf52` | `adafruit:nrf52:feather52840` | not in this environment |

```sh
arduino-cli config init
arduino-cli core update-index
arduino-cli core install arduino:samd
```

Some sketches need libraries from the Arduino Library Manager: `JavaSound` needs `arduino-audio-tools`
(`arduino-cli lib install "arduino-audio-tools"`).

## Desktop GUI (optional)

Only for the `tjvm_ui` target (`cmake -DTJVM_UI_DESKTOP=ON`):

| Package | Install | Note |
|---------|---------|------|
| SDL2 development files | `sudo apt install libsdl2-dev` | the window |
| TinyGPU | a checkout, or network access (CMake fetches it) | `-DTJVM_TGPU_DIR=...` for a local checkout |
| TinyFonts | a checkout | `-DTJVM_TINYFONTS_DIR=...` |

## Manual GUI checks (optional)

`java tools/Tools.java ui-click` clicks inside the desktop GUI window for manual checks. It needs an X11
session (`DISPLAY` set), `xwininfo` (package `x11-utils`), and a JDK with the `java.desktop` module, which the
standard JDK includes.

## PostgreSQL test (optional)

`jar.PgTest` needs a PostgreSQL server, started with Docker (see [Tests](tests.md)):

| Tool | Install |
|------|---------|
| Docker | `sudo apt install docker.io`, then add your user to the `docker` group |

## Summary of what each part needs

| You want to | Needs |
|-------------|-------|
| Run the host tests (`ctest`) | JDK 11+, CMake, C++ compiler, curl, network (first configure) |
| Build the sketches (`java tools/Tools.java sketches`) | JDK 11+, C++ compiler for `--desktop`, network for dependency jars |
| Compile a sketch for a board | the above, arduino-cli, the board core |
| Flash a board | the above, the USB port, `dialout` access (Linux) |
| Run the desktop GUI | CMake, SDL2, TinyGPU, TinyFonts |
| Run the PostgreSQL test | Docker |

Next: [Build and flash](build-and-flash.md).
