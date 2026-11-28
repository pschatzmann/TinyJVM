# Networking

`java.net` (`Socket`, `ServerSocket`, `InetAddress`) is implemented in Java on top of a few natives
(`NetworkSystem`). The natives call a network backend, which does the socket work. The backend is chosen when the
library is compiled:

| Option | Backend | Sockets are | Use |
|--------|---------|-------------|-----|
| (default) | `src/tinyjvm/net/NetPosix.h` | BSD sockets | the host, and the ESP32 (lwIP) |
| `-DTJVM_NET_ARDUINO` | `src/tinyjvm/net/NetArduino.h` | the Arduino network classes | boards with WiFi or Ethernet classes and no BSD sockets |

Both implement `TinyJVM::net::Backend` (`src/tinyjvm/net/NetBackend.h`): integer handles, and the operations of a
TCP socket (resolve, connect, listen, accept, ready, read, write, close, the local and peer addresses). The Java
side does not change between them.

## The Arduino backend

`ArduinoBackend<ClientT, ServerT>` adapts any pair of classes with the methods of Arduino's `Client` and
`Server` (`WiFiClient`/`WiFiServer`, `EthernetClient`/`EthernetServer`). The sketch supplies the device's address,
and any name resolution, since the Arduino API has no generic way to do either:

```cpp
#include <WiFi.h>
#include <TinyJVM.h>

static bool localAddress(char* out, size_t outLen) {
  IPAddress ip = WiFi.localIP();
  snprintf(out, outLen, "%u.%u.%u.%u", ip[0], ip[1], ip[2], ip[3]);
  return true;
}

TinyJVM::net::ArduinoBackend<WiFiClient, WiFiServer> arduinoNet(
    TinyJVM::net::ArduinoHooks{nullptr, localAddress});

void setup() {
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  while (WiFi.status() != WL_CONNECTED) delay(500);
  TinyJVM::net::setBackend(&arduinoNet);  // before the Java program runs
  // ... vm.runStatic(...)
}
```

Build it with the option, for example with arduino-cli:

```sh
arduino-cli compile --fqbn esp32:esp32:esp32s3 \
    --build-property "compiler.cpp.extra_flags=-DTJVM_NET_ARDUINO" examples/<Sketch>/build/<Sketch>
```

The class `ArduinoBackend` needs:
- from the client: `connect(host, port)`, `connected()`, `available()`, `read(buf, n)`, `write(buf, n)`, `stop()`, and
  `remoteIP()` (an `IPAddress`);
- from the server: a constructor from the port, `begin()`, and `available()` (a client, false when none is pending).

## Limits

- The Arduino backend binds a listening socket to the wildcard address only. `ServerSocket` on another address fails
  with a `BindException` there. The BSD-socket backend binds the address it is given.
- The Arduino backend does not report the local port of a client socket (`Socket.getLocalPort()` is 0), and it
  ignores the backlog.
- A host name is resolved only by the resolver hook (`ArduinoHooks::resolve`), or it is an IPv4 literal.
- Socket options (`setTcpNoDelay`, `setKeepAlive`, `setSoLinger`, buffer sizes, `setReuseAddress`) are applied by the
  BSD-socket backend. The Arduino backend has no socket options: it stores their values and applies none.
- The Arduino backend has `MaxSockets` slots (6 by default, a template parameter).
- A connect with the Arduino classes waits as long as the library waits, and the backend has no timeout of its own.
- Only TCP. Datagram sockets and multicast are not provided.

## What is tested

- The default backend is exercised by the Java socket tests (`NetApiTest`, `NetSocketTest`, `NetFixTest`,
  `SocketOptionsTest`, the NanoHTTPD and httpclient tests), which use real sockets on the host.
- The Arduino backend is tested by `tjvm_net_arduino` (CTest `net.arduino`): mock `WiFiClient`/`WiFiServer` classes over POSIX
  sockets check a connect, accept, write, read, peer address and close, and the unsupported cases.
- Not tested: an ESP32, WiFi or Ethernet hardware, and the Arduino classes themselves.
