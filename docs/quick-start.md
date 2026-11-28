# Quick start (Arduino)

The tools and the board cores are described in [Installation](installation.md); the build and flash steps are
in [Build and flash](build-and-flash.md).

1. Put the library in your `libraries/` folder (or install from the Library Manager).
2. Write and compile Java:

   ```java
   public class Blink {
       static native int ledPin();
       static native void digitalWrite(int pin, int value);
       static int state;
       public static void loop() {
           state = 1 - state;
           digitalWrite(ledPin(), state);
       }
   }
   ```

   Put `Blink.java` in `examples/<Sketch>/`, next to the `.ino`. The build tool compiles it and embeds
   the classes it uses, in `examples/<Sketch>/build/<Sketch>/JavaClasses.h` (see [Arduino API](arduino-api.md)):

   ```sh
   java tools/Tools.java sketches <Sketch> --compile arduino:samd:mkrzero
   ```

3. Use it in the sketch:

   ```cpp
   #include <TinyJVM.h>
   #include "JavaClasses.h"

   TinyJVM::VM vm;
   TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);

   static bool ledPin(TinyJVM::VM&, TinyJVM::Slot*, TinyJVM::Slot* ret) {
     ret[0].i = LED_BUILTIN;
     return true;
   }
   static bool digitalWrite(TinyJVM::VM&, TinyJVM::Slot* a, TinyJVM::Slot*) {
     digitalWrite(a[0].i, a[1].i);
     return true;
   }

   void setup() {
     vm.addClassSource(&classes);
     vm.bindNative("Blink", "ledPin", "()I", ledPin);
     vm.bindNative("Blink", "digitalWrite", "(II)V", digitalWrite);
   }

   void loop() {
     vm.runStatic("Blink", "loop");  // an uncaught exception is written to the output
     delay(500);
   }
   ```

`vm.runStatic(class, method)` calls a static no-argument method (`setup()`, `loop()`); an uncaught
exception is printed through the VM's output (the Serial port on a device) and cleared.

Examples: `examples/HelloJava` (Java blink with the Arduino API), `examples/Sensors` (analog input,
PWM, I2C and SPI from Java), `examples/PsramHeap` (allocation-heavy Java program that reports the
heap backend), and `examples/JavaSound` (Java tone played through `javax.sound.sampled` on an
arduino-audio-tools I2S output).
