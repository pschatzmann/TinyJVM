// TLS client connections for javax.net.ssl, built on TinyTLS (vendored in tls/).
//
// The connection is a TCP socket (BSD sockets, like java.net.Socket) under a
// TinyTLS session. Certificates are checked against a trust store read from the
// system CA bundle. TinyTLS 0.2.0 validates chains of ECDSA P-256 / RSA SHA-256
// certificates only; other chains fail verification (see the TLS section of README.md).
#pragma once

#include <errno.h>
#include <fcntl.h>
#include <netdb.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <time.h>
#include <unistd.h>

#include <chrono>
#include <fstream>
#include <memory>
#include <sstream>
#include <string>
#include <vector>

// Capacity of the trust store and of the chain: the system CA bundle has about 150
// roots, and some server chains are longer than TinyTLS's defaults. Set before the
// TinyTLS headers, which keep their own defaults when these are already defined.
#ifndef TINYTLS_X509_MAX_CERTS
#define TINYTLS_X509_MAX_CERTS 256
#endif
#ifndef TINYTLS_X509_MAX_CERT_SIZE
#define TINYTLS_X509_MAX_CERT_SIZE 4096
#endif
#ifndef TINYTLS_MPI_MAX_LIMBS
#define TINYTLS_MPI_MAX_LIMBS 128
#endif

#include "tls/TinyTLS.h"

namespace TinyJVM {
namespace tlsnet {

/**
 * The TinyTLS transport over a non-blocking BSD socket.
 */
class SocketTransport : public tinytls::Transport {
 public:
  bool connect(const char* host, uint16_t port) override {
    reached_ = false;
    struct addrinfo hints;
    memset(&hints, 0, sizeof hints);
    hints.ai_family = AF_UNSPEC;
    hints.ai_socktype = SOCK_STREAM;
    struct addrinfo* res = nullptr;
    char service[8];
    snprintf(service, sizeof service, "%u", static_cast<unsigned>(port));
    if (getaddrinfo(host, service, &hints, &res) != 0 || !res) return false;
    bool ok = false;
    for (struct addrinfo* ai = res; ai && !ok; ai = ai->ai_next) {
      fd_ = socket(ai->ai_family, ai->ai_socktype, ai->ai_protocol);
      if (fd_ >= 0 && ::connect(fd_, ai->ai_addr, ai->ai_addrlen) == 0) {
        ok = true;
      } else if (fd_ >= 0) {
        close(fd_);
        fd_ = -1;
      }
    }
    freeaddrinfo(res);
    if (!ok) return false;
    fcntl(fd_, F_SETFL, fcntl(fd_, F_GETFL) | O_NONBLOCK);
    closed_ = false;
    reached_ = true;
    return true;
  }

  size_t write(const uint8_t* buf, size_t len) override {
    if (fd_ < 0) return 0;
    ssize_t n = send(fd_, buf, len, MSG_NOSIGNAL);
    if (n < 0) {
      if (errno != EAGAIN && errno != EWOULDBLOCK) closed_ = true;
      return 0;
    }
    return static_cast<size_t>(n);
  }

  int read(uint8_t* buf, size_t len) override {
    if (fd_ < 0) return -1;
    ssize_t n = recv(fd_, buf, len, 0);
    if (n > 0) return static_cast<int>(n);
    if (n == 0) closed_ = true;  // the peer closed the connection
    else if (errno != EAGAIN && errno != EWOULDBLOCK) closed_ = true;
    return -1;
  }

  int available() override {
    if (fd_ < 0) return 0;
    int n = 0;
    return ioctl(fd_, FIONREAD, &n) == 0 ? n : 0;
  }

  bool connected() override { return fd_ >= 0 && !closed_; }

  // True when the TCP connection was established (even if it is closed since).
  bool reached() const { return reached_; }

  void stop() override {
    if (fd_ >= 0) close(fd_);
    fd_ = -1;
    closed_ = true;
  }

 private:
  int fd_ = -1;
  bool closed_ = true;
  bool reached_ = false;
};

inline int64_t unixTime() { return static_cast<int64_t>(time(nullptr)); }

inline uint32_t monotonicMillis() {
  return static_cast<uint32_t>(
      std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now().time_since_epoch())
          .count());
}

// The trust store: the system CA bundle, loaded once. Null when it cannot be read.
inline const tinytls::CertificateStore* trustStore() {
  static tinytls::CertificateStore* store = nullptr;
  static bool loaded = false;
  if (!loaded) {
    loaded = true;
    std::ifstream file("/etc/ssl/certs/ca-certificates.crt");
    if (!file) return nullptr;
    std::stringstream text;
    text << file.rdbuf();
    std::string pem = text.str();
    store = new tinytls::CertificateStore();
    if (store->addPem(reinterpret_cast<const uint8_t*>(pem.data()), pem.size()) != tinytls::Error::Ok) {
      delete store;
      store = nullptr;
    }
  }
  return store;
}

/**
 * One TLS connection. TinyTLS is not copyable, so connections live behind pointers.
 */
struct Connection {
  SocketTransport transport;
  TinyTLS tls;
};

// Open connections, by handle (index + 1). Closed slots are null.
inline std::vector<std::unique_ptr<Connection>>& connections() {
  static std::vector<std::unique_ptr<Connection>> table;
  return table;
}

inline Connection* connectionOf(int32_t handle) {
  auto& table = connections();
  if (handle < 1 || static_cast<size_t>(handle) > table.size()) return nullptr;
  return table[static_cast<size_t>(handle - 1)].get();
}

inline std::string toHex(uint32_t v) {
  char text[16];
  snprintf(text, sizeof text, "%x", static_cast<unsigned>(v));
  return text;
}

// Opens a connection and runs the handshake. On failure, `error` names the failure
// class ("connect" for a refused or unreachable address, "tls" otherwise) and `text`
// describes it.
inline int32_t openConnection(const std::string& host, uint16_t port, uint32_t timeoutMs, bool verify,
                              std::string& error, std::string& text) {
  std::unique_ptr<Connection> conn(new Connection());
  conn->tls.attach(conn->transport);
  if (verify) {
    const tinytls::CertificateStore* roots = trustStore();
    conn->tls.setTrustStore(roots);
    conn->tls.setVerifyMode(tinytls::VerifyMode::Required);
    conn->tls.setTimeSource(unixTime);
  } else {
    conn->tls.setVerifyMode(tinytls::VerifyMode::None);
  }
  conn->tls.setClock(monotonicMillis);
  conn->tls.setTimeout(timeoutMs ? timeoutMs : 15000);
  if (!conn->tls.connect(host.c_str(), port)) {
    if (!conn->transport.reached()) {
      error = "connect";
      text = host + ":" + std::to_string(port) + " (connection refused or unreachable)";
    } else {
      error = "tls";
      text = std::string("TLS handshake with ") + host + " failed: " + conn->tls.errorText();
      uint32_t flags = conn->tls.verifyResult();
      if (flags) text += " (verify flags 0x" + toHex(flags) + ")";
    }
    return 0;
  }
  connections().push_back(std::move(conn));
  return static_cast<int32_t>(connections().size());
}

}  // namespace tlsnet
}  // namespace TinyJVM
