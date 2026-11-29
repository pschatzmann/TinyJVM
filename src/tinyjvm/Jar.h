// JAR (ZIP archive) support: JarClassSource loads .class files from a .jar.
//
// Supports stored (method 0) and deflated (method 8) entries, which covers
// everything the `jar` tool and common build systems produce. The archive is
// read through a random-access ZipIo, so the file can stay on an SD card: only
// the central directory and the entries that are actually loaded are read.
//
//   File f = SD.open("/app.jar");
//   TinyJVM::FileZipIo<File> io(f);
//   TinyJVM::JarClassSource jar(io);
//   vm.addClassSource(&jar);
#pragma once

#include <string>
#include <vector>

#include "Sources.h"

namespace TinyJVM {

/**
 * Random-access byte source for an archive.
 */
class ZipIo {
 public:
  virtual ~ZipIo() {}
  virtual uint32_t size() = 0;
  // Reads exactly `len` bytes at `offset`; returns false on a short read.
  virtual bool read(uint32_t offset, uint8_t* buf, uint32_t len) = 0;
};

/**
 * Archive held in memory, for example embedded in flash or in a PSRAM buffer.
 */
class MemoryZipIo : public ZipIo {
 public:
  MemoryZipIo(const uint8_t* data, size_t len) : data_(data), len_(len) {}
  uint32_t size() override { return static_cast<uint32_t>(len_); }
  bool read(uint32_t offset, uint8_t* buf, uint32_t len) override {
    if (offset > len_ || len > len_ - offset) return false;
    memcpy(buf, data_ + offset, len);
    return true;
  }

 private:
  const uint8_t* data_;
  size_t len_;
};

/**
 * Archive stored in a file of any Arduino filesystem: `File` needs size(),
 * seek(pos) and read(buf, n), which SD, LittleFS and SPIFFS files provide.
 */
template <typename File>
class FileZipIo : public ZipIo {
 public:
  explicit FileZipIo(File file) : file_(file) {}
  // The archive is read until the loader is destroyed; then the file is closed. A file type whose copies
  // share one handle (a plain FILE*, for example) would otherwise stay open: on the ESP32 only a few files
  // (5 by default) can be open on the card at a time.
  ~FileZipIo() override { file_.close(); }
  uint32_t size() override { return static_cast<uint32_t>(file_.size()); }
  bool read(uint32_t offset, uint8_t* buf, uint32_t len) override {
    if (!file_.seek(offset)) return false;
    uint32_t got = 0;
    while (got < len) {
      long n = static_cast<long>(file_.read(buf + got, len - got));
      if (n <= 0) return false;
      got += static_cast<uint32_t>(n);
    }
    return true;
  }

 private:
  File file_;
};

namespace zip_detail {

inline uint16_t le16(const uint8_t* p) { return static_cast<uint16_t>(p[0] | (p[1] << 8)); }
inline uint32_t le32(const uint8_t* p) {
  return static_cast<uint32_t>(p[0]) | (static_cast<uint32_t>(p[1]) << 8) |
         (static_cast<uint32_t>(p[2]) << 16) | (static_cast<uint32_t>(p[3]) << 24);
}

// ---- RFC 1951 inflate (the algorithm of zlib's "puff" reference decoder) ----
struct Bits {
  const uint8_t* in;
  size_t inLen;
  size_t pos;
  uint32_t buf;
  int cnt;
  bool err;

  uint32_t get(int n) {
    while (cnt < n) {
      if (pos >= inLen) {
        err = true;
        return 0;
      }
      buf |= static_cast<uint32_t>(in[pos++]) << cnt;
      cnt += 8;
    }
    uint32_t v = buf & ((1u << n) - 1u);
    buf >>= n;
    cnt -= n;
    return v;
  }
};

struct Huffman {
  uint16_t count[16];
  uint16_t symbol[320];
};

inline void buildHuffman(Huffman& h, const uint8_t* lengths, int n) {
  memset(h.count, 0, sizeof(h.count));
  for (int i = 0; i < n; i++) h.count[lengths[i]]++;
  int offs[16];
  offs[1] = 0;
  for (int len = 1; len < 15; len++) offs[len + 1] = offs[len] + h.count[len];
  for (int i = 0; i < n; i++) {
    if (lengths[i]) h.symbol[offs[lengths[i]]++] = static_cast<uint16_t>(i);
  }
}

inline int decodeSymbol(Bits& b, const Huffman& h) {
  int code = 0, first = 0, index = 0;
  for (int len = 1; len <= 15; len++) {
    code |= static_cast<int>(b.get(1));
    if (b.err) return -1;
    int count = h.count[len];
    if (code - count < first) return h.symbol[index + (code - first)];
    index += count;
    first += count;
    first <<= 1;
    code <<= 1;
  }
  return -1;
}

inline bool inflateRaw(const uint8_t* in, size_t inLen, uint8_t* out, size_t outLen) {
  static const uint16_t lbase[29] = {3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27,
                                     31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258};
  static const uint8_t lext[29] = {0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2,
                                   2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0};
  static const uint16_t dbase[30] = {1,    2,    3,    4,    5,    7,     9,     13,    17,    25,
                                     33,   49,   65,   97,   129,  193,   257,   385,   513,   769,
                                     1025, 1537, 2049, 3073, 4097, 6145,  8193,  12289, 16385, 24577};
  static const uint8_t dext[30] = {0, 0, 0, 0, 1, 1, 2, 2,  3,  3,  4,  4,  5,  5,  6,
                                   6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13};
  static const uint8_t order[19] = {16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15};

  Bits b{in, inLen, 0, 0, 0, false};
  size_t o = 0;
  bool last = false;
  do {
    last = b.get(1) != 0;
    uint32_t type = b.get(2);
    if (b.err) return false;

    if (type == 0) {  // stored block: skip to a byte boundary
      b.buf = 0;
      b.cnt = 0;
      if (b.pos + 4 > inLen) return false;
      uint32_t len = in[b.pos] | (in[b.pos + 1] << 8);
      b.pos += 4;  // LEN and NLEN
      if (len > inLen - b.pos || len > outLen - o) return false;
      memcpy(out + o, in + b.pos, len);
      b.pos += len;
      o += len;
    } else if (type == 1 || type == 2) {
      Huffman lit, dist;
      if (type == 1) {  // fixed Huffman codes
        uint8_t l[288];
        for (int i = 0; i < 288; i++) l[i] = i < 144 ? 8 : (i < 256 ? 9 : (i < 280 ? 7 : 8));
        buildHuffman(lit, l, 288);
        uint8_t d[30];
        for (int i = 0; i < 30; i++) d[i] = 5;
        buildHuffman(dist, d, 30);
      } else {  // dynamic Huffman codes
        int nlen = static_cast<int>(b.get(5)) + 257;
        int ndist = static_cast<int>(b.get(5)) + 1;
        int ncode = static_cast<int>(b.get(4)) + 4;
        uint8_t lengths[320];
        memset(lengths, 0, sizeof(lengths));
        for (int i = 0; i < ncode; i++) lengths[order[i]] = static_cast<uint8_t>(b.get(3));
        Huffman codeLengths;
        buildHuffman(codeLengths, lengths, 19);
        memset(lengths, 0, sizeof(lengths));
        int idx = 0;
        while (idx < nlen + ndist) {
          int sym = decodeSymbol(b, codeLengths);
          if (sym < 0) return false;
          if (sym < 16) {
            lengths[idx++] = static_cast<uint8_t>(sym);
            continue;
          }
          uint8_t value = 0;
          int repeat;
          if (sym == 16) {
            if (idx == 0) return false;
            value = lengths[idx - 1];
            repeat = 3 + static_cast<int>(b.get(2));
          } else if (sym == 17) {
            repeat = 3 + static_cast<int>(b.get(3));
          } else {
            repeat = 11 + static_cast<int>(b.get(7));
          }
          if (idx + repeat > nlen + ndist) return false;
          while (repeat--) lengths[idx++] = value;
        }
        if (b.err || lengths[256] == 0) return false;
        buildHuffman(lit, lengths, nlen);
        buildHuffman(dist, lengths + nlen, ndist);
      }

      for (;;) {
        int sym = decodeSymbol(b, lit);
        if (sym < 0) return false;
        if (sym < 256) {
          if (o >= outLen) return false;
          out[o++] = static_cast<uint8_t>(sym);
        } else if (sym == 256) {
          break;  // end of block
        } else {
          sym -= 257;
          if (sym >= 29) return false;
          size_t length = lbase[sym] + b.get(lext[sym]);
          int ds = decodeSymbol(b, dist);
          if (ds < 0 || ds >= 30) return false;
          size_t distance = dbase[ds] + b.get(dext[ds]);
          if (b.err || distance > o || length > outLen - o) return false;
          for (size_t i = 0; i < length; i++, o++) out[o] = out[o - distance];
        }
        if (b.err) return false;
      }
    } else {
      return false;  // reserved block type
    }
  } while (!last);
  return o == outLen;
}

}  // namespace zip_detail

/**
 * Reads the central directory of a ZIP archive and extracts entries on demand.
 */
class ZipArchive {
 public:
  /**
   * One file of a ZIP or JAR archive: its name, its sizes, how it is stored, and where its data starts.
   */
  struct Entry {
    std::string name;
    uint16_t method;
    uint32_t compressedSize;
    uint32_t size;
    uint32_t localOffset;
  };

  ZipArchive() : io_(nullptr), error_("not opened") {}

  bool open(ZipIo* io) {
    using namespace zip_detail;
    io_ = io;
    entries_.clear();
    uint32_t total = io->size();
    if (total < 22) return fail("archive too small");

    // The end-of-central-directory record is within the last 22 + 65535 bytes.
    uint32_t tail = total < 65557u ? total : 65557u;
    std::vector<uint8_t> buf(tail);
    if (!io->read(total - tail, buf.data(), tail)) return fail("cannot read archive tail");
    int64_t eocd = -1;
    for (int64_t i = static_cast<int64_t>(tail) - 22; i >= 0; i--) {
      if (le32(&buf[i]) == 0x06054b50u) {
        eocd = i;
        break;
      }
    }
    if (eocd < 0) return fail("not a ZIP archive");

    uint16_t count = le16(&buf[eocd + 10]);
    uint32_t cdSize = le32(&buf[eocd + 12]);
    uint32_t cdOffset = le32(&buf[eocd + 16]);
    if (cdOffset > total || cdSize > total - cdOffset) return fail("bad central directory");

    std::vector<uint8_t> cd(cdSize);
    if (cdSize && !io->read(cdOffset, cd.data(), cdSize)) return fail("cannot read directory");

    uint64_t p = 0;
    for (uint16_t k = 0; k < count; k++) {
      // 64-bit: the offset can be near 4 GB, and p + 46 must not wrap.
      if (p + 46 > cdSize || le32(&cd[p]) != 0x02014b50u) return fail("bad directory entry");
      uint16_t nameLen = le16(&cd[p + 28]);
      uint16_t extraLen = le16(&cd[p + 30]);
      uint16_t commentLen = le16(&cd[p + 32]);
      if (p + 46 + nameLen > cdSize) return fail("bad directory entry name");
      Entry e;
      e.name.assign(reinterpret_cast<const char*>(&cd[p + 46]), nameLen);
      e.method = le16(&cd[p + 10]);
      e.compressedSize = le32(&cd[p + 20]);
      e.size = le32(&cd[p + 24]);
      e.localOffset = le32(&cd[p + 42]);
      entries_.push_back(e);
      p += 46u + nameLen + extraLen + commentLen;
    }
    error_ = nullptr;
    return true;
  }

  const Entry* find(const char* name) const {
    for (const Entry& e : entries_) {
      if (e.name == name) return &e;
    }
    return nullptr;
  }

  // Extracts an entry into a malloc()ed buffer that the caller frees.
  bool extract(const Entry& e, uint8_t*& out, uint32_t& outLen) {
    using namespace zip_detail;
    uint8_t hdr[30];
    if (!io_->read(e.localOffset, hdr, 30) || le32(hdr) != 0x04034b50u) {
      return fail("bad local header");
    }
    // The sizes come from the archive: the data must lie inside it, so that a bad entry is refused
    // before anything is allocated for it (a 4 GB claim would otherwise reach the allocator).
    const uint64_t total = io_->size();
    const uint64_t dataOffset64 = static_cast<uint64_t>(e.localOffset) + 30u + le16(hdr + 26) + le16(hdr + 28);
    const uint64_t stored = e.method == 8 ? e.compressedSize : e.size;
    if (dataOffset64 > total || stored > total - dataOffset64) return fail("bad entry sizes");
    uint32_t dataOffset = static_cast<uint32_t>(dataOffset64);
    out = static_cast<uint8_t*>(malloc(e.size ? e.size : 1));
    if (!out) return fail("out of memory");
    outLen = e.size;

    if (e.method == 0) {
      if (!io_->read(dataOffset, out, e.size)) {
        free(out);
        out = nullptr;
        return fail("short read");
      }
      return true;
    }
    if (e.method == 8) {
      std::vector<uint8_t> in(e.compressedSize ? e.compressedSize : 1);
      bool ok = (e.compressedSize == 0 || io_->read(dataOffset, in.data(), e.compressedSize)) &&
                inflateRaw(in.data(), e.compressedSize, out, e.size);
      if (!ok) {
        free(out);
        out = nullptr;
        return fail("corrupt deflate data");
      }
      return true;
    }
    free(out);
    out = nullptr;
    return fail("unsupported compression method");
  }

  const std::vector<Entry>& entries() const { return entries_; }
  // Null when the archive opened successfully.
  const char* error() const { return error_; }

 private:
  bool fail(const char* message) {
    error_ = message;
    return false;
  }

  ZipIo* io_;
  std::vector<Entry> entries_;
  const char* error_;
};

/**
 * Serves "<internal name>.class" entries from a JAR (or any ZIP archive).
 * The ZipIo must outlive the source.
 */
class JarClassSource : public ClassSource {
 public:
  explicit JarClassSource(ZipIo& io) : ok_(zip_.open(&io)) {}

  bool valid() const { return ok_; }
  const char* error() const { return zip_.error(); }
  const ZipArchive& archive() const { return zip_; }
  ZipArchive& archive() { return zip_; }

  bool fetch(const char* name, ClassBytes& out) override {
    if (!ok_) return false;
    std::string path = std::string(name) + ".class";
    const ZipArchive::Entry* e = zip_.find(path.c_str());
    if (!e) {
      TJVM_LOG_INFO("jar source: class %s not found", name);
      return false;
    }
    uint8_t* data = nullptr;
    uint32_t len = 0;
    if (!zip_.extract(*e, data, len)) return false;
    out.data = data;
    out.len = len;
    out.owned = true;
    return true;
  }

  bool fetchResource(const char* path, ClassBytes& out) override {
    if (!ok_) return false;
    const ZipArchive::Entry* e = zip_.find(path);
    if (!e) return false;
    uint8_t* data = nullptr;
    uint32_t len = 0;
    if (!zip_.extract(*e, data, len)) return false;
    out.data = data;
    out.len = len;
    out.owned = true;
    return true;
  }

 private:
  ZipArchive zip_;
  bool ok_;
};

}  // namespace TinyJVM
