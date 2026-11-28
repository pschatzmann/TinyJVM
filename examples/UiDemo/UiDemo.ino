// The device of the tinyjvm.gui demos. The drawing, the text, the touch and the window events are the
// CanvasDevice interface (src/tinyjvm/gui/CanvasDevice.h) and its implementations: SdlCanvas on the
// desktop, TinyGpuCanvas on the ESP32-S3. The natives that connect the Java side to the device, and the
// run loop, are in src/tinyjvm/gui/CanvasNatives.h. This sketch only chooses the board, the device and
// the class files. The widgets, the colours and the meaning of the input are in Java
// (lib/java/tinyjvm/gui).

#include <TinyJVM.h>
#include "tinyjvm/gui/CanvasNatives.h"
#if defined(ESP32)
#include "tinyjvm/gui/TinyGpuCanvas.h"
#else
#include "tinyjvm/gui/SdlCanvas.h"
#include "tinyjvm/PosixFileSystem.h"
#endif

#include "tinyjvm/HostFS.h"

#include <cstdio>
#include <cstdlib>

#if defined(ESP32)
tinygpu::LCDBoardESP32S3_2_8Display board;
TinyGpuCanvas canvas(board, 240, 320);
#else
tinygpu::LCDBoardDesktopSDL board(240, 320);
SdlCanvas canvas(board, 240, 320);
#endif

// setup() and loop() are the Arduino entry points; on the desktop (TJVM_DESKTOP) TinyJVM.h supplies main(), which
// calls them.
void setup() {
  const char* dir = getenv("TJVM_CLASSES");
  const char* mainClass = getenv("TJVM_MAIN");
  if (!dir) {
    fprintf(stderr, "set TJVM_CLASSES to the directory of the class files\n");
    exit(2);
  }
#if !defined(ESP32)
  static TinyJVM::PosixFileSystem posixFs;
  TinyJVM::setFileSystem(&posixFs);
#endif
  TinyJVM::HostFS fs(dir);
  TinyJVM::FileClassSource<TinyJVM::HostFS> source(fs, "/");
  exit(tinyjvm_gui::runCanvasMain(source, canvas, mainClass ? mainClass : "Demo"));
}

void loop() {
}
