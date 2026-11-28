// Host test runner: executes `public static void main(String[])` of a class
// compiled with javac --release 8, captures the output and compares it with an
// expected-output file.
//
//   tjvm_runner --classes DIR --main NAME [--expect FILE]
//               [--heap BYTES] [--psram]
//
// --heap   forces a small heap so that the garbage collector runs often
// --psram  places the object heap and the bytecode in a static region managed by PsramArena
#include <stdio.h>
#include <string.h>

#include <memory>
#include <string>
#include <vector>

#include "TinyJVM.h"

using namespace TinyJVM;

namespace {

// Minimal filesystem for FileClassSource, backed by stdio.
struct HostFile {
  FILE* f;
  explicit operator bool() const { return f != nullptr; }
  size_t size() {
    long cur = ftell(f);
    fseek(f, 0, SEEK_END);
    long end = ftell(f);
    fseek(f, cur, SEEK_SET);
    return static_cast<size_t>(end);
  }
  bool seek(size_t pos) { return fseek(f, static_cast<long>(pos), SEEK_SET) == 0; }
  size_t read(uint8_t* buf, size_t n) { return fread(buf, 1, n, f); }
  void close() {
    if (f) fclose(f);
    f = nullptr;
  }
};

struct HostFs {
  std::string root;
  HostFile open(const char* path) {
    HostFile h;
    h.f = fopen((root + path).c_str(), "rb");
    return h;
  }
};

std::string g_output;

void captureOutput(const char* s, size_t n) {
  g_output.append(s, n);
  // TJVM_LIVE=1 echoes the output as it is produced, which shows where a hung program stopped.
  if (getenv("TJVM_LIVE")) fwrite(s, 1, n, stderr);
}

bool nativeTwice(VM&, Slot* args, Slot* ret) {
  ret[0].i = args[0].i * 2;
  return true;
}

// Backing store for --psram. 4 MB, 8-byte aligned.
alignas(8) static uint8_t g_psramRegion[4u << 20];

bool readFile(const std::string& path, std::string& out) {
  FILE* f = fopen(path.c_str(), "rb");
  if (!f) return false;
  char buf[1024];
  size_t n;
  while ((n = fread(buf, 1, sizeof(buf), f)) > 0) out.append(buf, n);
  fclose(f);
  return true;
}

}  // namespace

int main(int argc, char** argv) {
  // java.io on the host: the POSIX filesystem (devices install their own FileSystem).
  static PosixFileSystem posixFs;
  setFileSystem(&posixFs);
  std::string classDir, mainClass, expectFile;
  std::vector<std::string> jarPaths;
  std::string mavenRepo, mavenCache;
  std::vector<std::pair<std::string, std::string>> mavenArtifacts;  // coordinates, package prefix
  bool jarMain = false;
  size_t codeBudget = 0;
  size_t arrayBudget = 0;
  uint32_t codeIdle = 0;
  size_t arrayMin = 0;
  std::string swapDir;
  size_t heap = 0;
  bool psram = false;
  bool print = false;

  for (int i = 1; i < argc; i++) {
    if (!strcmp(argv[i], "--classes") && i + 1 < argc) classDir = argv[++i];
    else if (!strcmp(argv[i], "--main") && i + 1 < argc) mainClass = argv[++i];
    else if (!strcmp(argv[i], "--expect") && i + 1 < argc) expectFile = argv[++i];
    else if (!strcmp(argv[i], "--heap") && i + 1 < argc) heap = strtoul(argv[++i], nullptr, 10);
    else if (!strcmp(argv[i], "--psram")) psram = true;
    else if (!strcmp(argv[i], "--print")) print = true;
    else if (!strcmp(argv[i], "--jar") && i + 1 < argc) jarPaths.push_back(argv[++i]);
    else if (!strcmp(argv[i], "--jar-main")) jarMain = true;
    else if (!strcmp(argv[i], "--maven") && i + 1 < argc) mavenRepo = argv[++i];
    else if (!strcmp(argv[i], "--maven-cache") && i + 1 < argc) mavenCache = argv[++i];
    else if (!strcmp(argv[i], "--maven-artifact") && i + 1 < argc) {
      // COORDINATES=PACKAGE_PREFIX, e.g. commons-codec:commons-codec:1.17.1=org/apache/commons/codec/
      std::string spec = argv[++i];
      size_t eq = spec.find('=');
      mavenArtifacts.push_back({spec.substr(0, eq), eq == std::string::npos ? "" : spec.substr(eq + 1)});
    }
    else if (!strcmp(argv[i], "--code-budget") && i + 1 < argc) codeBudget = strtoul(argv[++i], nullptr, 10);
    else if (!strcmp(argv[i], "--swap-dir") && i + 1 < argc) swapDir = argv[++i];
    else if (!strcmp(argv[i], "--code-idle") && i + 1 < argc) codeIdle = strtoul(argv[++i], nullptr, 10);
    else if (!strcmp(argv[i], "--array-budget") && i + 1 < argc) arrayBudget = strtoul(argv[++i], nullptr, 10);
    else if (!strcmp(argv[i], "--array-min") && i + 1 < argc) arrayMin = strtoul(argv[++i], nullptr, 10);
  }
  // The class tree of the build (bin/classes) is the default class directory.
  if (classDir.empty()) classDir = "bin/classes";
  if (mainClass.empty() && !jarMain) {
    fprintf(stderr, "usage: tjvm_runner [--classes DIR] (--main NAME | --jar PATH --jar-main) [--expect FILE] [--heap N] [--psram]\n");
    return 2;
  }

  if (psram) {
    if (!Psram::setRegion(g_psramRegion, sizeof(g_psramRegion))) {
      fprintf(stderr, "could not configure PSRAM region\n");
      return 2;
    }
    // The bytecode goes to the region too, so the .psram tests run the interpreter from it.
    Psram::codeInPsramFlag() = true;
  }

  VM vm;
  vm.setOutput(captureOutput);
  // Default heap: 4 MB, the size of a PSRAM-equipped board (time zone data alone is 110 KB).
  vm.setHeapLimit(heap ? heap : 4u << 20);

  // Classes come from the class directory, then from each JAR given with --jar.
  HostFs fs{classDir};
  FileClassSource<HostFs> source(fs, "/");  // the classes are under the directory of the host file system
  vm.addClassSource(&source);
  std::unique_ptr<MavenClassSource> maven;
  if (!mavenRepo.empty()) {
    maven.reset(new MavenClassSource(mavenRepo.c_str(), mavenCache.c_str(), &posixFs));
    for (const auto& a : mavenArtifacts) {
      if (!maven->add(a.first.c_str(), a.second.c_str())) {
        fprintf(stderr, "bad Maven artifact %s\n", a.first.c_str());
        return 2;
      }
    }
    vm.addClassSource(maven.get());
  }
  std::vector<std::unique_ptr<JarLoader>> jars;
  for (const std::string& path : jarPaths) {
    FILE* f = fopen(path.c_str(), "rb");
    if (!f) {
      fprintf(stderr, "cannot open JAR %s\n", path.c_str());
      return 2;
    }
    jars.emplace_back(new JarLoader(HostFile{f}));
    if (!jars.back()->valid()) {
      fprintf(stderr, "invalid JAR %s: %s\n", path.c_str(), jars.back()->error());
      return 2;
    }
    jars.back()->attach(vm);
  }
  if (jarMain) {
    if (jars.empty() || !jars[0]->valid()) {
      fprintf(stderr, "--jar-main needs a JAR\n");
      return 2;
    }
    mainClass = jars[0]->mainClass();
    if (mainClass.empty()) {
      fprintf(stderr, "%s has no Main-Class\n", jarPaths[0].c_str());
      return 2;
    }
  }
  if (codeBudget) vm.setCodeBudget(codeBudget, swapDir.c_str());
  if (codeIdle) vm.setCodeIdle(codeIdle, swapDir.c_str());
  if (arrayBudget) {
    vm.setArraySwap(arrayBudget, swapDir.c_str(), arrayMin ? arrayMin : TJVM_LARGE_ARRAY_BYTES);
  }
  vm.bindNative("NativeBindingTest", "twice", "(I)I", nativeTwice);

  Slot args[1];
  args[0].ref = nullptr;  // String[] args = null
  bool ok;
  if (jarMain) {
    ok = jars[0]->runMain(vm);  // Main-Class of the first JAR
  } else {
    ok = vm.invokeStatic(mainClass.c_str(), "main", "([Ljava/lang/String;)V", args, nullptr);
  }

  // The program ends when every thread has finished, as a JVM waits for its threads.
  if (ok && !vm.joinAllThreads()) {
    fprintf(stderr, "deadlock: %s\n", vm.lastError() ? vm.lastError() : "unknown");
    fwrite(g_output.data(), 1, g_output.size(), stdout);
    return 1;
  }
  // The shutdown hooks run when the program ends, after its threads.
  if (ok) vm.runShutdownHooks();

  if (!ok) {
    // A class that could not be loaded from the Maven repository: say why (a download, a file, an archive).
    if (maven && maven->error()[0]) fprintf(stderr, "maven: %s\n", maven->error());
    char desc[256];
    vm.describeException(desc, sizeof(desc));
    if (desc[0]) {
      fprintf(stderr, "uncaught exception: %s\n", desc);
    } else {
      fprintf(stderr, "VM error: %s\n", vm.lastError() ? vm.lastError() : "unknown");
    }
    fwrite(g_output.data(), 1, g_output.size(), stdout);
    return 1;
  }

  if (!expectFile.empty()) {
    std::string expected;
    if (!readFile(expectFile, expected)) {
      fprintf(stderr, "cannot read expected output %s\n", expectFile.c_str());
      return 2;
    }
    if (expected != g_output) {
      fprintf(stderr, "output mismatch for %s\n--- expected ---\n%s--- actual ---\n%s",
              mainClass.c_str(), expected.c_str(), g_output.c_str());
      return 1;
    }
  }

  if (print) fwrite(g_output.data(), 1, g_output.size(), stdout);
  printf("%s: ok (heap %s, %u collections, %zu objects live, code swaps %u/%u, array swaps %u/%u)\n",
         mainClass.c_str(), Psram::activeBackendName(), vm.heap().collections(), vm.heap().objectCount(),
         vm.codeEvictions(), vm.codeReloads(), vm.arrayEvictions(), vm.arrayReloads());
  return 0;
}
