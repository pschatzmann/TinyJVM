// Sensors: analog input, PWM output, I2C and SPI from Java code (Sensors.java).
// The Java classes (Sensors.java) are embedded in JavaClasses.h by java tools/Tools.java sketches Sensors
// (see the wiki page Hardware: https://github.com/pschatzmann/TinyJVM/wiki/Hardware).
#include <TinyJVM.h>
#include "JavaClasses.h"

TinyJVM::VM vm;
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);
bool ready = false;  // setup() succeeded

void setup() {
  Serial.begin(115200);
  TinyJVM::logging::setSink(TinyJVM::logging::serialSink);
  vm.addClassSource(&classes);
  ready = vm.runStatic("Sensors", "setup");  // a failure is printed once, here
}

void loop() {
  if (ready) vm.runStatic("Sensors", "loop");
}
