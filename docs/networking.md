# Networking

## Overview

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

### The Arduino backend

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
  `remoteIP()` (an `IPAddress`), and a default and a copy constructor;
- from the server: a constructor from the port, `begin()`, and `available()` (a client, false when none is pending).

### Limits

- The Arduino backend binds a listening socket to the wildcard address only. `ServerSocket` on another address fails
  with a `BindException` there. The BSD-socket backend binds the address it is given.
- The Arduino backend does not report the local port of a client socket (`Socket.getLocalPort()` is 0), and it
  ignores the backlog.
- A host name is resolved only by the resolver hook (`ArduinoHooks::resolve`), or it is an IPv4 literal.
- Socket options (`setTcpNoDelay`, `setKeepAlive`, `setSoLinger`, buffer sizes, `setReuseAddress`) are applied by the
  BSD-socket backend. The Arduino backend applies none of them: `setOption` returns false for every option.
- The Arduino backend has `MaxSockets` slots (6 by default, a template parameter).
- A connect with the Arduino classes waits as long as the library waits, and the backend has no timeout of its own.
- Only TCP. Datagram sockets and multicast are not provided.

### What is tested

- The default backend is exercised by the Java socket tests (`NetApiTest`, `NetSocketTest`, `NetFixTest`,
  `SocketOptionsTest`, the NanoHTTPD and httpclient tests), which use real sockets on the host.
- The Arduino backend is tested by `tjvm_net_arduino` (CTest `net.arduino`): mock `WiFiClient`/`WiFiServer` classes over POSIX
  sockets check a connect, accept, write, read, peer address and close, and the unsupported cases.
- Not tested: an ESP32, WiFi or Ethernet hardware, and the Arduino classes themselves.

## HTTP server (NanoHTTPD)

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

## TLS

`javax.net.ssl.SSLSocketFactory.getDefault().createSocket(host, port)` returns an `SSLSocket` that
connects and runs the TLS 1.3 handshake on first use. The implementation is [TinyTLS](https://github.com/pschatzmann/TinyTLS),
vendored under `src/tinyjvm/tls/` (Apache-2.0). It is compiled into host builds with `TJVM_WITH_TLS`
(the test runner defines it); devices without it get `UnsupportedOperationException`.

Certificates are verified against the system CA bundle (`/etc/ssl/certs/ca-certificates.crt`). Setting
`tinyjvm.tls.verify=false` turns verification off: the connection is still encrypted, but the server is
not authenticated, so use it for testing only.

Limits: TinyTLS 0.2.0 validates certificate chains that use ECDSA P-256 keys with SHA-256 signatures
and RSA with SHA-256. Public sites whose chains use P-384 keys or SHA-384 signatures (for example
google.com, example.com, letsencrypt.org) fail verification with `SSLHandshakeException`, even though
the handshake and the encrypted exchange work: with verification off, `example.com` returns
`HTTP/1.1 200 OK`. Supporting those chains needs P-384 and SHA-384 in TinyTLS. TLS servers (NanoHTTPD's
HTTPS mode) are not supported: TinyTLS is a client.

