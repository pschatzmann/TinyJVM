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
 * FileSystem over the POSIX file API, used by host builds and the tests.
 */
class PosixFileSystem : public FileSystem {
 public:
  std::string workingDirectory() override {
    char buf[1024];
    return getcwd(buf, sizeof(buf)) ? std::string(buf) : std::string("/");
  }
  bool exists(const char* path) override {
    struct stat st;
    return stat(path, &st) == 0;
  }

  bool isDirectory(const char* path) override {
    struct stat st;
    return stat(path, &st) == 0 && S_ISDIR(st.st_mode);
  }

  int64_t length(const char* path) override {
    struct stat st;
    if (stat(path, &st) != 0) return -1;
    return static_cast<int64_t>(st.st_size);
  }

  int64_t lastModified(const char* path) override {
    struct stat st;
    if (stat(path, &st) != 0) return 0;
    return static_cast<int64_t>(st.st_mtime) * 1000;
  }

  bool remove(const char* path) override {
    if (isDirectory(path)) return ::rmdir(path) == 0;
    return ::unlink(path) == 0;
  }

  bool mkdir(const char* path) override { return ::mkdir(path, 0777) == 0; }

  int mode(const char* path) override {
    struct stat st;
    if (stat(path, &st) != 0) return -1;
    return static_cast<int>(st.st_mode & 07777);
  }

  bool setMode(const char* path, int mode) override { return chmod(path, static_cast<mode_t>(mode & 07777)) == 0; }

  bool setLastModified(const char* path, int64_t millis) override {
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

  bool rename(const char* from, const char* to) override { return ::rename(from, to) == 0; }

  bool list(const char* path, std::vector<std::string>& names) override {
    DIR* dir = opendir(path);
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
    int fd = ::open(path, flags, 0666);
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
};

}  // namespace TinyJVM
