// The network backend of the java.net natives (NetworkSystem). The Java side (Socket, ServerSocket,
// InetAddress) calls the natives, and the natives call this interface, which works with integer handles.
//
// The implementation is chosen at compile time:
//   default              BSD sockets (NetPosix.h): the host, and the ESP32 (lwIP)
//   -DTJVM_NET_ARDUINO   the Arduino network classes (NetArduino.h): WiFiClient/WiFiServer, EthernetClient, ...
//                        The sketch registers its backend with TinyJVM::net::setBackend().
#pragma once

#include <stddef.h>
#include <stdint.h>

namespace TinyJVM {
namespace net {

// Results of the backend calls that are errors (a handle is never negative).
enum : int {
  kUnknownHost = -1,   // resolve or connect: the host name is not known
  kFailed = -2,        // any other failure (bind, socket, connect, write)
  kEndOfStream = -1,   // read: the other end has closed the connection
  kReadError = -2,     // read: the socket failed
};

// Socket options (java.net.SocketOptions), by the value the Java side passes.
enum : int {
  kOptNoDelay = 1,     // TCP_NODELAY: 1 on, 0 off
  kOptKeepAlive = 2,   // SO_KEEPALIVE
  kOptRecvBuffer = 3,  // SO_RCVBUF, bytes
  kOptSendBuffer = 4,  // SO_SNDBUF, bytes
  kOptLinger = 5,      // SO_LINGER: seconds, or -1 for off
  kOptReuseAddress = 6,
};

/**
 * The socket operations that the Java networking natives call. The implementations are PosixBackend (BSD sockets) and ArduinoBackend (the Arduino classes).
 */
class Backend {
 public:
  virtual ~Backend() {}
  // Resolves a host name to an IPv4 address in dotted form (into out). False if it is not known.
  virtual bool resolve(const char* host, char* out, size_t outLen) = 0;
  // A connected client socket, or kUnknownHost / kFailed.
  virtual int connect(const char* host, uint16_t port) = 0;
  // A listening socket on host (the wildcard address when empty or "0.0.0.0"), or kFailed. The backlog is the number
  // of connections the system queues for accept().
  virtual int listen(const char* host, uint16_t port, int backlog) = 0;
  // The next connection of a listening socket (never waits), or kFailed when none is pending.
  virtual int accept(int handle) = 0;
  // Whether accept() or read() would return without waiting. Never blocks.
  virtual bool ready(int handle) = 0;
  // The bytes read (at least 1), kEndOfStream, or kReadError. Waits only for bytes that ready() reported.
  virtual int read(int handle, uint8_t* buf, size_t len) = 0;
  // The bytes written (all of them), or kFailed.
  virtual int write(int handle, const uint8_t* buf, size_t len) = 0;
  virtual void close(int handle) = 0;
  // Applies a socket option (kOpt...). False if the backend does not apply it.
  virtual bool setOption(int handle, int option, int value) = 0;
  // The local port of a listening socket (0 when the backend does not report it for a client).
  virtual int localPort(int handle) = 0;
  // The local IPv4 address in dotted form. False if unknown.
  virtual bool localAddress(int handle, char* out, size_t outLen) = 0;
  // The IPv4 address of the other end, in dotted form. False if unknown.
  virtual bool peerAddress(int handle, char* out, size_t outLen) = 0;
};

// The backend registered with setBackend(). With the Arduino option the sketch must register one.
inline Backend*& backendSlot() {
  static Backend* slot = nullptr;
  return slot;
}

inline void setBackend(Backend* backend) { backendSlot() = backend; }

}  // namespace net
}  // namespace TinyJVM

#if defined(TJVM_NET_ARDUINO)
#include "NetArduino.h"
#elif defined(TJVM_HAS_SOCKETS)
#include "NetPosix.h"
#endif

namespace TinyJVM {
namespace net {

// The backend the natives use: the registered one, or the POSIX backend by default (null if none is available).
inline Backend* backend() {
#if defined(TJVM_NET_ARDUINO)
  return backendSlot();
#elif defined(TJVM_HAS_SOCKETS)
  if (!backendSlot()) {
    static PosixBackend posix;
    backendSlot() = &posix;
  }
  return backendSlot();
#else
  return backendSlot();
#endif
}

}  // namespace net
}  // namespace TinyJVM
