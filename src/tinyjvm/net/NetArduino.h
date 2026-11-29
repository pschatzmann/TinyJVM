// The Arduino backend: sockets are the Arduino network classes (WiFiClient and WiFiServer, EthernetClient and
// EthernetServer, or any classes with the same methods). See NetBackend.h.
//
//   TinyJVM::net::ArduinoBackend<WiFiClient, WiFiServer> arduinoNet;   // in the sketch
//   TinyJVM::net::setBackend(&arduinoNet);                             // in setup(), before the Java program
//
// ClientT needs: connect(host, port), connected(), available(), read(buf, n), write(buf, n), stop(),
//                remoteIP() (an IPAddress: operator[] gives its bytes), and a default and a copy constructor.
// ServerT needs: a constructor from the port, begin(), and available() (a ClientT, false when none is pending).
//
// Limits of the Arduino classes: a listening socket binds to the wildcard address only, a client socket does not
// report its local port (0), and a host name is resolved only through the resolver given to the constructor
// (an IPv4 literal needs none).
#pragma once

#include <stdio.h>
#include <string.h>

namespace TinyJVM {
namespace net {

/**
 * Functions that the sketch gives the Arduino backend: the name resolver and the address of the device.
 */
struct ArduinoHooks {
  // Resolves a host name (or an IPv4 literal) to dotted form. Null: only literals are accepted.
  bool (*resolve)(const char* host, char* out, size_t outLen);
  // The IPv4 address of this device, in dotted form. Null: "0.0.0.0".
  bool (*localAddress)(char* out, size_t outLen);
};

/**
 * The network backend over the Arduino network classes (WiFiClient and WiFiServer, or classes with the same methods). See the Networking chapter.
 */
template <typename ClientT, typename ServerT, int MaxSockets = 6>
class ArduinoBackend : public Backend {
 public:
  explicit ArduinoBackend(ArduinoHooks hooks = ArduinoHooks{nullptr, nullptr}) : hooks_(hooks) {}

  bool resolve(const char* host, char* out, size_t outLen) override {
    if (isLiteral(host)) return copy(host, out, outLen);
    return hooks_.resolve && hooks_.resolve(host, out, outLen);
  }

  int connect(const char* host, uint16_t port) override {
    int h = freeSlot();
    if (h < 0) return kFailed;
    Socket& s = sockets_[h];
    if (!s.client.connect(host, port)) {
      s.client.stop();
      return isLiteral(host) ? kFailed : kUnknownHost;
    }
    s.used = true;
    return h;
  }

  // The backlog is not applied: the Arduino server takes the library's default queue.
  int listen(const char* host, uint16_t port, int backlog) override {
    (void)backlog;
    // Only the wildcard address can be bound with the Arduino classes.
    if (host && host[0] != '\0' && strcmp(host, "0.0.0.0") != 0) return kFailed;
    int h = freeSlot();
    if (h < 0) return kFailed;
    Socket& s = sockets_[h];
    s.server = new ServerT(port);
    s.server->begin();
    s.used = true;
    s.isServer = true;
    s.port = port;
    return h;
  }

  int accept(int handle) override {
    if (!valid(handle) || !sockets_[handle].isServer || !pending(handle)) return kFailed;
    int h = freeSlot();
    if (h < 0) return kFailed;
    Socket& s = sockets_[h];
    s.client = sockets_[handle].pendingClient;
    s.used = true;
    sockets_[handle].hasPending = false;
    sockets_[handle].pendingClient = ClientT();
    return h;
  }

  bool ready(int handle) override {
    if (!valid(handle)) return false;
    Socket& s = sockets_[handle];
    if (s.isServer) return pending(handle);
    return s.client.available() > 0 || !s.client.connected();
  }

  int read(int handle, uint8_t* buf, size_t len) override {
    if (!valid(handle) || sockets_[handle].isServer) return kReadError;
    Socket& s = sockets_[handle];
    int n = s.client.available() > 0 ? s.client.read(buf, len) : 0;
    if (n > 0) return n;
    return s.client.connected() ? kReadError : kEndOfStream;
  }

  int write(int handle, const uint8_t* buf, size_t len) override {
    if (!valid(handle) || sockets_[handle].isServer) return kFailed;
    size_t sent = 0;
    while (sent < len) {
      size_t n = sockets_[handle].client.write(buf + sent, len - sent);
      if (n == 0) return kFailed;
      sent += n;
    }
    return static_cast<int>(sent);
  }

  void close(int handle) override {
    if (!valid(handle)) return;
    Socket& s = sockets_[handle];
    if (s.isServer) {
      delete s.server;
      s.server = nullptr;
    } else {
      s.client.stop();
    }
    s = Socket();
  }

  int localPort(int handle) override {
    if (!valid(handle)) return -1;
    return sockets_[handle].isServer ? sockets_[handle].port : 0;
  }

  bool localAddress(int handle, char* out, size_t outLen) override {
    (void)handle;
    if (hooks_.localAddress) return hooks_.localAddress(out, outLen);
    return copy("0.0.0.0", out, outLen);
  }

  // The Arduino classes have no socket options: none is applied.
  bool setOption(int handle, int option, int value) override {
    (void)handle;
    (void)option;
    (void)value;
    return false;
  }

  bool peerAddress(int handle, char* out, size_t outLen) override {
    if (!valid(handle) || sockets_[handle].isServer) return false;
    auto ip = sockets_[handle].client.remoteIP();
    snprintf(out, outLen, "%u.%u.%u.%u", static_cast<unsigned>(ip[0]), static_cast<unsigned>(ip[1]),
             static_cast<unsigned>(ip[2]), static_cast<unsigned>(ip[3]));
    return true;
  }

 private:
  struct Socket {
    bool used = false;
    bool isServer = false;
    uint16_t port = 0;
    ClientT client;
    ServerT* server = nullptr;
    bool hasPending = false;
    ClientT pendingClient;
  };

  Socket sockets_[MaxSockets];
  ArduinoHooks hooks_;

  bool valid(int h) const { return h >= 0 && h < MaxSockets && sockets_[h].used; }

  int freeSlot() const {
    for (int i = 0; i < MaxSockets; i++) {
      if (!sockets_[i].used) return i;
    }
    return -1;
  }

  // The next connection of a listening socket, taken once from the server (available() does not wait).
  bool pending(int h) {
    Socket& s = sockets_[h];
    if (!s.hasPending) {
      ClientT c = s.server->available();
      if (c) {
        s.pendingClient = c;
        s.hasPending = true;
      }
    }
    return s.hasPending;
  }

  static bool isLiteral(const char* host) {
    unsigned a, b, c, d;
    char tail;
    return host && sscanf(host, "%u.%u.%u.%u%c", &a, &b, &c, &d, &tail) == 4 && a < 256 && b < 256 && c < 256 &&
           d < 256;
  }

  static bool copy(const char* text, char* out, size_t outLen) {
    if (strlen(text) + 1 > outLen) return false;
    strcpy(out, text);
    return true;
  }
};

}  // namespace net
}  // namespace TinyJVM
