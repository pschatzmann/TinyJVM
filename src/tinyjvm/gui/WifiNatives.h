// Binds the natives of tinyjvm/gui/DeviceWifi (lib/java/tinyjvm/gui) to the WiFi of the board: the Arduino WiFi
// class of the ESP32 core. On other platforms (the desktop) only available0() is bound, and it returns false, so
// DeviceWifi.create() falls back to SimulatedWifi. Pass bindWifi to runCanvasMain() (CanvasNatives.h), or call it
// on the VM before the program runs.
#pragma once

#include "TinyJVM.h"

#if defined(ESP32)
#include <WiFi.h>
#endif

namespace tinyjvm_gui {

namespace wifi_detail {

using VM = TinyJVM::VM;
using Slot = TinyJVM::Slot;

#if defined(ESP32)

inline bool returnString(VM& vm, const String& text, Slot* ret) {
  TinyJVM::Object* s = vm.newString(text.c_str());
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool nAvailable(VM&, Slot*, Slot* ret) {
  ret[0].i = 1;
  return true;
}
inline bool nStartScan(VM&, Slot*, Slot* ret) {
  if (WiFi.getMode() == WIFI_OFF) WiFi.mode(WIFI_STA);
  if (WiFi.scanComplete() == WIFI_SCAN_RUNNING) {
    ret[0].i = 1;  // a scan is already running: its result will do
    return true;
  }
  WiFi.scanDelete();
  ret[0].i = WiFi.scanNetworks(/*async=*/true) != WIFI_SCAN_FAILED ? 1 : 0;
  return true;
}
inline bool nScanCount(VM&, Slot*, Slot* ret) {
  ret[0].i = WiFi.scanComplete();  // -1 running, -2 failed or not started, else the count
  return true;
}
inline bool nScanSsid(VM& vm, Slot* a, Slot* ret) { return returnString(vm, WiFi.SSID(a[0].i), ret); }
inline bool nScanRssi(VM&, Slot* a, Slot* ret) {
  ret[0].i = WiFi.RSSI(a[0].i);
  return true;
}
inline bool nScanSecure(VM&, Slot* a, Slot* ret) {
  ret[0].i = WiFi.encryptionType(a[0].i) != WIFI_AUTH_OPEN ? 1 : 0;
  return true;
}
inline bool nScanDelete(VM&, Slot*, Slot*) {
  WiFi.scanDelete();
  return true;
}
inline bool nBegin(VM& vm, Slot* a, Slot*) {
  if (!a[0].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char ssid[33];
  char password[65] = "";
  vm.stringToUtf8(a[0].ref, ssid, sizeof(ssid));
  if (a[1].ref) vm.stringToUtf8(a[1].ref, password, sizeof(password));
  if (WiFi.getMode() == WIFI_OFF) WiFi.mode(WIFI_STA);
  WiFi.begin(ssid, password[0] ? password : nullptr);
  return true;
}
inline bool nDisconnect(VM&, Slot*, Slot*) {
  WiFi.disconnect();
  return true;
}
inline bool nStatus(VM&, Slot*, Slot* ret) {
  ret[0].i = static_cast<int32_t>(WiFi.status());
  return true;
}
inline bool nConnectedSsid(VM& vm, Slot*, Slot* ret) { return returnString(vm, WiFi.SSID(), ret); }
inline bool nIp(VM& vm, Slot*, Slot* ret) { return returnString(vm, WiFi.localIP().toString(), ret); }

#else

inline bool nAvailable(VM&, Slot*, Slot* ret) {
  ret[0].i = 0;  // no WiFi on this platform
  return true;
}

#endif

struct Binding {
  const char* name;
  const char* desc;
  TinyJVM::NativeFn fn;
};

inline const Binding kWifiBindings[] = {
    {"available0", "()Z", nAvailable},
#if defined(ESP32)
    {"startScan0", "()Z", nStartScan},
    {"scanCount0", "()I", nScanCount},
    {"scanSsid0", "(I)Ljava/lang/String;", nScanSsid},
    {"scanRssi0", "(I)I", nScanRssi},
    {"scanSecure0", "(I)Z", nScanSecure},
    {"scanDelete0", "()V", nScanDelete},
    {"begin0", "(Ljava/lang/String;Ljava/lang/String;)V", nBegin},
    {"disconnect0", "()V", nDisconnect},
    {"status0", "()I", nStatus},
    {"connectedSsid0", "()Ljava/lang/String;", nConnectedSsid},
    {"ip0", "()Ljava/lang/String;", nIp},
#endif
};

}  // namespace wifi_detail

// Binds the DeviceWifi natives on `vm`.
inline void bindWifi(TinyJVM::VM& vm) {
  for (const wifi_detail::Binding& b : wifi_detail::kWifiBindings) {
    vm.bindNative("tinyjvm/gui/DeviceWifi", b.name, b.desc, b.fn);
  }
}

}  // namespace tinyjvm_gui
