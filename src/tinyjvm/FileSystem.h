// File storage for java.io (File, FileInputStream, FileOutputStream, RandomAccessFile).
//
// The VM does not own a filesystem. A device installs a FileSystem over its SD card or
// flash filesystem; a host build installs PosixFileSystem (PosixFileSystem.h). Paths use
// '/' separators and are absolute from the root of the filesystem.
#pragma once

#include <stddef.h>
#include <stdint.h>

#include <string>
#include <vector>

namespace TinyJVM {

/**
 * Storage for java.io: the files and directories that the VM reads and writes. A sketch or a host program installs one with setFileSystem().
 */
class FileSystem {
 public:
  // Open modes: read an existing file, create or truncate it, append, or read and
  // write an existing or new file (RandomAccessFile "rw").
  enum Mode { ModeRead = 0, ModeWrite = 1, ModeAppend = 2, ModeReadWrite = 3 };

  virtual ~FileSystem() {}

  virtual bool exists(const char* path) = 0;
  virtual bool isDirectory(const char* path) = 0;
  // Size in bytes, or -1 when the path does not exist.
  virtual int64_t length(const char* path) = 0;
  // Milliseconds since 1970, or 0 when unknown.
  virtual int64_t lastModified(const char* path) = 0;
  virtual bool remove(const char* path) = 0;
  virtual bool mkdir(const char* path) = 0;
  virtual bool rename(const char* from, const char* to) = 0;
  // The working directory, which relative paths are resolved against (the root when there is none).
  virtual std::string workingDirectory() { return "/"; }
  // The directory of temporary files (java.io.tmpdir).
  virtual std::string tempDirectory() { return "/tmp"; }
  // Sets the last modification time (milliseconds since 1970). False when the file system cannot.
  virtual bool setLastModified(const char* path, int64_t millis) { (void)path; (void)millis; return false; }
  // The POSIX permission bits (0777 and the set-id bits) of a file, or -1 when unknown.
  virtual int mode(const char* path) { (void)path; return -1; }
  // Sets the permission bits. False when the file system cannot.
  virtual bool setMode(const char* path, int mode) { (void)path; (void)mode; return false; }
  // The names in a directory (without "." and ".."). Returns false when it is not one.
  virtual bool list(const char* path, std::vector<std::string>& names) = 0;

  // Returns a handle >= 0, or -1 when the file cannot be opened in this mode.
  virtual int open(const char* path, int mode) = 0;
  // Reads up to len bytes. Returns the count, 0 at the end of the file, or -1 on error.
  virtual int read(int handle, uint8_t* buf, size_t len) = 0;
  virtual bool write(int handle, const uint8_t* buf, size_t len) = 0;
  virtual bool seek(int handle, int64_t position) = 0;
  virtual int64_t tell(int handle) = 0;
  virtual int64_t size(int handle) = 0;
  virtual void close(int handle) = 0;
};

namespace fs_detail {
inline FileSystem*& slot() {
  static FileSystem* fs = nullptr;
  return fs;
}
}  // namespace fs_detail

// Installs the filesystem used by java.io (nullptr removes it).
inline void setFileSystem(FileSystem* fs) { fs_detail::slot() = fs; }

inline FileSystem* fileSystem() { return fs_detail::slot(); }

}  // namespace TinyJVM
