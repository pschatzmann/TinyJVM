// The BSD-socket backend (the host, and the ESP32 with lwIP). See NetBackend.h.
#pragma once

#include <arpa/inet.h>
#include <netdb.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <string.h>
#include <sys/select.h>
#include <sys/socket.h>
#include <sys/types.h>
#include <unistd.h>

namespace TinyJVM {
namespace net {

/**
 * The network backend over BSD sockets (the host and the ESP32).
 */
class PosixBackend : public Backend {
 public:
  bool resolve(const char* host, char* out, size_t outLen) override {
    struct addrinfo hints;
    memset(&hints, 0, sizeof(hints));
    hints.ai_family = AF_INET;
    hints.ai_socktype = SOCK_STREAM;
    struct addrinfo* result = nullptr;
    if (getaddrinfo(host, nullptr, &hints, &result) != 0 || !result) return false;
    struct sockaddr_in* sin = reinterpret_cast<struct sockaddr_in*>(result->ai_addr);
    bool ok = inet_ntop(AF_INET, &sin->sin_addr, out, static_cast<socklen_t>(outLen)) != nullptr;
    freeaddrinfo(result);
    return ok;
  }

  int connect(const char* host, uint16_t port) override {
    struct addrinfo hints;
    memset(&hints, 0, sizeof(hints));
    hints.ai_family = AF_INET;
    hints.ai_socktype = SOCK_STREAM;
    struct addrinfo* result = nullptr;
    if (getaddrinfo(host, nullptr, &hints, &result) != 0 || !result) return kUnknownHost;
    int fd = socket(AF_INET, SOCK_STREAM, 0);
    if (fd < 0) {
      freeaddrinfo(result);
      return kFailed;
    }
    struct sockaddr_in addr = *reinterpret_cast<struct sockaddr_in*>(result->ai_addr);
    addr.sin_port = htons(port);
    freeaddrinfo(result);
    if (::connect(fd, reinterpret_cast<struct sockaddr*>(&addr), sizeof(addr)) != 0) {
      close(fd);
      return kFailed;
    }
    return fd;
  }

  int listen(const char* host, uint16_t port, int backlog) override {
    struct sockaddr_in addr;
    memset(&addr, 0, sizeof(addr));
    addr.sin_family = AF_INET;
    addr.sin_addr.s_addr = htonl(INADDR_ANY);
    if (host && host[0] != '\0' && strcmp(host, "0.0.0.0") != 0 && inet_pton(AF_INET, host, &addr.sin_addr) != 1) {
      return kFailed;
    }
    addr.sin_port = htons(port);
    int fd = socket(AF_INET, SOCK_STREAM, 0);
    if (fd < 0) return kFailed;
    int yes = 1;
    setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, &yes, sizeof(yes));
    if (bind(fd, reinterpret_cast<struct sockaddr*>(&addr), sizeof(addr)) != 0 ||
        ::listen(fd, backlog > 0 ? backlog : 50) != 0) {
      close(fd);
      return kFailed;
    }
    return fd;
  }

  int accept(int handle) override {
    int fd = ::accept(handle, nullptr, nullptr);
    return fd < 0 ? kFailed : fd;
  }

  bool ready(int handle) override {
    // select() rather than poll(): the ESP32 (lwIP) toolchain has select() but no poll.h.
    fd_set readable;
    FD_ZERO(&readable);
    FD_SET(handle, &readable);
    struct timeval none = {0, 0};
    int n = select(handle + 1, &readable, nullptr, nullptr, &none);
    return n != 0;  // an error (n < 0) is reported by the next accept or read
  }

  int read(int handle, uint8_t* buf, size_t len) override {
    ssize_t n = recv(handle, buf, len, 0);
    if (n < 0) return kReadError;
    return n == 0 ? kEndOfStream : static_cast<int>(n);
  }

  int write(int handle, const uint8_t* buf, size_t len) override {
    size_t sent = 0;
    while (sent < len) {
      ssize_t n = send(handle, buf + sent, len - sent, 0);
      if (n <= 0) return kFailed;
      sent += static_cast<size_t>(n);
    }
    return static_cast<int>(sent);
  }

  void close(int handle) override { ::close(handle); }

  bool setOption(int handle, int option, int value) override {
    int rc = -1;
    switch (option) {
      case kOptNoDelay: {
        int v = value ? 1 : 0;
        rc = setsockopt(handle, IPPROTO_TCP, TCP_NODELAY, &v, sizeof(v));
        break;
      }
      case kOptKeepAlive:
      case kOptReuseAddress: {
        int v = value ? 1 : 0;
        rc = setsockopt(handle, SOL_SOCKET, option == kOptKeepAlive ? SO_KEEPALIVE : SO_REUSEADDR, &v, sizeof(v));
        break;
      }
      case kOptRecvBuffer:
      case kOptSendBuffer: {
        int v = value;
        rc = setsockopt(handle, SOL_SOCKET, option == kOptRecvBuffer ? SO_RCVBUF : SO_SNDBUF, &v, sizeof(v));
        break;
      }
      case kOptLinger: {
        struct linger l;
        l.l_onoff = value >= 0 ? 1 : 0;
        l.l_linger = value >= 0 ? value : 0;
        rc = setsockopt(handle, SOL_SOCKET, SO_LINGER, &l, sizeof(l));
        break;
      }
      default:
        return false;
    }
    return rc == 0;
  }

  int localPort(int handle) override {
    struct sockaddr_in addr;
    socklen_t len = sizeof(addr);
    if (getsockname(handle, reinterpret_cast<struct sockaddr*>(&addr), &len) != 0) return -1;
    return ntohs(addr.sin_port);
  }

  bool localAddress(int handle, char* out, size_t outLen) override {
    struct sockaddr_in addr;
    socklen_t len = sizeof(addr);
    if (getsockname(handle, reinterpret_cast<struct sockaddr*>(&addr), &len) != 0) return false;
    return inet_ntop(AF_INET, &addr.sin_addr, out, static_cast<socklen_t>(outLen)) != nullptr;
  }

  bool peerAddress(int handle, char* out, size_t outLen) override {
    struct sockaddr_in sin;
    socklen_t len = sizeof(sin);
    if (getpeername(handle, reinterpret_cast<struct sockaddr*>(&sin), &len) != 0) return false;
    return inet_ntop(AF_INET, &sin.sin_addr, out, static_cast<socklen_t>(outLen)) != nullptr;
  }
};

}  // namespace net
}  // namespace TinyJVM
