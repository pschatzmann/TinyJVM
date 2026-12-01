// Binds the natives of tinyjvm/gui/Canvas (lib/java/tinyjvm/gui) to a CanvasDevice, and runs the
// Java main class of a GUI program. Each native is one call of the device; all the logic of the
// GUI is in Java.
#pragma once

#include <cstdint>
#include <cstdio>

#include "TinyJVM.h"
#include "tinyjvm/gui/CanvasDevice.h"

namespace tinyjvm_gui {

// The device the natives call. Set by bindCanvas(); a native cannot capture it, because a
// native is a plain function pointer.
inline CanvasDevice*& activeCanvas() {
  static CanvasDevice* canvas = nullptr;
  return canvas;
}

namespace detail {

using VM = TinyJVM::VM;
using Slot = TinyJVM::Slot;

inline CanvasDevice& dev() { return *activeCanvas(); }

inline bool nOpen(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().open() ? 1 : 0;
  return true;
}
inline bool nPump(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().pump() ? 1 : 0;
  return true;
}
inline bool nEvent(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().nextEvent();
  return true;
}
inline bool nWidth(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().width();
  return true;
}
inline bool nHeight(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().height();
  return true;
}
inline bool nFillRect(VM&, Slot* a, Slot*) {
  dev().fillRect(a[0].i, a[1].i, a[2].i, a[3].i, static_cast<uint32_t>(a[4].i));
  return true;
}
inline bool nFillRoundRect(VM&, Slot* a, Slot*) {
  dev().fillRoundRect(a[0].i, a[1].i, a[2].i, a[3].i, a[4].i, static_cast<uint32_t>(a[5].i));
  return true;
}
inline bool nLine(VM&, Slot* a, Slot*) {
  dev().line(a[0].i, a[1].i, a[2].i, a[3].i, static_cast<uint32_t>(a[4].i));
  return true;
}
inline bool nCircle(VM&, Slot* a, Slot*) {
  dev().circle(a[0].i, a[1].i, a[2].i, static_cast<uint32_t>(a[3].i));
  return true;
}
inline bool nFillCircle(VM&, Slot* a, Slot*) {
  dev().fillCircle(a[0].i, a[1].i, a[2].i, static_cast<uint32_t>(a[3].i));
  return true;
}
inline bool nArc(VM&, Slot* a, Slot*) {
  dev().arc(a[0].i, a[1].i, a[2].i, a[3].i, a[4].i, a[5].i, static_cast<uint32_t>(a[6].i));
  return true;
}
inline bool nScreenshot(VM& vm, Slot* a, Slot* ret) {
  if (!a[0].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char path[256];
  vm.stringToUtf8(a[0].ref, path, sizeof(path));
  ret[0].i = dev().screenshot(path, a[1].i, a[2].i, a[3].i, a[4].i) ? 1 : 0;
  return true;
}
inline bool nText(VM& vm, Slot* a, Slot*) {
  if (!a[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char buf[512];
  vm.stringToUtf8(a[1].ref, buf, sizeof(buf));
  dev().text(a[0].i, buf, a[2].i, a[3].i, static_cast<uint32_t>(a[4].i));
  return true;
}
inline bool nTextWidth(VM& vm, Slot* a, Slot* ret) {
  if (!a[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char buf[512];
  vm.stringToUtf8(a[1].ref, buf, sizeof(buf));
  ret[0].i = dev().textWidth(a[0].i, buf);
  return true;
}
inline bool nTextHeight(VM&, Slot* a, Slot* ret) {
  ret[0].i = dev().textHeight(a[0].i);
  return true;
}
inline bool nClip(VM&, Slot* a, Slot*) {
  dev().clip(a[0].i, a[1].i, a[2].i, a[3].i);
  return true;
}
inline bool nUnclip(VM&, Slot*, Slot*) {
  dev().unclip();
  return true;
}
inline bool nPresent(VM&, Slot*, Slot*) {
  dev().present();
  return true;
}
inline bool nTouched(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().touched() ? 1 : 0;
  return true;
}
inline bool nTouchX(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().touchX();
  return true;
}
inline bool nTouchY(VM&, Slot*, Slot* ret) {
  ret[0].i = dev().touchY();
  return true;
}

/**
 * One native method of the GUI classes: the Java class and method name, and the C++ function that implements it.
 */
struct Binding {
  const char* cls;
  const char* name;
  const char* desc;
  TinyJVM::NativeFn fn;
};

inline const Binding kCanvasBindings[] = {
    {"tinyjvm/gui/Canvas", "open0", "()Z", nOpen},
    {"tinyjvm/gui/Canvas", "pump0", "()Z", nPump},
    {"tinyjvm/gui/Canvas", "event0", "()I", nEvent},
    {"tinyjvm/gui/Canvas", "width0", "()I", nWidth},
    {"tinyjvm/gui/Canvas", "height0", "()I", nHeight},
    {"tinyjvm/gui/Canvas", "fillRect0", "(IIIII)V", nFillRect},
    {"tinyjvm/gui/Canvas", "fillRoundRect0", "(IIIIII)V", nFillRoundRect},
    {"tinyjvm/gui/Canvas", "text0", "(ILjava/lang/String;III)V", nText},
    {"tinyjvm/gui/Canvas", "textWidth0", "(ILjava/lang/String;)I", nTextWidth},
    {"tinyjvm/gui/Canvas", "textHeight0", "(I)I", nTextHeight},
    {"tinyjvm/gui/Canvas", "clip0", "(IIII)V", nClip},
    {"tinyjvm/gui/Canvas", "unclip0", "()V", nUnclip},
    {"tinyjvm/gui/Canvas", "present0", "()V", nPresent},
    {"tinyjvm/gui/Canvas", "touched0", "()Z", nTouched},
    {"tinyjvm/gui/Canvas", "touchX0", "()I", nTouchX},
    {"tinyjvm/gui/Canvas", "touchY0", "()I", nTouchY},
    {"tinyjvm/gui/Canvas", "line0", "(IIIII)V", nLine},
    {"tinyjvm/gui/Canvas", "circle0", "(IIII)V", nCircle},
    {"tinyjvm/gui/Canvas", "fillCircle0", "(IIII)V", nFillCircle},
    {"tinyjvm/gui/Canvas", "arc0", "(IIIIIII)V", nArc},
    {"tinyjvm/gui/Canvas", "screenshot0", "(Ljava/lang/String;IIII)Z", nScreenshot},
};

}  // namespace detail

// Routes the Canvas natives of every VM to `canvas`. Call before running a GUI program.
inline void bindCanvas(TinyJVM::VM& vm, CanvasDevice& canvas) {
  activeCanvas() = &canvas;
  for (const detail::Binding& b : detail::kCanvasBindings) vm.bindNative(b.cls, b.name, b.desc, b.fn);
}

// Runs `mainClass.main(String[])` on a VM that draws on `canvas`. `bindNatives`, when given, binds more natives on
// the VM before the program runs (bindWifi of WifiNatives.h, for example). Returns the process exit code:
// 0 on success, 1 if the program threw an exception.
inline int runCanvasMain(TinyJVM::ClassSource& classes, CanvasDevice& canvas, const char* mainClass,
                         void (*bindNatives)(TinyJVM::VM&) = nullptr, size_t heapLimit = 4u << 20) {
  TinyJVM::VM vm;
  vm.setHeapLimit(heapLimit);
  vm.addClassSource(&classes);
  bindCanvas(vm, canvas);
  if (bindNatives) bindNatives(vm);
  TinyJVM::Slot args[1];
  args[0].ref = nullptr;
  bool ok = vm.invokeStatic(mainClass, "main", "([Ljava/lang/String;)V", args, nullptr);
  if (ok && !vm.joinAllThreads()) return 1;
  if (!ok) {
    char desc[256];
    vm.describeException(desc, sizeof(desc));
    TJVM_LOG_ERROR("uncaught exception: %s", desc[0] ? desc : "unknown");
    return 1;
  }
  return 0;
}

}  // namespace tinyjvm_gui
