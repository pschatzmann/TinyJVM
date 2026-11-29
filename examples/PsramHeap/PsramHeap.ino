// Runs an allocation-heavy Java program. On PSRAM boards (ESP32 with PSRAM,
// RP2350 boards with PSRAM) the object heap is placed in external RAM
// automatically; this sketch reports where it ended up and how much it used.
#include <stdarg.h>
#include <stdio.h>
#include <TinyJVM.h>
#include "JavaClasses.h"

TinyJVM::VM vm;
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);

// Formats a line and prints it (the core's Serial has no printf).
static void printLine(const char* format, ...) __attribute__((format(printf, 1, 2)));
static void printLine(const char* format, ...) {
  char line[128];
  va_list args;
  va_start(args, format);
  vsnprintf(line, sizeof(line), format, args);
  va_end(args);
  Serial.print(line);
}

bool ready = false;  // setup() succeeded

void setup() {
  Serial.begin(115200);
  delay(1500);

  // Optional: use a fixed region instead of hardware PSRAM. Uncomment to try:
  // static uint8_t heapRegion[2 * 1024 * 1024];
  // TinyJVM::Psram::setRegion(heapRegion, sizeof(heapRegion));

  printLine("heap backend: %s, limit %u KB\n", TinyJVM::Psram::activeBackendName(),
            (unsigned)(vm.heap().limit() / 1024));
  vm.setCodeInPsram(true);  // the bytecode of the classes goes to PSRAM too (internal RAM without PSRAM)
  TinyJVM::logging::setSink(TinyJVM::logging::serialSink);
  vm.addClassSource(&classes);
  ready = vm.runStatic("Alloc", "setup");  // a failure is printed once, here
}

void loop() {
  if (ready) vm.runStatic("Alloc", "loop");
  printLine("heap: %u KB used, %u collections\n", (unsigned)(vm.heap().used() / 1024),
            (unsigned)vm.heap().collections());
  delay(2000);
}
