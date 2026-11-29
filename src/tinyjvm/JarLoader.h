// JarLoader: opens a JAR (or ZIP) archive and makes its classes and resources
// available to a VM. The archive can be in memory (flash or PSRAM) or in a file of
// an Arduino filesystem (SD, LittleFS, SPIFFS).
//
//   TinyJVM::JarLoader jar(kAppJar, sizeof(kAppJar));   // or JarLoader(sdFile)
//   if (!jar.valid()) { Serial.println(jar.error()); return; }
//   jar.attach(vm);
//   jar.runMain(vm);   // runs Main-Class.main(String[]) from META-INF/MANIFEST.MF
#pragma once

#include <memory>
#include <string>
#include <vector>

#include "Jar.h"
#include "VM.h"

namespace TinyJVM {

/**
 * A JAR (or ZIP) archive as a source of classes and resources: it is attached to a VM, and its Main-Class can be run.
 */
class JarLoader {
 public:
  // An archive in memory. The bytes must outlive the loader.
  JarLoader(const uint8_t* data, size_t len)
      : io_(new MemoryZipIo(data, len)), source_(new JarClassSource(*io_)) {}

  // An archive in a file. `File` is copied, and needs size(), seek(pos), read(buf, n)
  // and close() like the file objects of the Arduino filesystem libraries.
  template <typename File>
  explicit JarLoader(File file)
      : io_(new FileZipIo<File>(file)), source_(new JarClassSource(*io_)) {}

  JarLoader(const JarLoader&) = delete;
  JarLoader& operator=(const JarLoader&) = delete;

  // Whether the bytes are a readable archive; error() says why not.
  bool valid() const { return source_->valid(); }
  const char* error() const { return source_->error(); }

  // Makes the classes of the archive available to the VM. Attaching the same VM again
  // does nothing.
  bool attach(VM& vm) {
    if (!valid()) return false;
    if (attached_ != &vm) {
      vm.addClassSource(source_.get());
      attached_ = &vm;
    }
    return true;
  }

  // The class source of the archive (what attach() adds to a VM).
  ClassSource& classSource() { return *source_; }

  // The entries of the archive (files and directories), in archive order.
  const std::vector<ZipArchive::Entry>& entries() const { return source_->archive().entries(); }

  bool has(const char* name) const { return source_->archive().find(name) != nullptr; }

  // Copies an entry into a malloc()ed buffer that the caller frees.
  bool read(const char* name, uint8_t*& data, uint32_t& len) {
    ZipArchive& zip = source_->archive();
    const ZipArchive::Entry* e = zip.find(name);
    if (!e) return false;
    return zip.extract(*e, data, len);
  }

  // Copies a text entry (for example a manifest or a properties file) into `text`.
  bool readText(const char* name, std::string& text) {
    uint8_t* data = nullptr;
    uint32_t len = 0;
    if (!read(name, data, len)) return false;
    text.assign(reinterpret_cast<const char*>(data), len);
    free(data);
    return true;
  }

  // The value of an attribute in the main section of META-INF/MANIFEST.MF, or "" when
  // the archive has no such attribute. Header names are compared without regard to case.
  std::string manifestAttribute(const char* key) {
    std::string text;
    if (!readText("META-INF/MANIFEST.MF", text)) return std::string();
    // Lines are CRLF or LF terminated; a line starting with a space continues the previous
    // one. The main section ends at the first empty line.
    std::vector<std::string> lines;
    size_t pos = 0;
    while (pos < text.size()) {
      size_t eol = text.find('\n', pos);
      if (eol == std::string::npos) eol = text.size();
      std::string line = text.substr(pos, eol - pos);
      if (!line.empty() && line[line.size() - 1] == '\r') line.erase(line.size() - 1);
      pos = eol + 1;
      if (line.empty()) break;
      if (line[0] == ' ' && !lines.empty()) {
        lines.back() += line.substr(1);
      } else {
        lines.push_back(line);
      }
    }
    std::string prefix = std::string(key) + ":";
    for (const std::string& line : lines) {
      if (line.size() < prefix.size()) continue;
      bool same = true;
      for (size_t i = 0; i < prefix.size() && same; i++) {
        char a = line[i], b = prefix[i];
        if (a >= 'a' && a <= 'z') a = static_cast<char>(a - 32);
        if (b >= 'a' && b <= 'z') b = static_cast<char>(b - 32);
        same = a == b;
      }
      if (!same) continue;
      std::string value = line.substr(prefix.size());
      size_t start = value.find_first_not_of(' ');
      return start == std::string::npos ? std::string() : value.substr(start);
    }
    return std::string();
  }

  // The Main-Class of the manifest in internal form ("app/Main"), or "" when there is none.
  std::string mainClass() {
    std::string name = manifestAttribute("Main-Class");
    for (char& c : name) {
      if (c == '.') c = '/';
    }
    return name;
  }

  // Runs public static void main(String[]) of the Main-Class with no arguments. Returns
  // false when there is no Main-Class or the method failed; the exception of a failed
  // run is pending in the VM (see VM::describeException).
  bool runMain(VM& vm) {
    std::string cls = mainClass();
    if (cls.empty() || !attach(vm)) return false;
    Object* args = vm.allocArray(vm.arrayClassFor("[Ljava/lang/String;"), 0);
    if (!args) return false;
    Slot argument;
    argument.ref = args;
    Slot ret[1];
    return vm.invokeStatic(cls.c_str(), "main", "([Ljava/lang/String;)V", &argument, ret);
  }

 private:
  std::unique_ptr<ZipIo> io_;  // declared first: the class source reads through it
  std::unique_ptr<JarClassSource> source_;
  VM* attached_ = nullptr;
};

}  // namespace TinyJVM
