// .class file parser (JVMS chapter 4). The constant pool, fields, methods and
// Code attributes are copied into memory owned by the ClassInfo, so the input
// buffer may be released right after parsing.
#pragma once

#include "Psram.h"  // codeAlloc / codeFree: where the bytecode of a class is kept
#include "StringPool.h"
#include "Types.h"

namespace TinyJVM {

// Decodes modified UTF-8 (as stored in class files) into UTF-16 code units.
// Standard 4-byte UTF-8 sequences are accepted too. If `out` is null only the
// number of code units is computed.
inline uint32_t decodeMutf8(const char* s, uint16_t* out) {
  uint32_t n = 0;
  const uint8_t* p = reinterpret_cast<const uint8_t*>(s);
  while (*p) {
    uint32_t c = *p;
    if (c < 0x80) {
      if (out) out[n] = static_cast<uint16_t>(c);
      n++;
      p += 1;
    } else if ((c & 0xE0) == 0xC0 && p[1]) {
      if (out) out[n] = static_cast<uint16_t>(((c & 0x1F) << 6) | (p[1] & 0x3F));
      n++;
      p += 2;
    } else if ((c & 0xF0) == 0xE0 && p[1] && p[2]) {
      if (out) {
        out[n] = static_cast<uint16_t>(((c & 0x0F) << 12) | ((p[1] & 0x3F) << 6) |
                                       (p[2] & 0x3F));
      }
      n++;
      p += 3;
    } else if ((c & 0xF8) == 0xF0 && p[1] && p[2] && p[3]) {
      uint32_t cp = ((c & 0x07) << 18) | ((p[1] & 0x3F) << 12) |
                    ((p[2] & 0x3F) << 6) | (p[3] & 0x3F);
      cp -= 0x10000;
      if (out) {
        out[n] = static_cast<uint16_t>(0xD800 + (cp >> 10));
        out[n + 1] = static_cast<uint16_t>(0xDC00 + (cp & 0x3FF));
      }
      n += 2;
      p += 4;
    } else {
      if (out) out[n] = c;  // malformed byte: pass it through
      n++;
      p += 1;
    }
  }
  return n;
}

namespace detail {

/**
 * Reads big-endian values from the bytes of a class file. A read past the end sets ok to false.
 */
struct ByteReader {
  const uint8_t* p;
  size_t len;
  size_t off;
  bool ok;

  uint8_t u1() {
    if (off + 1 > len) {
      ok = false;
      return 0;
    }
    return p[off++];
  }
  uint16_t u2() {
    if (off + 2 > len) {
      ok = false;
      return 0;
    }
    uint16_t v = static_cast<uint16_t>((p[off] << 8) | p[off + 1]);
    off += 2;
    return v;
  }
  uint32_t u4() {
    if (off + 4 > len) {
      ok = false;
      return 0;
    }
    uint32_t v = (static_cast<uint32_t>(p[off]) << 24) |
                 (static_cast<uint32_t>(p[off + 1]) << 16) |
                 (static_cast<uint32_t>(p[off + 2]) << 8) | p[off + 3];
    off += 4;
    return v;
  }
  uint64_t u8() {
    uint64_t hi = u4();
    uint64_t lo = u4();
    return (hi << 32) | lo;
  }
  void skip(size_t n) {
    // off <= len always holds, so len - off cannot wrap; off + n could (n comes from the file).
    if (n > len - off) {
      ok = false;
      return;
    }
    off += n;
  }
};

inline char* copyBytesZ(const uint8_t* src, size_t n) {
  char* s = static_cast<char*>(malloc(n + 1));
  if (!s) return nullptr;
  memcpy(s, src, n);
  s[n] = 0;
  return s;
}

inline char* copyCStr(const char* src) {
  return copyBytesZ(reinterpret_cast<const uint8_t*>(src), strlen(src));
}

// Frees a class with everything copied into it: its names, constant pool strings, members,
// code and statics. The lambda info (if any) is the caller's to free: this is also the release of
// a class that failed to parse, which has none. The strings of `pool` (when the class was parsed with one)
// stay: they belong to the pool, and other classes share them.
inline void freeClass(ClassInfo* c, const StringPool* pool = nullptr) {
  auto freeText = [pool](char* s) {
    if (s && !(pool && pool->owns(s))) free(s);
  };
  freeText(c->name);
  freeText(c->superName);
  for (char* s : c->interfaceNames) freeText(s);
  for (CpEntry& e : c->cp) {
    if (e.tag == 1) freeText(e.str);  // Utf8
    if ((e.tag == 10 || e.tag == 11) && e.res) delete static_cast<CallSite*>(e.res);  // method references
  }
  for (FieldInfo* f : c->fields) {
    freeText(f->name);
    freeText(f->desc);
    delete f->annotations;
    delete f->signature;
    delete f;
  }
  for (MethodInfo* m : c->methods) {
    freeText(m->name);
    freeText(m->desc);
    codeFree(m->code);  // null when the code is swapped out
    codeFree(m->exc);
    delete m->annotations;
    delete m->paramAnnotations;
    delete m->annotationDefault;
    delete m->lines;
    delete m->signature;
    delete m;
  }
  delete c->annotations;
  delete c->signature;
  delete c->sourceFile;
  free(c->statics);
  delete c;
}

}  // namespace detail

using detail::copyCStr;

// ---- annotations (JVMS 4.7.16): read with the constant pool of the class, from a reader bounded to the attribute
inline const char* cpText(const ClassInfo* c, uint16_t idx) {
  return idx < c->cp.size() && c->cp[idx].tag == 1 && c->cp[idx].str ? c->cp[idx].str : "";
}
inline bool readAnnotationData(detail::ByteReader& r, const ClassInfo* c, AnnotationData& out, int depth);
inline bool readElementValue(detail::ByteReader& r, const ClassInfo* c, ElementValue& ev, int depth) {
  if (depth > 16) return false;  // nested annotations and arrays
  ev.tag = r.u1();
  switch (ev.tag) {
    case 'B': case 'C': case 'I': case 'S': case 'Z': case 'D': case 'F': case 'J': {
      uint16_t idx = r.u2();
      if (!r.ok || idx >= c->cp.size()) return false;
      // Integer and Float entries hold 32 bits; Long and Double entries hold 64.
      if (ev.tag == 'J' || ev.tag == 'D') {
        ev.num = static_cast<int64_t>(c->cp[idx].num);
      } else {
        ev.num = static_cast<int32_t>(static_cast<uint32_t>(c->cp[idx].num));
      }
      break;
    }
    case 's':
      ev.text = cpText(c, r.u2());
      break;
    case 'e':
      ev.text = cpText(c, r.u2());
      ev.constName = cpText(c, r.u2());
      break;
    case 'c':
      ev.text = cpText(c, r.u2());
      break;
    case '@': {
      auto nested = std::make_shared<AnnotationData>();
      if (!readAnnotationData(r, c, *nested, depth + 1)) return false;
      ev.nested = nested;
      break;
    }
    case '[': {
      uint16_t n = r.u2();
      for (uint16_t i = 0; i < n && r.ok; i++) {
        ElementValue item;
        if (!readElementValue(r, c, item, depth + 1)) return false;
        ev.items.push_back(item);
      }
      break;
    }
    default:
      return false;
  }
  return r.ok;
}
inline bool readAnnotationData(detail::ByteReader& r, const ClassInfo* c, AnnotationData& out, int depth) {
  out.type = cpText(c, r.u2());
  uint16_t n = r.u2();
  for (uint16_t i = 0; i < n && r.ok; i++) {
    std::string name = cpText(c, r.u2());
    ElementValue v;
    if (!readElementValue(r, c, v, depth)) return false;
    out.values.emplace_back(name, v);
  }
  return r.ok;
}
// The annotations of an attribute body [data+off, data+off+len).
inline std::vector<AnnotationData>* readAnnotationList(const uint8_t* data, size_t off, size_t len, const ClassInfo* c) {
  detail::ByteReader r{data, off + len, off, true};
  uint16_t n = r.u2();
  auto* list = new std::vector<AnnotationData>();
  for (uint16_t i = 0; i < n && r.ok; i++) {
    AnnotationData a;
    if (!readAnnotationData(r, c, a, 0)) break;
    list->push_back(a);
  }
  if (!r.ok) {
    delete list;
    return nullptr;
  }
  return list;
}

// RuntimeVisibleParameterAnnotations: one annotation list per parameter.
inline std::vector<std::vector<AnnotationData>>* readParamAnnotations(const uint8_t* data, size_t off, size_t len,
                                                                     const ClassInfo* c) {
  detail::ByteReader r{data, off + len, off, true};
  uint8_t n = r.u1();
  auto* all = new std::vector<std::vector<AnnotationData>>();
  for (uint8_t i = 0; i < n && r.ok; i++) {
    std::vector<AnnotationData> list;
    uint16_t count = r.u2();
    for (uint16_t k = 0; k < count && r.ok; k++) {
      AnnotationData a;
      if (!readAnnotationData(r, c, a, 0)) break;
      list.push_back(a);
    }
    all->push_back(list);
  }
  if (!r.ok) {
    delete all;
    return nullptr;
  }
  return all;
}

// Parses a class file. On success returns a new ClassInfo (classes are never
// freed; the runtime keeps them for its whole lifetime). On failure returns
// nullptr and sets `error` to a static description.
// `pool`, when given, keeps the strings of the class (once per VM, see StringPool.h); else each is copied with
// malloc. A class parsed with a pool is freed with freeClass(c, pool).
inline ClassInfo* parseClassFile(const uint8_t* data, size_t len, const char*& error, StringPool* pool = nullptr) {
  auto text = [pool](const char* s, size_t n) -> char* {
    return pool ? pool->intern(s, n) : detail::copyBytesZ(reinterpret_cast<const uint8_t*>(s), n);
  };
  auto textOf = [&text](const char* s) -> char* { return text(s, strlen(s)); };
  using namespace detail;
  ByteReader r{data, len, 0, true};
  error = nullptr;

  if (r.u4() != 0xCAFEBABE) {
    error = "bad magic";
    return nullptr;
  }
  r.u2();  // minor version
  uint16_t major = r.u2();
  if (!r.ok || major > 55) {  // Java 8 to 11 (the indy string concatenation of 9+ is supported)
    error = "unsupported class file version";
    return nullptr;
  }

  // ---- constant pool ----------------------------------------------------
  uint16_t cpCount = r.u2();
  ClassInfo* c = new ClassInfo();
  c->name = nullptr;
  c->superName = nullptr;
  c->super = nullptr;
  c->flags = 0;
  c->state = CS_LOADED;
  c->arrayElem = T_NONE;
  c->instanceSlots = 0;
  c->staticSlots = 0;
  c->statics = nullptr;
  c->mirror = nullptr;
  c->lambda = nullptr;
  c->cp.resize(cpCount);
  memset(c->cp.data(), 0, sizeof(CpEntry) * cpCount);

  for (uint16_t i = 1; i < cpCount && r.ok; i++) {
    CpEntry& e = c->cp[i];
    e.tag = r.u1();
    switch (e.tag) {
      case 1: {  // Utf8
        uint16_t n = r.u2();
        if (!r.ok || r.off + n > r.len) {
          r.ok = false;
          break;
        }
        e.str = text(reinterpret_cast<const char*>(data + r.off), n);
        r.skip(n);
        break;
      }
      case 3:  // Integer
      case 4:  // Float
        e.num = r.u4();
        break;
      case 5:  // Long
      case 6:  // Double
        e.num = r.u8();
        i++;  // occupies two entries
        break;
      case 7:   // Class
      case 8:   // String
      case 16:  // MethodType
      case 19:  // Module
      case 20:  // Package
        e.a = r.u2();
        break;
      case 9:   // Fieldref
      case 10:  // Methodref
      case 11:  // InterfaceMethodref
      case 12:  // NameAndType
      case 18:  // InvokeDynamic
        e.a = r.u2();
        e.b = r.u2();
        break;
      case 15:  // MethodHandle
        e.a = r.u1();
        e.b = r.u2();
        break;
      default:
        error = "unknown constant pool tag";
        r.ok = false;
        break;
    }
  }
  if (!r.ok) {
    if (!error) error = "truncated constant pool";
    freeClass(c, pool);
    return nullptr;
  }

  auto utf8 = [&](uint16_t idx) -> const char* {
    if (idx == 0 || idx >= cpCount) return "";
    return c->cp[idx].tag == 1 && c->cp[idx].str ? c->cp[idx].str : "";
  };
  auto className = [&](uint16_t idx) -> const char* {
    if (idx == 0 || idx >= cpCount) return "";
    return utf8(c->cp[idx].a);
  };

  // ---- class header -----------------------------------------------------
  c->flags = r.u2();
  uint16_t thisIdx = r.u2();
  uint16_t superIdx = r.u2();
  c->name = textOf(className(thisIdx));
  if (superIdx) c->superName = textOf(className(superIdx));

  uint16_t ifaceCount = r.u2();
  for (uint16_t i = 0; i < ifaceCount && r.ok; i++) {
    c->interfaceNames.push_back(textOf(className(r.u2())));
  }

  // ---- fields -----------------------------------------------------------
  uint16_t fieldCount = r.u2();
  for (uint16_t i = 0; i < fieldCount && r.ok; i++) {
    FieldInfo* f = new FieldInfo();
    memset(f, 0, sizeof(FieldInfo));
    f->flags = r.u2();
    f->name = textOf(utf8(r.u2()));
    f->desc = textOf(utf8(r.u2()));
    f->owner = c;
    f->type = descriptorToType(f->desc[0]);
    f->width = (f->type == T_LONG || f->type == T_DOUBLE) ? 2 : 1;
    uint16_t attrCount = r.u2();
    for (uint16_t a = 0; a < attrCount && r.ok; a++) {
      uint16_t nameIdx = r.u2();
      uint32_t alen = r.u4();
      if (!r.ok) break;
      if (strcmp(utf8(nameIdx), "ConstantValue") == 0 && alen == 2) {
        f->hasConst = true;
        f->constIdx = r.u2();
      } else if (strcmp(utf8(nameIdx), "RuntimeVisibleAnnotations") == 0) {
        f->annotations = readAnnotationList(data, r.off, alen, c);
        r.skip(alen);
      } else if (strcmp(utf8(nameIdx), "Signature") == 0 && alen == 2) {
        f->signature = new std::string(cpText(c, r.u2()));
      } else {
        r.skip(alen);
      }
    }
    c->fields.push_back(f);
  }

  // ---- methods ----------------------------------------------------------
  uint16_t methodCount = r.u2();
  for (uint16_t i = 0; i < methodCount && r.ok; i++) {
    MethodInfo* m = new MethodInfo();
    memset(m, 0, sizeof(MethodInfo));
    m->flags = r.u2();
    m->name = textOf(utf8(r.u2()));
    m->desc = textOf(utf8(r.u2()));
    m->owner = c;
    parseMethodDescriptor(m->desc, m->argSlots, m->retSlots, m->retType);
    uint16_t attrCount = r.u2();
    for (uint16_t a = 0; a < attrCount && r.ok; a++) {
      uint16_t nameIdx = r.u2();
      uint32_t alen = r.u4();
      if (!r.ok) break;
      // The attribute must lie inside the file (r.off <= r.len, so the difference cannot wrap).
      if (alen > r.len - r.off) {
        r.ok = false;
        break;
      }
      size_t attrEnd = r.off + alen;
      if (strcmp(utf8(nameIdx), "Code") == 0) {
        m->maxStack = r.u2();
        m->maxLocals = r.u2();
        m->codeLength = r.u4();
        // Compared as a difference: r.off + codeLength could wrap on a 32-bit device.
        if (!r.ok || m->codeLength > r.len - r.off) {
          r.ok = false;
          break;
        }
        m->code = static_cast<uint8_t*>(codeAlloc(m->codeLength ? m->codeLength : 1));
        if (!m->code) {
          r.ok = false;
          break;
        }
        memcpy(m->code, data + r.off, m->codeLength);
        r.skip(m->codeLength);
        m->excCount = r.u2();
        m->exc = static_cast<ExceptionEntry*>(
            codeAlloc(sizeof(ExceptionEntry) * (m->excCount ? m->excCount : 1)));
        if (!m->exc) {
          r.ok = false;
          break;
        }
        for (uint16_t e = 0; e < m->excCount && r.ok; e++) {
          m->exc[e].startPc = r.u2();
          m->exc[e].endPc = r.u2();
          m->exc[e].handlerPc = r.u2();
          m->exc[e].catchType = r.u2();
        }
        m->hasCode = true;
        // The attributes of Code: LineNumberTable gives the source line of each pc (for stack traces).
        uint16_t codeAttrs = r.u2();
        for (uint16_t k = 0; k < codeAttrs && r.ok; k++) {
          uint16_t subName = r.u2();
          uint32_t subLen = r.u4();
          if (!r.ok || subLen > r.len - r.off) {
            r.ok = false;
            break;
          }
          size_t subEnd = r.off + subLen;
          if (strcmp(utf8(subName), "LineNumberTable") == 0) {
            uint16_t n = r.u2();
            m->lines = new std::vector<std::pair<uint16_t, uint16_t>>();
            for (uint16_t e = 0; e < n && r.ok; e++) {
              uint16_t pc = r.u2();
              uint16_t line = r.u2();
              m->lines->push_back(std::make_pair(pc, line));
            }
          }
          if (r.off < subEnd) r.skip(subEnd - r.off);
          r.off = subEnd;
        }
        m->hasCode = true;
      } else if (strcmp(utf8(nameIdx), "RuntimeVisibleAnnotations") == 0) {
        m->annotations = readAnnotationList(data, r.off, alen, c);
      } else if (strcmp(utf8(nameIdx), "Signature") == 0 && alen == 2) {
        m->signature = new std::string(cpText(c, r.u2()));
      } else if (strcmp(utf8(nameIdx), "RuntimeVisibleParameterAnnotations") == 0) {
        m->paramAnnotations = readParamAnnotations(data, r.off, alen, c);
      } else if (strcmp(utf8(nameIdx), "AnnotationDefault") == 0) {
        ByteReader dr{data, attrEnd, r.off, true};
        auto* def = new ElementValue();
        if (readElementValue(dr, c, *def, 0)) {
          m->annotationDefault = def;
        } else {
          delete def;
        }
      }
      // Skip anything else (including nested attributes of Code).
      if (r.off < attrEnd) r.skip(attrEnd - r.off);
      r.off = attrEnd;
    }
    if (m->maxLocals < m->argSlots) m->maxLocals = m->argSlots;
    c->methods.push_back(m);
  }

  // Class attributes: BootstrapMethods is needed for invokedynamic; the rest is skipped.
  if (r.ok) {
    uint16_t classAttrs = r.u2();
    for (uint16_t a = 0; a < classAttrs && r.ok; a++) {
      uint16_t nameIdx = r.u2();
      uint32_t alen = r.u4();
      if (!r.ok) break;
      if (alen > r.len - r.off) {
        r.ok = false;
        break;
      }
      size_t attrEnd = r.off + alen;
      if (strcmp(utf8(nameIdx), "InnerClasses") == 0) {
        // Each entry: inner class, outer class, simple name, flags. The entry for this class gives its modifiers.
        uint16_t count = r.u2();
        for (uint16_t k = 0; k < count && r.ok; k++) {
          uint16_t inner = r.u2();
          r.u2();  // outer class
          r.u2();  // simple name
          uint16_t flags = r.u2();
          if (inner && inner < c->cp.size() && strcmp(className(inner), c->name) == 0) {
            c->innerFlags = flags;
            c->hasInnerFlags = true;
          }
        }
      } else if (strcmp(utf8(nameIdx), "SourceFile") == 0 && alen == 2) {
        c->sourceFile = new std::string(cpText(c, r.u2()));
      } else if (strcmp(utf8(nameIdx), "RuntimeVisibleAnnotations") == 0) {
        c->annotations = readAnnotationList(data, r.off, alen, c);
      } else if (strcmp(utf8(nameIdx), "Signature") == 0 && alen == 2) {
        c->signature = new std::string(cpText(c, r.u2()));
      }
      if (strcmp(utf8(nameIdx), "BootstrapMethods") == 0) {
        uint16_t count = r.u2();
        for (uint16_t b = 0; b < count && r.ok; b++) {
          BootstrapMethod bsm;
          bsm.handle = r.u2();
          uint16_t argc = r.u2();
          for (uint16_t k = 0; k < argc && r.ok; k++) bsm.args.push_back(r.u2());
          c->bootstraps.push_back(bsm);
        }
      }
      if (r.off < attrEnd) r.skip(attrEnd - r.off);
      r.off = attrEnd;
    }
  }

  if (!r.ok || !c->name) {
    if (!error) error = "malformed class file";
    freeClass(c, pool);
    return nullptr;
  }
  return c;
}

}  // namespace TinyJVM
