// The device of the tinyjvm.gui demos. The drawing, the text, the touch and the window events are the
// CanvasDevice interface (src/tinyjvm/gui/CanvasDevice.h); PlatformCanvas is its implementation for the platform
// (TinyGpuCanvas on the ESP32-S3, SdlCanvas on the desktop). The natives that connect the Java side to the device,
// and the run loop, are in src/tinyjvm/gui/CanvasNatives.h. The widgets, the colours and the meaning of the input
// are in Java (lib/java/tinyjvm/gui and the demos of this folder, which are embedded in JavaClasses.h).
//
// The sketch is the same on the device and on the desktop (built with the Arduino-Emulator); only the board differs.
// ESP32-S3: the Hosyond 2.8" ESP32-S3 display (N16R8). Build with PSRAM enabled and a 3 MB app partition, e.g.
//   java -cp <tools> Tools sketches UiDemo --compile esp32:esp32:esp32s3:PSRAM=opi,FlashSize=16M,PartitionScheme=huge_app
// The program that runs is TJVM_MAIN when that environment variable is set (the desktop: Demo, Showcase,
// ...), else Launcher, the menu of all the demos. The file dialog (FileDemo) shows the microSD card of the board
// (mounted at /sd) on the device, and the working directory on the desktop. The WiFi demo scans and connects with
// the board's WiFi (bindWifi); the desktop has no WiFi and simulates it.

#include <TinyJVM.h>
#include <TinyGPU.h>
#include <TinyFonts.h>
#include "tinyjvm/gui/CanvasNatives.h"
#include "tinyjvm/gui/PlatformCanvas.h"
#include "tinyjvm/gui/WifiNatives.h"
#include "tinyjvm/PosixFileSystem.h"
#include "JavaClasses.h"

#if defined(ESP32)
#include <SD_MMC.h>
tinygpu::LCDBoardESP32S3_2_8Display board;   // the Hosyond 2.8" ESP32-S3 display, 240x320
// The board's microSD card (4-bit SDIO), mounted at /sd for the file API.
bool beginStorage() { return SD_MMC.setPins(38, 40, 39, 41, 48, 47) && SD_MMC.begin("/sd", false); }
#else
tinygpu::LCDBoardDesktopSDL board(240, 320);  // an SDL window of the same size
bool beginStorage() { return true; }          // the files of the host
#endif
PlatformCanvas canvas(board);
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);
TinyJVM::PosixFileSystem files;              // java.io on the POSIX file API (the SD card is in the ESP32's VFS)

void setup() {
  Serial.begin(115200);
  TinyJVM::logging::setSink(TinyJVM::logging::serialSink);
  if (!beginStorage()) Serial.println("UiDemo: no microSD card");
  TinyJVM::setFileSystem(&files);
  const char* mainClass = getenv("TJVM_MAIN");
  int rc = tinyjvm_gui::runCanvasMain(classes, canvas, mainClass ? mainClass : "Launcher",
                                         tinyjvm_gui::bindWifi);
  Serial.print("UiDemo: ended with ");
  Serial.println(rc);
  tinyjvm_gui::programEnded(rc);
}

void loop() {
}
