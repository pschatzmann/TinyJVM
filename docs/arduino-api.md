# Arduino API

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
- `examples/<Sketch>/build/libraries/TinyJVM`: the Arduino library (symlinks to `library.properties` and `src/`),
  which `arduino-cli` needs to find `TinyJVM.h`;
- `examples/<Sketch>/build/objects` (with `--compile FQBN`): the object files of `arduino-cli`.

`git` ignores `bin/` and `build/` folders. `--c` embeds C arrays instead of the assembler file.
`class2header --asm` writes the same header with the class bytes in an assembler file
(`X_classes.S`, `.byte` data, one section per class). The C++
compiler then never parses the class data: compiling 582 classes takes about 40 times less time
than the C arrays. The linker drops the classes the program does not reference, as it does for
unused C arrays. Arduino builds compile the `.S` file next to the sketch; the sketch needs no
other change.
