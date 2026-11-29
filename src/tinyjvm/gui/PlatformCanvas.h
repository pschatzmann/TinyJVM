// The canvas of the platform the sketch is built for: TinyGpuCanvas on the ESP32 (the board's display and
// touch), SdlCanvas on the desktop (the SDL window, with its keyboard and window events). A sketch includes this
// header and declares a PlatformCanvas on its board; only the board differs between the device and the desktop.
//
//   PlatformCanvas canvas(board);  // the size of the board
#pragma once

#include <cstdlib>

#if defined(ESP32)
#include "TinyGpuCanvas.h"
using PlatformCanvas = TinyGpuCanvas;
#else
#include "SdlCanvas.h"
using PlatformCanvas = SdlCanvas;
#endif

namespace tinyjvm_gui {

// The GUI program has ended (on the desktop: its window was closed). The desktop process exits with `rc`;
// the device stays as it is.
inline void programEnded(int rc) {
#if defined(ESP32)
  (void)rc;
#else
  exit(rc);
#endif
}

}  // namespace tinyjvm_gui
