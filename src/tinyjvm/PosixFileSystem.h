// A FileSystem over the POSIX file API (host builds and tests, and the ESP32, whose VFS has the SD card and
// SPIFFS/LittleFS mounted under a path).
#pragma once

#include <dirent.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <sys/time.h>
#include <sys/types.h>
#include <unistd.h>
#if defined(ESP_PLATFORM)
#include <utime.h>
#endif

#include <string.h>

#include <string>
#include <vector>

#include "FileSystem.h"

namespace TinyJVM {

/**
 * FileSystem over the POSIX file API, used by host builds and the tests, and on the ESP32 (whose VFS has
 * the SD card and SPIFFS/LittleFS mounted under a path).
 *
 * Relative paths are resolved against the working directory: the process's (getcwd) by default, or the one
 * given with setWorkingDirectory(). The ESP32 has no working directory of its own, so a sketch sets one there,
 * e.g. setWorkingDirectory("/sd"): then relative paths and the temporary files (java.io.tmpdir, <dir>/tmp)
 * are on the card.
 */
class PosixFileSystem : public FileSystem {
 public:
  PosixFileSystem() = default;
  explicit PosixFileSystem(const char* workingDirectory) { setWorkingDirectory(workingDirectory); }

  // The directory that relative paths are resolved against (an absolute path; null or "" for the process's).
  void setWorkingDirectory(const char* dir) {
    base_ = dir ? dir : "";
    while (base_.size() > 1 && base_.back() == '/') base_.pop_back();
  }

  std::string workingDirectory() override {
    if (!base_.empty()) return base_;
    std::vector<char> buf(1024);  // on the heap: this runs inside native calls, on the interpreter's C stack
    return getcwd(buf.data(), buf.size()) ? std::string(buf.data()) : std::string("/");
  }

  // <working directory>/tmp when a working directory is set (made when it is missing), else /tmp.
  std::string tempDirectory() override {
    if (base_.empty()) return "/tmp";
    std::string dir = base_ + "/tmp";
    struct stat st;
    if (stat(dir.c_str(), &st) != 0) ::mkdir(dir.c_str(), 0777);
    return dir;
  }

  bool exists(const char* path) override {
    struct stat st;
    return stat(at(path).c_str(), &st) == 0;
  }

  bool isDirectory(const char* path) override {
    struct stat st;
    return stat(at(path).c_str(), &st) == 0 && S_ISDIR(st.st_mode);
  }

  int64_t length(const char* path) override {
    struct stat st;
    if (stat(at(path).c_str(), &st) != 0) return -1;
    return static_cast<int64_t>(st.st_size);
  }

  int64_t lastModified(const char* path) override {
    struct stat st;
    if (stat(at(path).c_str(), &st) != 0) return 0;
    return static_cast<int64_t>(st.st_mtime) * 1000;
  }

  bool remove(const char* path) override {
    std::string p = at(path);
    if (isDirectory(p.c_str())) return ::rmdir(p.c_str()) == 0;
    return ::unlink(p.c_str()) == 0;
  }

  bool mkdir(const char* path) override { return ::mkdir(at(path).c_str(), 0777) == 0; }

  int mode(const char* path) override {
    struct stat st;
    if (stat(at(path).c_str(), &st) != 0) return -1;
    return static_cast<int>(st.st_mode & 07777);
  }

  bool setMode(const char* path, int mode) override {
    return chmod(at(path).c_str(), static_cast<mode_t>(mode & 07777)) == 0;
  }

  bool setLastModified(const char* rel, int64_t millis) override {
    std::string p = at(rel);
    const char* path = p.c_str();
#if defined(ESP_PLATFORM)
    // ESP-IDF has utime() (whole seconds) but not utimes().
    struct utimbuf t;
    t.actime = t.modtime = static_cast<time_t>(millis / 1000);
    return utime(path, &t) == 0;
#else
    struct timeval times[2];
    times[0].tv_sec = static_cast<time_t>(millis / 1000);  // the access time follows the modification time
    times[0].tv_usec = static_cast<suseconds_t>((millis % 1000) * 1000);
    times[1] = times[0];
    return utimes(path, times) == 0;
#endif
  }

  bool rename(const char* from, const char* to) override { return ::rename(at(from).c_str(), at(to).c_str()) == 0; }

  bool list(const char* path, std::vector<std::string>& names) override {
    DIR* dir = opendir(at(path).c_str());
    if (!dir) return false;
    while (struct dirent* e = readdir(dir)) {
      if (strcmp(e->d_name, ".") == 0 || strcmp(e->d_name, "..") == 0) continue;
      names.push_back(e->d_name);
    }
    closedir(dir);
    return true;
  }

  int open(const char* path, int mode) override {
    int flags = 0;
    switch (mode) {
      case ModeRead: flags = O_RDONLY; break;
      case ModeWrite: flags = O_WRONLY | O_CREAT | O_TRUNC; break;
      case ModeAppend: flags = O_WRONLY | O_CREAT | O_APPEND; break;
      default: flags = O_RDWR | O_CREAT; break;
    }
    int fd = ::open(at(path).c_str(), flags, 0666);
    if (fd < 0) return -1;
    return fd;
  }

  int read(int handle, uint8_t* buf, size_t len) override {
    ssize_t n = ::read(handle, buf, len);
    return n < 0 ? -1 : static_cast<int>(n);
  }

  bool write(int handle, const uint8_t* buf, size_t len) override {
    while (len > 0) {
      ssize_t n = ::write(handle, buf, len);
      if (n <= 0) return false;
      buf += n;
      len -= static_cast<size_t>(n);
    }
    return true;
  }

  bool seek(int handle, int64_t position) override {
    return lseek(handle, static_cast<off_t>(position), SEEK_SET) >= 0;
  }

  int64_t tell(int handle) override { return static_cast<int64_t>(lseek(handle, 0, SEEK_CUR)); }

  int64_t size(int handle) override {
    struct stat st;
    if (fstat(handle, &st) != 0) return -1;
    return static_cast<int64_t>(st.st_size);
  }

  void close(int handle) override { ::close(handle); }

 private:
  // The path to use: a relative path below the working directory set with setWorkingDirectory(), else as given.
  std::string at(const char* path) const {
    if (base_.empty() || !path || path[0] == '/') return path ? path : "";
    if (path[0] == '\0' || strcmp(path, ".") == 0) return base_;
    if (strncmp(path, "./", 2) == 0) path += 2;
    return base_ + "/" + path;
  }

  std::string base_;  // the working directory set by the sketch ("" for the process's)
};

}  // namespace TinyJVM
