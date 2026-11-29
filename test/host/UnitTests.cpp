// Unit tests for the low-level pieces: PSRAM arena, modified UTF-8, descriptor
// parsing, wide-value encoding and the garbage collector.
#include <stdio.h>
#include <map>
#include <string>
#include <vector>
#include <string.h>

// Info messages are compiled in for this file, so the tests can see what the sources log for a miss.
#define TJVM_LOG_LEVEL 3
#include "TinyJVM.h"

using namespace TinyJVM;

static int g_failures = 0;
static int g_checks = 0;

// The compiled class files of lib/java (test/CMakeLists.txt sets TJVM_TEST_CLASSES to their directory).
// Their bytes are the input of the parser tests.
static bool loadClassFile(const char* name, std::vector<uint8_t>& out) {
  std::string path = std::string(TJVM_TEST_CLASSES) + "/" + name + ".class";
  FILE* f = fopen(path.c_str(), "rb");
  if (!f) return false;
  out.clear();
  uint8_t buf[4096];
  size_t n;
  while ((n = fread(buf, 1, sizeof(buf), f)) > 0) out.insert(out.end(), buf, buf + n);
  fclose(f);
  return !out.empty();
}

#define CHECK(cond)                                                   \
  do {                                                                \
    g_checks++;                                                       \
    if (!(cond)) {                                                    \
      g_failures++;                                                   \
      fprintf(stderr, "%s:%d: CHECK failed: %s\n", __FILE__, __LINE__, #cond); \
    }                                                                 \
  } while (0)

alignas(8) static uint8_t g_arenaMemory[64 * 1024];

static void testArena() {
  PsramArena arena;
  CHECK(arena.init(g_arenaMemory, sizeof(g_arenaMemory)));
  CHECK(arena.used() == 0);

  void* a = arena.alloc(1000);
  void* b = arena.alloc(2000);
  void* c = arena.alloc(3000);
  CHECK(a && b && c);
  CHECK(arena.used() > 6000);
  // Blocks must not overlap and must be 8-byte aligned.
  CHECK(reinterpret_cast<uintptr_t>(a) % 8 == 0);
  CHECK(static_cast<uint8_t*>(b) >= static_cast<uint8_t*>(a) + 1000);
  CHECK(static_cast<uint8_t*>(c) >= static_cast<uint8_t*>(b) + 2000);

  // Free out of order; everything must coalesce back into one block.
  arena.free(b);
  arena.free(a);
  arena.free(c);
  CHECK(arena.used() == 0);
  void* big = arena.alloc(arena.capacity() - 64);
  CHECK(big != nullptr);  // fails if free blocks did not coalesce
  arena.free(big);

  // Exhaustion returns nullptr instead of corrupting memory.
  CHECK(arena.alloc(arena.capacity() * 2) == nullptr);
  void* fill = arena.alloc(arena.capacity() - 128);
  CHECK(fill != nullptr);
  CHECK(arena.alloc(4096) == nullptr);
  arena.free(fill);
  CHECK(arena.used() == 0);

  // Pointers outside the region are ignored.
  int local = 0;
  arena.free(&local);
  CHECK(arena.used() == 0);
}

static void testMutf8() {
  uint16_t out[8];
  CHECK(decodeMutf8("abc", out) == 3 && out[0] == 'a' && out[2] == 'c');
  // U+00E9 (e acute) as two-byte modified UTF-8.
  CHECK(decodeMutf8("\xC3\xA9", out) == 1 && out[0] == 0xE9);
  // U+20AC (euro sign) as three bytes.
  CHECK(decodeMutf8("\xE2\x82\xAC", out) == 1 && out[0] == 0x20AC);
  // U+1F600 as standard 4-byte UTF-8 becomes a surrogate pair.
  CHECK(decodeMutf8("\xF0\x9F\x98\x80", out) == 2 && out[0] == 0xD83D && out[1] == 0xDE00);
  // NUL is encoded as C0 80 in modified UTF-8 and decodes to 0.
  CHECK(decodeMutf8("\xC0\x80", out) == 1 && out[0] == 0);
}

static void testDescriptors() {
  uint8_t argSlots, retSlots, retType;
  parseMethodDescriptor("(IJLjava/lang/String;[I)V", argSlots, retSlots, retType);
  CHECK(argSlots == 5);  // I(1) J(2) String(1) int[](1)
  CHECK(retSlots == 0);
  parseMethodDescriptor("(D[[JZ)J", argSlots, retSlots, retType);
  CHECK(argSlots == 4);  // D(2) + long[][](1) + Z(1)
  CHECK(retSlots == 2 && retType == T_LONG);
  parseMethodDescriptor("()Ljava/lang/Object;", argSlots, retSlots, retType);
  CHECK(argSlots == 0 && retSlots == 1 && retType == T_REF);
}

static void testWideValues() {
  Slot s[2];
  longToSlots(-1234567890123LL, s);
  CHECK(slotsToLong(s) == -1234567890123LL);
  doubleToSlots(3.25, s);
  CHECK(slotsToDouble(s) == 3.25);
  longToSlots(INT64_MIN, s);
  CHECK(slotsToLong(s) == INT64_MIN);
}

// ---- GC ---------------------------------------------------------------------
static Object* g_root = nullptr;
static void markRoot(void*, Heap& h) { h.markValue(g_root); }

static void testGc() {
  ClassInfo* node = new ClassInfo();  // value-initialized
  node->name = copyCStr("Node");
  node->instanceSlots = 2;  // field 0: next (ref), field 1: value (int)
  node->refMap = {1, 0};

  Heap heap(1u << 20, defaultHeapAlloc, defaultHeapFree);
  heap.setRoots(markRoot, nullptr);

  // Build a 100-element list reachable from g_root and 100 unreachable nodes.
  g_root = nullptr;
  for (int i = 0; i < 100; i++) {
    Object* n = heap.allocate(node, 2 * sizeof(Slot), false, 0, 0);
    n->fields()[0].ref = g_root;
    n->fields()[1].i = i;
    g_root = n;
    heap.allocate(node, 2 * sizeof(Slot), false, 0, 0);  // garbage
  }
  CHECK(heap.objectCount() == 200);
  heap.collect();
  CHECK(heap.objectCount() == 100);

  int count = 0;
  int64_t sum = 0;
  for (Object* n = g_root; n; n = n->fields()[0].ref) {
    count++;
    sum += n->fields()[1].i;
  }
  CHECK(count == 100);
  CHECK(sum == 99 * 100 / 2);  // list survived intact

  // Dropping the root frees everything.
  g_root = nullptr;
  heap.collect();
  CHECK(heap.objectCount() == 0);
  CHECK(heap.used() == 0);

  // Exhaustion: a limit below one object yields nullptr, not a crash.
  Heap tiny(64, defaultHeapAlloc, defaultHeapFree);
  tiny.setRoots(markRoot, nullptr);
  CHECK(tiny.allocate(node, 4096, true, T_INT, 1024) == nullptr);

  detail::freeClass(node);  // the test made the class by hand, so it frees it too
}

// The parser reads files from an SD card or the network. A truncated class file is refused, and a
// corrupted one must be parsed or refused without reading past its end (AddressSanitizer checks it).
static void testMalformedClasses() {
  const char* names[] = {"java/lang/Integer", "java/util/HashMap"};
  for (const char* name : names) {
    std::vector<uint8_t> raw;
    CHECK(loadClassFile(name, raw));
    ClassBytes bytes = {raw.data(), raw.size(), false};
    const char* err = nullptr;
    const size_t step = 1 + bytes.len / 400;
    for (size_t n = 0; n < bytes.len; n += step) {
      ClassInfo* c = parseClassFile(bytes.data, n, err);
      CHECK(c == nullptr);
      if (c) detail::freeClass(c);
    }
    std::vector<uint8_t> copy(bytes.data, bytes.data + bytes.len);
    uint32_t seed = 1;
    for (int trial = 0; trial < 2000; trial++) {
      seed = seed * 1103515245u + 12345u;
      size_t at = (seed >> 8) % copy.size();
      copy[at] = static_cast<uint8_t>(seed >> 16);
      ClassInfo* c = parseClassFile(copy.data(), copy.size(), err);
      if (c) detail::freeClass(c);
      copy[at] = bytes.data[at];
    }
  }
}

// With a PSRAM region and setCodeInPsram(true), the bytecode of a loaded class is kept in the region,
// and freeing the class gives the region back.
static void testCodeInPsram() {
  alignas(8) static uint8_t region[1u << 20];
  CHECK(Psram::setRegion(region, sizeof(region)));
  Psram::codeInPsramFlag() = true;
  std::vector<uint8_t> raw;
  CHECK(loadClassFile("java/util/HashMap", raw));
  ClassBytes bytes = {raw.data(), raw.size(), false};
  const char* err = nullptr;
  ClassInfo* c = parseClassFile(bytes.data, bytes.len, err);
  CHECK(c != nullptr);
  if (c) {
    bool any = false;
    bool inRegion = true;
    for (MethodInfo* m : c->methods) {
      if (!m->hasCode) continue;
      any = true;
      inRegion = inRegion && Psram::region().contains(m->code);
    }
    CHECK(any);
    CHECK(inRegion);
    CHECK(Psram::region().used() > 0);
    detail::freeClass(c);
    CHECK(Psram::region().used() == 0);
  }
  Psram::codeInPsramFlag() = false;
}

// ---- VM::runStatic -----------------------------------------------------------
// Probe.class (javac --release 8): ok() returns, boom() throws RuntimeException("boom").
static const uint8_t kProbeClass[] = {
    0xca, 0xfe, 0xba, 0xbe, 0x00, 0x00, 0x00, 0x34, 0x00, 0x12, 0x0a, 0x00,
    0x02, 0x00, 0x03, 0x07, 0x00, 0x04, 0x0c, 0x00, 0x05, 0x00, 0x06, 0x01,
    0x00, 0x10, 0x6a, 0x61, 0x76, 0x61, 0x2f, 0x6c, 0x61, 0x6e, 0x67, 0x2f,
    0x4f, 0x62, 0x6a, 0x65, 0x63, 0x74, 0x01, 0x00, 0x06, 0x3c, 0x69, 0x6e,
    0x69, 0x74, 0x3e, 0x01, 0x00, 0x03, 0x28, 0x29, 0x56, 0x07, 0x00, 0x08,
    0x01, 0x00, 0x1a, 0x6a, 0x61, 0x76, 0x61, 0x2f, 0x6c, 0x61, 0x6e, 0x67,
    0x2f, 0x52, 0x75, 0x6e, 0x74, 0x69, 0x6d, 0x65, 0x45, 0x78, 0x63, 0x65,
    0x70, 0x74, 0x69, 0x6f, 0x6e, 0x08, 0x00, 0x0a, 0x01, 0x00, 0x04, 0x62,
    0x6f, 0x6f, 0x6d, 0x0a, 0x00, 0x07, 0x00, 0x0c, 0x0c, 0x00, 0x05, 0x00,
    0x0d, 0x01, 0x00, 0x15, 0x28, 0x4c, 0x6a, 0x61, 0x76, 0x61, 0x2f, 0x6c,
    0x61, 0x6e, 0x67, 0x2f, 0x53, 0x74, 0x72, 0x69, 0x6e, 0x67, 0x3b, 0x29,
    0x56, 0x07, 0x00, 0x0f, 0x01, 0x00, 0x05, 0x50, 0x72, 0x6f, 0x62, 0x65,
    0x01, 0x00, 0x04, 0x43, 0x6f, 0x64, 0x65, 0x01, 0x00, 0x02, 0x6f, 0x6b,
    0x00, 0x21, 0x00, 0x0e, 0x00, 0x02, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03,
    0x00, 0x01, 0x00, 0x05, 0x00, 0x06, 0x00, 0x01, 0x00, 0x10, 0x00, 0x00,
    0x00, 0x11, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x00, 0x05, 0x2a, 0xb7,
    0x00, 0x01, 0xb1, 0x00, 0x00, 0x00, 0x00, 0x00, 0x09, 0x00, 0x11, 0x00,
    0x06, 0x00, 0x01, 0x00, 0x10, 0x00, 0x00, 0x00, 0x0d, 0x00, 0x00, 0x00,
    0x00, 0x00, 0x00, 0x00, 0x01, 0xb1, 0x00, 0x00, 0x00, 0x00, 0x00, 0x09,
    0x00, 0x0a, 0x00, 0x06, 0x00, 0x01, 0x00, 0x10, 0x00, 0x00, 0x00, 0x16,
    0x00, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x0a, 0xbb, 0x00, 0x07, 0x59,
    0x12, 0x09, 0xb7, 0x00, 0x0b, 0xbf, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
};

static std::string g_runOut;
static void captureRunOutput(const char* s, size_t n) { g_runOut.append(s, n); }

static void testRunStatic() {
  static const TinyJVM::ArrayClassSource::Entry kEntries[] = {
      {"Probe", kProbeClass, sizeof(kProbeClass)}};
  TinyJVM::ArrayClassSource source(kEntries, 1);
  VM vm;
  vm.setOutput(captureRunOutput);
  vm.addClassSource(&source);

  g_runOut.clear();
  CHECK(vm.runStatic("Probe", "ok"));
  CHECK(g_runOut.empty());
  CHECK(!vm.hasException());

  // An uncaught exception is written to the output and cleared, and runStatic returns false.
  CHECK(!vm.runStatic("Probe", "boom"));
  CHECK(g_runOut.find("boom") != std::string::npos);
  CHECK(!vm.hasException());

  // A missing class is reported the same way.
  g_runOut.clear();
  CHECK(!vm.runStatic("NoSuchClass", "ok"));
  CHECK(!g_runOut.empty());
  CHECK(!vm.hasException());
}

// ---- JAR / ZIP / inflate ----------------------------------------------------
static const uint8_t kStoredRaw[] = {
    0x01, 0x88, 0x00, 0x77, 0xff, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x2c, 0x20, 0x74, 0x69, 0x6e, 0x79, 0x6a, 0x76, 0x6d, 0x21, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x2c, 0x20, 0x74, 0x69, 0x6e, 0x79, 0x6a, 0x76, 0x6d, 0x21, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x2c, 0x20, 0x74, 0x69, 0x6e, 0x79, 0x6a, 0x76, 0x6d, 0x21, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x20, 0x68, 0x65, 0x6c, 0x6c, 0x6f, 0x2c, 0x20, 0x74, 0x69, 0x6e, 0x79, 0x6a, 0x76, 0x6d, 0x21, 0x20};
static const uint8_t kFixedRaw[] = {
    0xcb, 0x48, 0xcd, 0xc9, 0xc9, 0x57, 0xc8, 0x40, 0x27, 0x75, 0x14, 0x4a, 0x32, 0xf3, 0x2a, 0xb3, 0xca, 0x72, 0x15, 0x31, 0xe5, 0x68, 0xa2, 0x02, 0x00};

static std::string sampleText() {
  std::string s;
  for (int i = 0; i < 4; i++) s += "hello hello hello hello, tinyjvm! ";
  return s;
}

static void testInflate() {
  // Stored block (level 0) and a fixed-Huffman/LZ77 block (level 9), both made by zlib.
  std::string want = sampleText();
  std::vector<uint8_t> out(want.size());
  CHECK(zip_detail::inflateRaw(kStoredRaw, sizeof(kStoredRaw), out.data(), out.size()));
  CHECK(std::string(out.begin(), out.end()) == want);
  CHECK(zip_detail::inflateRaw(kFixedRaw, sizeof(kFixedRaw), out.data(), out.size()));
  CHECK(std::string(out.begin(), out.end()) == want);
  // Truncated input and wrong output size must fail, not overrun.
  CHECK(!zip_detail::inflateRaw(kFixedRaw, sizeof(kFixedRaw) - 6, out.data(), out.size()));
  CHECK(!zip_detail::inflateRaw(kFixedRaw, sizeof(kFixedRaw), out.data(), out.size() - 1));
}

static void le16(std::vector<uint8_t>& v, uint32_t x) {
  v.push_back(static_cast<uint8_t>(x));
  v.push_back(static_cast<uint8_t>(x >> 8));
}
static void le32(std::vector<uint8_t>& v, uint32_t x) {
  le16(v, x & 0xFFFF);
  le16(v, x >> 16);
}

// One-entry ZIP archive with the given compression method and payload.
static std::vector<uint8_t> makeZip(const char* name, uint16_t method, uint32_t usize,
                                    const std::vector<uint8_t>& payload) {
  std::vector<uint8_t> z;
  uint32_t nl = static_cast<uint32_t>(strlen(name));
  uint32_t csize = static_cast<uint32_t>(payload.size());
  le32(z, 0x04034b50);
  le16(z, 20); le16(z, 0); le16(z, method); le16(z, 0); le16(z, 0);
  le32(z, 0); le32(z, csize); le32(z, usize); le16(z, nl); le16(z, 0);
  z.insert(z.end(), name, name + nl);
  z.insert(z.end(), payload.begin(), payload.end());
  uint32_t cdOffset = static_cast<uint32_t>(z.size());
  le32(z, 0x02014b50);
  le16(z, 20); le16(z, 20); le16(z, 0); le16(z, method); le16(z, 0); le16(z, 0);
  le32(z, 0); le32(z, csize); le32(z, usize);
  le16(z, nl); le16(z, 0); le16(z, 0); le16(z, 0); le16(z, 0); le32(z, 0); le32(z, 0);
  z.insert(z.end(), name, name + nl);
  uint32_t cdSize = static_cast<uint32_t>(z.size()) - cdOffset;
  le32(z, 0x06054b50);
  le16(z, 0); le16(z, 0); le16(z, 1); le16(z, 1);
  le32(z, cdSize); le32(z, cdOffset); le16(z, 0);
  return z;
}

static void testZipArchive() {
  std::string want = sampleText();
  std::vector<uint8_t> stored(want.begin(), want.end());
  std::vector<uint8_t> deflated(kFixedRaw, kFixedRaw + sizeof(kFixedRaw));

  for (int variant = 0; variant < 2; variant++) {
    std::vector<uint8_t> zip = variant == 0
        ? makeZip("pkg/Sample.class", 0, static_cast<uint32_t>(stored.size()), stored)
        : makeZip("pkg/Sample.class", 8, static_cast<uint32_t>(want.size()), deflated);
    MemoryZipIo io(zip.data(), zip.size());
    JarClassSource jar(io);
    CHECK(jar.valid());
    CHECK(jar.archive().entries().size() == 1);
    ClassBytes bytes = {nullptr, 0, false};
    CHECK(jar.fetch("pkg/Sample", bytes));
    CHECK(bytes.len == want.size());
    CHECK(bytes.len == want.size() && memcmp(bytes.data, want.data(), want.size()) == 0);
    if (bytes.owned) free(const_cast<uint8_t*>(bytes.data));
    CHECK(!jar.fetch("pkg/Missing", bytes));
  }

  // Not an archive at all.
  std::vector<uint8_t> junk(100, 0x41);
  MemoryZipIo junkIo(junk.data(), junk.size());
  JarClassSource bad(junkIo);
  CHECK(!bad.valid());
}

// A stored ZIP archive with several entries (no compression).
static std::vector<uint8_t> makeStoredZip(const std::vector<std::pair<std::string, std::string>>& files) {
  std::vector<uint8_t> z;
  std::vector<uint32_t> offsets;
  for (const auto& f : files) {
    offsets.push_back(static_cast<uint32_t>(z.size()));
    uint32_t n = static_cast<uint32_t>(f.second.size());
    uint32_t nl = static_cast<uint32_t>(f.first.size());
    le32(z, 0x04034b50);
    le16(z, 20); le16(z, 0); le16(z, 0); le16(z, 0); le16(z, 0);
    le32(z, 0); le32(z, n); le32(z, n); le16(z, nl); le16(z, 0);
    z.insert(z.end(), f.first.begin(), f.first.end());
    z.insert(z.end(), f.second.begin(), f.second.end());
  }
  uint32_t cdOffset = static_cast<uint32_t>(z.size());
  for (size_t i = 0; i < files.size(); i++) {
    const auto& f = files[i];
    uint32_t n = static_cast<uint32_t>(f.second.size());
    uint32_t nl = static_cast<uint32_t>(f.first.size());
    le32(z, 0x02014b50);
    le16(z, 20); le16(z, 20); le16(z, 0); le16(z, 0); le16(z, 0); le16(z, 0);
    le32(z, 0); le32(z, n); le32(z, n);
    le16(z, nl); le16(z, 0); le16(z, 0); le16(z, 0); le16(z, 0); le32(z, 0); le32(z, offsets[i]);
    z.insert(z.end(), f.first.begin(), f.first.end());
  }
  uint32_t cdSize = static_cast<uint32_t>(z.size()) - cdOffset;
  le32(z, 0x06054b50);
  le16(z, 0); le16(z, 0);
  le16(z, static_cast<uint16_t>(files.size())); le16(z, static_cast<uint16_t>(files.size()));
  le32(z, cdSize); le32(z, cdOffset); le16(z, 0);
  return z;
}

static void testJarLoader() {
  std::vector<uint8_t> zip = makeStoredZip({
      {"META-INF/MANIFEST.MF",
       "Manifest-Version: 1.0\r\nMain-Class: app.Main\r\nClass-Path: lib/a.jar\r\n b.jar\r\n\r\nName: x\r\nMain-Class: wrong\r\n"},
      {"data/hello.txt", "hi there"},
  });
  JarLoader jar(zip.data(), zip.size());
  CHECK(jar.valid());
  CHECK(jar.entries().size() == 2);
  CHECK(jar.has("data/hello.txt"));
  CHECK(!jar.has("data/missing.txt"));
  std::string text;
  CHECK(jar.readText("data/hello.txt", text) && text == "hi there");
  CHECK(!jar.readText("nothing", text));

  // Header names ignore case; continuation lines join the previous header; only the
  // main section is read (the "wrong" Main-Class is in a later section).
  CHECK(jar.manifestAttribute("main-class") == "app.Main");
  CHECK(jar.mainClass() == "app/Main");
  CHECK(jar.manifestAttribute("Class-Path") == "lib/a.jarb.jar");
  CHECK(jar.manifestAttribute("Absent").empty());

  // A ZIP without a manifest has no main class.
  std::vector<uint8_t> plain = makeStoredZip({{"x/Y.class", "bytes"}});
  JarLoader noMain(plain.data(), plain.size());
  CHECK(noMain.valid());
  CHECK(noMain.mainClass().empty());

  std::vector<uint8_t> junk(64, 0x42);
  JarLoader bad(junk.data(), junk.size());
  CHECK(!bad.valid());
  CHECK(bad.error() != nullptr);
}


// ---- MavenClassSource ---------------------------------------------------------
// An in-memory file system for the repository: the jar is read from it like from a file.
class MemoryFileSystem : public FileSystem {
 public:
  std::map<std::string, std::string> files;
  bool exists(const char* p) override { return files.count(p) > 0; }
  bool isDirectory(const char*) override { return false; }
  int64_t length(const char* p) override {
    auto it = files.find(p);
    return it == files.end() ? -1 : static_cast<int64_t>(it->second.size());
  }
  int64_t lastModified(const char*) override { return 0; }
  bool remove(const char* p) override { return files.erase(p) > 0; }
  bool mkdir(const char*) override { return true; }
  bool rename(const char* from, const char* to) override {
    auto it = files.find(from);
    if (it == files.end()) return false;
    files[to] = it->second;
    files.erase(it);
    return true;
  }
  bool list(const char*, std::vector<std::string>&) override { return false; }
  int open(const char* p, int mode) override {
    if (mode == ModeRead) {
      if (!exists(p)) return -1;
    } else {
      files[p] = "";  // ModeWrite creates or truncates
    }
    handles_.push_back({p, 0});
    return static_cast<int>(handles_.size()) - 1;
  }
  int read(int h, uint8_t* buf, size_t len) override {
    Handle& x = handles_[h];
    const std::string& d = files[x.path];
    size_t n = x.pos < d.size() ? (d.size() - x.pos < len ? d.size() - x.pos : len) : 0;
    memcpy(buf, d.data() + x.pos, n);
    x.pos += n;
    return static_cast<int>(n);
  }
  bool write(int h, const uint8_t* buf, size_t len) override {
    files[handles_[h].path].append(reinterpret_cast<const char*>(buf), len);
    return true;
  }
  bool seek(int h, int64_t pos) override {
    handles_[h].pos = static_cast<size_t>(pos);
    return true;
  }
  int64_t tell(int h) override { return static_cast<int64_t>(handles_[h].pos); }
  int64_t size(int h) override { return static_cast<int64_t>(files[handles_[h].path].size()); }
  void close(int) override {}

 private:
  struct Handle {
    std::string path;
    size_t pos;
  };
  std::vector<Handle> handles_;
};

static void testMavenClassSource() {
  // A repository in the Maven layout, with one jar that holds Probe.class.
  std::vector<uint8_t> jar =
      makeStoredZip({{"Probe.class", std::string(reinterpret_cast<const char*>(kProbeClass), sizeof(kProbeClass))}});
  MemoryFileSystem fs;
  fs.files["/repo/org/demo/probe/1.0/probe-1.0.jar"] = std::string(jar.begin(), jar.end());

  CHECK(!TinyJVM::MavenClassSource("/repo", "/cache", &fs).add("not-coordinates", ""));
  TinyJVM::MavenClassSource maven("/repo", "/cache", &fs);
  CHECK(maven.add("org.demo:probe:1.0", ""));
  VM vm;
  vm.addClassSource(&maven);
  CHECK(maven.loadedCount() == 0);  // nothing is loaded before a class is needed
  CHECK(vm.runStatic("Probe", "ok"));
  CHECK(maven.loadedCount() == 1);  // the first use loaded the jar

  // An artifact that is not in the repository: its classes are not found, and the reason is kept.
  TinyJVM::MavenClassSource missing("/repo", "/cache", &fs);
  CHECK(missing.add("org.demo:absent:1.0", "absent/"));
  VM vm2;
  vm2.addClassSource(&missing);
  CHECK(vm2.findClass("absent/Thing") == nullptr);
  CHECK(std::string(missing.error()).find("not in the repository") != std::string::npos);
}

// A file system with the files of a class tree in memory: open(path) gives the file, as FileClassSource needs.
struct TreeFile {
  const std::string* data;
  size_t pos;
  explicit TreeFile(const std::string* d) : data(d), pos(0) {}
  explicit operator bool() const { return data != nullptr; }
  size_t size() const { return data->size(); }
  int read(uint8_t* buf, size_t n) {
    size_t left = data->size() - pos;
    if (n > left) n = left;
    memcpy(buf, data->data() + pos, n);
    pos += n;
    return static_cast<int>(n);
  }
  void close() {}
};

struct TreeFs {
  std::map<std::string, std::string> files;
  TreeFile open(const char* path) {
    auto it = files.find(path);
    return TreeFile(it == files.end() ? nullptr : &it->second);
  }
};

// Classes are looked up under the root of the class tree: by default /classes/, with or without a trailing '/'.
static void testClassTreeRoot() {
  TreeFs fs;
  fs.files["/classes/java/lang/Integer.class"] = "abc";
  fs.files["/other/java/lang/Long.class"] = "xyz";
  {
    FileClassSource<TreeFs> source(fs);  // the default root
    ClassBytes bytes;
    CHECK(source.fetch("java/lang/Integer", bytes));
    CHECK(bytes.len == 3 && memcmp(bytes.data, "abc", 3) == 0);
    if (bytes.owned) free(const_cast<uint8_t*>(bytes.data));
    CHECK(!source.fetch("java/lang/Long", bytes));
  }
  {
    FileClassSource<TreeFs> source(fs, "/classes");  // no trailing '/': one is added
    ClassBytes bytes;
    CHECK(source.fetch("java/lang/Integer", bytes));
    if (bytes.owned) free(const_cast<uint8_t*>(bytes.data));
  }
  {
    FileClassSource<TreeFs> source(fs, "/other/");
    ClassBytes bytes;
    CHECK(source.fetch("java/lang/Long", bytes));
    CHECK(bytes.len == 3 && memcmp(bytes.data, "xyz", 3) == 0);
    if (bytes.owned) free(const_cast<uint8_t*>(bytes.data));
  }
}

// Several class sources as one: the first source that holds a name gives it, and sourceOf reports which.
static void testCombinedClassSource() {
  static const uint8_t bytesA[] = {1, 2, 3};
  static const uint8_t bytesB[] = {9, 8};
  static const TinyJVM::ArrayClassSource::Entry entriesA[] = {{"app/A", bytesA, 3}};
  // app/A is in both sources: the one added first must win.
  static const TinyJVM::ArrayClassSource::Entry entriesB[] = {{"lib/B", bytesB, 2}, {"app/A", bytesB, 2}};
  TinyJVM::ArrayClassSource a(entriesA, 1);
  TinyJVM::ArrayClassSource b(entriesB, 2);

  TinyJVM::CombinedClassSource all;
  CHECK(all.size() == 0);
  CHECK(!all.add(nullptr));
  CHECK(all.add(&a));
  CHECK(all.add(&b));
  CHECK(all.size() == 2);

  TinyJVM::ClassBytes out;
  CHECK(all.fetch("app/A", out) && out.len == 3 && out.data == bytesA);
  CHECK(all.fetch("lib/B", out) && out.len == 2 && out.data == bytesB);
  CHECK(!all.fetch("none/C", out));
  CHECK(all.sourceOf("app/A") == 0);
  CHECK(all.sourceOf("lib/B") == 1);
  CHECK(all.sourceOf("none/C") == -1);
  CHECK(!all.fetchResource("META-INF/x", out));

  // No fixed limit on the number of sources.
  TinyJVM::CombinedClassSource many;
  for (int i = 0; i < 20; i++) CHECK(many.add(&a));
  CHECK(!many.add(nullptr));
  CHECK(many.size() == 20);
  CHECK(many.sourceOf("app/A") == 0);
}

static int g_sinkCalls = 0;
static TinyJVM::logging::Level g_sinkLevel = TinyJVM::logging::kDebug;
static char g_sinkText[256];

static int g_errorCalls = 0;

static void captureSink(TinyJVM::logging::Level level, const char* text) {
  g_sinkCalls++;
  if (level == TinyJVM::logging::kError) g_errorCalls++;
  g_sinkLevel = level;
  snprintf(g_sinkText, sizeof(g_sinkText), "%s", text);
}

// A miss in a component source is logged at info level, once per source; the caller reports the failure
// once as an error (through lastError), so a combined lookup never logs the same miss as an error.
static void testSourceMissesAreInfo() {
  TinyJVM::logging::SinkFn previous = TinyJVM::logging::sink();
  TinyJVM::logging::setSink(captureSink);
  ArrayClassSource first;   // holds no class
  ArrayClassSource second;
  CombinedClassSource all;
  all.add(&first);
  all.add(&second);
  ClassBytes out;
  g_sinkCalls = 0;
  g_errorCalls = 0;
  CHECK(!all.fetch("missing/Class", out));
  CHECK(g_sinkCalls == 2);
  CHECK(g_sinkLevel == TinyJVM::logging::kInfo);
  CHECK(g_errorCalls == 0);

  VM vm;
  vm.addClassSource(&all);
  g_sinkCalls = 0;
  CHECK(vm.findClass("missing/Class") == nullptr);
  CHECK(g_errorCalls == 0);  // the VM itself does not log a missing class
  CHECK(vm.lastError() != nullptr && strstr(vm.lastError(), "missing/Class") != nullptr);
  TinyJVM::logging::setSink(previous);
}

// The sink gets the messages up to TJVM_LOG_LEVEL; lastError() names the class and is cleared by the next lookup.
static void testLogAndErrors() {
  TinyJVM::logging::SinkFn previous = TinyJVM::logging::sink();
  TinyJVM::logging::setSink(captureSink);
  g_sinkCalls = 0;
  TJVM_LOG_ERROR("failed %d", 7);
  CHECK(g_sinkCalls == 1);
  CHECK(g_sinkLevel == TinyJVM::logging::kError);
  CHECK(strcmp(g_sinkText, "failed 7") == 0);
  TJVM_LOG_WARNING("warning");  // compiled in at level 3
  CHECK(g_sinkCalls == 2);
  TJVM_LOG_DEBUG("debug is not compiled in at level 3");
  CHECK(g_sinkCalls == 2);
  TinyJVM::logging::setSink(nullptr);
  TJVM_LOG_ERROR("discarded");  // no sink: nothing happens
  TinyJVM::logging::setSink(previous);

  VM vm;
  CHECK(vm.lastError() == nullptr);
  CHECK(vm.findClass("does/not/Exist") == nullptr);
  CHECK(vm.lastError() != nullptr && strstr(vm.lastError(), "does/not/Exist") != nullptr);
  CHECK(vm.findClass("also/Missing") == nullptr);
  CHECK(strstr(vm.lastError(), "also/Missing") != nullptr);
  CHECK(strstr(vm.lastError(), "does/not") == nullptr);  // the old message is gone
  CHECK(!vm.invokeStatic("no/Such", "main", "()V"));
  CHECK(strstr(vm.lastError(), "no/Such") != nullptr);
}

int main() {
  testSourceMissesAreInfo();
  testLogAndErrors();
  testInflate();
  testJarLoader();
  testZipArchive();
  testMalformedClasses();
  testClassTreeRoot();
  testCombinedClassSource();
  testRunStatic();
  testMavenClassSource();
  testArena();
  testMutf8();
  testDescriptors();
  testWideValues();
  testGc();
  testCodeInPsram();

  printf("unit tests: %d checks, %d failures\n", g_checks, g_failures);
  return g_failures == 0 ? 0 : 1;
}
