// Blinks the on-board LED from Java code (Blink.java), written against the Arduino API that
// the Java side provides (arduino.Arduino). The Java classes (Blink.java) are compiled and embedded
// by java tools/Tools.java sketches HelloJava, which writes JavaClasses.h to examples/HelloJava/build (see the wiki page Hardware: https://github.com/pschatzmann/TinyJVM/wiki/Hardware).
#include <TinyJVM.h>
#include "JavaClasses.h"

TinyJVM::VM vm;
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);
bool ready = false;  // setup() succeeded

void setup() {
  Serial.begin(115200);
  TinyJVM::logging::setSink(TinyJVM::logging::serialSink);
  vm.addClassSource(&classes);
  ready = vm.runStatic("Blink", "setup");  // a failure is printed once, here
}

void loop() {
  if (ready) vm.runStatic("Blink", "loop");
}
