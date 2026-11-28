// An HTTP server from Java code (HelloServer.java, on NanoHTTPD). The same sketch runs on the desktop
// (java tools/Tools.java sketches NanoServer --desktop) and on the ESP32, where it first joins the WiFi network.
// setup() starts the server; loop() gives the green threads that serve the requests their time.
#include <TinyJVM.h>
#include "JavaClasses.h"

#if defined(ESP32)
#include <WiFi.h>
// The network to join (set your own values, or define them in the build).
#ifndef WIFI_SSID
#define WIFI_SSID "your-network"
#define WIFI_PASSWORD "your-password"
#endif
#endif

TinyJVM::VM vm;
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);

void setup() {
#if defined(ESP32)
  Serial.begin(115200);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  while (WiFi.status() != WL_CONNECTED) delay(500);
  Serial.println(WiFi.localIP());
#endif
  vm.addClassSource(&classes);
  vm.runStatic("HelloServer", "setup");
}

void loop() {
  vm.runStatic("HelloServer", "loop");
  vm.pumpThreads();
}
