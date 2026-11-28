// main() of a desktop build of a sketch, for the sketches that run on a host (define TJVM_DESKTOP).
// setup() runs once, then loop() forever, as on an Arduino board. The sketch defines setup() and loop().
// Without TJVM_DESKTOP this header does nothing, so device builds get the Arduino entry points.
#pragma once

#if defined(TJVM_DESKTOP)

void setup();
void loop();

int main() {
  setup();
  for (;;) loop();
}

#endif  // TJVM_DESKTOP
