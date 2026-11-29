// Class sources: where the VM looks for .class files that are not yet loaded.
//
//   ArrayClassSource     - classes compiled into the sketch (PROGMEM arrays)
//   CallbackClassSource  - any user function, e.g. an HTTP download
//   CombinedClassSource  - several of the above as one, with sourceOf() to find the source of a class
//   FileClassSource<FS>  - any Arduino filesystem (SD, LittleFS, SPIFFS, ...)
#pragma once

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <vector>

#include "Log.h"
#include "Psram.h"
#include "Types.h"

namespace TinyJVM {

/**
 * Bytes of a class file. When `owned` is true the VM frees `data` with free().
 */
struct ClassBytes {
  const uint8_t* data;
  size_t len;
  bool owned;
};

/**
 * Where the VM looks for class files. fetch() returns the bytes of a class from its internal name.
 *
 * A source that does not have a class returns false and logs that at info level, never as an error: a
 * miss is normal when several sources are searched (see CombinedClassSource), and whether it is an error is
 * decided by the caller, which reports it once through VM::lastError().
 */
class ClassSource {
 public:
  virtual ~ClassSource() {}
  // `name` is the internal name, e.g. "com/example/Blink".
  virtual bool fetch(const char* name, ClassBytes& out) = 0;
  // A resource of the source, such as "META-INF/services/x" (no leading '/'). Sources without
  // resources return false.
  virtual bool fetchResource(const char* path, ClassBytes& out) {
    (void)path;
    (void)out;
    return false;
  }
};

/**
 * Serves class files from memory. The buffers must outlive the VM.
 */
class ArrayClassSource : public ClassSource {
 public:
  /**
   * One class of an ArrayClassSource: its internal name and its bytes.
   */
  struct Entry {
    const char* name;  // internal name
    const uint8_t* data;
    size_t len;
  };

  ArrayClassSource() : count_(0), entries_(nullptr) {}
  ArrayClassSource(const Entry* entries, size_t count)
      : count_(count), entries_(entries) {}

  bool fetch(const char* name, ClassBytes& out) override {
    for (size_t i = 0; i < count_; i++) {
      if (strcmp(entries_[i].name, name) == 0) {
        out.data = entries_[i].data;
        out.len = entries_[i].len;
        out.owned = false;
        return true;
      }
    }
    TJVM_LOG_INFO("array source: class %s not found", name);
    return false;
  }

 private:
  size_t count_;
  const Entry* entries_;
};

/**
 * Delegates to a plain function. The function must allocate `out.data` with
 * malloc() and set out.owned = true, or return false.
 */
class CallbackClassSource : public ClassSource {
 public:
  typedef bool (*FetchFn)(void* ctx, const char* name, ClassBytes& out);

  CallbackClassSource(FetchFn fn, void* ctx) : fn_(fn), ctx_(ctx) {}

  bool fetch(const char* name, ClassBytes& out) override {
    return fn_ ? fn_(ctx_, name, out) : false;
  }

 private:
  FetchFn fn_;
  void* ctx_;
};

/**
 * Several class sources as one. A name is tried in the order the sources were added, and the first one that
 * holds the class gives it. sourceOf() reports which source that is, so a program can tell where a class comes
 * from. The sources are not owned: they must outlive this object.
 */
class CombinedClassSource : public ClassSource {
 public:
  CombinedClassSource() {}

  // Returns false for a null source.
  bool add(ClassSource* source) {
    if (source == nullptr) return false;
    sources_.push_back(source);
    return true;
  }

  int size() const { return static_cast<int>(sources_.size()); }

  bool fetch(const char* name, ClassBytes& out) override { return locate(name, &out) >= 0; }

  // The index (in the order of add) of the first source that holds the class, or -1. Fetches the class
  // to find it, so a source that reads a file reads the whole class.
  int sourceOf(const char* name) {
    ClassBytes bytes;
    int index = locate(name, &bytes);
    if (index >= 0 && bytes.owned) free(const_cast<uint8_t*>(bytes.data));
    return index;
  }

  bool fetchResource(const char* path, ClassBytes& out) override {
    for (size_t i = 0; i < sources_.size(); i++) {
      if (sources_[i]->fetchResource(path, out)) return true;
    }
    return false;
  }

 private:
  // Fills out (when not null) from the first source that has the class; returns its index or -1.
  int locate(const char* name, ClassBytes* out) {
    for (size_t i = 0; i < sources_.size(); i++) {
      ClassBytes bytes;
      if (sources_[i]->fetch(name, bytes)) {
        if (out != nullptr) {
          *out = bytes;
        } else if (bytes.owned) {
          free(const_cast<uint8_t*>(bytes.data));
        }
        return static_cast<int>(i);
      }
    }
    return -1;
  }

  std::vector<ClassSource*> sources_;
};

/**
 * Loads "<root><internal name>.class" from a filesystem object FS whose open(path) returns a file with size(),
 * read(buf, n), close() and bool conversion. Works with SD, SDFS, LittleFS, SPIFFS and similar libraries.
 *
 * The root is the directory of the class tree, the layout the build tools produce (bin/classes on the host, and
 * the same folder copied to the card): java/lang/Integer.class is found at "<root>java/lang/Integer.class".
 * The default root is /classes/. A root without the trailing '/' gets one.
 *
 * The files are read into one buffer, in PSRAM when the board has some (PsramAllocator), which grows to the
 * largest class and is then reused: there is no allocation per class, so loading many classes does not
 * fragment the heap. The bytes are not owned by the caller and stay valid until the next fetch from this
 * source (the VM parses or copies them before it fetches again). `reserve` sizes the buffer up front.
 */
template <typename FS>
class FileClassSource : public ClassSource {
 public:
  static constexpr const char* kDefaultRoot = "/classes/";

  FileClassSource(FS& fs, const char* root = kDefaultRoot, size_t reserve = 0) : fs_(fs) {
    if (reserve) buffer_.reserve(reserve);
    size_t n = strlen(root);
    if (n > sizeof(dir_) - 2) n = sizeof(dir_) - 2;
    memcpy(dir_, root, n);
    if (n == 0 || dir_[n - 1] != '/') dir_[n++] = '/';
    dir_[n] = '\0';
  }

  bool fetch(const char* name, ClassBytes& out) override {
    char path[160];
    if (strlen(dir_) + strlen(name) + 8 > sizeof(path)) return false;
    snprintf(path, sizeof(path), "%s%s.class", dir_, name);
    if (load(path, out)) return true;
    TJVM_LOG_INFO("file source %s: class %s not found", dir_, name);
    return false;
  }

  bool fetchResource(const char* resource, ClassBytes& out) override {
    char path[160];
    if (strlen(dir_) + strlen(resource) + 1 > sizeof(path)) return false;
    snprintf(path, sizeof(path), "%s%s", dir_, resource);
    return load(path, out);
  }

 private:
  bool load(const char* path, ClassBytes& out) {
    auto file = fs_.open(path);
    if (!file) return false;
    size_t size = static_cast<size_t>(file.size());
    if (buffer_.size() < size) buffer_.resize(size);  // grows to the largest class, never shrinks
    uint8_t* buf = buffer_.data();
    size_t got = 0;
    while (got < size) {
      // Arduino's File::read() returns an int: -1 on error, 0 at the end. Test it as signed,
      // before any conversion to size_t (which would turn -1 into a huge count).
      int n = file.read(buf + got, size - got);
      if (n <= 0) break;
      got += static_cast<size_t>(n);
    }
    file.close();
    if (got != size) return false;
    out.data = buf;
    out.len = size;
    out.owned = false;  // the buffer of the source: valid until the next fetch
    return true;
  }

  FS& fs_;
  char dir_[96];
  std::vector<uint8_t, PsramAllocator<uint8_t>> buffer_;
};

}  // namespace TinyJVM
