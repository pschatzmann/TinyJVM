// Sensors: analog input, PWM output, I2C and SPI from Java code (Sensors.java).
// The Java classes (Sensors.java) are embedded in JavaClasses.h by java tools/Tools.java sketches Sensors
// (see the wiki page Hardware: https://github.com/pschatzmann/TinyJVM/wiki/Hardware).
#include <TinyJVM.h>
#include "JavaClasses.h"

TinyJVM::VM vm;
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);

void setup() {
  Serial.begin(115200);
  vm.addClassSource(&classes);
  vm.runStatic("Sensors", "setup");
}

void loop() { vm.runStatic("Sensors", "loop"); }
