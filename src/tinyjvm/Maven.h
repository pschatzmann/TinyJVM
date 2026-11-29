// MavenClassSource: loads classes from the jars of a Maven repository, when a class is first
// needed. The artifacts are registered in advance, with the package prefix of their classes:
//
//   TinyJVM::MavenClassSource maven("https://repo.example.org/maven2", "/cache");   // see below
//   maven.add("org.apache.commons:commons-codec:1.17.1", "org/apache/commons/codec/");
//   vm.addClassSource(&maven);
//
// A class name that starts with the prefix of an artifact downloads that artifact (once) and
// loads its classes. Only the registered artifacts are loaded: their dependencies must be
// registered too.
//
// The repository is either a directory of the file system in the Maven layout (for example a
// local ~/.m2/repository, used in place), or an http:// URL: the jars are then downloaded into
// the cache directory. https:// needs TLS, which the device build does not have; use a local
// mirror over http, or a directory.
#pragma once

#include <ctype.h>

#include <cstdlib>
#include <cstring>
#include <memory>
#include <string>
#include <vector>

#include "FileSystem.h"
#include "JarLoader.h"
#include "Sources.h"

#if defined(__unix__) || defined(__APPLE__) || defined(ESP32) || defined(ESP_PLATFORM)
#define TJVM_MAVEN_HTTP 1
#include <netdb.h>
#include <netinet/in.h>
#include <sys/socket.h>
#include <sys/time.h>
#include <unistd.h>
#endif

namespace TinyJVM {

/**
 * A class source that loads classes from a Maven repository: each registered artifact is downloaded (or read from a directory) when a class with its package prefix is first needed.
 */
class MavenClassSource : public ClassSource {
 public:
  // repository: an http:// URL, or a directory of the file system. cacheDir receives the
  // downloads (ignored for a directory repository). fs defaults to the installed FileSystem.
  MavenClassSource(const char* repository, const char* cacheDir, FileSystem* fs = nullptr)
      : repo_(repository ? repository : ""), cache_(cacheDir ? cacheDir : ""), fs_(fs ? fs : fileSystem()) {
    // a trailing slash in the repository URL would give "//" in every path
    while (!repo_.empty() && repo_.back() == '/' && repo_.size() > 8) repo_.pop_back();
  }

  ~MavenClassSource() override {
    for (Artifact& a : artifacts_) closeFile(a);
  }

  MavenClassSource(const MavenClassSource&) = delete;
  MavenClassSource& operator=(const MavenClassSource&) = delete;

  // Registers "group:artifact:version" with the package prefix of its classes ("" matches all).
  // Returns false if the coordinates are malformed.
  bool add(const char* coordinates, const char* packagePrefix) {
    std::vector<std::string> parts = split(coordinates, ':');
    if (parts.size() != 3 || parts[0].empty() || parts[1].empty() || parts[2].empty()) {
      error_ = "malformed Maven coordinates";
      return false;
    }
    Artifact a;
    a.group = parts[0];
    a.artifact = parts[1];
    a.version = parts[2];
    a.prefix = packagePrefix ? packagePrefix : "";
    artifacts_.push_back(std::move(a));
    return true;
  }

  bool fetch(const char* name, ClassBytes& out) override {
    for (Artifact& a : artifacts_) {
      if (!startsWith(name, a.prefix)) continue;
      if (!a.loader && !load(a)) return false;
      if (a.loader->classSource().fetch(name, out)) return true;
    }
    return false;
  }

  // Resources are searched in the jars that are loaded already: a lookup never starts a download.
  bool fetchResource(const char* path, ClassBytes& out) override {
    for (Artifact& a : artifacts_) {
      if (a.loader && a.loader->classSource().fetchResource(path, out)) return true;
    }
    return false;
  }

  // The reason of the last failure (a download, a file or an archive).
  const char* error() const { return error_.c_str(); }

  // The number of registered artifacts whose jar is loaded.
  int loadedCount() const {
    int n = 0;
    for (const Artifact& a : artifacts_) n += a.loader ? 1 : 0;
    return n;
  }

 private:
  // A file of the file system, copied into the JarLoader. The handle is closed by
  // MavenClassSource.
  struct JarFile {
    FileSystem* fs;
    int handle;
    uint32_t size() { return static_cast<uint32_t>(fs->size(handle)); }
    bool seek(uint32_t pos) { return fs->seek(handle, pos); }
    long read(uint8_t* buf, size_t n) { return static_cast<long>(fs->read(handle, buf, n)); }
    void close() {}
  };

  struct Artifact {
    std::string group, artifact, version, prefix;
    std::string path;  // the jar in the file system
    int handle = -1;   // the open jar
    std::unique_ptr<JarLoader> loader;
  };

  static bool startsWith(const char* name, const std::string& prefix) {
    return strncmp(name, prefix.c_str(), prefix.size()) == 0;
  }

  static std::vector<std::string> split(const char* s, char sep) {
    std::vector<std::string> out(1);
    for (; *s; s++) {
      if (*s == sep) {
        out.emplace_back();
      } else {
        out.back() += *s;
      }
    }
    return out;
  }

  // The jar's path in the repository (Maven layout): group with '.' as '/', artifact, version.
  std::string relativePath(const Artifact& a) const {
    std::string group = a.group;
    for (char& c : group) {
      if (c == '.') c = '/';
    }
    return group + "/" + a.artifact + "/" + a.version + "/" + a.artifact + "-" + a.version + ".jar";
  }

  bool isHttp() const { return repo_.compare(0, 7, "http://") == 0; }

  bool load(Artifact& a) {
    if (fs_ == nullptr) return fail("no file system installed for the Maven source");
    const std::string rel = relativePath(a);
    if (isHttp()) {
      // The cache is flat, so the whole group/artifact/version path (with '/' as '_') names the file:
      // two groups may use the same artifact name.
      std::string flat = rel;
      for (char& c : flat) {
        if (c == '/') c = '_';
      }
      a.path = cache_ + "/" + flat;
      if (!fs_->exists(a.path.c_str()) && !download(repo_ + "/" + rel, a.path)) return false;
    } else {
      a.path = repo_ + "/" + rel;
      if (!fs_->exists(a.path.c_str())) return fail("artifact not in the repository: " + a.path);
    }
    a.handle = fs_->open(a.path.c_str(), FileSystem::ModeRead);
    if (a.handle < 0) return fail("cannot open " + a.path);
    std::unique_ptr<JarLoader> loader(new JarLoader(JarFile{fs_, a.handle}));
    if (!loader->valid()) {
      closeFile(a);
      // A broken download must not stay in the cache: the next run would fail on it again.
      if (isHttp()) fs_->remove(a.path.c_str());
      return fail(a.path + ": " + loader->error());
    }
    a.loader = std::move(loader);
    return true;
  }

  void closeFile(Artifact& a) {
    if (a.handle >= 0) fs_->close(a.handle);
    a.handle = -1;
  }

  bool fail(const std::string& why) {
    error_ = why;
    return false;
  }

  // Downloads url into path, through a .part file that is renamed when complete.
  bool download(const std::string& url, const std::string& path) {
#if defined(TJVM_MAVEN_HTTP)
    std::string host, target;
    int port = 80;
    if (!parseUrl(url, host, port, target)) return fail("malformed URL " + url);
    struct addrinfo hints;
    memset(&hints, 0, sizeof(hints));
    hints.ai_family = AF_UNSPEC;
    hints.ai_socktype = SOCK_STREAM;
    struct addrinfo* res = nullptr;
    const std::string portText = std::to_string(port);
    if (getaddrinfo(host.c_str(), portText.c_str(), &hints, &res) != 0 || !res) {
      return fail("cannot resolve " + host);
    }
    int sock = socket(res->ai_family, res->ai_socktype, res->ai_protocol);
    if (sock >= 0) {
      // A server that stops sending must not block the device forever.
      struct timeval timeout = {kTimeoutSeconds, 0};
      setsockopt(sock, SOL_SOCKET, SO_RCVTIMEO, &timeout, sizeof(timeout));
    }
    bool connected = sock >= 0 && connect(sock, res->ai_addr, res->ai_addrlen) == 0;
    freeaddrinfo(res);
    if (!connected) {
      if (sock >= 0) close(sock);
      return fail("cannot connect to " + host);
    }
    // HTTP/1.0: the response is not chunked, and the connection closes at the end.
    std::string request = "GET " + target + " HTTP/1.0\r\nHost: " + host + "\r\nConnection: close\r\n\r\n";
    bool ok = sendAll(sock, request.data(), request.size());
    std::string part = path + ".part";
    int out = ok ? fs_->open(part.c_str(), FileSystem::ModeWrite) : -1;
    ok = ok && out >= 0;
    std::string head;
    bool headerDone = false;
    bool statusOk = false;
    long long expected = -1;  // Content-Length, when the server sends one
    long long received = 0;   // body bytes written so far
    char buf[1024];
    while (ok) {
      ssize_t n = recv(sock, buf, sizeof(buf), 0);
      if (n <= 0) break;  // the end of the response, or a timeout / error
      if (headerDone) {
        ok = fs_->write(out, reinterpret_cast<const uint8_t*>(buf), static_cast<size_t>(n));
        received += n;
        continue;
      }
      head.append(buf, static_cast<size_t>(n));
      size_t end = head.find("\r\n\r\n");
      if (end == std::string::npos) {
        if (head.size() > kMaxHeaderBytes) break;  // not an HTTP response: do not buffer it forever
        continue;
      }
      headerDone = true;
      statusOk = head.compare(0, 13, "HTTP/1.0 200 ") == 0 || head.compare(0, 13, "HTTP/1.1 200 ") == 0;
      if (!statusOk) break;
      expected = contentLength(head.substr(0, end));
      std::string body = head.substr(end + 4);
      if (!body.empty()) {
        ok = fs_->write(out, reinterpret_cast<const uint8_t*>(body.data()), body.size());
        received += static_cast<long long>(body.size());
      }
    }
    close(sock);
    if (out >= 0) fs_->close(out);
    if (!headerDone || !statusOk) {
      fs_->remove(part.c_str());
      return fail("download failed: " + url + (head.empty() ? "" : " (" + head.substr(0, head.find("\r\n")) + ")"));
    }
    // A connection that ends early must not leave a truncated jar in the cache.
    if (!ok || (expected >= 0 && received != expected)) {
      fs_->remove(part.c_str());
      return fail("download incomplete: " + url);
    }
    fs_->remove(path.c_str());
    if (!fs_->rename(part.c_str(), path.c_str())) return fail("cannot store " + path);
    return true;
#else
    (void)path;
    return fail("this platform has no sockets for " + url);
#endif
  }

#if defined(TJVM_MAVEN_HTTP)
  static constexpr size_t kMaxHeaderBytes = 8192;
  static constexpr int kTimeoutSeconds = 15;

  // The Content-Length of a response header (names are case-insensitive), or -1 when there is none.
  static long long contentLength(const std::string& header) {
    static const char kName[] = "content-length:";
    const size_t nameLen = sizeof(kName) - 1;
    size_t pos = 0;
    while (pos < header.size()) {
      size_t eol = header.find("\r\n", pos);
      if (eol == std::string::npos) eol = header.size();
      if (eol - pos > nameLen) {
        bool match = true;
        for (size_t i = 0; i < nameLen && match; i++) {
          match = tolower(static_cast<unsigned char>(header[pos + i])) == kName[i];
        }
        if (match) return atoll(header.c_str() + pos + nameLen);
      }
      pos = eol + 2;
    }
    return -1;
  }

  static bool sendAll(int sock, const char* data, size_t len) {
    while (len > 0) {
      ssize_t n = send(sock, data, len, 0);
      if (n <= 0) return false;
      data += n;
      len -= static_cast<size_t>(n);
    }
    return true;
  }

  // http://host[:port]/path
  static bool parseUrl(const std::string& url, std::string& host, int& port, std::string& target) {
    size_t start = 7;  // after "http://"
    size_t slash = url.find('/', start);
    std::string authority = url.substr(start, slash == std::string::npos ? std::string::npos : slash - start);
    target = slash == std::string::npos ? "/" : url.substr(slash);
    size_t colon = authority.find(':');
    host = authority.substr(0, colon);
    if (colon != std::string::npos) port = atoi(authority.c_str() + colon + 1);
    return !host.empty() && port > 0;
  }
#endif

  std::string repo_;
  std::string cache_;
  FileSystem* fs_;
  std::vector<Artifact> artifacts_;
  std::string error_;
};

}  // namespace TinyJVM
