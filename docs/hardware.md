# Hardware

## Native methods

Declare `static native` in Java and bind it in C++:

```cpp
vm.bindNative("com/example/Gpio", "write", "(II)V", gpioWrite);
```

Native functions receive the argument slots (`long`/`double` take two) and write the
result to `ret`. Return `false` after `vm.throwNew("java/lang/IllegalStateException", msg)`
to raise a Java exception.

A native is a plain function pointer, so it cannot capture state. Keep the state it needs in a
static (the desktop GUI keeps its device in a static pointer set by `bindCanvas()`; see
`src/tinyjvm/gui/CanvasNatives.h`). Bind every native before the first call into Java.

You can also define whole classes in C++ with `ClassBuilder`:

```cpp
ClassBuilder(vm, "com/example/Led", "java/lang/Object")
    .method("on", "()V", ledOn, true)
    .done();
```

## Arduino API

The `arduino` package gives Java code the Arduino functions, with the Arduino names and constants:

```java
import arduino.Arduino;
import arduino.SPI;
import arduino.Wire;

Arduino.pinMode(Arduino.ledBuiltin(), Arduino.OUTPUT);   // digital pins
Arduino.digitalWrite(13, Arduino.HIGH);
int button = Arduino.digitalRead(2);
Arduino.analogReadResolution(12);                         // analog input (0..4095)
int pot = Arduino.analogRead(0);
Arduino.analogWrite(9, 128);                              // PWM (0..255)
Arduino.delay(500);                                       // lets the other threads run
long now = Arduino.millis();
SPI.begin(); int reply = SPI.transfer(0xA5);              // SPI
Wire.begin(); Wire.beginTransmission(0x48); Wire.write(0); Wire.endTransmission();
Wire.requestFrom(0x48, 2); int hi = Wire.read();          // I2C (Wire)
```

The hardware is behind `TinyJVM::ArduinoHal` (`src/tinyjvm/Hal.h`). Arduino builds call the core
(`pinMode`, `SPI`, `Wire`, ...); host builds use a simulation: pins read back what was written,
inputs are 0 unless set, SPI loops the bytes back, and I2C returns the bytes that were written.
Install another implementation with `TinyJVM::setArduinoHal()`.

The Java classes of a sketch are built and embedded by `java tools/Tools.java sketches`. A sketch keeps only its
`.ino` and its `.java` sources, next to it; the rest is generated:

```sh
java tools/Tools.java sketches HelloJava --compile arduino:samd:mkrzero
```

The tool writes:

- `bin/classes`: every class of `lib/java`, compiled once and shared by all the sketches;
- `examples/<Sketch>/build/classes`: the classes the entry class can load, from the sketch's own classes (compiled
  against `bin/classes` in a temporary directory) and `bin/classes`;
- `examples/<Sketch>/build/<Sketch>`: the Arduino sketch folder, with symlinks to the `.ino` and the sketch's other
  files, the generated `JavaClasses.h`, and `JavaClasses.S`, which only `.include`s the assembler data;
- `examples/<Sketch>/build/objects` (with `--compile FQBN`): the object files of `arduino-cli`.

The TinyJVM library is the repository root itself: `arduino-cli` is given it with `--library`, so there is no copy
of it in the build folder.

`git` ignores `bin/` and `build/` folders. `--c` embeds C arrays instead of the assembler file.
`class2header --asm` writes the same header with the class bytes in an assembler file
(`X_classes.S`, `.byte` data, one section per class). The C++
compiler then never parses the class data: compiling 582 classes takes about 40 times less time
than the C arrays. The linker drops the classes the program does not reference, as it does for
unused C arrays. Arduino builds compile the `.S` file next to the sketch; the sketch needs no
other change.

## Audio

`javax.sound.sampled` writes PCM to an `AudioSink` installed with `TinyJVM::setAudioSink()`
(`src/tinyjvm/Audio.h`). The VM drives no hardware itself. On a device the sink wraps an
arduino-audio-tools `I2SStream`, which plays the samples on an I2S DAC or amplifier:
`examples/JavaSound` (a Java square-wave generator, compiled for ESP32 and RP2350 with
arduino-audio-tools installed). On a host the null sink discards the samples, so tests can check the
line behavior without a sound card.

The sink decides which formats it accepts: its `open()` returns false for a format it cannot play, and the
line then fails with `LineUnavailableException`. The `JavaSound` example plays signed little-endian PCM
only, so a program must request that format.

