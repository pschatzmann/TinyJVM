// Tests the Arduino network backend (src/tinyjvm/net/NetArduino.h) with mock classes that have the methods of
// WiFiClient and WiFiServer, over POSIX sockets. Built with -DTJVM_NET_ARDUINO.
#include <stdio.h>
#include <string.h>
#include <sys/select.h>
#include <sys/socket.h>
#include <sys/types.h>
#include <arpa/inet.h>
#include <netinet/in.h>
#include <unistd.h>

#include "TinyJVM.h"

using TinyJVM::net::ArduinoBackend;
using TinyJVM::net::ArduinoHooks;
using TinyJVM::net::Backend;

static int g_failures = 0;
#define CHECK(cond)                                                    \
  do {                                                                 \
    if (!(cond)) {                                                     \
      std::fprintf(stderr, "FAILED %s:%d: %s\n", __FILE__, __LINE__, #cond); \
      g_failures++;                                                    \
    }                                                                  \
  } while (0)

// The methods of an Arduino IPAddress that the backend uses.
struct MockIP {
  uint8_t b[4];
  uint8_t operator[](int i) const { return b[i]; }
};

// A WiFiClient stand-in: connected sockets, non-blocking available().
class MockClient {
 public:
  MockClient() : fd_(-1) {}
  bool connect(const char* host, uint16_t port) {
    fd_ = socket(AF_INET, SOCK_STREAM, 0);
    struct sockaddr_in a;
    memset(&a, 0, sizeof(a));
    a.sin_family = AF_INET;
    a.sin_port = htons(port);
    if (inet_pton(AF_INET, host, &a.sin_addr) != 1 || ::connect(fd_, reinterpret_cast<sockaddr*>(&a), sizeof(a)) != 0) {
      stop();
      return false;
    }
    return true;
  }
  bool connected() const {
    if (fd_ < 0) return false;
    char c;
    return recv(fd_, &c, 1, MSG_PEEK | MSG_DONTWAIT) != 0;  // 0: the peer has closed
  }
  int available() const {
    if (fd_ < 0) return 0;
    fd_set r;
    FD_ZERO(&r);
    FD_SET(fd_, &r);
    struct timeval none = {0, 0};
    return select(fd_ + 1, &r, nullptr, nullptr, &none) > 0 ? 1 : 0;
  }
  int read(uint8_t* buf, size_t n) { return static_cast<int>(recv(fd_, buf, n, 0)); }
  size_t write(const uint8_t* buf, size_t n) {
    ssize_t r = send(fd_, buf, n, 0);
    return r < 0 ? 0 : static_cast<size_t>(r);
  }
  void stop() {
    if (fd_ >= 0) ::close(fd_);
    fd_ = -1;
  }
  MockIP remoteIP() const {
    struct sockaddr_in a;
    socklen_t len = sizeof(a);
    getpeername(fd_, reinterpret_cast<sockaddr*>(&a), &len);
    MockIP ip;
    memcpy(ip.b, &a.sin_addr, 4);
    return ip;
  }
  explicit operator bool() const { return fd_ >= 0; }
  // Takes over an accepted socket (the server mock uses it).
  void adopt(int fd) { fd_ = fd; }

 private:
  int fd_;
};

// A WiFiServer stand-in: available() returns a client when one is waiting, without blocking.
class MockServer {
 public:
  explicit MockServer(uint16_t port) : port_(port), fd_(-1) {}
  void begin() {
    fd_ = socket(AF_INET, SOCK_STREAM, 0);
    int yes = 1;
    setsockopt(fd_, SOL_SOCKET, SO_REUSEADDR, &yes, sizeof(yes));
    struct sockaddr_in a;
    memset(&a, 0, sizeof(a));
    a.sin_family = AF_INET;
    a.sin_addr.s_addr = htonl(INADDR_ANY);
    a.sin_port = htons(port_);
    bind(fd_, reinterpret_cast<sockaddr*>(&a), sizeof(a));
    listen(fd_, 4);
  }
  MockClient available() {
    MockClient c;
    fd_set r;
    FD_ZERO(&r);
    FD_SET(fd_, &r);
    struct timeval none = {0, 0};
    if (select(fd_ + 1, &r, nullptr, nullptr, &none) > 0) {
      int cfd = accept(fd_, nullptr, nullptr);
      c = MockClient();
      c.adopt(cfd);
    }
    return c;
  }

 private:
  uint16_t port_;
  int fd_;
};

static bool waitReady(Backend& b, int h, int ms) {
  for (int t = 0; t < ms; t += 10) {
    if (b.ready(h)) return true;
    usleep(10000);
  }
  return false;
}

static void testConnectAcceptReadWrite() {
  ArduinoBackend<MockClient, MockServer> net;
  Backend& b = net;
  const uint16_t port = 38741;
  int server = b.listen("0.0.0.0", port, 8);
  CHECK(server >= 0);
  CHECK(b.localPort(server) == port);
  CHECK(!b.ready(server));  // nobody has connected yet

  ArduinoBackend<MockClient, MockServer> client;
  Backend& c = client;
  int ch = c.connect("127.0.0.1", port);
  CHECK(ch >= 0);

  CHECK(waitReady(b, server, 2000));
  int accepted = b.accept(server);
  CHECK(accepted >= 0);
  if (accepted < 0) return;

  const char msg[] = "hello";
  CHECK(c.write(ch, reinterpret_cast<const uint8_t*>(msg), 5) == 5);
  CHECK(waitReady(b, accepted, 2000));
  uint8_t buf[16] = {0};
  CHECK(b.read(accepted, buf, sizeof(buf)) == 5);
  CHECK(memcmp(buf, msg, 5) == 0);

  char ip[16] = "";
  CHECK(b.peerAddress(accepted, ip, sizeof(ip)));
  CHECK(strcmp(ip, "127.0.0.1") == 0);

  c.close(ch);
  CHECK(waitReady(b, accepted, 2000));
  CHECK(b.read(accepted, buf, sizeof(buf)) == TinyJVM::net::kEndOfStream);
  b.close(accepted);
  b.close(server);
}

static void testUnsupportedBindAndResolve() {
  ArduinoBackend<MockClient, MockServer> net;
  Backend& b = net;
  // Only the wildcard address can be bound with the Arduino classes.
  CHECK(b.listen("192.168.1.5", 38742, 8) == TinyJVM::net::kFailed);
  char ip[16];
  CHECK(b.resolve("10.1.2.3", ip, sizeof(ip)) && strcmp(ip, "10.1.2.3") == 0);
  CHECK(!b.resolve("no.such.host.invalid", ip, sizeof(ip)));  // no resolver hook given
  CHECK(b.connect("no.such.host.invalid", 9) == TinyJVM::net::kUnknownHost);
}

int main() {
  testConnectAcceptReadWrite();
  testUnsupportedBindAndResolve();
  if (g_failures) {
    std::fprintf(stderr, "%d failures\n", g_failures);
    return 1;
  }
  std::printf("net arduino: all checks passed\n");
  return 0;
}
