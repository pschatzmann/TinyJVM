// A host compatibility layer for the file API that FileClassSource reads class files through.
// It has the shape of the Arduino file API (open(path) returning a File with operator bool, size(),
// seek(), read() and close()), backed by stdio on the desktop. On Arduino the sketch passes the
// core's own file system (SD, LittleFS, ...) in the same way, so the sketch code does not change.
#pragma once

#include <stdio.h>

#include <stddef.h>
#include <stdint.h>
#include <string>
#include <utility>

namespace TinyJVM {

/**
 * One open file, the Arduino File shape.
 */
class HostFile {
 public:
  HostFile() = default;
  explicit HostFile(FILE* f) : f_(f) {}
  // The file is owned: it can be moved, not copied (a copy would close the same FILE* twice).
  HostFile(HostFile&& other) noexcept : f_(other.f_) { other.f_ = nullptr; }
  HostFile& operator=(HostFile&& other) noexcept {
    if (this != &other) {
      close();
      f_ = other.f_;
      other.f_ = nullptr;
    }
    return *this;
  }
  HostFile(const HostFile&) = delete;
  HostFile& operator=(const HostFile&) = delete;
  ~HostFile() { close(); }

  explicit operator bool() const { return f_ != nullptr; }

  // The length in bytes, or 0 when unknown.
  size_t size() {
    if (!f_) return 0;
    long cur = ftell(f_);
    fseek(f_, 0, SEEK_END);
    long end = ftell(f_);
    fseek(f_, cur, SEEK_SET);
    return end < 0 ? 0 : static_cast<size_t>(end);
  }

  bool seek(size_t pos) { return f_ && fseek(f_, static_cast<long>(pos), SEEK_SET) == 0; }

  // Reads up to n bytes: the count, 0 at the end, -1 on error (the Arduino File::read contract).
  int read(uint8_t* buf, size_t n) {
    if (!f_) return -1;
    size_t got = fread(buf, 1, n, f_);
    if (got == 0 && ferror(f_)) return -1;
    return static_cast<int>(got);
  }

  void close() {
    if (f_) fclose(f_);
    f_ = nullptr;
  }

 private:
  FILE* f_ = nullptr;
};

/**
 * A file system rooted at a host directory. open() takes a path relative to the root, starting with '/'.
 */
class HostFS {
 public:
  explicit HostFS(std::string root) : root_(std::move(root)) {}

  HostFile open(const char* path) { return HostFile(fopen((root_ + path).c_str(), "rb")); }

 private:
  std::string root_;
};

}  // namespace TinyJVM
