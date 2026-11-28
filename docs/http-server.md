# HTTP server (NanoHTTPD)

NanoHTTPD 2.3.1 runs unmodified on the VM. Its accept loop and its per-request handlers are green
threads; `ServerSocket.accept()`, `Socket` reads and `Socket.setSoTimeout()` wait by polling
(`NetworkSystem.ready`) and sleeping, so a client thread in the same VM can talk to the server.
`test/jars/fi/iki/elonen/NanoServerTest` checks a request over a real socket.

The sketch `examples/NanoServer` runs the server from `HelloServer.java`: `setup()` starts it, and
`loop()` (`vm.pumpThreads()`) gives the request threads their time. The jar is listed in
`dependencies.txt`; the build downloads it and checks its SHA-1.

Desktop (a host program, port 8080):

```sh
java tools/Tools.java sketches NanoServer --desktop
examples/NanoServer/build/desktop/NanoServer &
curl -i http://127.0.0.1:8080/one
```

ESP32: `java tools/Tools.java sketches NanoServer --compile esp32:esp32:<board>`, then set the WiFi
network in `NanoServer.ino` (or define `WIFI_SSID` and `WIFI_PASSWORD` in the build). The sketch
joins the network in `setup()`, and prints its address on `Serial`.

Size: the server with its classes is about 0.9 MB of class data (558 classes), which fits a 1.3 MB application
partition. The `Date` header of every response uses `SimpleDateFormat` in GMT, which needs no `java.time`. The
socket natives also compile for the ESP32 (lwIP), but the ESP32 build has not been run here.
